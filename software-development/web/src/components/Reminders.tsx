import { useState } from 'react';
import { useReminderMutations, useReminders } from '../api/hooks';
import { formatWhen, offsetLabel } from '../lib/dates';
import { FormError } from './ui';

export const REMINDER_OFFSETS = [0, 10, 30, 60, 120, 1440];

/** FR-REM-01: pending reminders of one task or event, with add and remove. */
export function Reminders({ taskId, eventId, defaultOffset }: { taskId?: string; eventId?: string; defaultOffset?: number }) {
  const list = useReminders({ taskId, eventId });
  const { create, remove } = useReminderMutations();
  const [offset, setOffset] = useState(defaultOffset ?? 30);
  const options = REMINDER_OFFSETS.includes(offset) ? REMINDER_OFFSETS : [...REMINDER_OFFSETS, offset].sort((a, b) => a - b);

  return (
    <section>
      <h3 className="m-0 mb-2 text-sm font-semibold">Reminders</h3>
      {list.data && list.data.length === 0 && <p className="m-0 mb-2 text-sm text-muted">No reminders set.</p>}
      <ul className="m-0 mb-2 list-none p-0">
        {list.data?.map((r) => (
          <li key={r.id} className="flex min-h-11 items-center justify-between gap-3 text-sm">
            <span>
              {r.offsetMinutes != null ? offsetLabel(r.offsetMinutes) : 'At a set time'}
              <span className="text-muted"> ({formatWhen(r.remindAt)})</span>
            </span>
            <button type="button" className="btn btn-ghost px-2" onClick={() => remove.mutate(r.id)}
              aria-label={`Remove reminder ${formatWhen(r.remindAt)}`}>Remove</button>
          </li>
        ))}
      </ul>
      <div className="flex flex-wrap items-center gap-2">
        <select aria-label="When to remind" className="input w-48" value={offset} onChange={(e) => setOffset(Number(e.target.value))}>
          {options.map((m) => <option key={m} value={m}>{offsetLabel(m)}</option>)}
        </select>
        <button type="button" className="btn" disabled={create.isPending}
          onClick={() => create.mutate({ taskId, eventId, offsetMinutes: offset })}>Add reminder</button>
      </div>
      <div className="mt-2"><FormError error={create.error} /></div>
    </section>
  );
}
