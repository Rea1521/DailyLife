import { useState, type FormEvent } from 'react';
import { useResponsibilities, useResponsibilityMutations } from '../api/hooks';
import type { Responsibility, ResponsibilityCategory, ResponsibilityInput } from '../api/types';
import { useEditors } from '../components/editors';
import { RepeatPicker } from '../components/RepeatPicker';
import { Empty, ErrorNote, Field, FormError, Sheet, Spinner, useToast } from '../components/ui';
import { formatDay, formatWhen, toDateInput } from '../lib/dates';
import { describeRrule } from '../lib/rrule';

const CATEGORIES: Record<ResponsibilityCategory, string> = {
  HOUSING: 'Housing', UTILITIES: 'Utilities', TRANSPORT: 'Transport', INSURANCE: 'Insurance', HEALTH: 'Health',
  SUBSCRIPTION: 'Subscription', OTHER: 'Other',
};
const money = new Intl.NumberFormat('en-ZA', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

/** Life Responsibilities Tracker: rent, electricity, renewals. Each one is also a task with reminders. */
export function Responsibilities() {
  const list = useResponsibilities();
  const [editing, setEditing] = useState<Responsibility | 'new' | null>(null);
  const items = list.data ?? [];
  const scheduled = items.filter((r) => r.nextDueAt);
  const finished = items.filter((r) => !r.nextDueAt);

  return (
    <div className="flex max-w-[900px] flex-col gap-5">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="h-display m-0 text-[32px] font-bold">Bills and renewals</h1>
          <p className="mt-1 mb-0 max-w-xl text-sm text-muted">The things that must not be forgotten: rent, electricity, licences, insurance. Each one also shows in Tasks and on your dashboard when it is due.</p>
        </div>
        <button type="button" className="btn btn-primary text-[15px]" onClick={() => setEditing('new')}>+ Add</button>
      </header>

      {list.isLoading && <Spinner />}
      {list.error && <ErrorNote error={list.error} retry={() => void list.refetch()} />}
      {list.data && items.length === 0 && <div className="card"><Empty title="Nothing tracked yet">Add your first bill or renewal, with how often it comes round.</Empty></div>}

      {scheduled.length > 0 && (
        <section className="card px-5 py-2">
          {scheduled.map((r) => <Row key={r.id} item={r} onEdit={() => setEditing(r)} />)}
        </section>
      )}
      {finished.length > 0 && (
        <section>
          <p className="section-label mb-2 text-muted">Done, nothing scheduled</p>
          <div className="card px-5 py-2">{finished.map((r) => <Row key={r.id} item={r} onEdit={() => setEditing(r)} />)}</div>
        </section>
      )}

      {editing && <Editor key={editing === 'new' ? 'new' : editing.id} item={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />}
    </div>
  );
}

function Row({ item, onEdit }: { item: Responsibility; onEdit: () => void }) {
  const { done } = useResponsibilityMutations();
  const editors = useEditors();
  const toast = useToast();
  const markDone = () => done.mutate(item.id, {
    onSuccess: (r) => toast.show(r.nextDueAt ? `Done. Next: ${formatWhen(r.nextDueAt)}` : 'Done'),
    onError: (e) => toast.show(e.message, { tone: 'warn' }),
  });
  return (
    <div className="border-b border-line-soft py-3 last:border-b-0">
      <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
        <div className="min-w-0 flex-[1_1_240px]">
          <p className="m-0 text-[15px] font-semibold break-words">
            {item.name} <span className="chip ml-1 font-medium">{CATEGORIES[item.category]}</span>
          </p>
          <p className="m-0 mt-0.5 text-[13px] text-muted">
            {item.amount != null && <>{money.format(item.amount)} · </>}
            {item.nextDueAt ? describeRrule(item.rrule) : 'Set a new due date to schedule it again'}
            {item.lastDoneAt && <> · last done {formatDay(new Date(item.lastDoneAt))}</>}
          </p>
        </div>
        {item.nextDueAt && (
          <span className={`text-sm whitespace-nowrap ${item.overdue ? 'font-semibold text-warn' : 'text-ink'}`}>
            {item.overdue ? 'Overdue: ' : 'Due '}{formatWhen(item.nextDueAt)}
          </span>
        )}
        <div className="flex flex-wrap gap-2">
          {item.nextDueAt && <button type="button" className="btn btn-primary" disabled={done.isPending} onClick={markDone}>Mark done</button>}
          {item.taskId && <button type="button" className="btn" onClick={() => editors.openTask(item.taskId!)}>Reminders</button>}
          <button type="button" className="btn" onClick={onEdit}>Edit</button>
        </div>
      </div>
      {item.history.length > 0 && (
        <details className="mt-2 text-sm">
          <summary className="min-h-8 cursor-pointer text-accent">History ({item.history.length})</summary>
          <ul className="m-0 mt-1 list-none p-0 text-muted">
            {item.history.map((h, i) => (
              <li key={i} className="py-0.5">
                {h.skipped ? 'Skipped' : 'Done'} {formatWhen(h.closedAt)}{h.dueAt && <> (was due {formatDay(new Date(h.dueAt))})</>}
              </li>
            ))}
          </ul>
        </details>
      )}
    </div>
  );
}

function Editor({ item, onClose }: { item?: Responsibility; onClose: () => void }) {
  const { create, update, remove } = useResponsibilityMutations();
  const toast = useToast();
  const [name, setName] = useState(item?.name ?? '');
  const [category, setCategory] = useState<ResponsibilityCategory>(item?.category ?? 'OTHER');
  const [amount, setAmount] = useState(item?.amount != null ? String(item.amount) : '');
  const [due, setDue] = useState(toDateInput(item?.nextDueAt));
  const [rrule, setRrule] = useState<string | undefined>(item ? item.rrule : 'FREQ=MONTHLY');
  const [remind, setRemind] = useState<number | ''>(1);
  const [notes, setNotes] = useState(item?.notes ?? '');
  const [error, setError] = useState<unknown>(null);

  function save(e: FormEvent) {
    e.preventDefault();
    setError(null);
    const body: ResponsibilityInput = { name: name.trim(), category, notes };
    const parsed = amount.trim() === '' ? undefined : Number(amount.replace(',', '.'));
    if (parsed !== undefined && Number.isNaN(parsed)) { setError(new Error('Amount must be a number.')); return; }
    if (parsed !== undefined) body.amount = parsed; else if (item?.amount != null) body.clearAmount = true;
    // Due at 09:00 local time on the chosen day.
    const dueChanged = due !== toDateInput(item?.nextDueAt);
    if (due && (!item || dueChanged)) body.dueAt = new Date(`${due}T09:00`).toISOString();
    if (rrule !== item?.rrule) { if (rrule) body.rrule = rrule; else if (item?.rrule) body.clearRrule = true; }
    const done = { onSuccess: () => { toast.show('Saved'); onClose(); }, onError: setError };
    if (item) update.mutate({ id: item.id, ...body }, done);
    else create.mutate({ ...body, reminderDaysBefore: remind === '' ? undefined : remind }, done);
  }

  const del = () => {
    if (!item || !window.confirm(`Delete "${item.name}"? Its upcoming task and reminders are removed too.`)) return;
    remove.mutate(item.id, { onSuccess: () => { toast.show('Deleted'); onClose(); }, onError: setError });
  };

  const footer = (
    <>
      <button type="submit" form="resp-form" className="btn btn-primary flex-1" disabled={create.isPending || update.isPending}>{item ? 'Save changes' : 'Add'}</button>
      {item && <button type="button" className="btn btn-danger" onClick={del}>Delete</button>}
      <button type="button" className="btn" onClick={onClose}>Cancel</button>
    </>
  );

  return (
    <Sheet title={item ? 'Edit' : 'New bill or renewal'} onClose={onClose} footer={footer}>
      <form id="resp-form" className="flex flex-col gap-4" onSubmit={save} noValidate>
        <FormError error={error} />
        <Field label="Name">{(id) => <input id={id} data-autofocus className="input" maxLength={200} placeholder="For example: Rent" value={name} onChange={(e) => setName(e.target.value)} />}</Field>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Field label="Category">{(id) => (
            <select id={id} className="input" value={category} onChange={(e) => setCategory(e.target.value as ResponsibilityCategory)}>
              {(Object.keys(CATEGORIES) as ResponsibilityCategory[]).map((c) => <option key={c} value={c}>{CATEGORIES[c]}</option>)}
            </select>
          )}</Field>
          <Field label="Amount (optional)">{(id) => <input id={id} className="input" inputMode="decimal" placeholder="0.00" value={amount} onChange={(e) => setAmount(e.target.value)} />}</Field>
        </div>
        <Field label={item && !item.nextDueAt ? 'Next due (schedules it again)' : 'Next due'}>{(id) => <input id={id} type="date" className="input" value={due} onChange={(e) => setDue(e.target.value)} />}</Field>
        <RepeatPicker value={rrule} onChange={setRrule} />
        {!item && (
          <Field label="Remind me">{(id) => (
            <select id={id} className="input" value={remind} onChange={(e) => setRemind(e.target.value === '' ? '' : Number(e.target.value))}>
              <option value="">No reminder</option><option value={0}>On the day</option><option value={1}>1 day before</option>
              <option value={3}>3 days before</option><option value={7}>7 days before</option>
            </select>
          )}</Field>
        )}
        <Field label="Notes">{(id) => <textarea id={id} className="input" rows={3} maxLength={1000} placeholder="Account number, where to pay, what to bring" value={notes} onChange={(e) => setNotes(e.target.value)} />}</Field>
        {item && <p className="m-0 text-sm text-muted">Reminders are managed from the "Reminders" button on the list.</p>}
      </form>
    </Sheet>
  );
}
