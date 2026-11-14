import { useEffect, useState, type FormEvent } from 'react';
import { useEvent, useEventMutations, useLinkedTasks, useSettings, useTasks } from '../api/hooks';
import type { CalendarEvent, EventInput } from '../api/types';
import { addDays, formatWhen, fromLocalInput, toDateInput, toLocalInput } from '../lib/dates';
import { RepeatPicker } from './RepeatPicker';
import { Reminders } from './Reminders';
import { ErrorNote, Field, FormError, Sheet, Spinner, useToast } from './ui';

interface Form {
  title: string; location: string; description: string; allDay: boolean;
  /** datetime-local values, or dates when allDay */
  start: string; end: string; rrule?: string;
}

function fromEvent(e: CalendarEvent): Form {
  return {
    title: e.title, location: e.location ?? '', description: e.description ?? '', allDay: e.allDay,
    start: e.allDay ? toDateInput(e.startAt) : toLocalInput(e.startAt),
    // an all-day event ends at 00:00 after its last day; show the last day itself
    end: e.allDay ? toDateInput(addDays(new Date(e.endAt), -1)) : toLocalInput(e.endAt),
    rrule: e.rrule,
  };
}

function blank(start?: Date): Form {
  const s = start ?? (() => { const d = new Date(); d.setMinutes(0, 0, 0); d.setHours(d.getHours() + 1); return d; })();
  const e = new Date(s.getTime() + 60 * 60 * 1000);
  return { title: '', location: '', description: '', allDay: false, start: toLocalInput(s), end: toLocalInput(e) };
}

/** W-07: create or edit an event; when editing, also reminders, linked tasks and the conflict banner. */
export function EventEditor({ id, seed, start, onClose }: { id?: string; seed?: CalendarEvent; start?: Date; onClose: () => void }) {
  const editing = !!id;
  const master = useEvent(id);
  const settings = useSettings();
  const { create, update, remove } = useEventMutations();
  const toast = useToast();

  const shown = seed ?? master.data;
  const [form, setForm] = useState<Form>(() => (shown ? fromEvent(shown) : blank(start)));
  const [error, setError] = useState<unknown>(null);
  const set = (patch: Partial<Form>) => setForm((f) => ({ ...f, ...patch }));

  useEffect(() => { if (!seed && master.data) setForm(fromEvent(master.data)); }, [seed, master.data?.id]); // eslint-disable-line react-hooks/exhaustive-deps

  const recurring = !!master.data?.recurring;
  const occurrence = seed?.occurrenceStart;
  const busy = create.isPending || update.isPending || remove.isPending;

  function toggleAllDay(allDay: boolean) {
    if (allDay) set({ allDay, start: form.start.slice(0, 10), end: (form.end || form.start).slice(0, 10) });
    else set({ allDay, start: `${form.start.slice(0, 10)}T09:00`, end: `${(form.end || form.start).slice(0, 10)}T10:00` });
  }

  function changeStart(value: string) {
    // keep the event's length when the start moves
    const oldStart = new Date(form.allDay ? `${form.start}T00:00` : form.start).getTime();
    const oldEnd = new Date(form.allDay ? `${form.end}T00:00` : form.end).getTime();
    const next = new Date(form.allDay ? `${value}T00:00` : value).getTime();
    if ([oldStart, oldEnd, next].some(Number.isNaN)) return set({ start: value });
    const end = new Date(next + Math.max(0, oldEnd - oldStart));
    set({ start: value, end: form.allDay ? toDateInput(end) : toLocalInput(end) });
  }

  function announce(saved: CalendarEvent, message: string) {
    if (saved.conflicts && saved.conflicts.length > 0) {
      toast.show(`${message}. It overlaps with ${saved.conflicts.map((c) => c.title).join(', ')}.`, { tone: 'warn' });
    } else toast.show(message);
  }

  async function save(scope: 'this' | 'all') {
    setError(null);
    const startAt = fromLocalInput(form.start);
    const endAt = fromLocalInput(form.end);
    const content: EventInput = {
      title: form.title.trim(), location: form.location, description: form.description, allDay: form.allDay,
    };
    try {
      if (!editing) {
        announce(await create.mutateAsync({ ...content, startAt, endAt, rrule: form.rrule }), 'Event added');
      } else if (recurring && scope === 'this') {
        announce(await update.mutateAsync({ id: id!, scope: 'this', occurrence, ...content, startAt, endAt }), 'Event saved');
      } else {
        const body: EventInput = { ...content };
        if (recurring && seed && master.data && startAt && endAt) {
          // Editing the whole series from a later occurrence: move the series by the same amount.
          const dStart = new Date(startAt).getTime() - new Date(seed.startAt).getTime();
          const dEnd = new Date(endAt).getTime() - new Date(seed.endAt).getTime();
          body.startAt = new Date(new Date(master.data.startAt).getTime() + dStart).toISOString();
          body.endAt = new Date(new Date(master.data.endAt).getTime() + dEnd).toISOString();
        } else {
          body.startAt = startAt;
          body.endAt = endAt;
        }
        if (form.rrule) body.rrule = form.rrule; else if (master.data?.rrule) body.clearRrule = true;
        announce(await update.mutateAsync({ id: id!, scope: 'all', ...body }), recurring ? 'All events saved' : 'Event saved');
      }
      onClose();
    } catch (err) {
      setError(err);
    }
  }

  async function del(scope: 'this' | 'all') {
    const what = !recurring ? 'this event' : scope === 'this' ? 'this one event' : 'every event in this series';
    if (!window.confirm(`Delete ${what}? This cannot be undone.`)) return;
    try {
      await remove.mutateAsync({ id: id!, scope, occurrence: scope === 'this' ? occurrence : undefined });
      toast.show('Event deleted');
      onClose();
    } catch (err) { setError(err); }
  }

  const onSubmit = (e: FormEvent) => { e.preventDefault(); void save(recurring && occurrence ? 'this' : 'all'); };
  const canSplit = editing && recurring && !!occurrence;

  const footer = (
    <>
      <button type="submit" form="event-form" className="btn btn-primary flex-1" disabled={busy || (editing && !master.data)}>
        {!editing ? 'Add event' : canSplit ? 'Save this event' : 'Save changes'}
      </button>
      {canSplit && <button type="button" className="btn" disabled={busy} onClick={() => void save('all')}>Save all events</button>}
      <button type="button" className="btn" onClick={onClose}>Cancel</button>
    </>
  );

  return (
    <Sheet title={editing ? 'Event' : 'New event'} onClose={onClose} footer={footer} wide>
      {editing && master.isLoading && <Spinner />}
      {editing && master.error && <ErrorNote error={master.error} retry={() => void master.refetch()} />}
      {(!editing || master.data) && (
        <div className="flex flex-col gap-6">
          <form id="event-form" className="flex flex-col gap-4" onSubmit={onSubmit} noValidate>
            <FormError error={error} />
            {shown?.conflicts && shown.conflicts.length > 0 && (
              <div className="rounded-[10px] border border-warn-line bg-warn-soft px-4 py-3 text-sm text-warn">
                Overlaps with {shown.conflicts.map((c) => `${c.title} (${formatWhen(c.startAt)})`).join(', ')}. You can keep both.
              </div>
            )}
            <Field label="Title">{(fid) => (
              <input id={fid} data-autofocus className="input" maxLength={200} required value={form.title}
                onChange={(e) => set({ title: e.target.value })} />
            )}</Field>
            <label className="flex min-h-11 items-center gap-3 text-sm">
              <input type="checkbox" className="h-5 w-5" checked={form.allDay} onChange={(e) => toggleAllDay(e.target.checked)} />
              All day
            </label>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label={form.allDay ? 'First day' : 'Starts'}>{(fid) => (
                <input id={fid} type={form.allDay ? 'date' : 'datetime-local'} className="input" value={form.start}
                  onChange={(e) => changeStart(e.target.value)} />
              )}</Field>
              <Field label={form.allDay ? 'Last day' : 'Ends'}>{(fid) => (
                <input id={fid} type={form.allDay ? 'date' : 'datetime-local'} className="input" value={form.end}
                  min={form.start} onChange={(e) => set({ end: e.target.value })} />
              )}</Field>
            </div>
            <Field label="Location">{(fid) => (
              <input id={fid} className="input" maxLength={200} value={form.location} onChange={(e) => set({ location: e.target.value })} />
            )}</Field>
            <Field label="Notes">{(fid) => (
              <textarea id={fid} className="input" rows={3} maxLength={10000} value={form.description}
                onChange={(e) => set({ description: e.target.value })} />
            )}</Field>
            <RepeatPicker value={form.rrule} onChange={(rrule) => set({ rrule })} />
            {canSplit && <p className="m-0 text-sm text-muted">Repeat changes apply only when you choose "Save all events".</p>}
          </form>

          {editing && master.data && (
            <>
              <Reminders eventId={id} defaultOffset={settings.data?.defaultReminderMinutes} />
              <LinkedTasks eventId={id!} />
              <section className="flex flex-wrap gap-3 border-t border-line pt-5">
                {canSplit && <button type="button" className="btn btn-danger" disabled={busy} onClick={() => void del('this')}>Delete this event</button>}
                <button type="button" className="btn btn-danger" disabled={busy} onClick={() => void del('all')}>
                  {recurring ? 'Delete all events' : 'Delete'}
                </button>
              </section>
            </>
          )}
        </div>
      )}
    </Sheet>
  );
}

