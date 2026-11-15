import { useEffect, useState } from 'react';
import { View } from 'react-native';
import { useEvent, useEventMutations, useLinkedTasks, useSettings, useTasks } from '../api/hooks';
import type { CalendarEvent, EventInput } from '../api/types';
import { addDays, formatWhen, startOfDay } from '../lib/dates';
import type { ScreenProps } from '../nav';
import { Reminders, RepeatSelect } from '../shared';
import { useTheme } from '../theme';
import { Btn, Card, Check, confirm, DateField, ErrorNote, Input, Loading, Row, Screen, Select, Txt, useToast } from '../ui';

function initial(seed: CalendarEvent | undefined, start?: string) {
  if (seed) {
    return {
      title: seed.title, location: seed.location ?? '', description: seed.description ?? '', allDay: seed.allDay,
      start: new Date(seed.startAt),
      // an all-day event ends at 00:00 after its last day; show the last day itself
      end: seed.allDay ? addDays(new Date(seed.endAt), -1) : new Date(seed.endAt), rrule: seed.rrule,
    };
  }
  const s = start ? new Date(start) : (() => { const d = new Date(); d.setMinutes(0, 0, 0); d.setHours(d.getHours() + 1); return d; })();
  return { title: '', location: '', description: '', allDay: false, start: s, end: new Date(s.getTime() + 3_600_000), rrule: undefined as string | undefined };
}

export function EventEditor({ navigation, route }: ScreenProps<'EventEditor'>) {
  const id = route.params?.id;
  const seed = route.params?.seed;
  const editing = !!id;
  const master = useEvent(id);
  const settings = useSettings();
  const { create, update, remove } = useEventMutations();
  const toast = useToast();
  const t = useTheme();

  const [form, setForm] = useState(() => initial(seed, route.params?.start));
  const [error, setError] = useState<unknown>(null);
  const set = (patch: Partial<typeof form>) => setForm((f) => ({ ...f, ...patch }));

  useEffect(() => { if (!seed && master.data) setForm(initial(master.data)); }, [seed, master.data?.id]); // eslint-disable-line react-hooks/exhaustive-deps
  useEffect(() => { navigation.setOptions({ title: editing ? 'Event' : 'New event' }); }, [navigation, editing]);

  const shown = seed ?? master.data;
  const recurring = !!master.data?.recurring;
  const occurrence = seed?.occurrenceStart;
  const canSplit = editing && recurring && !!occurrence;
  const busy = create.isPending || update.isPending || remove.isPending;

  function changeStart(d: Date | null) {
    if (!d) return;
    const length = Math.max(0, form.end.getTime() - form.start.getTime());   // keep the event's length
    set({ start: d, end: new Date(d.getTime() + length) });
  }

  function announce(saved: CalendarEvent, message: string) {
    toast.show(saved.conflicts && saved.conflicts.length > 0
      ? `${message}. It overlaps with ${saved.conflicts.map((c) => c.title).join(', ')}.` : message);
  }

  async function save(scope: 'this' | 'all') {
    setError(null);
    if (!form.title.trim()) return setError(new Error('Title is required.'));
    const startAt = (form.allDay ? startOfDay(form.start) : form.start).toISOString();
    const endAt = (form.allDay ? startOfDay(form.end) : form.end).toISOString();
    const content: EventInput = { title: form.title.trim(), location: form.location, description: form.description, allDay: form.allDay };
    try {
      if (!editing) {
        announce(await create.mutateAsync({ ...content, startAt, endAt, rrule: form.rrule }), 'Event added');
      } else if (canSplit && scope === 'this') {
        announce(await update.mutateAsync({ id: id!, scope: 'this', occurrence, ...content, startAt, endAt }), 'Event saved');
      } else {
        const body: EventInput = { ...content };
        if (recurring && seed && master.data) {
          // Editing the whole series from a later occurrence: move the series by the same amount.
          const dStart = new Date(startAt).getTime() - new Date(seed.startAt).getTime();
          const dEnd = new Date(endAt).getTime() - new Date(seed.endAt).getTime();
          body.startAt = new Date(new Date(master.data.startAt).getTime() + dStart).toISOString();
          body.endAt = new Date(new Date(master.data.endAt).getTime() + dEnd).toISOString();
        } else { body.startAt = startAt; body.endAt = endAt; }
        if (form.rrule) body.rrule = form.rrule; else if (master.data?.rrule) body.clearRrule = true;
        announce(await update.mutateAsync({ id: id!, scope: 'all', ...body }), recurring ? 'All events saved' : 'Event saved');
      }
      navigation.goBack();
    } catch (e) { setError(e); }
  }

  const del = (scope: 'this' | 'all') => confirm(
    'Delete event', !recurring ? 'Delete this event?' : scope === 'this' ? 'Delete this one event?' : 'Delete every event in this series?', 'Delete',
    () => remove.mutate({ id: id!, scope, occurrence: scope === 'this' ? occurrence : undefined },
      { onSuccess: () => { toast.show('Event deleted'); navigation.goBack(); }, onError: setError }));

  if (editing && master.isLoading) return <Screen><Loading /></Screen>;
  if (editing && master.error) return <Screen><ErrorNote error={master.error} retry={() => void master.refetch()} /></Screen>;

  return (
    <Screen>
      <ErrorNote error={error} />
      {shown?.conflicts && shown.conflicts.length > 0 ? (
        <View style={{ backgroundColor: t.warnSoft, borderColor: t.warnLine, borderWidth: 1, borderRadius: 10, padding: 12 }}>
          <Txt kind="small" color={t.warn}>Overlaps with {shown.conflicts.map((c) => `${c.title} (${formatWhen(c.startAt)})`).join(', ')}. You can keep both.</Txt>
        </View>
      ) : null}
      <Card style={{ gap: 14 }}>
        <Input label="Title" value={form.title} onChangeText={(title) => set({ title })} maxLength={200} autoFocus={!editing} />
        <Row>
          <Check checked={form.allDay} label="All day" onPress={() => set({ allDay: !form.allDay })} />
          <Txt>All day</Txt>
        </Row>
        <DateField label={form.allDay ? 'First day' : 'Starts'} mode={form.allDay ? 'date' : 'datetime'} value={form.start} onChange={changeStart} />
        <DateField label={form.allDay ? 'Last day' : 'Ends'} mode={form.allDay ? 'date' : 'datetime'} value={form.end} onChange={(d) => { if (d) set({ end: d }); }} />
        <Input label="Location" value={form.location} onChangeText={(location) => set({ location })} maxLength={200} />
        <Input label="Notes" value={form.description} onChangeText={(description) => set({ description })} multiline maxLength={10000} />
        <RepeatSelect value={form.rrule} onChange={(rrule) => set({ rrule })} />
        {canSplit ? <Txt kind="small">Repeat changes apply only with "Save all events".</Txt> : null}
        <Btn title={!editing ? 'Add event' : canSplit ? 'Save this event' : 'Save changes'} kind="primary" disabled={busy}
          onPress={() => void save(canSplit ? 'this' : 'all')} />
        {canSplit ? <Btn title="Save all events" disabled={busy} onPress={() => void save('all')} /> : null}
      </Card>

      {editing && master.data ? (
        <>
          <Card><Reminders eventId={id} defaultOffset={settings.data?.defaultReminderMinutes} /></Card>
          <LinkedTasks eventId={id!} />
          <Card style={{ gap: 10 }}>
            {canSplit ? <Btn title="Delete this event" kind="danger" disabled={busy} onPress={() => del('this')} /> : null}
            <Btn title={recurring ? 'Delete all events' : 'Delete'} kind="danger" disabled={busy} onPress={() => del('all')} />
          </Card>
        </>
      ) : null}
    </Screen>
  );
}

