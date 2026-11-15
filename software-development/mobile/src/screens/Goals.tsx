import { useState } from 'react';
import { Pressable, View } from 'react-native';
import { useGoalMutations, useGoals } from '../api/hooks';
import type { Goal, GoalStatus } from '../api/types';
import { formatDay } from '../lib/dates';
import { useNav } from '../nav';
import { useTheme } from '../theme';
import { Btn, Card, Check, Chips, confirm, DateField, Empty, ErrorNote, Input, Loading, ProgressBar, Row, Screen, Tag, Txt, useToast } from '../ui';

const isoDate = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;

export function Goals() {
  const goals = useGoals();
  const { create } = useGoalMutations();
  const [tab, setTab] = useState<GoalStatus>('ACTIVE');
  const [title, setTitle] = useState('');
  const [target, setTarget] = useState<Date | null>(null);
  const shown = goals.data?.filter((g) => g.status === tab) ?? [];

  const add = () => {
    const v = title.trim();
    if (v) create.mutate({ title: v, targetDate: target ? isoDate(target) : undefined }, { onSuccess: () => { setTitle(''); setTarget(null); setTab('ACTIVE'); } });
  };

  return (
    <Screen onRefresh={() => void goals.refetch()} refreshing={goals.isRefetching}>
      <Card style={{ gap: 10 }}>
        <Input label="New goal" placeholder="For example: Move into my own place" value={title} onChangeText={setTitle} maxLength={200} />
        <DateField label="Target date (optional)" mode="date" value={target} onChange={setTarget} clearable />
        <Btn title="Add goal" kind="primary" disabled={!title.trim() || create.isPending} onPress={add} />
        <ErrorNote error={create.error} />
      </Card>
      <Chips value={tab} onChange={setTab}
        options={[{ value: 'ACTIVE', label: 'Active' }, { value: 'ACHIEVED', label: 'Achieved' }, { value: 'ARCHIVED', label: 'Archived' }]} />
      {goals.isLoading && <Loading />}
      <ErrorNote error={goals.error} retry={() => void goals.refetch()} />
      {goals.data && shown.length === 0 ? <Card><Empty title={tab === 'ACTIVE' ? 'No active goals' : 'Nothing here yet'} /></Card> : null}
      {shown.map((g) => <GoalCard key={g.id} goal={g} />)}
    </Screen>
  );
}

function GoalCard({ goal }: { goal: Goal }) {
  const m = useGoalMutations();
  const nav = useNav();
  const t = useTheme();
  const toast = useToast();
  const [milestone, setMilestone] = useState('');
  const [task, setTask] = useState('');
  const fail = (e: Error) => toast.show(e.message);
  const addMilestone = () => { const v = milestone.trim(); if (v) m.addMilestone.mutate({ id: goal.id, title: v }, { onSuccess: () => setMilestone(''), onError: fail }); };
  const addTask = () => { const v = task.trim(); if (v) m.addTask.mutate({ id: goal.id, title: v }, { onSuccess: () => setTask(''), onError: fail }); };
  const setStatus = (status: GoalStatus) => m.update.mutate({ id: goal.id, status }, { onError: fail });

  return (
    <Card style={{ gap: 12 }}>
      <View>
        <Txt kind="h2">{goal.title}</Txt>
        <Txt kind="small">{goal.targetDate ? `Target: ${formatDay(new Date(`${goal.targetDate}T00:00`))}` : 'No target date'}</Txt>
      </View>
      <ProgressBar value={goal.progress} label={`Progress on ${goal.title}`} />
      <Txt kind="small">{goal.progress}% ({goal.stepsDone} of {goal.stepsTotal})</Txt>

      <Txt kind="section">Milestones</Txt>
      {goal.milestones.map((ms) => (
        <Row key={ms.id}>
          <Check checked={ms.done} label={`Milestone ${ms.title} done`} onPress={() => m.setMilestone.mutate({ id: goal.id, milestoneId: ms.id, done: !ms.done }, { onError: fail })} />
          <Txt style={[{ flex: 1 }, ms.done ? { textDecorationLine: 'line-through', color: t.muted } : null]}>{ms.title}</Txt>
          <Btn title="Remove" kind="ghost" onPress={() => m.removeMilestone.mutate({ id: goal.id, milestoneId: ms.id }, { onError: fail })} accessibilityLabel={`Remove milestone ${ms.title}`} />
        </Row>
      ))}
      <Row>
        <View style={{ flex: 1 }}><Input placeholder="Add a milestone" value={milestone} onChangeText={setMilestone} maxLength={200} onSubmitEditing={addMilestone} /></View>
        <Btn title="Add" onPress={addMilestone} accessibilityLabel="Add milestone" />
      </Row>

      <Txt kind="section">Tasks</Txt>
      {goal.tasks.map((x) => (
        <Row key={x.id}>
          <Pressable accessibilityRole="button" onPress={() => nav.navigate('TaskEditor', { id: x.id })} style={{ flex: 1, minHeight: 44, justifyContent: 'center' }}>
            <Txt style={x.status === 'COMPLETED' ? { textDecorationLine: 'line-through', color: t.muted } : undefined}>{x.title}</Txt>
          </Pressable>
          {x.status === 'COMPLETED' ? <Tag text="Done" /> : null}
          <Btn title="Unlink" kind="ghost" onPress={() => m.unlinkTask.mutate({ id: goal.id, taskId: x.id }, { onError: fail })} accessibilityLabel={`Unlink task ${x.title}`} />
        </Row>
      ))}
      <Row>
        <View style={{ flex: 1 }}><Input placeholder="Add a task" value={task} onChangeText={setTask} maxLength={200} onSubmitEditing={addTask} /></View>
        <Btn title="Add" onPress={addTask} accessibilityLabel="Add task to goal" />
      </Row>

      <Row style={{ flexWrap: 'wrap' }}>
        {goal.status === 'ACTIVE' ? <Btn title="Mark achieved" onPress={() => setStatus('ACHIEVED')} /> : <Btn title="Make active" onPress={() => setStatus('ACTIVE')} />}
        {goal.status !== 'ARCHIVED' ? <Btn title="Archive" onPress={() => setStatus('ARCHIVED')} /> : null}
        <Btn title="Delete" kind="danger" onPress={() => confirm('Delete goal', `Delete "${goal.title}"? Its tasks are kept.`, 'Delete', () => m.remove.mutate(goal.id, { onError: fail }))} />
      </Row>
    </Card>
  );
}
