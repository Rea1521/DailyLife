import { useEffect, useState } from 'react';
import { useAcceptPlan, useDayPlan } from '../api/hooks';
import { formatTime } from '../lib/dates';
import { ErrorNote, FormError, Sheet, Spinner, useToast } from './ui';

/**
 * Smart Daily Planner: shows a suggested time for each of today's and overdue tasks, fitted around the
 * day's events. Nothing changes until "Add to my calendar" is pressed.
 */
export function PlanMyDay({ onClose }: { onClose: () => void }) {
  const plan = useDayPlan(true);
  const accept = useAcceptPlan();
  const toast = useToast();
  const [chosen, setChosen] = useState<Set<string>>(new Set());
  const blocks = plan.data?.blocks ?? [];

  useEffect(() => { if (plan.data) setChosen(new Set(plan.data.blocks.map((b) => b.taskId))); }, [plan.data]);

  const toggle = (id: string) => setChosen((c) => { const n = new Set(c); if (n.has(id)) n.delete(id); else n.add(id); return n; });
  const save = () => accept.mutate(
    blocks.filter((b) => chosen.has(b.taskId)).map((b) => ({ taskId: b.taskId, startAt: b.startAt, endAt: b.endAt })),
    { onSuccess: (events) => { toast.show(`${events.length} time block${events.length === 1 ? '' : 's'} added to your calendar`); onClose(); } });

  const footer = (
    <>
      <button type="button" className="btn btn-primary flex-1" disabled={chosen.size === 0 || accept.isPending} onClick={save}>
        Add to my calendar{chosen.size > 0 ? ` (${chosen.size})` : ''}
      </button>
      <button type="button" className="btn" onClick={onClose}>Cancel</button>
    </>
  );

  return (
    <Sheet title="Plan my day" onClose={onClose} footer={footer} wide>
      {plan.isLoading && <Spinner label="Working out your day" />}
      {plan.error && <ErrorNote error={plan.error} retry={() => void plan.refetch()} />}
      <FormError error={accept.error} />
      {plan.data && (
        <div className="flex flex-col gap-5">
          <p className="m-0 text-sm text-muted">
            Today's and overdue tasks, placed in your free time between {formatTime(plan.data.windowStart)} and {formatTime(plan.data.windowEnd)},
            most important first. Tasks without a set length count as 30 minutes. Untick anything you do not want blocked.
          </p>

          {blocks.length === 0 && plan.data.unscheduled.length === 0 && (
            <p className="m-0 rounded-[10px] border border-line p-4 text-sm">Nothing to plan: no open tasks are due today or overdue, or their time is already blocked.</p>
          )}

          {blocks.length > 0 && (
            <ul className="m-0 list-none p-0">
              {blocks.map((b) => (
                <li key={b.taskId} className="border-b border-line-soft last:border-b-0">
                  <label className="flex min-h-14 cursor-pointer items-center gap-3 py-2">
                    <input type="checkbox" className="h-5 w-5 flex-none" checked={chosen.has(b.taskId)} onChange={() => toggle(b.taskId)} />
                    <span className="w-28 flex-none text-sm font-semibold text-accent">{formatTime(b.startAt)} - {formatTime(b.endAt)}</span>
                    <span className="min-w-0 flex-1">
                      <span className="block text-[15px] break-words">{b.title}</span>
                      <span className="block text-[13px] text-muted">
                        {b.priority === 'HIGH' ? 'High priority' : b.priority === 'LOW' ? 'Low priority' : 'Medium priority'}
                        {b.overdue ? ' · overdue' : b.dueAt ? ` · due ${formatTime(b.dueAt)}` : ''}
                      </span>
                      {b.late && <span className="block text-[13px] font-medium text-warn">Cannot be finished before it is due today.</span>}
                    </span>
                  </label>
                </li>
              ))}
            </ul>
          )}

          {plan.data.unscheduled.length > 0 && (
            <section className="rounded-[10px] border border-warn-line bg-warn-soft p-4 text-sm text-warn">
              <p className="m-0 font-semibold">No room today for:</p>
              <ul className="m-0 mt-1 pl-5">
                {plan.data.unscheduled.map((u) => <li key={u.taskId}>{u.title} ({u.minutes} min)</li>)}
              </ul>
            </section>
          )}
        </div>
      )}
    </Sheet>
  );
}
