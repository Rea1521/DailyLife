import { useState, type FormEvent } from 'react';
import { useHabitMutations, useHabits } from '../api/hooks';
import type { Habit } from '../api/types';
import { Empty, ErrorNote, FormError, Spinner, useToast } from '../components/ui';

const DAY = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

/** The 7 days ending today (yyyy-MM-dd strings; "today" is the user's day as the API sees it). */
export function lastSevenDays(today: string): { date: string; label: string; dayOfMonth: number }[] {
  const base = new Date(`${today}T12:00:00Z`);
  return Array.from({ length: 7 }, (_, i) => {
    const d = new Date(base.getTime() - (6 - i) * 86_400_000);
    return { date: d.toISOString().slice(0, 10), label: DAY[d.getUTCDay()], dayOfMonth: d.getUTCDate() };
  });
}

/** Habits: daily or a few times a week, with check-ins and streaks. */
export function Habits() {
  const [showArchived, setShowArchived] = useState(false);
  const habits = useHabits(showArchived);
  const { create } = useHabitMutations();
  const [name, setName] = useState('');
  const [perWeek, setPerWeek] = useState(7);

  function add(e: FormEvent) {
    e.preventDefault();
    const n = name.trim();
    if (!n) return;
    create.mutate(perWeek === 7 ? { name: n, frequency: 'DAILY' } : { name: n, frequency: 'WEEKLY', targetPerWeek: perWeek },
      { onSuccess: () => setName('') });
  }

  return (
    <div className="flex max-w-[900px] flex-col gap-5">
      <header>
        <h1 className="h-display m-0 text-[32px] font-bold">Habits</h1>
        <p className="mt-1 mb-0 text-sm text-muted">Tick a habit off each day you do it. A day you have not ticked yet does not break your streak until it is over.</p>
      </header>

      <form onSubmit={add} className="card flex flex-wrap items-end gap-3 p-4">
        <div className="min-w-0 flex-[2_1_240px]">
          <label htmlFor="habit-name" className="label">New habit</label>
          <input id="habit-name" className="input" placeholder="For example: Read 20 pages" maxLength={100} value={name} onChange={(e) => setName(e.target.value)} />
        </div>
        <div className="flex-[1_1_180px]">
          <label htmlFor="habit-target" className="label">How often</label>
          <select id="habit-target" className="input" value={perWeek} onChange={(e) => setPerWeek(Number(e.target.value))}>
            <option value={7}>Every day</option>
            {[6, 5, 4, 3, 2].map((n) => <option key={n} value={n}>{n} days a week</option>)}
            <option value={1}>Once a week</option>
          </select>
        </div>
        <button type="submit" className="btn btn-primary" disabled={create.isPending || !name.trim()}>Add habit</button>
      </form>
      <FormError error={create.error} />

      {habits.isLoading && <Spinner />}
      {habits.error && <ErrorNote error={habits.error} retry={() => void habits.refetch()} />}
      {habits.data && habits.data.length === 0 && <div className="card"><Empty title="No habits yet">Add one above and tick it off today to start a streak.</Empty></div>}
      {habits.data?.map((h) => <HabitCard key={h.id} habit={h} />)}

      <label className="flex min-h-11 items-center gap-3 text-sm">
        <input type="checkbox" className="h-5 w-5" checked={showArchived} onChange={(e) => setShowArchived(e.target.checked)} />
        Show archived habits
      </label>
    </div>
  );
}

export function HabitWeek({ habit }: { habit: Habit }) {
  const { check } = useHabitMutations();
  const toast = useToast();
  const done = new Set(habit.recentDates);
  return (
    <div className="grid w-full max-w-[360px] grid-cols-7 gap-1.5" role="group" aria-label={`Last 7 days of ${habit.name}`}>
      {lastSevenDays(habit.today).map((d) => {
        const on = done.has(d.date);
        const today = d.date === habit.today;
        return (
          <button key={d.date} type="button" aria-pressed={on} disabled={check.isPending || habit.archived}
            aria-label={`${d.label} ${d.dayOfMonth}${today ? ' (today)' : ''}: ${on ? 'done' : 'not done'}`}
            onClick={() => check.mutate({ id: habit.id, date: d.date, done: !on }, { onError: (e) => toast.show(e.message, { tone: 'warn' }) })}
            className={`flex h-14 min-w-0 cursor-pointer flex-col items-center justify-center rounded-[10px] border text-xs disabled:cursor-not-allowed ${on ? 'border-primary bg-primary font-semibold text-white' : today ? 'border-accent bg-surface text-ink' : 'border-line-strong bg-surface text-muted'}`}>
            <span>{d.label}</span>
            <span className="text-sm">{d.dayOfMonth}</span>
          </button>
        );
      })}
    </div>
  );
}

function HabitCard({ habit }: { habit: Habit }) {
  const { update, remove } = useHabitMutations();
  const target = habit.frequency === 'DAILY' ? 'Every day' : habit.targetPerWeek === 1 ? 'Once a week' : `${habit.targetPerWeek} days a week`;
  const unit = habit.currentStreak === 1 ? habit.streakUnit.slice(0, -1) : habit.streakUnit;
  return (
    <article className={`card flex flex-wrap items-center justify-between gap-4 p-5 ${habit.archived ? 'opacity-70' : ''}`}>
      <div className="min-w-0 flex-[1_1_220px]">
        <h2 className="h-display m-0 text-lg font-semibold break-words">{habit.name}{habit.archived && <span className="chip ml-2">Archived</span>}</h2>
        <p className="m-0 mt-1 text-sm text-muted">{target}. This week: {habit.weekCount}{habit.frequency === 'WEEKLY' ? ` of ${habit.targetPerWeek}` : ''}.</p>
        <p className="m-0 mt-2 text-sm">
          <span className="h-display text-2xl font-bold text-accent">{habit.currentStreak}</span> {unit} in a row
          <span className="text-muted"> (best {habit.bestStreak})</span>
        </p>
      </div>
      <HabitWeek habit={habit} />
      <div className="flex gap-2">
        <button type="button" className="btn" onClick={() => update.mutate({ id: habit.id, archived: !habit.archived })}>{habit.archived ? 'Restore' : 'Archive'}</button>
        <button type="button" className="btn btn-danger" aria-label={`Delete habit ${habit.name}`}
          onClick={() => { if (window.confirm(`Delete "${habit.name}" and its history?`)) remove.mutate(habit.id); }}>Delete</button>
      </div>
    </article>
  );
}
