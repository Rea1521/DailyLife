import { Pressable, View } from 'react-native';
import { ApiError } from './api/client';
import { useTaskMutations } from './api/hooks';
import type { Category, Task } from './api/types';
import { formatWhen } from './lib/dates';
import { useNav } from './nav';
import { useTheme } from './theme';
import { Check, confirm, Tag, Txt, useToast } from './ui';

/** One task line: the box completes or reopens it, the rest opens the editor. */
export function TaskRow({ task, category }: { task: Task; category?: Category }) {
  const { complete, reopen } = useTaskMutations();
  const nav = useNav();
  const t = useTheme();
  const toast = useToast();
  const done = task.status === 'COMPLETED';
  const closed = done || task.status === 'CANCELLED';

  async function toggle(force = false) {
    try {
      if (done) { await reopen.mutateAsync(task.id); return; }
      const res = await complete.mutateAsync({ id: task.id, force });
      toast.show(res.nextOccurrence?.dueAt ? `Done. Next: ${formatWhen(res.nextOccurrence.dueAt)}` : 'Task completed');
    } catch (e) {
      if (e instanceof ApiError && e.code === 'SUBTASKS_IN_PROGRESS') confirm('Subtasks still open', e.message, 'Complete anyway', () => void toggle(true));
      else toast.show(e instanceof Error ? e.message : 'Could not update the task.');
    }
  }

  return (
    <View style={{ flexDirection: 'row', alignItems: 'center', minHeight: 56, borderBottomWidth: 1, borderBottomColor: t.lineSoft }}>
      <Check checked={done} disabled={task.status === 'CANCELLED'} onPress={() => void toggle()}
        label={done ? `Reopen ${task.title}` : `Mark ${task.title} done`} />
      <Pressable accessibilityRole="button" accessibilityLabel={`Open ${task.title}`} onPress={() => nav.navigate('TaskEditor', { id: task.id })}
        style={{ flex: 1, minHeight: 48, justifyContent: 'center', paddingVertical: 6 }}>
        <Txt style={closed ? { color: t.muted, textDecorationLine: 'line-through' } : undefined}>{task.title}</Txt>
        <View style={{ flexDirection: 'row', flexWrap: 'wrap', alignItems: 'center', gap: 8, marginTop: 2 }}>
          {task.dueAt ? <Txt kind="small" color={task.overdue ? t.warn : t.muted}>{formatWhen(task.dueAt)}</Txt> : null}
          {task.rrule ? <Txt kind="small">repeats</Txt> : null}
          {category ? <Tag text={category.name} /> : null}
          {task.priority === 'HIGH' && !closed ? <Tag text="High" warn /> : null}
        </View>
      </Pressable>
    </View>
  );
}
