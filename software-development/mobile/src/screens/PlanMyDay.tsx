import { useEffect, useState } from 'react';
import { View } from 'react-native';
import { useAcceptPlan, useDayPlan } from '../api/hooks';
import { formatTime } from '../lib/dates';
import type { ScreenProps } from '../nav';
import { useTheme } from '../theme';
import { Btn, Card, Check, ErrorNote, Loading, Row, Screen, Txt, useToast } from '../ui';

/** Suggests a time for today's and overdue tasks around the day's events. Nothing is saved until accepted. */
export function PlanMyDay({ navigation }: ScreenProps<'PlanMyDay'>) {
  const plan = useDayPlan(true);
  const accept = useAcceptPlan();
  const toast = useToast();
  const t = useTheme();
  const [chosen, setChosen] = useState<Set<string>>(new Set());
  const blocks = plan.data?.blocks ?? [];

  useEffect(() => { if (plan.data) setChosen(new Set(plan.data.blocks.map((b) => b.taskId))); }, [plan.data]);
  const toggle = (id: string) => setChosen((c) => { const n = new Set(c); if (n.has(id)) n.delete(id); else n.add(id); return n; });

  const save = () => accept.mutate(
    blocks.filter((b) => chosen.has(b.taskId)).map((b) => ({ taskId: b.taskId, startAt: b.startAt, endAt: b.endAt })),
    { onSuccess: (events) => { toast.show(`${events.length} time block${events.length === 1 ? '' : 's'} added to your calendar`); navigation.goBack(); } });

  return (
    <Screen onRefresh={() => void plan.refetch()} refreshing={plan.isRefetching}>
      {plan.isLoading && <Loading label="Working out your day" />}
      <ErrorNote error={plan.error ?? accept.error} retry={plan.error ? () => void plan.refetch() : undefined} />
      {plan.data ? (
        <>
          <Txt kind="small">
            Today's and overdue tasks, placed in your free time between {formatTime(plan.data.windowStart)} and {formatTime(plan.data.windowEnd)},
            most important first. Tasks without a set length count as 30 minutes. Untick anything you do not want blocked.
          </Txt>
          {blocks.length === 0 && plan.data.unscheduled.length === 0
            ? <Card><Txt>Nothing to plan: no open tasks are due today or overdue, or their time is already blocked.</Txt></Card> : null}
          {blocks.length > 0 ? (
            <Card>
              {blocks.map((b) => (
                <Row key={b.taskId} style={{ minHeight: 60, borderBottomWidth: 1, borderBottomColor: t.lineSoft, alignItems: 'center' }}>
                  <Check checked={chosen.has(b.taskId)} label={`Block time for ${b.title}`} onPress={() => toggle(b.taskId)} />
                  <View style={{ flex: 1, paddingVertical: 6 }}>
                    <Txt>{b.title}</Txt>
                    <Txt kind="small" color={t.accent} style={{ fontWeight: '600' }}>{formatTime(b.startAt)} to {formatTime(b.endAt)}</Txt>
                    <Txt kind="small">
                      {b.priority === 'HIGH' ? 'High priority' : b.priority === 'LOW' ? 'Low priority' : 'Medium priority'}
                      {b.overdue ? ', overdue' : b.dueAt ? `, due ${formatTime(b.dueAt)}` : ''}
                    </Txt>
                    {b.late ? <Txt kind="small" color={t.warn}>Cannot be finished before it is due today.</Txt> : null}
                  </View>
                </Row>
              ))}
            </Card>
          ) : null}
          {plan.data.unscheduled.length > 0 ? (
            <View style={{ backgroundColor: t.warnSoft, borderColor: t.warnLine, borderWidth: 1, borderRadius: 10, padding: 12, gap: 4 }}>
              <Txt color={t.warn} style={{ fontWeight: '600' }}>No room today for:</Txt>
              {plan.data.unscheduled.map((u) => <Txt key={u.taskId} kind="small" color={t.warn}>{u.title} ({u.minutes} min)</Txt>)}
            </View>
          ) : null}
          <Btn title={`Add to my calendar${chosen.size > 0 ? ` (${chosen.size})` : ''}`} kind="primary"
            disabled={chosen.size === 0 || accept.isPending} onPress={save} />
        </>
      ) : null}
    </Screen>
  );
}
