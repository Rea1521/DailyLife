import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useCategories, useWeeklyReview } from '../api/hooks';
import { useEditors } from '../components/editors';
import { Progress } from '../components/Progress';
import { TaskRow } from '../components/TaskRow';
import { ErrorNote, Spinner } from '../components/ui';
import { formatTime, formatWhen } from '../lib/dates';

const DAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
const dayFmt = new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'long' });
const asDate = (iso: string) => new Date(`${iso}T00:00`);
const shift = (iso: string, days: number) => {
  const d = new Date(`${iso}T12:00:00Z`); d.setUTCDate(d.getUTCDate() + days); return d.toISOString().slice(0, 10);
};

function Stat({ label, value, note }: { label: string; value: string | number; note?: string }) {
  return (
    <div className="card px-5 py-4">
      <p className="m-0 text-[13px] text-muted">{label}</p>
      <p className="h-display m-0 mt-1 text-3xl font-bold">{value}</p>
      {note && <p className="m-0 mt-1 text-[13px] text-muted">{note}</p>}
    </div>
  );
}

/** Weekly life review: what got done, what slipped, what is coming. */
export function Review() {
  const [date, setDate] = useState<string | undefined>(undefined);
  const review = useWeeklyReview(date);
  const categories = useCategories();
  const editors = useEditors();
  const r = review.data;
  const categoryOf = (id?: string) => categories.data?.find((c) => c.id === id);
  const max = Math.max(1, ...(r?.completedByDay ?? [0]));
  const diff = r ? r.completedCount - r.previousWeekCompletedCount : 0;
  const habitsOnTrack = r?.habits.filter((h) => h.weekCount >= h.targetPerWeek).length ?? 0;

  return (
    <div className="flex max-w-[1000px] flex-col gap-6">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="h-display m-0 text-[32px] font-bold">Weekly review</h1>
          {r && <p className="mt-1 mb-0 text-sm text-muted">{dayFmt.format(asDate(r.weekStart))} to {dayFmt.format(asDate(r.weekEnd))}{r.currentWeek ? ' (this week so far)' : ''}</p>}
        </div>
        {r && (
          <div className="flex gap-2">
            <button type="button" className="btn" onClick={() => setDate(shift(r.weekStart, -7))}>Previous week</button>
            {!r.currentWeek && <button type="button" className="btn" onClick={() => setDate(shift(r.weekStart, 7))}>Next week</button>}
            {!r.currentWeek && <button type="button" className="btn" onClick={() => setDate(undefined)}>This week</button>}
          </div>
        )}
      </header>

      {review.isLoading && <Spinner />}
      {review.error && <ErrorNote error={review.error} retry={() => void review.refetch()} />}

      {r && (
        <>
          <section aria-label="The week in numbers" className="grid grid-cols-2 gap-4 lg:grid-cols-4">
            <Stat label="Tasks completed" value={r.completedCount}
              note={diff === 0 ? 'Same as the week before' : `${Math.abs(diff)} ${diff > 0 ? 'more' : 'fewer'} than the week before`} />
            <Stat label="Still overdue" value={r.slipped.length} />
            <Stat label="Events" value={r.eventCount} />
            <Stat label="Habits on target" value={`${habitsOnTrack} of ${r.habits.length}`} />
          </section>

          <section className="card p-5">
            <h2 className="h-display m-0 mb-4 text-lg font-semibold">Completed by day</h2>
            <ol className="m-0 flex list-none items-end gap-3 p-0" style={{ height: 150 }}>
              {r.completedByDay.map((n, i) => (
                <li key={DAYS[i]} className="flex h-full min-w-0 flex-1 flex-col items-center justify-end gap-1">
                  <span className="text-sm font-semibold">{n}</span>
                  <span className="w-full max-w-14 rounded-t-md bg-primary" style={{ height: `${Math.round((n / max) * 100)}px`, minHeight: n > 0 ? 4 : 0 }} aria-hidden="true" />
                  <span className="text-xs text-muted">{DAYS[i]}</span>
                </li>
              ))}
            </ol>
          </section>

          <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-2">
            <section className="card p-5">
              <h2 className="h-display m-0 mb-1 text-lg font-semibold">Slipped</h2>
              <p className="m-0 mb-2 text-sm text-muted">Open tasks that are past their due date. Do them, move them or drop them.</p>
              {r.slipped.length === 0 ? <p className="m-0 text-sm">Nothing overdue.</p>
                : r.slipped.map((t) => <TaskRow key={t.id} task={t} category={categoryOf(t.categoryId)} />)}
            </section>

            <section className="card p-5">
              <h2 className="h-display m-0 mb-2 text-lg font-semibold">Coming next week</h2>
              {r.upcoming.length === 0 && r.nextWeekEvents.length === 0 && r.responsibilitiesDue.length === 0 && <p className="m-0 text-sm">Nothing planned yet.</p>}
              {r.nextWeekEvents.map((e) => (
                <button key={`${e.id}-${e.startAt}`} type="button" onClick={() => editors.openEvent(e.id, e)}
                  className="flex min-h-11 w-full cursor-pointer items-center justify-between gap-3 border-0 border-b border-line-soft bg-transparent p-0 text-left text-[15px] text-ink">
                  <span className="min-w-0 truncate">{e.title}</span>
                  <span className="text-[13px] whitespace-nowrap text-muted">{e.allDay ? formatWhen(e.startAt).split(',')[0] : `${formatWhen(e.startAt).split(',')[0]}, ${formatTime(e.startAt)}`}</span>
                </button>
              ))}
              {r.upcoming.map((t) => <TaskRow key={t.id} task={t} category={categoryOf(t.categoryId)} />)}
              {r.responsibilitiesDue.length > 0 && (
                <p className="m-0 mt-3 text-sm">
                  <Link to="/responsibilities" className="font-medium text-accent">Bills and renewals due soon</Link>: {r.responsibilitiesDue.map((x) => x.name).join(', ')}
                </p>
              )}
            </section>

            <section className="card p-5">
              <div className="mb-2 flex items-center justify-between">
                <h2 className="h-display m-0 text-lg font-semibold">Habits</h2>
                <Link to="/habits" className="text-sm font-medium text-accent">Habits</Link>
              </div>
              {r.habits.length === 0 ? <p className="m-0 text-sm text-muted">No habits yet.</p> : (
                <ul className="m-0 list-none p-0">
                  {r.habits.map((h) => (
                    <li key={h.id} className="flex min-h-10 items-center justify-between gap-3 text-sm">
                      <span className="min-w-0 truncate">{h.name}</span>
                      <span className="whitespace-nowrap text-muted">{h.weekCount} of {h.targetPerWeek} days · streak {h.currentStreak} {h.streakUnit}</span>
                    </li>
                  ))}
                </ul>
              )}
            </section>

            <section className="card p-5">
              <div className="mb-2 flex items-center justify-between">
                <h2 className="h-display m-0 text-lg font-semibold">Goals</h2>
                <Link to="/goals" className="text-sm font-medium text-accent">Goals</Link>
              </div>
              {r.goals.length === 0 ? <p className="m-0 text-sm text-muted">No active goals.</p> : (
                <ul className="m-0 flex list-none flex-col gap-3 p-0">
                  {r.goals.map((g) => (
                    <li key={g.id}>
                      <div className="mb-1 flex justify-between gap-3 text-sm"><span className="min-w-0 truncate">{g.title}</span><span className="text-muted">{g.progress}%</span></div>
                      <Progress value={g.progress} label={`Progress on ${g.title}`} />
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>

          <section className="card p-5">
            <h2 className="h-display m-0 mb-2 text-lg font-semibold">Completed ({r.completedCount})</h2>
            {r.completed.length === 0 ? <p className="m-0 text-sm text-muted">No tasks completed in this week.</p> : (
              <ul className="m-0 list-none columns-1 gap-8 p-0 md:columns-2">
                {r.completed.map((t) => (
                  <li key={t.id} className="flex min-h-9 items-center justify-between gap-3 text-sm">
                    <span className="min-w-0 truncate">{t.title}</span>
                    {t.completedAt && <span className="text-[13px] whitespace-nowrap text-muted">{formatWhen(t.completedAt).split(',')[0]}</span>}
                  </li>
                ))}
              </ul>
            )}
          </section>

          {r.inboxWaiting > 0 && (
            <p className="m-0 text-sm">
              <Link to="/inbox" className="font-medium text-accent">{r.inboxWaiting} item{r.inboxWaiting === 1 ? '' : 's'} waiting in your inbox</Link> to be sorted.
            </p>
          )}
        </>
      )}
    </div>
  );
}
