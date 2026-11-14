import { useEffect, useMemo, useRef, useState, type MouseEvent } from 'react';
import { useEvents, useTasks } from '../api/hooks';
import type { CalendarEvent, Task } from '../api/types';
import { useEditors } from '../components/editors';
import { ErrorNote } from '../components/ui';
import { clipToDay, layoutDay } from '../lib/calendarLayout';
import {
  addDays, addMonths, dateKey, formatLongDate, formatMonth, formatTime, sameDay, startOfDay, startOfMonth, startOfWeek,
} from '../lib/dates';

type View = 'day' | 'week' | 'month';
const HOUR = 48;                       // px per hour in the time grid
const DAY_NAMES = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
const eventKey = (e: CalendarEvent) => `${e.id}-${e.occurrenceStart ?? e.startAt}`;

function rangeOf(view: View, anchor: Date): { from: Date; to: Date; days: Date[] } {
  const first = view === 'day' ? startOfDay(anchor) : view === 'week' ? startOfWeek(anchor) : startOfWeek(startOfMonth(anchor));
  const count = view === 'day' ? 1 : view === 'week' ? 7 : 42;
  const days = Array.from({ length: count }, (_, i) => addDays(first, i));
  return { from: first, to: addDays(first, count), days };
}

function title(view: View, anchor: Date, days: Date[]): string {
  if (view === 'day') return formatLongDate(anchor);
  if (view === 'month') return formatMonth(anchor);
  const a = days[0], b = days[6];
  const month = (d: Date) => d.toLocaleDateString('en-GB', { month: 'long' });
  return a.getMonth() === b.getMonth()
    ? `${a.getDate()} - ${b.getDate()} ${month(b)} ${b.getFullYear()}`
    : `${a.getDate()} ${month(a)} - ${b.getDate()} ${month(b)} ${b.getFullYear()}`;
}

/** W-06 calendar: day, week and month; tasks with a due date show as chips. */
export function CalendarPage() {
  const editors = useEditors();
  const [view, setView] = useState<View>(() => (window.innerWidth < 720 ? 'day' : 'week'));
  const [anchor, setAnchor] = useState(() => new Date());
  const { from, to, days } = useMemo(() => rangeOf(view, anchor), [view, anchor]);

  const events = useEvents(from.toISOString(), to.toISOString());
  const tasks = useTasks({ status: 'TODO,IN_PROGRESS', dueFrom: from.toISOString(), dueTo: to.toISOString() });

  const move = (dir: -1 | 1) => setAnchor((a) => (view === 'month' ? addMonths(a, dir) : addDays(a, dir * (view === 'week' ? 7 : 1))));
  const openDay = (d: Date) => { setAnchor(d); setView('day'); };
  const arrow = (d: string) => (
    <svg aria-hidden="true" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d={d} /></svg>
  );

  return (
    <div className="flex flex-col gap-5">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex flex-wrap items-center gap-4">
          <h1 className="h-display m-0 text-[28px] font-bold sm:text-[32px]">{title(view, anchor, days)}</h1>
          <div className="flex gap-2">
            <button type="button" className="btn w-11 px-0" aria-label={`Previous ${view}`} onClick={() => move(-1)}>{arrow('M15 6l-6 6 6 6')}</button>
            <button type="button" className="btn" onClick={() => setAnchor(new Date())}>Today</button>
            <button type="button" className="btn w-11 px-0" aria-label={`Next ${view}`} onClick={() => move(1)}>{arrow('M9 6l6 6-6 6')}</button>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          <div role="group" aria-label="Calendar view" className="flex overflow-hidden rounded-[10px] border border-line-strong bg-surface">
            {(['day', 'week', 'month'] as View[]).map((v) => (
              <button key={v} type="button" aria-pressed={view === v} onClick={() => setView(v)}
                className={`min-h-11 cursor-pointer border-0 px-4 text-sm capitalize ${view === v ? 'bg-ink font-semibold text-surface' : 'bg-transparent font-medium text-ink'}`}>{v}</button>
            ))}
          </div>
          <button type="button" className="btn btn-primary text-[15px]" onClick={() => editors.newEvent()}>+ New event</button>
        </div>
      </header>

      {(events.error || tasks.error) && <ErrorNote error={events.error ?? tasks.error} retry={() => { void events.refetch(); void tasks.refetch(); }} />}

      {view === 'month'
        ? <MonthGrid days={days} anchor={anchor} events={events.data ?? []} tasks={tasks.data?.items ?? []} onDay={openDay} />
        : <TimeGrid days={days} events={events.data ?? []} tasks={tasks.data?.items ?? []} onDay={openDay} />}
      <p className="m-0 text-sm text-muted" aria-live="polite">
        {events.isFetching ? 'Loading events' : view === 'month' ? 'Click a day to see its schedule.' : 'Click an empty time to add an event there.'}
      </p>
    </div>
  );
}

