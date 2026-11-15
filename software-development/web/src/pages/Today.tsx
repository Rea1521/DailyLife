import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { useCategories, useDashboard, useHabits, useTaskMutations } from '../api/hooks';
import { useAuth } from '../auth/AuthContext';
import { useEditors } from '../components/editors';
import { PlanMyDay } from '../components/PlanMyDay';
import { TaskRow } from '../components/TaskRow';
import { HabitWeek } from './Habits';
import { Empty, ErrorNote, Spinner, useToast } from '../components/ui';
import { formatLongDate, formatTime, formatWhen, greeting, sameDay } from '../lib/dates';

function Stat({ label, value, warn }: { label: string; value?: number; warn?: boolean }) {
  return (
    <div className={`rounded-[14px] border px-5 py-4 ${warn ? 'border-warn-line bg-warn-soft text-warn' : 'border-line bg-surface'}`}>
      <p className={`m-0 text-[13px] ${warn ? '' : 'text-muted'}`}>{label}</p>
      <p className="h-display m-0 mt-1 text-3xl font-bold">{value ?? '-'}</p>
    </div>
  );
}

/** W-03 dashboard. */
export function Today() {
  const { user } = useAuth();
  const dash = useDashboard();
  const categories = useCategories();
  const editors = useEditors();
  const { create } = useTaskMutations();
  const toast = useToast();
  const [quick, setQuick] = useState('');
  const [planning, setPlanning] = useState(false);
  const habits = useHabits();
  const now = new Date();
  const d = dash.data;
  const categoryOf = (id?: string) => categories.data?.find((c) => c.id === id);

  function quickAdd(e: FormEvent) {
    e.preventDefault();
    const title = quick.trim();
    if (!title) return;
    const end = new Date(); end.setHours(23, 59, 0, 0);
    create.mutate({ title, dueAt: end.toISOString() }, {
      onSuccess: () => { setQuick(''); toast.show('Added to today'); },
      onError: (err) => toast.show(err.message, { tone: 'warn' }),
    });
  }

  return (
    <div className="flex flex-col gap-6">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p className="m-0 mb-1 text-sm text-muted">{formatLongDate(now)}</p>
          <h1 className="h-display m-0 text-[32px] font-bold">{greeting(now)}, {user?.name.split(' ')[0]}</h1>
        </div>
        <div className="flex flex-wrap gap-3">
          <button type="button" className="btn text-[15px]" onClick={() => setPlanning(true)}>Plan my day</button>
          <button type="button" className="btn btn-primary text-[15px]" onClick={() => editors.newTask()}>+ New task</button>
        </div>
      </header>
      {planning && <PlanMyDay onClose={() => setPlanning(false)} />}

      {dash.isLoading && <Spinner />}
      {dash.error && <ErrorNote error={dash.error} retry={() => void dash.refetch()} />}
      {d?.partial && (
        <div role="status" className="rounded-[10px] border border-warn-line bg-warn-soft px-4 py-3 text-sm text-warn">
          Some sections could not be loaded right now ({d.unavailable.join(', ')}). The rest is up to date.
        </div>
      )}

      {d && (
        <>
          <section aria-label="Today's numbers" className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <Stat label="Due today" value={d.tasks?.dueToday} />
            <Stat label="Completed" value={d.tasks?.completedToday} />
            <Stat label="Remaining" value={d.tasks?.remainingToday} />
            <Stat label="Overdue" value={d.tasks?.overdue} warn={(d.tasks?.overdue ?? 0) > 0} />
          </section>

          <div className="flex flex-wrap items-start gap-6">
            <section className="card min-w-0 flex-[3_1_420px] p-5">
              <div className="mb-2 flex items-center justify-between">
                <h2 className="h-display m-0 text-lg font-semibold">Today's tasks</h2>
                <Link to="/tasks" className="text-sm font-medium text-accent">All tasks</Link>
              </div>
              <form onSubmit={quickAdd} className="mb-2 flex gap-2">
                <input className="input" aria-label="Add a task for today" placeholder="Add a task for today and press Enter"
                  maxLength={200} value={quick} onChange={(e) => setQuick(e.target.value)} />
                <button type="submit" className="btn" disabled={create.isPending}>Add</button>
              </form>

              {d.overdueTasks && d.overdueTasks.length > 0 && (
                <>
                  <p className="section-label mt-4 mb-1 text-warn">Overdue</p>
                  {d.overdueTasks.map((t) => <TaskRow key={t.id} task={t} category={categoryOf(t.categoryId)} />)}
                </>
              )}
              <p className="section-label mt-4 mb-1 text-muted">Today</p>
              {d.todayTasks && d.todayTasks.length > 0
                ? d.todayTasks.map((t) => <TaskRow key={t.id} task={t} category={categoryOf(t.categoryId)} />)
                : <Empty title="Nothing due today">Add a task above, or press N anywhere to create one with all the details.</Empty>}
            </section>

            <div className="flex min-w-0 flex-[2_1_300px] flex-col gap-6">
              <section className="card p-5">
                <div className="mb-3 flex items-center justify-between">
                  <h2 className="h-display m-0 text-lg font-semibold">Coming up</h2>
                  <Link to="/calendar" className="text-sm font-medium text-accent">Calendar</Link>
                </div>
                {d.upcomingEvents && d.upcomingEvents.length > 0 ? (
                  <ul className="m-0 flex list-none flex-col gap-1 p-0">
                    {d.upcomingEvents.map((e) => {
                      const start = new Date(e.startAt);
                      const today = sameDay(start, now);
                      return (
                        <li key={`${e.id}-${e.occurrenceStart ?? ''}`}>
                          <button type="button" onClick={() => editors.openEvent(e.id, e)}
                            className="flex min-h-11 w-full cursor-pointer items-center gap-3 border-0 bg-transparent p-0 text-left text-ink">
                            <span className={`w-14 text-[13px] font-semibold ${today ? 'text-accent' : 'text-muted'}`}>
                              {e.allDay ? 'All day' : formatTime(start)}
                            </span>
                            <span className="min-w-0 flex-1">
                              <span className="block text-[15px]">{e.title}</span>
                              <span className="block text-[13px] text-muted">
                                {today ? 'Today' : 'Tomorrow'}{e.location ? `, ${e.location}` : ''}{e.recurring ? ', repeats' : ''}
                              </span>
                            </span>
                          </button>
                        </li>
                      );
                    })}
                  </ul>
                ) : <p className="m-0 text-sm text-muted">No events today or tomorrow.</p>}
              </section>

              {habits.data && habits.data.length > 0 && (
                <section className="card p-5">
                  <div className="mb-3 flex items-center justify-between">
                    <h2 className="h-display m-0 text-lg font-semibold">Habits</h2>
                    <Link to="/habits" className="text-sm font-medium text-accent">Habits</Link>
                  </div>
                  <ul className="m-0 flex list-none flex-col gap-4 p-0">
                    {habits.data.map((h) => (
                      <li key={h.id}>
                        <p className="m-0 mb-2 flex justify-between gap-3 text-sm">
                          <span className="min-w-0 truncate font-medium">{h.name}</span>
                          <span className="whitespace-nowrap text-muted">{h.currentStreak} {h.streakUnit} in a row</span>
                        </p>
                        <HabitWeek habit={h} />
                      </li>
                    ))}
                  </ul>
                </section>
              )}

              <section className="card p-5">
                <h2 className="h-display m-0 mb-3 text-lg font-semibold">Reminders</h2>
                {d.upcomingReminders && d.upcomingReminders.length > 0 ? (
                  <ul className="m-0 flex list-none flex-col gap-2.5 p-0">
                    {d.upcomingReminders.map((r) => (
                      <li key={r.id} className="flex justify-between gap-3 text-sm">
                        <span className="min-w-0 truncate">{r.title ?? 'Reminder'}</span>
                        <span className="whitespace-nowrap text-muted">{formatWhen(r.remindAt, now)}</span>
                      </li>
                    ))}
                  </ul>
                ) : <p className="m-0 text-sm text-muted">No reminders waiting.</p>}
              </section>

              <section className="card p-5">
                <div className="mb-3 flex items-center justify-between">
                  <h2 className="h-display m-0 text-lg font-semibold">Pinned notes</h2>
                  <Link to="/notes" className="text-sm font-medium text-accent">Notes</Link>
                </div>
                {d.pinnedNotes && d.pinnedNotes.length > 0 ? (
                  <div className="grid grid-cols-2 gap-3">
                    {d.pinnedNotes.map((n) => (
                      <Link key={n.id} to={`/notes?note=${n.id}`} className="rounded-[10px] bg-accent-soft p-3 text-ink no-underline">
                        <span className="block truncate text-sm font-semibold">{n.title || 'Untitled'}</span>
                        <span className="mt-1 line-clamp-2 block text-[13px] text-chip-ink">{n.content}</span>
                      </Link>
                    ))}
                  </div>
                ) : <p className="m-0 text-sm text-muted">Pin a note to keep it here.</p>}
              </section>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
