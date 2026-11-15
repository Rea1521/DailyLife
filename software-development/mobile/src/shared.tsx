import { useState } from 'react';
import { Pressable, Text, View } from 'react-native';
import { useHabitMutations, useReminderMutations, useReminders } from './api/hooks';
import type { Habit } from './api/types';
import { formatWhen, offsetLabel } from './lib/dates';
import { describeRrule, presetOf, presetRule, type Preset } from './lib/rrule';
import { useTheme } from './theme';
import { Btn, ErrorNote, Row, Select, Txt, useToast } from './ui';

export const REMINDER_OFFSETS = [0, 10, 30, 60, 120, 1440];

/** Repeat presets; a custom rule made on the web is kept and shown as it is. */
export function RepeatSelect({ value, onChange }: { value: string | undefined; onChange: (rule: string | undefined) => void }) {
  const preset = presetOf(value);
  const options: { value: Preset; label: string }[] = [
    { value: 'NONE', label: 'Does not repeat' }, { value: 'DAILY', label: 'Every day' },
    { value: 'WEEKDAYS', label: 'Every weekday (Mon to Fri)' }, { value: 'WEEKLY', label: 'Every week' },
    { value: 'MONTHLY', label: 'Every month' },
  ];
  if (preset === 'CUSTOM') options.push({ value: 'CUSTOM', label: describeRrule(value) });
  return (
    <Select label="Repeat" value={preset} options={options}
      onChange={(p) => { if (p !== 'CUSTOM') onChange(p === 'NONE' ? undefined : presetRule(p)); }} />
  );
}

/** Pending reminders of one task or event, with add and remove. */
export function Reminders({ taskId, eventId, defaultOffset }: { taskId?: string; eventId?: string; defaultOffset?: number }) {
  const list = useReminders({ taskId, eventId });
  const { create, remove } = useReminderMutations();
  const [offset, setOffset] = useState(defaultOffset ?? 30);
  const offsets = REMINDER_OFFSETS.includes(offset) ? REMINDER_OFFSETS : [...REMINDER_OFFSETS, offset].sort((a, b) => a - b);
  return (
    <View style={{ gap: 8 }}>
      <Txt kind="h2">Reminders</Txt>
      {list.data && list.data.length === 0 ? <Txt kind="small">No reminders set.</Txt> : null}
      {list.data?.map((r) => (
        <Row key={r.id} style={{ justifyContent: 'space-between' }}>
          <Txt style={{ flex: 1 }}>{r.offsetMinutes != null ? offsetLabel(r.offsetMinutes) : 'At a set time'} <Txt kind="small">({formatWhen(r.remindAt)})</Txt></Txt>
          <Btn title="Remove" kind="ghost" onPress={() => remove.mutate(r.id)} accessibilityLabel={`Remove reminder ${formatWhen(r.remindAt)}`} />
        </Row>
      ))}
      <Select label="When to remind" value={offset} onChange={setOffset} options={offsets.map((m) => ({ value: m, label: offsetLabel(m) }))} />
      <Btn title="Add reminder" disabled={create.isPending} onPress={() => create.mutate({ taskId, eventId, offsetMinutes: offset })} />
      <ErrorNote error={create.error} />
    </View>
  );
}

const DAY = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];

/** The last seven days of a habit as check-in buttons. */
export function HabitWeek({ habit }: { habit: Habit }) {
  const { check } = useHabitMutations();
  const t = useTheme();
  const toast = useToast();
  const done = new Set(habit.recentDates);
  const base = new Date(`${habit.today}T12:00:00Z`);
  const days = Array.from({ length: 7 }, (_, i) => {
    const d = new Date(base.getTime() - (6 - i) * 86_400_000);
    return { date: d.toISOString().slice(0, 10), label: DAY[d.getUTCDay()], num: d.getUTCDate() };
  });
  return (
    <View style={{ flexDirection: 'row', gap: 6 }}>
      {days.map((d) => {
        const on = done.has(d.date);
        const today = d.date === habit.today;
        return (
          <Pressable key={d.date} accessibilityRole="button" accessibilityState={{ selected: on }} disabled={check.isPending || habit.archived}
            accessibilityLabel={`${habit.name}, ${d.label} ${d.num}${today ? ', today' : ''}: ${on ? 'done' : 'not done'}`}
            onPress={() => check.mutate({ id: habit.id, date: d.date, done: !on }, { onError: (e) => toast.show(e.message) })}
            style={{
              flex: 1, height: 52, borderRadius: 10, borderWidth: 1, alignItems: 'center', justifyContent: 'center',
              backgroundColor: on ? t.primary : t.surface, borderColor: on ? t.primary : today ? t.accent : t.lineStrong,
            }}>
            <Text style={{ fontSize: 11, color: on ? t.onPrimary : t.muted, fontWeight: on ? '600' : '400' }}>{d.label}</Text>
            <Text style={{ fontSize: 14, color: on ? t.onPrimary : t.ink, fontWeight: on ? '600' : '400' }}>{d.num}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}
