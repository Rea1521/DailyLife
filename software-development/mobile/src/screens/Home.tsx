import { useState } from 'react';
import { Pressable, View } from 'react-native';
import { useCategories, useDashboard, useHabits, useInboxMutations, useTaskMutations } from '../api/hooks';
import { useAuth } from '../auth/AuthContext';
import { formatLongDate, formatTime, formatWhen, greeting, sameDay } from '../lib/dates';
import { useNav } from '../nav';
import { HabitWeek } from '../shared';
import { TaskRow } from '../TaskRow';
import { useTheme } from '../theme';
import { Btn, Card, ErrorNote, Input, Loading, Row, Screen, Txt, useToast } from '../ui';

function Stat({ label, value, warn }: { label: string; value?: number; warn?: boolean }) {
  const t = useTheme();
  return (
    <View style={{ flex: 1, minWidth: '45%', borderWidth: 1, borderRadius: 14, padding: 14, backgroundColor: warn ? t.warnSoft : t.surface, borderColor: warn ? t.warnLine : t.line }}>
      <Txt kind="small" color={warn ? t.warn : undefined}>{label}</Txt>
      <Txt kind="h1" color={warn ? t.warn : undefined}>{value ?? '-'}</Txt>
    </View>
  );
}

export function Home() {
  const { user } = useAuth();
  const nav = useNav();
  const t = useTheme();
  const toast = useToast();
  const dash = useDashboard();
  const habits = useHabits();
  const categories = useCategories();
  const { create } = useTaskMutations();
  const { capture } = useInboxMutations();
  const [quick, setQuick] = useState('');
  const now = new Date();
  const d = dash.data;
  const categoryOf = (id?: string) => categories.data?.find((c) => c.id === id);

  function addToday() {
    const title = quick.trim();
    if (!title) return;
    const end = new Date(); end.setHours(23, 59, 0, 0);
    create.mutate({ title, dueAt: end.toISOString() }, { onSuccess: () => { setQuick(''); toast.show('Added to today'); }, onError: (e) => toast.show(e.message) });
  }
  function toInbox() {
    const text = quick.trim();
    if (!text) return;
    capture.mutate(text, { onSuccess: () => { setQuick(''); toast.show('Saved to your inbox'); }, onError: (e) => toast.show(e.message) });
  }

  return (
    <Screen edges={['top']} onRefresh={() => { void dash.refetch(); void habits.refetch(); }} refreshing={dash.isRefetching}>
      <View>
        <Txt kind="small">{formatLongDate(now)}</Txt>
        <Txt kind="h1">{greeting(now)}, {user?.name.split(' ')[0]}</Txt>
      </View>
      <Row>
        <Btn title="Plan my day" style={{ flex: 1 }} onPress={() => nav.navigate('PlanMyDay')} />
        <Btn title="+ New task" kind="primary" style={{ flex: 1 }} onPress={() => nav.navigate('TaskEditor')} />
      </Row>

      {dash.isLoading && <Loading />}
      <ErrorNote error={dash.error} retry={() => void dash.refetch()} />
      {d?.partial ? <ErrorNote error={new Error(`Some sections could not be loaded (${d.unavailable.join(', ')}).`)} /> : null}

      {d && (
        <>
          <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 12 }}>
            <Stat label="Due today" value={d.tasks?.dueToday} />
            <Stat label="Completed" value={d.tasks?.completedToday} />
            <Stat label="Remaining" value={d.tasks?.remainingToday} />
            <Stat label="Overdue" value={d.tasks?.overdue} warn={(d.tasks?.overdue ?? 0) > 0} />
          </View>

          <Card style={{ gap: 8 }}>
            <Txt kind="h2">Quick add</Txt>
            <Input placeholder="A task for today, or a thought to sort later" value={quick} onChangeText={setQuick} maxLength={200} />
            <Row>
              <Btn title="Add for today" style={{ flex: 1 }} disabled={!quick.trim() || create.isPending} onPress={addToday} />
              <Btn title="To inbox" style={{ flex: 1 }} disabled={!quick.trim() || capture.isPending} onPress={toInbox} />
            </Row>
          </Card>

          <Card>
            <Txt kind="h2">Today's tasks</Txt>
            {d.overdueTasks && d.overdueTasks.length > 0 ? (
              <>
                <Txt kind="section" color={t.warn} style={{ marginTop: 12 }}>Overdue</Txt>
                {d.overdueTasks.map((x) => <TaskRow key={x.id} task={x} category={categoryOf(x.categoryId)} />)}
              </>
            ) : null}
            <Txt kind="section" style={{ marginTop: 12 }}>Today</Txt>
            {d.todayTasks && d.todayTasks.length > 0
              ? d.todayTasks.map((x) => <TaskRow key={x.id} task={x} category={categoryOf(x.categoryId)} />)
              : <Txt kind="small" style={{ paddingVertical: 12 }}>Nothing due today.</Txt>}
          </Card>

          <Card style={{ gap: 4 }}>
            <Txt kind="h2">Coming up</Txt>
            {d.upcomingEvents && d.upcomingEvents.length > 0 ? d.upcomingEvents.map((e) => {
              const start = new Date(e.startAt);
              const today = sameDay(start, now);
              return (
                <Pressable key={`${e.id}-${e.startAt}`} accessibilityRole="button" onPress={() => nav.navigate('EventEditor', { id: e.id, seed: e })}
                  style={{ flexDirection: 'row', alignItems: 'center', gap: 12, minHeight: 48 }}>
                  <Txt kind="small" color={today ? t.accent : t.muted} style={{ width: 56, fontWeight: '600' }}>{e.allDay ? 'All day' : formatTime(start)}</Txt>
                  <View style={{ flex: 1 }}>
                    <Txt>{e.title}</Txt>
                    <Txt kind="small">{today ? 'Today' : 'Tomorrow'}{e.location ? `, ${e.location}` : ''}</Txt>
                  </View>
                </Pressable>
              );
            }) : <Txt kind="small">No events today or tomorrow.</Txt>}
          </Card>

          {habits.data && habits.data.length > 0 ? (
            <Card style={{ gap: 14 }}>
              <Txt kind="h2">Habits</Txt>
              {habits.data.map((h) => (
                <View key={h.id} style={{ gap: 6 }}>
                  <Row style={{ justifyContent: 'space-between' }}>
                    <Txt style={{ flex: 1, fontWeight: '500' }} numberOfLines={1}>{h.name}</Txt>
                    <Txt kind="small">{h.currentStreak} {h.streakUnit} in a row</Txt>
                  </Row>
                  <HabitWeek habit={h} />
                </View>
              ))}
            </Card>
          ) : null}

          <Card style={{ gap: 8 }}>
            <Txt kind="h2">Reminders</Txt>
            {d.upcomingReminders && d.upcomingReminders.length > 0 ? d.upcomingReminders.map((r) => (
              <Row key={r.id} style={{ justifyContent: 'space-between' }}>
                <Txt style={{ flex: 1 }} numberOfLines={1}>{r.title ?? 'Reminder'}</Txt>
                <Txt kind="small">{formatWhen(r.remindAt, now)}</Txt>
              </Row>
            )) : <Txt kind="small">No reminders waiting.</Txt>}
          </Card>

          {d.pinnedNotes && d.pinnedNotes.length > 0 ? (
            <Card style={{ gap: 8 }}>
              <Txt kind="h2">Pinned notes</Txt>
              {d.pinnedNotes.map((n) => (
                <Pressable key={n.id} accessibilityRole="button" onPress={() => nav.navigate('NoteEditor', { id: n.id })}
                  style={{ backgroundColor: t.accentSoft, borderRadius: 10, padding: 12 }}>
                  <Txt style={{ fontWeight: '600' }} numberOfLines={1}>{n.title || 'Untitled'}</Txt>
                  {n.content ? <Txt kind="small" color={t.chipInk} numberOfLines={2}>{n.content}</Txt> : null}
                </Pressable>
              ))}
            </Card>
          ) : null}
        </>
      )}
    </Screen>
  );
}
