import { useEffect, useState } from 'react';
import { View } from 'react-native';
import { ApiError } from '../api/client';
import {
  useCategories, useGoalMutations, useGoals, useReminderMutations, useSettings, useTask, useTaskEvents, useTaskMutations,
} from '../api/hooks';
import type { Priority, Task, TaskInput } from '../api/types';
import { formatWhen, offsetLabel } from '../lib/dates';
import type { ScreenProps } from '../nav';
import { Reminders, REMINDER_OFFSETS, RepeatSelect } from '../shared';
import { Btn, Card, Check, Chips, confirm, DateField, ErrorNote, Input, Loading, Row, Screen, Select, Txt, useToast } from '../ui';

const DURATIONS = [15, 30, 45, 60, 90, 120, 180, 240];
const minutesLabel = (m: number) => (m < 60 ? `${m} minutes` : `${m / 60} hour${m === 60 ? '' : 's'}`);

export function TaskEditor({ navigation, route }: ScreenProps<'TaskEditor'>) {
  const id = route.params?.id;
  const editing = !!id;
  const task = useTask(id);
  const settings = useSettings();
  const categories = useCategories();
  const goals = useGoals();
  const goalMutations = useGoalMutations();
  const { create, update, complete, reopen, skip, remove } = useTaskMutations();
  const reminders = useReminderMutations();
  const toast = useToast();

  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [priority, setPriority] = useState<Priority>('MEDIUM');
  const [due, setDue] = useState<Date | null>(route.params?.dueAt ? new Date(route.params.dueAt) : null);
  const [categoryId, setCategoryId] = useState('');
  const [rrule, setRrule] = useState<string | undefined>(undefined);
  const [minutes, setMinutes] = useState(0);
  const [goalId, setGoalId] = useState('');
  const [newReminder, setNewReminder] = useState(-1);
  const [error, setError] = useState<unknown>(null);

  const loaded = task.data;
  useEffect(() => {
    if (!loaded) return;
    setTitle(loaded.title); setDescription(loaded.description ?? ''); setPriority(loaded.priority);
    setDue(loaded.dueAt ? new Date(loaded.dueAt) : null); setCategoryId(loaded.categoryId ?? ''); setRrule(loaded.rrule);
    setMinutes(loaded.estimatedMinutes ?? 0); setGoalId(loaded.goalId ?? '');
  }, [loaded?.id, loaded?.updatedAt]); // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => { navigation.setOptions({ title: editing ? 'Task' : 'New task' }); }, [navigation, editing]);

  const open = !loaded || loaded.status === 'TODO' || loaded.status === 'IN_PROGRESS';
  const busy = create.isPending || update.isPending;

  async function save() {
    setError(null);
    if (!title.trim()) return setError(new Error('Title is required.'));
    if (rrule && !due) return setError(new Error('A repeating task needs a due date and time.'));
    const dueAt = due?.toISOString();
    try {
      if (!editing) {
        const created = await create.mutateAsync({
          title: title.trim(), description: description || undefined, priority, dueAt, categoryId: categoryId || undefined,
          rrule, estimatedMinutes: minutes || undefined,
        });
        if (goalId) await goalMutations.linkTask.mutateAsync({ id: goalId, taskId: created.id });
        if (newReminder >= 0 && dueAt) {
          try { await reminders.create.mutateAsync({ taskId: created.id, offsetMinutes: newReminder }); }
          catch (e) { toast.show(`Saved, but the reminder was not set: ${e instanceof Error ? e.message : ''}`); }
        }
        toast.show('Task added');
      } else {
        const body: TaskInput & { id: string } = { id: id!, title: title.trim(), description, priority };
        if (dueAt) body.dueAt = dueAt; else body.clearDueAt = true;
        if (categoryId) body.categoryId = categoryId; else body.clearCategory = true;
        if (rrule) body.rrule = rrule; else if (loaded?.rrule) body.clearRrule = true;
        if (minutes) body.estimatedMinutes = minutes;
        await update.mutateAsync(body);
        const oldGoal = loaded?.goalId ?? '';
        if (goalId !== oldGoal) {
          if (goalId) await goalMutations.linkTask.mutateAsync({ id: goalId, taskId: id! });
          else await goalMutations.unlinkTask.mutateAsync({ id: oldGoal, taskId: id! });
        }
        toast.show('Task saved');
      }
      navigation.goBack();
    } catch (e) { setError(e); }
  }

  async function finish(force = false) {
    try {
      const res = await complete.mutateAsync({ id: id!, force });
      toast.show(res.nextOccurrence?.dueAt ? `Done. Next: ${formatWhen(res.nextOccurrence.dueAt)}` : 'Task completed');
      navigation.goBack();
    } catch (e) {
      if (e instanceof ApiError && e.code === 'SUBTASKS_IN_PROGRESS') confirm('Subtasks still open', e.message, 'Complete anyway', () => void finish(true));
      else setError(e);
    }
  }

  const del = (scope: 'occurrence' | 'series') => confirm(
    'Delete task', scope === 'series' ? 'Delete this task and all its future repeats?' : 'Delete this task?', 'Delete',
    () => remove.mutate({ id: id!, scope }, { onSuccess: () => { toast.show('Task deleted'); navigation.goBack(); }, onError: setError }));

  if (editing && task.isLoading) return <Screen><Loading /></Screen>;
  if (editing && task.error) return <Screen><ErrorNote error={task.error} retry={() => void task.refetch()} /></Screen>;

  return (
    <Screen>
      <ErrorNote error={error} />
      <Card style={{ gap: 14 }}>
        <Input label="Title" value={title} onChangeText={setTitle} maxLength={200} autoFocus={!editing} />
        <Input label="Notes" value={description} onChangeText={setDescription} multiline maxLength={10000} />
        <DateField label="Due" value={due} onChange={setDue} clearable />
        <Chips label="Priority" value={priority} onChange={setPriority}
          options={[{ value: 'HIGH', label: 'High' }, { value: 'MEDIUM', label: 'Medium' }, { value: 'LOW', label: 'Low' }]} />
        <Select label="Category" value={categoryId} onChange={setCategoryId}
          options={[{ value: '', label: 'No category' }, ...(categories.data ?? []).map((c) => ({ value: c.id, label: c.name }))]} />
        <Select label="Time needed (used by Plan my day)" value={minutes} onChange={setMinutes}
          options={[{ value: 0, label: 'Not set (30 minutes)' }, ...[...new Set([...DURATIONS, ...(minutes ? [minutes] : [])])].sort((a, b) => a - b).map((m) => ({ value: m, label: minutesLabel(m) }))]} />
        <Select label="Goal" value={goalId} onChange={setGoalId}
          options={[{ value: '', label: 'No goal' }, ...(goals.data ?? []).filter((g) => g.status === 'ACTIVE' || g.id === goalId).map((g) => ({ value: g.id, label: g.title }))]} />
        <RepeatSelect value={rrule} onChange={setRrule} />
        {!editing ? (
          <Select label="Reminder" value={due ? newReminder : -1} onChange={setNewReminder}
            options={[{ value: -1, label: due ? 'No reminder' : 'Set a due date first' }, ...(due ? REMINDER_OFFSETS.map((m) => ({ value: m, label: offsetLabel(m) })) : [])]} />
        ) : null}
        <Btn title={editing ? 'Save changes' : 'Add task'} kind="primary" disabled={busy} onPress={() => void save()} />
      </Card>

      {editing && loaded ? (
        <>
          <Subtasks parent={loaded} />
          {open ? (
            <Card>
              {loaded.dueAt
                ? <Reminders taskId={loaded.id} defaultOffset={settings.data?.defaultReminderMinutes} />
                : <Txt kind="small">Set a due date and save to add reminders.</Txt>}
            </Card>
          ) : null}
          <LinkedEvents taskId={loaded.id} />
          <Card style={{ gap: 10 }}>
            {open ? (
              <>
                <Btn title="Mark done" disabled={complete.isPending} onPress={() => void finish()} />
                {loaded.rrule ? (
                  <Btn title="Skip this one" disabled={skip.isPending}
                    onPress={() => skip.mutate(loaded.id, { onSuccess: () => { toast.show('Skipped to the next one'); navigation.goBack(); }, onError: setError })} />
                ) : null}
              </>
            ) : <Btn title="Reopen" onPress={() => reopen.mutate(loaded.id, { onError: setError })} />}
            <Btn title="Delete" kind="danger" onPress={() => del('occurrence')} />
            {loaded.rrule ? <Btn title="Delete all repeats" kind="danger" onPress={() => del('series')} /> : null}
          </Card>
        </>
      ) : null}
    </Screen>
  );
}

