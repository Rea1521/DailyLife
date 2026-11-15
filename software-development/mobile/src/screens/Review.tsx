import { useState } from 'react';
import { View } from 'react-native';
import { useCategories, useWeeklyReview } from '../api/hooks';
import { formatDay, formatWhen } from '../lib/dates';
import { TaskRow } from '../TaskRow';
import { useTheme } from '../theme';
import { Btn, Card, ErrorNote, Loading, ProgressBar, Row, Screen, Txt } from '../ui';

const DAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'];
const asDate = (iso: string) => new Date(`${iso}T00:00`);
const shift = (iso: string, days: number) => { const d = new Date(`${iso}T12:00:00Z`); d.setUTCDate(d.getUTCDate() + days); return d.toISOString().slice(0, 10); };

export function Review() {
  const [date, setDate] = useState<string | undefined>(undefined);
  const review = useWeeklyReview(date);
  const categories = useCategories();
  const t = useTheme();
  const r = review.data;
  const categoryOf = (id?: string) => categories.data?.find((c) => c.id === id);
  const max = Math.max(1, ...(r?.completedByDay ?? [0]));
  const diff = r ? r.completedCount - r.previousWeekCompletedCount : 0;

  return (
    <Screen onRefresh={() => void review.refetch()} refreshing={review.isRefetching}>
      {review.isLoading && <Loading />}
      <ErrorNote error={review.error} retry={() => void review.refetch()} />
      {r ? (
        <>
          <Txt kind="h2">{formatDay(asDate(r.weekStart))} to {formatDay(asDate(r.weekEnd))}{r.currentWeek ? ' (so far)' : ''}</Txt>
          <Row style={{ flexWrap: 'wrap' }}>
            <Btn title="Previous week" onPress={() => setDate(shift(r.weekStart, -7))} />
            {!r.currentWeek ? <Btn title="Next week" onPress={() => setDate(shift(r.weekStart, 7))} /> : null}
            {!r.currentWeek ? <Btn title="This week" onPress={() => setDate(undefined)} /> : null}
          </Row>

          <Card style={{ gap: 6 }}>
            <Txt kind="small">Tasks completed</Txt>
            <Txt kind="h1">{r.completedCount}</Txt>
            <Txt kind="small">{diff === 0 ? 'Same as the week before' : `${Math.abs(diff)} ${diff > 0 ? 'more' : 'fewer'} than the week before`}</Txt>
            <View accessible accessibilityLabel={`Completed by day: ${r.completedByDay.map((n, i) => `${DAYS[i]} ${n}`).join(', ')}`}
              style={{ flexDirection: 'row', alignItems: 'flex-end', gap: 8, height: 120, marginTop: 8 }}>
              {r.completedByDay.map((n, i) => (
                <View key={DAYS[i]} style={{ flex: 1, alignItems: 'center', justifyContent: 'flex-end', gap: 2 }}>
                  <Txt kind="small" color={t.ink} style={{ fontWeight: '600' }}>{n}</Txt>
                  <View style={{ width: '100%', height: Math.round((n / max) * 70), minHeight: n > 0 ? 4 : 0, backgroundColor: t.primary, borderTopLeftRadius: 4, borderTopRightRadius: 4 }} />
                  <Txt kind="small">{DAYS[i]}</Txt>
                </View>
              ))}
            </View>
          </Card>

          <Card>
            <Txt kind="h2">Slipped ({r.slipped.length})</Txt>
            <Txt kind="small">Open tasks past their due date. Do them, move them or drop them.</Txt>
            {r.slipped.length === 0 ? <Txt style={{ marginTop: 8 }}>Nothing overdue.</Txt> : r.slipped.map((x) => <TaskRow key={x.id} task={x} category={categoryOf(x.categoryId)} />)}
          </Card>

          <Card style={{ gap: 4 }}>
            <Txt kind="h2">Coming next week</Txt>
            {r.upcoming.length === 0 && r.nextWeekEvents.length === 0 && r.responsibilitiesDue.length === 0 ? <Txt kind="small">Nothing planned yet.</Txt> : null}
            {r.nextWeekEvents.map((e) => (
              <Row key={`${e.id}-${e.startAt}`} style={{ justifyContent: 'space-between', minHeight: 40 }}>
                <Txt style={{ flex: 1 }} numberOfLines={1}>{e.title}</Txt><Txt kind="small">{formatWhen(e.startAt)}</Txt>
              </Row>
            ))}
            {r.upcoming.map((x) => <TaskRow key={x.id} task={x} category={categoryOf(x.categoryId)} />)}
            {r.responsibilitiesDue.length > 0 ? <Txt kind="small" style={{ marginTop: 6 }}>Bills and renewals due soon: {r.responsibilitiesDue.map((x) => x.name).join(', ')}</Txt> : null}
          </Card>

          <Card style={{ gap: 6 }}>
            <Txt kind="h2">Habits</Txt>
            {r.habits.length === 0 ? <Txt kind="small">No habits yet.</Txt> : r.habits.map((h) => (
              <Row key={h.id} style={{ justifyContent: 'space-between' }}>
                <Txt style={{ flex: 1 }} numberOfLines={1}>{h.name}</Txt>
                <Txt kind="small">{h.weekCount} of {h.targetPerWeek} days, streak {h.currentStreak} {h.streakUnit}</Txt>
              </Row>
            ))}
          </Card>

          <Card style={{ gap: 10 }}>
            <Txt kind="h2">Goals</Txt>
            {r.goals.length === 0 ? <Txt kind="small">No active goals.</Txt> : r.goals.map((g) => (
              <View key={g.id} style={{ gap: 4 }}>
                <Row style={{ justifyContent: 'space-between' }}><Txt style={{ flex: 1 }} numberOfLines={1}>{g.title}</Txt><Txt kind="small">{g.progress}%</Txt></Row>
                <ProgressBar value={g.progress} label={`Progress on ${g.title}`} />
              </View>
            ))}
          </Card>

          <Card style={{ gap: 4 }}>
            <Txt kind="h2">Completed ({r.completedCount})</Txt>
            {r.completed.length === 0 ? <Txt kind="small">No tasks completed in this week.</Txt> : r.completed.map((x) => (
              <Row key={x.id} style={{ justifyContent: 'space-between', minHeight: 32 }}>
                <Txt style={{ flex: 1 }} numberOfLines={1}>{x.title}</Txt>
                {x.completedAt ? <Txt kind="small">{formatWhen(x.completedAt).split(',')[0]}</Txt> : null}
              </Row>
            ))}
          </Card>
          {r.inboxWaiting > 0 ? <Txt kind="small">{r.inboxWaiting} item{r.inboxWaiting === 1 ? '' : 's'} waiting in your inbox to be sorted.</Txt> : null}
        </>
      ) : null}
    </Screen>
  );
}
