import { useEffect, useState, type FormEvent } from 'react';
import { ApiError } from '../api/client';
import {
  useCategories, useCategoryMutations, useGoalMutations, useGoals, useReminderMutations, useSettings, useTask, useTaskEvents,
  useTaskMutations,
} from '../api/hooks';
import type { Priority, Task, TaskInput } from '../api/types';
import { formatWhen, fromLocalInput, offsetLabel, toLocalInput } from '../lib/dates';
import { describeRrule } from '../lib/rrule';
import { RepeatPicker } from './RepeatPicker';
import { REMINDER_OFFSETS, Reminders } from './Reminders';
import { ErrorNote, Field, FormError, Sheet, Spinner, useToast } from './ui';

interface Form {
  title: string; description: string; priority: Priority; due: string; categoryId: string; rrule?: string;
  minutes: number | ''; goalId: string;
}
const DURATIONS = [15, 30, 45, 60, 90, 120, 180, 240];

const blank = (due?: string): Form => ({
  title: '', description: '', priority: 'MEDIUM', due: toLocalInput(due), categoryId: '', minutes: '', goalId: '',
});
const fromTask = (t: Task): Form => ({
  title: t.title, description: t.description ?? '', priority: t.priority, due: toLocalInput(t.dueAt),
  categoryId: t.categoryId ?? '', rrule: t.rrule, minutes: t.estimatedMinutes ?? '', goalId: t.goalId ?? '',
});

