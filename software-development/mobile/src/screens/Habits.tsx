import { useState } from 'react';
import { View } from 'react-native';
import { useHabitMutations, useHabits } from '../api/hooks';
import type { Habit } from '../api/types';
import { HabitWeek } from '../shared';
import { useTheme } from '../theme';
import { Btn, Card, confirm, Empty, ErrorNote, Input, Loading, Row, Screen, Select, Tag, Txt } from '../ui';

const OFTEN = [{ value: 7, label: 'Every day' }, ...[6, 5, 4, 3, 2].map((n) => ({ value: n, label: `${n} days a week` })), { value: 1, label: 'Once a week' }];

export function Habits() {
  const [archived, setArchived] = useState(false);
  const habits = useHabits(archived);
  const { create } = useHabitMutations();
  const [name, setName] = useState('');
  const [perWeek, setPerWeek] = useState(7);
  const add = () => {
    const v = name.trim();
    if (v) create.mutate(perWeek === 7 ? { name: v, frequency: 'DAILY' } : { name: v, frequency: 'WEEKLY', targetPerWeek: perWeek }, { onSuccess: () => setName('') });
  };
  return (
    <Screen onRefresh={() => void habits.refetch()} refreshing={habits.isRefetching}>
      <Card style={{ gap: 10 }}>
        <Input label="New habit" placeholder="For example: Read 20 pages" value={name} onChangeText={setName} maxLength={100} />
        <Select label="How often" value={perWeek} onChange={setPerWeek} options={OFTEN} />
        <Btn title="Add habit" kind="primary" disabled={!name.trim() || create.isPending} onPress={add} />
        <ErrorNote error={create.error} />
      </Card>
      {habits.isLoading && <Loading />}
      <ErrorNote error={habits.error} retry={() => void habits.refetch()} />
      {habits.data && habits.data.length === 0 ? <Card><Empty title="No habits yet">Add one above and tick it off today to start a streak.</Empty></Card> : null}
      {habits.data?.map((h) => <HabitCard key={h.id} habit={h} />)}
      <Btn title={archived ? 'Hide archived habits' : 'Show archived habits'} kind="ghost" onPress={() => setArchived(!archived)} />
    </Screen>
  );
}

function HabitCard({ habit }: { habit: Habit }) {
  const { update, remove } = useHabitMutations();
  const t = useTheme();
  const target = habit.frequency === 'DAILY' ? 'Every day' : habit.targetPerWeek === 1 ? 'Once a week' : `${habit.targetPerWeek} days a week`;
  const unit = habit.currentStreak === 1 ? habit.streakUnit.slice(0, -1) : habit.streakUnit;
  return (
    <Card style={{ gap: 10, opacity: habit.archived ? 0.7 : 1 }}>
      <Row style={{ justifyContent: 'space-between' }}>
        <Txt kind="h2" style={{ flex: 1 }}>{habit.name}</Txt>
        {habit.archived ? <Tag text="Archived" /> : null}
      </Row>
      <Txt kind="small">{target}. This week: {habit.weekCount}{habit.frequency === 'WEEKLY' ? ` of ${habit.targetPerWeek}` : ''}.</Txt>
      <View style={{ flexDirection: 'row', alignItems: 'baseline', gap: 6 }}>
        <Txt kind="h1" color={t.accent}>{habit.currentStreak}</Txt>
        <Txt>{unit} in a row</Txt>
        <Txt kind="small">(best {habit.bestStreak})</Txt>
      </View>
      <HabitWeek habit={habit} />
      <Row>
        <Btn title={habit.archived ? 'Restore' : 'Archive'} style={{ flex: 1 }} onPress={() => update.mutate({ id: habit.id, archived: !habit.archived })} />
        <Btn title="Delete" kind="danger" style={{ flex: 1 }} accessibilityLabel={`Delete habit ${habit.name}`}
          onPress={() => confirm('Delete habit', `Delete "${habit.name}" and its history?`, 'Delete', () => remove.mutate(habit.id))} />
      </Row>
    </Card>
  );
}