function LinkedTasks({ eventId }: { eventId: string }) {
  const linked = useLinkedTasks(eventId);
  const openTasks = useTasks({ status: 'TODO,IN_PROGRESS' });
  const { link, unlink } = useEventMutations();
  const [pick, setPick] = useState('');
  const linkedIds = new Set(linked.data?.map((t) => t.id));
  const candidates = openTasks.data?.items.filter((t) => !linkedIds.has(t.id)) ?? [];

  return (
    <section>
      <h3 className="m-0 mb-2 text-sm font-semibold">Linked tasks</h3>
      {linked.data && linked.data.length === 0 && <p className="m-0 mb-2 text-sm text-muted">No tasks linked.</p>}
      <ul className="m-0 mb-2 list-none p-0">
        {linked.data?.map((t) => (
          <li key={t.id} className="flex min-h-11 items-center justify-between gap-3 text-sm">
            <span className={t.status === 'COMPLETED' ? 'text-muted line-through' : ''}>{t.title}</span>
            <button type="button" className="btn btn-ghost px-2" aria-label={`Unlink ${t.title}`}
              onClick={() => unlink.mutate({ id: eventId, taskId: t.id })}>Unlink</button>
          </li>
        ))}
      </ul>
      {candidates.length > 0 && (
        <div className="flex gap-2">
          <select aria-label="Task to link" className="input" value={pick} onChange={(e) => setPick(e.target.value)}>
            <option value="">Choose a task</option>
            {candidates.map((t) => <option key={t.id} value={t.id}>{t.title}</option>)}
          </select>
          <button type="button" className="btn" disabled={!pick || link.isPending}
            onClick={() => link.mutate({ id: eventId, taskId: pick }, { onSuccess: () => setPick('') })}>Link</button>
        </div>
      )}
      <div className="mt-2"><FormError error={link.error ?? unlink.error} /></div>
    </section>
  );
}
