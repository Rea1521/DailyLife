import { useState, type FormEvent } from 'react';
import { useGoalMutations, useGoals, useTasks } from '../api/hooks';
import type { Goal, GoalStatus } from '../api/types';
import { useEditors } from '../components/editors';
import { Progress } from '../components/Progress';
import { Empty, ErrorNote, FormError, Spinner, useToast } from '../components/ui';

const TABS: { status: GoalStatus; label: string }[] = [
  { status: 'ACTIVE', label: 'Active' }, { status: 'ACHIEVED', label: 'Achieved' }, { status: 'ARCHIVED', label: 'Archived' },
];
const dateFmt = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'long', year: 'numeric' });
const formatDate = (iso: string) => dateFmt.format(new Date(`${iso}T00:00`));

/** Goals with a target date, milestones and linked tasks; progress follows what gets done. */
export function Goals() {
  const goals = useGoals();
  const { create } = useGoalMutations();
  const [tab, setTab] = useState<GoalStatus>('ACTIVE');
  const [title, setTitle] = useState('');
  const [targetDate, setTargetDate] = useState('');
  const shown = goals.data?.filter((g) => g.status === tab) ?? [];

  function add(e: FormEvent) {
    e.preventDefault();
    const t = title.trim();
    if (!t) return;
    create.mutate({ title: t, targetDate: targetDate || undefined }, { onSuccess: () => { setTitle(''); setTargetDate(''); setTab('ACTIVE'); } });
  }

  return (
    <div className="flex max-w-[900px] flex-col gap-5">
      <header>
        <h1 className="h-display m-0 text-[32px] font-bold">Goals</h1>
        <p className="mt-1 mb-0 text-sm text-muted">Break a goal into milestones and tasks. Progress moves as you finish them.</p>
      </header>

      <form onSubmit={add} className="card flex flex-wrap items-end gap-3 p-4">
        <div className="min-w-0 flex-[2_1_240px]">
          <label htmlFor="goal-title" className="label">New goal</label>
          <input id="goal-title" className="input" placeholder="For example: Move into my own place" maxLength={200}
            value={title} onChange={(e) => setTitle(e.target.value)} />
        </div>
        <div className="flex-[1_1_160px]">
          <label htmlFor="goal-date" className="label">Target date (optional)</label>
          <input id="goal-date" type="date" className="input" value={targetDate} onChange={(e) => setTargetDate(e.target.value)} />
        </div>
        <button type="submit" className="btn btn-primary" disabled={create.isPending || !title.trim()}>Add goal</button>
      </form>
      <FormError error={create.error} />

      <div role="group" aria-label="Show goals" className="flex flex-wrap gap-2">
        {TABS.map((t) => (
          <button key={t.status} type="button" aria-pressed={tab === t.status} onClick={() => setTab(t.status)}
            className={`btn rounded-full ${tab === t.status ? 'border-ink bg-ink text-surface hover:!bg-ink' : ''}`}>
            {t.label} ({goals.data?.filter((g) => g.status === t.status).length ?? 0})
          </button>
        ))}
      </div>

      {goals.isLoading && <Spinner />}
      {goals.error && <ErrorNote error={goals.error} retry={() => void goals.refetch()} />}
      {goals.data && shown.length === 0 && (
        <div className="card"><Empty title={tab === 'ACTIVE' ? 'No active goals' : `Nothing ${tab.toLowerCase()} yet`}>
          {tab === 'ACTIVE' ? 'Add a goal above to start tracking it.' : undefined}
        </Empty></div>
      )}
      {shown.map((g) => <GoalCard key={g.id} goal={g} />)}
    </div>
  );
}