/** W-05: create or edit a task; when editing, also subtasks, reminders and linked events. */
export function TaskEditor({ id, defaults, onClose }: { id?: string; defaults?: { dueAt?: string }; onClose: () => void }) {
  const editing = !!id;
  const task = useTask(id);
  const settings = useSettings();
  const categories = useCategories();
  const categoryMutations = useCategoryMutations();
  const { create, update, complete, reopen, skip, remove } = useTaskMutations();
  const reminders = useReminderMutations();
  const goals = useGoals();
  const goalMutations = useGoalMutations();
  const toast = useToast();

  const [form, setForm] = useState<Form>(() => blank(defaults?.dueAt));
  const [newReminder, setNewReminder] = useState<number | ''>('');
  const [newCategory, setNewCategory] = useState<string | null>(null);
  const [error, setError] = useState<unknown>(null);
  const set = (patch: Partial<Form>) => setForm((f) => ({ ...f, ...patch }));

  const loaded = task.data;
  useEffect(() => { if (loaded) setForm(fromTask(loaded)); }, [loaded?.id, loaded?.updatedAt]); // eslint-disable-line react-hooks/exhaustive-deps

  const open = !loaded || loaded.status === 'TODO' || loaded.status === 'IN_PROGRESS';
  const busy = create.isPending || update.isPending;

  async function save(e: FormEvent) {
    e.preventDefault();
    setError(null);
    const dueAt = fromLocalInput(form.due);
    try {
      if (!editing) {
        const created = await create.mutateAsync({
          title: form.title.trim(), description: form.description || undefined, priority: form.priority,
          dueAt, categoryId: form.categoryId || undefined, rrule: form.rrule,
          estimatedMinutes: form.minutes === '' ? undefined : form.minutes,
        });
        if (form.goalId) await goalMutations.linkTask.mutateAsync({ id: form.goalId, taskId: created.id });
        if (newReminder !== '' && dueAt) {
          try {
            await reminders.create.mutateAsync({ taskId: created.id, offsetMinutes: newReminder });
          } catch (err) {
            toast.show(`Task saved, but the reminder was not set: ${err instanceof Error ? err.message : ''}`, { tone: 'warn' });
          }
        }
        toast.show('Task added');
      } else {
        const body: TaskInput & { id: string } = {
          id: id!, title: form.title.trim(), description: form.description, priority: form.priority,
        };
        if (dueAt) body.dueAt = dueAt; else body.clearDueAt = true;
        if (form.categoryId) body.categoryId = form.categoryId; else body.clearCategory = true;
        if (form.rrule) body.rrule = form.rrule; else if (loaded?.rrule) body.clearRrule = true;
        if (form.minutes !== '') body.estimatedMinutes = form.minutes;
        await update.mutateAsync(body);
        const oldGoal = loaded?.goalId ?? '';
        if (form.goalId !== oldGoal) {
          if (form.goalId) await goalMutations.linkTask.mutateAsync({ id: form.goalId, taskId: id! });
          else await goalMutations.unlinkTask.mutateAsync({ id: oldGoal, taskId: id! });
        }
        toast.show('Task saved');
      }
      onClose();
    } catch (err) {
      setError(err);
    }
  }

  async function finish(force = false) {
    try {
      const res = await complete.mutateAsync({ id: id!, force });
      toast.show(res.nextOccurrence?.dueAt ? `Done. Next: ${formatWhen(res.nextOccurrence.dueAt)}` : 'Task completed',
        res.nextOccurrence ? undefined : { undo: () => reopen.mutate(id!) });
      onClose();
    } catch (err) {
      if (err instanceof ApiError && err.code === 'SUBTASKS_IN_PROGRESS' && window.confirm(`${err.message}`)) {
        await finish(true);
      } else setError(err);
    }
  }

  async function del(scope: 'occurrence' | 'series') {
    const what = scope === 'series' ? 'this task and all its future repeats' : 'this task';
    if (!window.confirm(`Delete ${what}? This cannot be undone.`)) return;
    try { await remove.mutateAsync({ id: id!, scope }); toast.show('Task deleted'); onClose(); } catch (err) { setError(err); }
  }

  async function addCategory() {
    const name = (newCategory ?? '').trim();
    if (!name) return;
    try {
      const c = await categoryMutations.create.mutateAsync({ name });
      set({ categoryId: c.id });
      setNewCategory(null);
    } catch (err) { setError(err); }
  }

  const footer = (
    <>
      <button type="submit" form="task-form" className="btn btn-primary flex-1" disabled={busy || (editing && !loaded)}>
        {editing ? 'Save changes' : 'Add task'}
      </button>
      <button type="button" className="btn" onClick={onClose}>Cancel</button>
    </>
  );

  return (
    <Sheet title={editing ? 'Task' : 'New task'} onClose={onClose} footer={footer}>
      {editing && task.isLoading && <Spinner />}
      {editing && task.error && <ErrorNote error={task.error} retry={() => void task.refetch()} />}
      {(!editing || loaded) && (
        <div className="flex flex-col gap-6">
          <form id="task-form" className="flex flex-col gap-4" onSubmit={save} noValidate>
            <FormError error={error} />
            <Field label="Title">{(fid) => (
              <input id={fid} data-autofocus className="input" maxLength={200} required value={form.title}
                onChange={(e) => set({ title: e.target.value })} />
            )}</Field>
            <Field label="Notes">{(fid) => (
              <textarea id={fid} className="input" rows={3} maxLength={10000} value={form.description}
                onChange={(e) => set({ description: e.target.value })} />
            )}</Field>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Due">{(fid) => (
                <input id={fid} type="datetime-local" className="input" value={form.due} onChange={(e) => set({ due: e.target.value })} />
              )}</Field>
              <Field label="Priority">{(fid) => (
                <select id={fid} className="input" value={form.priority} onChange={(e) => set({ priority: e.target.value as Priority })}>
                  <option value="HIGH">High</option><option value="MEDIUM">Medium</option><option value="LOW">Low</option>
                </select>
              )}</Field>
            </div>
            <Field label="Category">{(fid) => newCategory === null ? (
              <div className="flex gap-2">
                <select id={fid} className="input" value={form.categoryId} onChange={(e) => set({ categoryId: e.target.value })}>
                  <option value="">No category</option>
                  {categories.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                </select>
                <button type="button" className="btn whitespace-nowrap" onClick={() => setNewCategory('')}>New</button>
              </div>
            ) : (
              <div className="flex gap-2">
                <input id={fid} className="input" maxLength={50} placeholder="Category name" value={newCategory} autoFocus
                  onChange={(e) => setNewCategory(e.target.value)}
                  onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); void addCategory(); } }} />
                <button type="button" className="btn" onClick={() => void addCategory()}>Add</button>
                <button type="button" className="btn" onClick={() => setNewCategory(null)}>Cancel</button>
              </div>
            )}</Field>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Time needed" hint="Used by Plan my day.">{(fid) => (
                <select id={fid} className="input" value={form.minutes}
                  onChange={(e) => set({ minutes: e.target.value === '' ? '' : Number(e.target.value) })}>
                  <option value="">Not set (30 min)</option>
                  {[...new Set([...DURATIONS, ...(form.minutes === '' ? [] : [form.minutes])])].sort((a, b) => a - b)
                    .map((m) => <option key={m} value={m}>{m < 60 ? `${m} minutes` : `${m / 60} hour${m === 60 ? '' : 's'}`}</option>)}
                </select>
              )}</Field>
              <Field label="Goal">{(fid) => (
                <select id={fid} className="input" value={form.goalId} onChange={(e) => set({ goalId: e.target.value })}>
                  <option value="">No goal</option>
                  {goals.data?.filter((g) => g.status === 'ACTIVE' || g.id === form.goalId).map((g) => <option key={g.id} value={g.id}>{g.title}</option>)}
                </select>
              )}</Field>
            </div>
            <RepeatPicker value={form.rrule} onChange={(rrule) => set({ rrule })} />
            {form.rrule && !form.due && <p className="field-error m-0">A repeating task needs a due date and time.</p>}
            {!editing && (
              <Field label="Reminder" hint={form.due ? undefined : 'Set a due date to add a reminder.'}>{(fid) => (
                <select id={fid} className="input" disabled={!form.due} value={newReminder}
                  onChange={(e) => setNewReminder(e.target.value === '' ? '' : Number(e.target.value))}>
                  <option value="">No reminder</option>
                  {REMINDER_OFFSETS.map((m) => <option key={m} value={m}>{offsetLabel(m)}</option>)}
                </select>
              )}</Field>
            )}
          </form>

          {editing && loaded && (
            <>
              <Subtasks parent={loaded} />
              {open && (loaded.dueAt
                ? <Reminders taskId={loaded.id} defaultOffset={settings.data?.defaultReminderMinutes} />
                : <p className="m-0 text-sm text-muted">Set a due date and save to add reminders.</p>)}
              <LinkedEvents taskId={loaded.id} />
              <section className="flex flex-wrap gap-3 border-t border-line pt-5">
                {open ? (
                  <>
                    <button type="button" className="btn" disabled={complete.isPending} onClick={() => void finish()}>Mark done</button>
                    {loaded.rrule && (
                      <button type="button" className="btn" disabled={skip.isPending}
                        onClick={() => skip.mutate(loaded.id, { onSuccess: () => { toast.show('Skipped to the next one'); onClose(); }, onError: setError })}>
                        Skip this one
                      </button>
                    )}
                  </>
                ) : (
                  <button type="button" className="btn" onClick={() => reopen.mutate(loaded.id, { onError: setError })}>Reopen</button>
                )}
                <button type="button" className="btn btn-danger" onClick={() => void del('occurrence')}>Delete</button>
                {loaded.rrule && <button type="button" className="btn btn-danger" onClick={() => void del('series')}>Delete all repeats</button>}
              </section>
              {loaded.rrule && <p className="m-0 text-sm text-muted">{describeRrule(loaded.rrule)}. Completing or skipping creates the next one.</p>}
            </>
          )}
        </div>
      )}
    </Sheet>
  );
}