function Subtasks({ parent }: { parent: Task }) {
  const { create, complete, reopen, remove } = useTaskMutations();
  const [title, setTitle] = useState('');
  if (parent.parentTaskId) return null;
  const add = () => { const t = title.trim(); if (t) create.mutate({ parentId: parent.id, title: t }, { onSuccess: () => setTitle('') }); };
  return (
    <Card style={{ gap: 6 }}>
      <Txt kind="h2">Subtasks</Txt>
      {parent.subtasks?.map((s) => {
        const done = s.status === 'COMPLETED';
        return (
          <Row key={s.id}>
            <Check checked={done} label={`Subtask ${s.title} done`} onPress={() => (done ? reopen.mutate(s.id) : complete.mutate({ id: s.id }))} />
            <Txt style={[{ flex: 1 }, done ? { textDecorationLine: 'line-through' } : null]}>{s.title}</Txt>
            <Btn title="Remove" kind="ghost" onPress={() => remove.mutate({ id: s.id })} accessibilityLabel={`Remove subtask ${s.title}`} />
          </Row>
        );
      })}
      <Row>
        <View style={{ flex: 1 }}><Input placeholder="Add a subtask" value={title} onChangeText={setTitle} maxLength={200} onSubmitEditing={add} /></View>
        <Btn title="Add" disabled={create.isPending} onPress={add} />
      </Row>
      <ErrorNote error={create.error} />
    </Card>
  );
}

function LinkedEvents({ taskId }: { taskId: string }) {
  const events = useTaskEvents(taskId);
  if (!events.data || events.data.length === 0) return null;
  return (
    <Card style={{ gap: 6 }}>
      <Txt kind="h2">Linked events</Txt>
      {events.data.map((e) => (
        <Row key={e.id} style={{ justifyContent: 'space-between' }}>
          <Txt style={{ flex: 1 }} numberOfLines={1}>{e.title}</Txt><Txt kind="small">{formatWhen(e.startAt)}</Txt>
        </Row>
      ))}
    </Card>
  );
}