function GoalCard({ goal }: { goal: Goal }) {
  const m = useGoalMutations();
  const editors = useEditors();
  const toast = useToast();
  const openTasks = useTasks({ status: 'TODO,IN_PROGRESS' });
  const [milestone, setMilestone] = useState('');
  const [task, setTask] = useState('');
  const [pick, setPick] = useState('');
  const [editing, setEditing] = useState(false);
  const [title, setTitle] = useState(goal.title);
  const [targetDate, setTargetDate] = useState(goal.targetDate ?? '');
  const candidates = openTasks.data?.items.filter((t) => t.goalId !== goal.id && !t.parentTaskId) ?? [];
  const fail = (e: Error) => toast.show(e.message, { tone: 'warn' });

  const addMilestone = () => { const t = milestone.trim(); if (t) m.addMilestone.mutate({ id: goal.id, title: t }, { onSuccess: () => setMilestone(''), onError: fail }); };
  const addTask = () => { const t = task.trim(); if (t) m.addTask.mutate({ id: goal.id, title: t }, { onSuccess: () => setTask(''), onError: fail }); };
  const save = () => m.update.mutate(
    { id: goal.id, title: title.trim() || goal.title, ...(targetDate ? { targetDate } : { clearTargetDate: true }) },
    { onSuccess: () => setEditing(false), onError: fail });
  const setStatus = (status: GoalStatus) => m.update.mutate({ id: goal.id, status }, { onError: fail });
  const del = () => { if (window.confirm(`Delete the goal "${goal.title}"? Its tasks are kept.`)) m.remove.mutate(goal.id, { onError: fail }); };

  return (
    <article className="card p-5">
      <div className="flex flex-wrap items-start justify-between gap-3">
        {editing ? (
          <div className="flex min-w-0 flex-1 flex-wrap gap-2">
            <input className="input min-w-0 flex-[2_1_220px]" aria-label="Goal title" maxLength={200} value={title} onChange={(e) => setTitle(e.target.value)} />
            <input type="date" className="input flex-[1_1_150px]" aria-label="Target date" value={targetDate} onChange={(e) => setTargetDate(e.target.value)} />
            <button type="button" className="btn btn-primary" onClick={save}>Save</button>
            <button type="button" className="btn" onClick={() => setEditing(false)}>Cancel</button>
          </div>
        ) : (
          <div className="min-w-0">
            <h2 className="h-display m-0 text-xl font-semibold break-words">{goal.title}</h2>
            <p className="m-0 mt-1 text-sm text-muted">{goal.targetDate ? `Target: ${formatDate(goal.targetDate)}` : 'No target date'}</p>
          </div>
        )}
        {!editing && (
          <div className="flex flex-wrap gap-2">
            <button type="button" className="btn" onClick={() => setEditing(true)}>Edit</button>
            {goal.status === 'ACTIVE'
              ? <button type="button" className="btn" onClick={() => setStatus('ACHIEVED')}>Mark achieved</button>
              : <button type="button" className="btn" onClick={() => setStatus('ACTIVE')}>Make active</button>}
            {goal.status !== 'ARCHIVED' && <button type="button" className="btn" onClick={() => setStatus('ARCHIVED')}>Archive</button>}
            <button type="button" className="btn btn-danger" onClick={del}>Delete</button>
          </div>
        )}
      </div>

      <div className="mt-4 flex items-center gap-3">
        <Progress value={goal.progress} label={`Progress on ${goal.title}`} />
        <span className="w-28 text-right text-sm whitespace-nowrap text-muted">{goal.progress}% ({goal.stepsDone} of {goal.stepsTotal})</span>
      </div>

      <div className="mt-5 grid grid-cols-1 gap-6 md:grid-cols-2">
        <section>
          <h3 className="m-0 mb-1 text-sm font-semibold">Milestones</h3>
          <ul className="m-0 list-none p-0">
            {goal.milestones.map((ms) => (
              <li key={ms.id} className="flex min-h-11 items-center gap-3 text-sm">
                <input type="checkbox" className="h-[18px] w-[18px]" checked={ms.done} aria-label={`Milestone "${ms.title}" done`}
                  onChange={() => m.setMilestone.mutate({ id: goal.id, milestoneId: ms.id, done: !ms.done }, { onError: fail })} />
                <span className={`min-w-0 flex-1 ${ms.done ? 'text-muted line-through' : ''}`}>{ms.title}</span>
                <button type="button" className="btn btn-ghost px-2" aria-label={`Remove milestone ${ms.title}`}
                  onClick={() => m.removeMilestone.mutate({ id: goal.id, milestoneId: ms.id }, { onError: fail })}>Remove</button>
              </li>
            ))}
          </ul>
          <div className="mt-1 flex gap-2">
            <input className="input" aria-label="New milestone" placeholder="Add a milestone" maxLength={200} value={milestone}
              onChange={(e) => setMilestone(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); addMilestone(); } }} />
            <button type="button" className="btn" onClick={addMilestone}>Add</button>
          </div>
        </section>

        <section>
          <h3 className="m-0 mb-1 text-sm font-semibold">Tasks</h3>
          <ul className="m-0 list-none p-0">
            {goal.tasks.map((t) => (
              <li key={t.id} className="flex min-h-11 items-center gap-3 text-sm">
                <button type="button" onClick={() => editors.openTask(t.id)}
                  className={`min-h-11 min-w-0 flex-1 cursor-pointer border-0 bg-transparent p-0 text-left text-sm ${t.status === 'COMPLETED' ? 'text-muted line-through' : 'text-ink'}`}>
                  {t.title}
                </button>
                {t.status === 'COMPLETED' && <span className="chip">Done</span>}
                <button type="button" className="btn btn-ghost px-2" aria-label={`Unlink task ${t.title}`}
                  onClick={() => m.unlinkTask.mutate({ id: goal.id, taskId: t.id }, { onError: fail })}>Unlink</button>
              </li>
            ))}
          </ul>
          <div className="mt-1 flex gap-2">
            <input className="input" aria-label="New task for this goal" placeholder="Add a task" maxLength={200} value={task}
              onChange={(e) => setTask(e.target.value)} onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); addTask(); } }} />
            <button type="button" className="btn" onClick={addTask}>Add</button>
          </div>
          {candidates.length > 0 && (
            <div className="mt-2 flex gap-2">
              <select className="input" aria-label="Existing task to link" value={pick} onChange={(e) => setPick(e.target.value)}>
                <option value="">Link an existing task</option>
                {candidates.map((t) => <option key={t.id} value={t.id}>{t.title}</option>)}
              </select>
              <button type="button" className="btn" disabled={!pick}
                onClick={() => m.linkTask.mutate({ id: goal.id, taskId: pick }, { onSuccess: () => setPick(''), onError: fail })}>Link</button>
            </div>
          )}
        </section>
      </div>
    </article>
  );
}