function Subtasks({ parent }: { parent: Task }) {
  const { create, complete, reopen, remove } = useTaskMutations();
  const [title, setTitle] = useState('');
  if (parent.parentTaskId) return null;
  const add = () => {
    const t = title.trim();
    if (!t) return;
    create.mutate({ parentId: parent.id, title: t }, { onSuccess: () => setTitle('') });
  };
  return (
    <section>
      <h3 className="m-0 mb-2 text-sm font-semibold">Subtasks</h3>
      <ul className="m-0 list-none p-0">
        {parent.subtasks?.map((s) => {
          const done = s.status === 'COMPLETED';
          return (
            <li key={s.id} className="flex min-h-11 items-center gap-3 text-sm">
              <input type="checkbox" className="h-[18px] w-[18px]" checked={done} aria-label={`Mark "${s.title}" done`}
                onChange={() => (done ? reopen.mutate(s.id) : complete.mutate({ id: s.id }))} />
              <span className={`flex-1 ${done ? 'text-muted line-through' : ''}`}>{s.title}</span>
              <button type="button" className="btn btn-ghost px-2" aria-label={`Delete subtask ${s.title}`}
                onClick={() => remove.mutate({ id: s.id })}>Remove</button>
            </li>
          );
        })}
      </ul>
      <div className="mt-1 flex gap-2">
        <input className="input" aria-label="New subtask" placeholder="Add a subtask" maxLength={200} value={title}
          onChange={(e) => setTitle(e.target.value)}
          onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); add(); } }} />
        <button type="button" className="btn" disabled={create.isPending} onClick={add}>Add</button>
      </div>
      <div className="mt-2"><FormError error={create.error} /></div>
    </section>
  );
}

function LinkedEvents({ taskId }: { taskId: string }) {
  const events = useTaskEvents(taskId);
  if (!events.data || events.data.length === 0) return null;
  return (
    <section>
      <h3 className="m-0 mb-2 text-sm font-semibold">Linked events</h3>
      <ul className="m-0 list-none p-0 text-sm">
        {events.data.map((e) => (
          <li key={e.id} className="flex min-h-9 items-center justify-between gap-3">
            <span>{e.title}</span><span className="text-muted">{formatWhen(e.startAt)}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}