// ---------------------------------------------------------------- day and week

function TimeGrid({ days, events, tasks, onDay }: { days: Date[]; events: CalendarEvent[]; tasks: Task[]; onDay: (d: Date) => void }) {
  const editors = useEditors();
  const scroller = useRef<HTMLDivElement>(null);
  const now = new Date();
  const columns = `56px repeat(${days.length}, minmax(0, 1fr))`;

  useEffect(() => { if (scroller.current) scroller.current.scrollTop = 7 * HOUR - 8; }, []);

  const perDay = days.map((day) => {
    const dayStart = day.getTime();
    const dayEnd = addDays(day, 1).getTime();
    const overlapping = events.filter((e) => new Date(e.startAt).getTime() < dayEnd && new Date(e.endAt).getTime() > dayStart);
    const timed = layoutDay(overlapping.filter((e) => !e.allDay).flatMap((e) => {
      const clip = clipToDay(new Date(e.startAt).getTime(), new Date(e.endAt).getTime(), dayStart);
      return clip ? [{ item: e, ...clip }] : [];
    }));
    return {
      day, timed,
      allDay: overlapping.filter((e) => e.allDay),
      tasks: tasks.filter((t) => t.dueAt && sameDay(new Date(t.dueAt), day)),
    };
  });

  function addAt(day: Date, e: MouseEvent<HTMLDivElement>) {
    if (e.target !== e.currentTarget) return;
    const minutes = Math.floor(((e.clientY - e.currentTarget.getBoundingClientRect().top) / HOUR) * 2) * 30;
    const start = new Date(day);
    start.setMinutes(Math.max(0, Math.min(minutes, 23 * 60 + 30)));
    editors.newEvent(start);
  }

  return (
    <div ref={scroller} className="card max-h-[calc(100vh-220px)] min-h-[420px] overflow-auto">
      <div className={days.length > 1 ? 'min-w-[760px]' : ''}>
        <div className="sticky top-0 z-20 border-b border-line bg-surface">
          <div className="grid" style={{ gridTemplateColumns: columns }}>
            <span />
            {perDay.map(({ day }, i) => {
              const today = sameDay(day, now);
              return (
                <button key={dateKey(day)} type="button" onClick={() => onDay(day)} aria-label={formatLongDate(day)}
                  className="cursor-pointer border-0 bg-transparent px-2 py-3 text-center">
                  <span className="section-label block text-muted">{DAY_NAMES[(day.getDay() + 6) % 7] ?? DAY_NAMES[i]}</span>
                  <span className={`h-display mx-auto mt-1 flex h-9 w-9 items-center justify-center rounded-full text-lg font-semibold ${today ? 'bg-primary text-white' : 'text-ink'}`}>
                    {day.getDate()}
                  </span>
                </button>
              );
            })}
          </div>
          {perDay.some((d) => d.allDay.length + d.tasks.length > 0) && (
            <div className="grid border-t border-line-soft" style={{ gridTemplateColumns: columns }}>
              <span className="px-2 py-2 text-right text-xs text-muted">All day</span>
              {perDay.map(({ day, allDay, tasks: due }) => (
                <div key={dateKey(day)} className="flex min-w-0 flex-col gap-1 border-l border-line-soft p-1">
                  {allDay.map((e) => (
                    <button key={eventKey(e)} type="button" onClick={() => editors.openEvent(e.id, e)}
                      className="min-h-7 cursor-pointer truncate rounded-md border border-accent-line bg-accent-soft px-2 text-left text-xs font-semibold text-accent-ink">{e.title}</button>
                  ))}
                  {due.map((t) => (
                    <button key={t.id} type="button" onClick={() => editors.openTask(t.id)} title={`Task due ${formatTime(t.dueAt!)}`}
                      className="min-h-7 cursor-pointer truncate rounded-md border border-line-strong bg-surface px-2 text-left text-xs text-ink">
                      <span className="text-muted">{formatTime(t.dueAt!)}</span> {t.title}
                    </button>
                  ))}
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="grid" style={{ gridTemplateColumns: columns }}>
          <div className="relative" style={{ height: 24 * HOUR }}>
            {Array.from({ length: 23 }, (_, i) => i + 1).map((h) => (
              <span key={h} className="absolute right-2 text-xs text-muted" style={{ top: h * HOUR - 8 }}>{String(h).padStart(2, '0')}:00</span>
            ))}
          </div>
          {perDay.map(({ day, timed }) => {
            const today = sameDay(day, now);
            return (
              <div key={dateKey(day)} onClick={(e) => addAt(day, e)}
                className={`relative cursor-cell border-l border-line-soft ${today ? 'bg-today' : ''}`}
                style={{
                  height: 24 * HOUR,
                  backgroundImage: `repeating-linear-gradient(to bottom, var(--color-line-soft) 0, var(--color-line-soft) 1px, transparent 1px, transparent ${HOUR}px)`,
                }}>
                {today && (
                  <div className="pointer-events-none absolute inset-x-0 z-10 border-t-2 border-warn" aria-hidden="true"
                    style={{ top: ((now.getHours() * 60 + now.getMinutes()) / 60) * HOUR }} />
                )}
                {timed.map((p) => {
                  const height = Math.max(((p.end - p.start) / 60) * HOUR - 3, 22);
                  return (
                    <button key={eventKey(p.item)} type="button" onClick={() => editors.openEvent(p.item.id, p.item)}
                      className="absolute cursor-pointer overflow-hidden rounded-lg border border-accent-line bg-accent-soft px-2 py-1 text-left text-xs text-accent-ink hover:border-accent"
                      style={{
                        top: (p.start / 60) * HOUR + 1, height,
                        left: `calc(${(p.column / p.columns) * 100}% + 3px)`, width: `calc(${100 / p.columns}% - 6px)`,
                      }}>
                      <span className="block truncate text-[13px] font-semibold">{p.item.title}</span>
                      {height > 34 && <span className="block truncate">{formatTime(p.item.startAt)} - {formatTime(p.item.endAt)}</span>}
                    </button>
                  );
                })}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}

// ---------------------------------------------------------------- month

function MonthGrid({ days, anchor, events, tasks, onDay }: {
  days: Date[]; anchor: Date; events: CalendarEvent[]; tasks: Task[]; onDay: (d: Date) => void;
}) {
  const editors = useEditors();
  const now = new Date();
  const MAX = 3;
  return (
    <div className="card overflow-x-auto">
      <div className="min-w-[640px]">
        <div className="grid grid-cols-7 border-b border-line">
          {DAY_NAMES.map((n) => <span key={n} className="section-label px-2 py-3 text-center text-muted">{n}</span>)}
        </div>
        <div className="grid grid-cols-7">
          {days.map((day) => {
            const dayStart = day.getTime();
            const dayEnd = addDays(day, 1).getTime();
            const dayEvents = events
              .filter((e) => new Date(e.startAt).getTime() < dayEnd && new Date(e.endAt).getTime() > dayStart)
              .sort((a, b) => a.startAt.localeCompare(b.startAt));
            const dayTasks = tasks.filter((t) => t.dueAt && sameDay(new Date(t.dueAt), day));
            const total = dayEvents.length + dayTasks.length;
            const shownEvents = dayEvents.slice(0, MAX);
            const shownTasks = dayTasks.slice(0, MAX - shownEvents.length);
            const today = sameDay(day, now);
            const outside = day.getMonth() !== anchor.getMonth();
            return (
              <div key={dateKey(day)} className={`flex min-h-[112px] min-w-0 flex-col gap-1 border-r border-b border-line-soft p-1.5 ${today ? 'bg-today' : ''}`}>
                <button type="button" onClick={() => onDay(day)} aria-label={`${formatLongDate(day)}, ${total} item${total === 1 ? '' : 's'}`}
                  className={`h-display flex h-8 w-8 cursor-pointer items-center justify-center self-end rounded-full border-0 text-sm font-semibold ${today ? 'bg-primary text-white' : outside ? 'bg-transparent text-muted' : 'bg-transparent text-ink'}`}>
                  {day.getDate()}
                </button>
                {shownEvents.map((e) => (
                  <button key={eventKey(e)} type="button" onClick={() => editors.openEvent(e.id, e)}
                    className="min-h-6 cursor-pointer truncate rounded-md border border-accent-line bg-accent-soft px-1.5 text-left text-xs text-accent-ink">
                    {!e.allDay && <span className="font-semibold">{formatTime(e.startAt)} </span>}{e.title}
                  </button>
                ))}
                {shownTasks.map((t) => (
                  <button key={t.id} type="button" onClick={() => editors.openTask(t.id)}
                    className="min-h-6 cursor-pointer truncate rounded-md border border-line-strong bg-surface px-1.5 text-left text-xs text-ink">{t.title}</button>
                ))}
                {total > MAX && (
                  <button type="button" onClick={() => onDay(day)} className="cursor-pointer border-0 bg-transparent p-0 text-left text-xs font-medium text-accent">
                    +{total - MAX} more
                  </button>
                )}
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
