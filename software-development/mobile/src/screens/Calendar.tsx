import { useMemo, useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { useEvents, useTasks } from '../api/hooks';
import { addDays, dateKey, formatLongDate, formatTime, sameDay, startOfDay, startOfWeek } from '../lib/dates';
import { useNav } from '../nav';
import { useTheme } from '../theme';
import { Btn, Card, ErrorNote, Loading, Row, Screen, Txt } from '../ui';

const NAMES = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];

/** A week strip to pick the day, and that day's events and due tasks as an agenda. */
export function CalendarScreen() {
  const nav = useNav();
  const t = useTheme();
  const [selected, setSelected] = useState(() => startOfDay(new Date()));
  const weekStart = useMemo(() => startOfWeek(selected), [selected]);
  const days = useMemo(() => Array.from({ length: 7 }, (_, i) => addDays(weekStart, i)), [weekStart]);
  const from = weekStart.toISOString();
  const to = addDays(weekStart, 7).toISOString();
  const events = useEvents(from, to);
  const tasks = useTasks({ status: 'TODO,IN_PROGRESS', dueFrom: from, dueTo: to });
  const now = new Date();

  const dayStart = selected.getTime();
  const dayEnd = addDays(selected, 1).getTime();
  const dayEvents = (events.data ?? [])
    .filter((e) => new Date(e.startAt).getTime() < dayEnd && new Date(e.endAt).getTime() > dayStart)
    .sort((a, b) => Number(b.allDay) - Number(a.allDay) || a.startAt.localeCompare(b.startAt));
  const dayTasks = (tasks.data?.items ?? []).filter((x) => x.dueAt && sameDay(new Date(x.dueAt), selected));
  const busyOn = (d: Date) => {
    const s = d.getTime(); const e = addDays(d, 1).getTime();
    return (events.data ?? []).some((x) => new Date(x.startAt).getTime() < e && new Date(x.endAt).getTime() > s)
      || (tasks.data?.items ?? []).some((x) => x.dueAt && sameDay(new Date(x.dueAt), d));
  };

  function newEvent() {
    const start = new Date(selected);
    const hour = sameDay(selected, now) ? Math.min(now.getHours() + 1, 23) : 9;
    start.setHours(hour, 0, 0, 0);
    nav.navigate('EventEditor', { start: start.toISOString() });
  }

  return (
    <Screen edges={['top']} onRefresh={() => { void events.refetch(); void tasks.refetch(); }} refreshing={events.isRefetching}>
      <Row style={{ justifyContent: 'space-between' }}>
        <Txt kind="h1">Calendar</Txt>
        <Btn title="+ New event" kind="primary" onPress={newEvent} />
      </Row>
      <Row style={{ justifyContent: 'space-between' }}>
        <Btn title="Previous" onPress={() => setSelected(addDays(selected, -7))} accessibilityLabel="Previous week" />
        <Btn title="Today" onPress={() => setSelected(startOfDay(new Date()))} />
        <Btn title="Next" onPress={() => setSelected(addDays(selected, 7))} accessibilityLabel="Next week" />
      </Row>

      <View style={{ flexDirection: 'row', gap: 6 }}>
        {days.map((d, i) => {
          const on = sameDay(d, selected);
          const today = sameDay(d, now);
          return (
            <Pressable key={dateKey(d)} accessibilityRole="button" accessibilityState={{ selected: on }}
              accessibilityLabel={`${formatLongDate(d)}${busyOn(d) ? ', has items' : ''}`} onPress={() => setSelected(d)}
              style={{
                flex: 1, height: 64, borderRadius: 12, borderWidth: 1, alignItems: 'center', justifyContent: 'center',
                backgroundColor: on ? t.primary : t.surface, borderColor: on ? t.primary : today ? t.accent : t.line,
              }}>
              <Text style={{ fontSize: 11, color: on ? t.onPrimary : t.muted }}>{NAMES[i]}</Text>
              <Text style={{ fontSize: 17, fontWeight: '600', color: on ? t.onPrimary : t.ink }}>{d.getDate()}</Text>
              <View style={{ width: 5, height: 5, borderRadius: 3, marginTop: 2, backgroundColor: busyOn(d) ? (on ? t.onPrimary : t.accent) : 'transparent' }} />
            </Pressable>
          );
        })}
      </View>

      <Card style={{ gap: 2 }}>
        <Txt kind="h2">{formatLongDate(selected)}</Txt>
        {(events.isLoading || tasks.isLoading) && <Loading />}
        <ErrorNote error={events.error ?? tasks.error} retry={() => { void events.refetch(); void tasks.refetch(); }} />
        {events.data && dayEvents.length === 0 && dayTasks.length === 0 ? <Txt kind="small" style={{ paddingVertical: 12 }}>Nothing on this day.</Txt> : null}
        {dayEvents.map((e) => (
          <Pressable key={`${e.id}-${e.startAt}`} accessibilityRole="button" onPress={() => nav.navigate('EventEditor', { id: e.id, seed: e })}
            style={{ flexDirection: 'row', alignItems: 'center', gap: 12, minHeight: 56, borderBottomWidth: 1, borderBottomColor: t.lineSoft }}>
            <View style={{ width: 4, alignSelf: 'stretch', marginVertical: 8, borderRadius: 2, backgroundColor: t.primary }} />
            <View style={{ flex: 1 }}>
              <Txt>{e.title}</Txt>
              <Txt kind="small">
                {e.allDay ? 'All day' : `${formatTime(e.startAt)} to ${formatTime(e.endAt)}`}{e.location ? `, ${e.location}` : ''}{e.recurring ? ', repeats' : ''}
              </Txt>
            </View>
          </Pressable>
        ))}
        {dayTasks.map((x) => (
          <Pressable key={x.id} accessibilityRole="button" onPress={() => nav.navigate('TaskEditor', { id: x.id })}
            style={{ flexDirection: 'row', alignItems: 'center', gap: 12, minHeight: 56, borderBottomWidth: 1, borderBottomColor: t.lineSoft }}>
            <View style={{ width: 4, alignSelf: 'stretch', marginVertical: 8, borderRadius: 2, backgroundColor: t.lineStrong }} />
            <View style={{ flex: 1 }}>
              <Txt>{x.title}</Txt>
              <Txt kind="small" color={x.overdue ? t.warn : undefined}>Task due {formatTime(x.dueAt!)}</Txt>
            </View>
          </Pressable>
        ))}
      </Card>
    </Screen>
  );
}