function LinkedTasks({ eventId }: { eventId: string }) {
  const linked = useLinkedTasks(eventId);
  const openTasks = useTasks({ status: 'TODO,IN_PROGRESS' });
  const { link, unlink } = useEventMutations();
  const linkedIds = new Set(linked.data?.map((x) => x.id));
  const candidates = openTasks.data?.items.filter((x) => !linkedIds.has(x.id)) ?? [];
  return (
    <Card style={{ gap: 6 }}>
      <Txt kind="h2">Linked tasks</Txt>
      {linked.data && linked.data.length === 0 ? <Txt kind="small">No tasks linked.</Txt> : null}
      {linked.data?.map((x) => (
        <Row key={x.id}>
          <Txt style={{ flex: 1 }} numberOfLines={1}>{x.title}</Txt>
          <Btn title="Unlink" kind="ghost" onPress={() => unlink.mutate({ id: eventId, taskId: x.id })} accessibilityLabel={`Unlink ${x.title}`} />
        </Row>
      ))}
      {candidates.length > 0 ? (
        <Select label="Link a task" value="" onChange={(taskId) => { if (taskId) link.mutate({ id: eventId, taskId }); }}
          options={[{ value: '', label: 'Choose a task' }, ...candidates.map((x) => ({ value: x.id, label: x.title }))]} />
      ) : null}
      <ErrorNote error={link.error ?? unlink.error} />
    </Card>
  );
}
