import { useEffect, useMemo, useState } from 'react';
import { View } from 'react-native';
import { useCategories, useTasks, type TaskQuery } from '../api/hooks';
import type { Task } from '../api/types';
import { addDays, startOfDay } from '../lib/dates';
import { useNav } from '../nav';
import { TaskRow } from '../TaskRow';
import { useTheme } from '../theme';
import { Btn, Card, Chips, Empty, ErrorNote, Input, Loading, Row, Screen, Txt } from '../ui';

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
  return Object.entries(buckets).filter(([, items]) => items.length > 0).map(([name, items]) => ({ name, warn: name === 'Overdue', items }));
}

export function Tasks() {
  const nav = useNav();
  const t = useTheme();
  const categories = useCategories();
  const [filter, setFilter] = useState<Filter>('All');
  const [search, setSearch] = useState('');
  const [q, setQ] = useState('');
  const now = useMemo(() => new Date(), []);
  useEffect(() => { const id = setTimeout(() => setQ(search.trim()), 300); return () => clearTimeout(id); }, [search]);

  const tasks = useTasks({ ...queryFor(filter, now), q: q || undefined });
  const items = tasks.data?.items ?? [];
  const groups = filter === 'Completed' ? [{ name: 'Completed', items, warn: false }] : group(items, now);
  const categoryOf = (id?: string) => categories.data?.find((c) => c.id === id);

  return (
    <Screen edges={['top']} onRefresh={() => void tasks.refetch()} refreshing={tasks.isRefetching}>
      <Row style={{ justifyContent: 'space-between' }}>
        <Txt kind="h1">Tasks</Txt>
        <Btn title="+ New task" kind="primary" onPress={() => nav.navigate('TaskEditor')} />
      </Row>
      <Input placeholder="Search tasks" value={search} onChangeText={setSearch} returnKeyType="search" />
      <Chips options={FILTERS.map((f) => ({ value: f, label: f }))} value={filter} onChange={setFilter} />
      <Card>
        {tasks.isLoading && <Loading />}
        <ErrorNote error={tasks.error} retry={() => void tasks.refetch()} />
        {tasks.data && items.length === 0 ? (
          q ? <Empty title="No tasks match">Try a different search.</Empty>
            : filter === 'All' ? <Empty title="No tasks yet">Tap "New task" to add your first one.</Empty>
              : <Empty title={`Nothing under ${filter}`} />
        ) : null}
        {groups.map((g) => (
          <View key={g.name}>
            <Txt kind="section" color={g.warn ? t.warn : undefined} style={{ marginTop: 12 }}>{g.name} ({g.items.length})</Txt>
            {g.items.map((x) => <TaskRow key={x.id} task={x} category={categoryOf(x.categoryId)} />)}
          </View>
        ))}
      </Card>
    </Screen>
  );
}
