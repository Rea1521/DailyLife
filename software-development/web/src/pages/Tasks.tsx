import { useEffect, useMemo, useState } from 'react';
import { useCategories, useTasks, type TaskQuery } from '../api/hooks';
import type { Task } from '../api/types';
import { useEditors } from '../components/editors';
import { TaskRow } from '../components/TaskRow';
import { Empty, ErrorNote, Spinner } from '../components/ui';
import { addDays, startOfDay } from '../lib/dates';

type Filter = 'All' | 'Today' | 'Upcoming' | 'Overdue' | 'Completed';
const FILTERS: Filter[] = ['All', 'Today', 'Upcoming', 'Overdue', 'Completed'];
const OPEN = 'TODO,IN_PROGRESS';

function queryFor(filter: Filter, now: Date): TaskQuery {
  const today = startOfDay(now);
  const tomorrow = addDays(today, 1);
  switch (filter) {
    case 'Today': return { status: OPEN, dueFrom: today.toISOString(), dueTo: tomorrow.toISOString() };
    case 'Upcoming': return { status: OPEN, dueFrom: tomorrow.toISOString() };
    case 'Overdue': return { overdue: true };
    case 'Completed': return { status: 'COMPLETED', sort: 'dueAt,desc' };
    default: return { status: OPEN };
  }
}

function group(tasks: Task[], now: Date): { name: string; warn?: boolean; items: Task[] }[] {
  const today = startOfDay(now).getTime();
  const tomorrow = addDays(startOfDay(now), 1).getTime();
  const buckets: Record<string, Task[]> = { Overdue: [], Today: [], Upcoming: [], 'No date': [] };
  for (const t of tasks) {
    if (!t.dueAt) buckets['No date'].push(t);
    else if (t.overdue) buckets.Overdue.push(t);
    else {
      const due = new Date(t.dueAt).getTime();
      (due < tomorrow && due >= today ? buckets.Today : due < today ? buckets.Overdue : buckets.Upcoming).push(t);
    }
  }
  return Object.entries(buckets).filter(([, items]) => items.length > 0)
    .map(([name, items]) => ({ name, warn: name === 'Overdue', items }));
}

/** W-04 task list. */
export function Tasks() {
  const editors = useEditors();
  const categories = useCategories();
  const [filter, setFilter] = useState<Filter>('All');
  const [search, setSearch] = useState('');
  const [q, setQ] = useState('');
  const [priority, setPriority] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const now = useMemo(() => new Date(), []);

  useEffect(() => { const t = setTimeout(() => setQ(search.trim()), 300); return () => clearTimeout(t); }, [search]);

  const tasks = useTasks({ ...queryFor(filter, now), q: q || undefined, priority: priority || undefined, categoryId: categoryId || undefined });
  const items = tasks.data?.items ?? [];
  const groups = filter === 'Completed' ? [{ name: 'Completed', items }] : group(items, now);
  const categoryOf = (id?: string) => categories.data?.find((c) => c.id === id);
  const filtered = !!(q || priority || categoryId);

  return (
    <div className="flex flex-col gap-5">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="h-display m-0 text-[32px] font-bold">Tasks</h1>
        <div className="flex flex-wrap items-center gap-3">
          <input type="search" aria-label="Search tasks" placeholder="Search tasks" className="input w-60 max-w-full"
            value={search} onChange={(e) => setSearch(e.target.value)} />
          <button type="button" className="btn btn-primary text-[15px]" onClick={() => editors.newTask()}>+ New task</button>
        </div>
      </header>

      <div className="flex flex-wrap items-center gap-2">
        <div role="group" aria-label="Filter tasks" className="flex flex-wrap gap-2">
          {FILTERS.map((f) => (
            <button key={f} type="button" aria-pressed={filter === f} onClick={() => setFilter(f)}
              className={`btn rounded-full ${filter === f ? 'border-ink bg-ink text-surface hover:!bg-ink' : ''}`}>{f}</button>
          ))}
        </div>
        <select aria-label="Priority" className="input ml-auto w-40" value={priority} onChange={(e) => setPriority(e.target.value)}>
          <option value="">Any priority</option><option value="HIGH">High</option><option value="MEDIUM">Medium</option><option value="LOW">Low</option>
        </select>
        <select aria-label="Category" className="input w-44" value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
          <option value="">Any category</option>
          {categories.data?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </div>

      <section aria-label="Task list" className="card px-5 pt-2 pb-3">
        {tasks.isLoading && <Spinner />}
        {tasks.error && <div className="py-3"><ErrorNote error={tasks.error} retry={() => void tasks.refetch()} /></div>}
        {tasks.data && items.length === 0 && (
          filtered
            ? <Empty title="No tasks match">Try a different search or clear the filters.</Empty>
            : filter === 'All'
              ? <Empty title="No tasks yet">Press N or use "New task" to add your first one.</Empty>
              : <Empty title={`Nothing under ${filter}`} />
        )}
        {groups.map((g) => (
          <div key={g.name}>
            <p className={`section-label mt-4 mb-1 ${g.warn ? 'text-warn' : 'text-muted'}`}>{g.name} ({g.items.length})</p>
            {g.items.map((t) => <TaskRow key={t.id} task={t} category={categoryOf(t.categoryId)} showPriority />)}
          </div>
        ))}
        {tasks.data && tasks.data.totalItems > items.length && (
          <p className="mt-3 mb-0 text-sm text-muted">Showing the first {items.length} of {tasks.data.totalItems}. Use search or filters to narrow the list.</p>
        )}
      </section>
    </div>
  );
}
