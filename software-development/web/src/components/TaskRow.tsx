import { ApiError } from '../api/client';
import { useTaskMutations } from '../api/hooks';
import type { Category, Task } from '../api/types';
import { formatWhen } from '../lib/dates';
import { useEditors } from './editors';
import { useToast } from './ui';

const PRIORITY_LABEL = { HIGH: 'High', MEDIUM: 'Medium', LOW: 'Low' } as const;

/** One task line: checkbox to complete or reopen, the rest opens the editor. */
export function TaskRow({ task, category, showPriority }: { task: Task; category?: Category; showPriority?: boolean }) {
  const { complete, reopen } = useTaskMutations();
  const editors = useEditors();
  const toast = useToast();
  const done = task.status === 'COMPLETED';
  const closed = done || task.status === 'CANCELLED';

  async function toggle(force = false) {
    try {
      if (done) { await reopen.mutateAsync(task.id); return; }
      const res = await complete.mutateAsync({ id: task.id, force });
      toast.show(res.nextOccurrence?.dueAt ? `Done. Next: ${formatWhen(res.nextOccurrence.dueAt)}` : 'Task completed',
        res.nextOccurrence ? undefined : { undo: () => reopen.mutate(task.id) });
    } catch (e) {
      if (e instanceof ApiError && e.code === 'SUBTASKS_IN_PROGRESS' && window.confirm(e.message)) await toggle(true);
      else toast.show(e instanceof Error ? e.message : 'Could not update the task.', { tone: 'warn' });
    }
  }

  return (
    <div className="flex min-h-14 items-center gap-3 border-b border-line-soft">
      <input type="checkbox" className="h-5 w-5 flex-none" checked={done} disabled={task.status === 'CANCELLED'}
        aria-label={done ? `Reopen "${task.title}"` : `Mark "${task.title}" done`} onChange={() => void toggle()} />
      <button type="button" onClick={() => editors.openTask(task.id)}
        className="flex min-h-11 min-w-0 flex-1 cursor-pointer flex-wrap items-center gap-x-3 gap-y-1 border-0 bg-transparent p-0 text-left text-[15px] text-ink">
        <span className={`min-w-0 flex-[1_1_160px] ${closed ? 'text-muted line-through' : ''}`}>
          {task.title}
          {task.rrule && <span className="ml-2 text-xs text-muted" title="Repeats">(repeats)</span>}
        </span>
        {showPriority && task.priority === 'HIGH' && !closed && <span className="chip bg-warn-soft text-warn">{PRIORITY_LABEL.HIGH}</span>}
        {category && <span className="chip">{category.name}</span>}
        {task.dueAt && (
          <span className={`w-32 text-right text-[13px] whitespace-nowrap ${task.overdue ? 'font-medium text-warn' : 'text-muted'}`}>
            {formatWhen(task.dueAt)}
          </span>
        )}
      </button>
    </div>
  );
}
