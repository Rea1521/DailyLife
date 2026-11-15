import { useEffect, useState } from 'react';
import { View } from 'react-native';
import { useResponsibilities, useResponsibilityMutations } from '../api/hooks';
import type { Responsibility, ResponsibilityCategory, ResponsibilityInput } from '../api/types';
import { formatDay, formatWhen, sameDay } from '../lib/dates';
import { describeRrule } from '../lib/rrule';
import { useNav, type ScreenProps } from '../nav';
import { RepeatSelect } from '../shared';
import { useTheme } from '../theme';
import { Btn, Card, confirm, DateField, Empty, ErrorNote, Input, Loading, Row, Screen, Select, Tag, Txt, useToast } from '../ui';

const CATEGORIES: Record<ResponsibilityCategory, string> = {
  HOUSING: 'Housing', UTILITIES: 'Utilities', TRANSPORT: 'Transport', INSURANCE: 'Insurance', HEALTH: 'Health',
  SUBSCRIPTION: 'Subscription', OTHER: 'Other',
};

export function Bills() {
  const list = useResponsibilities();
  const nav = useNav();
  const items = list.data ?? [];
  return (
    <Screen onRefresh={() => void list.refetch()} refreshing={list.isRefetching}>
      <Txt kind="small">Rent, electricity, licences, insurance. Each one also shows in Tasks and on your dashboard when it is due.</Txt>
      <Btn title="+ Add a bill or renewal" kind="primary" onPress={() => nav.navigate('BillEditor')} />
      {list.isLoading && <Loading />}
      <ErrorNote error={list.error} retry={() => void list.refetch()} />
      {list.data && items.length === 0 ? <Card><Empty title="Nothing tracked yet">Add your first bill or renewal, with how often it comes round.</Empty></Card> : null}
      {items.map((r) => <BillCard key={r.id} item={r} />)}
    </Screen>
  );
}

function BillCard({ item }: { item: Responsibility }) {
  const { done } = useResponsibilityMutations();
  const nav = useNav();
  const t = useTheme();
  const toast = useToast();
  const [history, setHistory] = useState(false);
  const markDone = () => done.mutate(item.id, {
    onSuccess: (r) => toast.show(r.nextDueAt ? `Done. Next: ${formatWhen(r.nextDueAt)}` : 'Done'), onError: (e) => toast.show(e.message),
  });
  return (
    <Card style={{ gap: 8 }}>
      <Row style={{ justifyContent: 'space-between' }}>
        <Txt kind="h2" style={{ flex: 1 }}>{item.name}</Txt>
        <Tag text={CATEGORIES[item.category]} />
      </Row>
      <Txt kind="small">
        {item.amount != null ? `${item.amount.toFixed(2)} · ` : ''}{item.nextDueAt ? describeRrule(item.rrule) : 'Done. Edit it to set a new due date.'}
        {item.lastDoneAt ? ` · last done ${formatDay(new Date(item.lastDoneAt))}` : ''}
      </Txt>
      {item.nextDueAt ? (
        <Txt color={item.overdue ? t.warn : undefined} style={item.overdue ? { fontWeight: '600' } : undefined}>
          {item.overdue ? 'Overdue: ' : 'Due '}{formatWhen(item.nextDueAt)}
        </Txt>
      ) : null}
      <Row style={{ flexWrap: 'wrap' }}>
        {item.nextDueAt ? <Btn title="Mark done" kind="primary" disabled={done.isPending} onPress={markDone} accessibilityLabel={`Mark ${item.name} done`} /> : null}
        {item.taskId ? <Btn title="Reminders" onPress={() => nav.navigate('TaskEditor', { id: item.taskId })} /> : null}
        <Btn title="Edit" onPress={() => nav.navigate('BillEditor', { id: item.id })} accessibilityLabel={`Edit ${item.name}`} />
        {item.history.length > 0 ? <Btn title={history ? 'Hide history' : `History (${item.history.length})`} kind="ghost" onPress={() => setHistory(!history)} /> : null}
      </Row>
      {history ? (
        <View style={{ gap: 2 }}>
          {item.history.map((h, i) => (
            <Txt key={i} kind="small">{h.skipped ? 'Skipped' : 'Done'} {formatWhen(h.closedAt)}{h.dueAt ? ` (was due ${formatDay(new Date(h.dueAt))})` : ''}</Txt>
          ))}
        </View>
      ) : null}
    </Card>
  );
}

export function BillEditor({ navigation, route }: ScreenProps<'BillEditor'>) {
  const id = route.params?.id;
  const list = useResponsibilities();
  const item = list.data?.find((r) => r.id === id);
  const { create, update, remove } = useResponsibilityMutations();
  const toast = useToast();
  const [name, setName] = useState('');
  const [category, setCategory] = useState<ResponsibilityCategory>('OTHER');
  const [amount, setAmount] = useState('');
  const [due, setDue] = useState<Date | null>(null);
  const [rrule, setRrule] = useState<string | undefined>(id ? undefined : 'FREQ=MONTHLY');
  const [remind, setRemind] = useState(1);
  const [notes, setNotes] = useState('');
  const [error, setError] = useState<unknown>(null);

  useEffect(() => {
    if (!item) return;
    setName(item.name); setCategory(item.category); setAmount(item.amount != null ? String(item.amount) : '');
    setDue(item.nextDueAt ? new Date(item.nextDueAt) : null); setRrule(item.rrule); setNotes(item.notes ?? '');
  }, [item?.id]); // eslint-disable-line react-hooks/exhaustive-deps
  useEffect(() => { navigation.setOptions({ title: id ? 'Edit' : 'New bill or renewal' }); }, [navigation, id]);

  function save() {
    setError(null);
    if (!name.trim()) return setError(new Error('Name is required.'));
    if (!id && !due) return setError(new Error('Say when it is next due.'));
    const body: ResponsibilityInput = { name: name.trim(), category, notes };
    const parsed = amount.trim() === '' ? undefined : Number(amount.replace(',', '.'));
    if (parsed !== undefined && Number.isNaN(parsed)) return setError(new Error('Amount must be a number.'));
    if (parsed !== undefined) body.amount = parsed; else if (item?.amount != null) body.clearAmount = true;
    const oldDue = item?.nextDueAt ? new Date(item.nextDueAt) : null;
    if (due && (!oldDue || !sameDay(due, oldDue))) {
      const at = new Date(due); at.setHours(9, 0, 0, 0);   // due at 09:00 on the chosen day
      body.dueAt = at.toISOString();
    }
    if (rrule !== item?.rrule) { if (rrule) body.rrule = rrule; else if (item?.rrule) body.clearRrule = true; }
    const done = { onSuccess: () => { toast.show('Saved'); navigation.goBack(); }, onError: setError };
    if (item) update.mutate({ id: item.id, ...body }, done);
    else create.mutate({ ...body, reminderDaysBefore: remind < 0 ? undefined : remind }, done);
  }

  if (id && list.isLoading) return <Screen><Loading /></Screen>;

  return (
    <Screen>
      <ErrorNote error={error} />
      <Card style={{ gap: 14 }}>
        <Input label="Name" placeholder="For example: Rent" value={name} onChangeText={setName} maxLength={200} autoFocus={!id} />
        <Select label="Category" value={category} onChange={setCategory}
          options={(Object.keys(CATEGORIES) as ResponsibilityCategory[]).map((c) => ({ value: c, label: CATEGORIES[c] }))} />
        <Input label="Amount (optional)" value={amount} onChangeText={setAmount} keyboardType="decimal-pad" placeholder="0.00" />
        <DateField label="Next due" mode="date" value={due} onChange={setDue} />
        <RepeatSelect value={rrule} onChange={setRrule} />
        {!id ? (
          <Select label="Remind me" value={remind} onChange={setRemind}
            options={[{ value: -1, label: 'No reminder' }, { value: 0, label: 'On the day' }, { value: 1, label: '1 day before' }, { value: 3, label: '3 days before' }, { value: 7, label: '7 days before' }]} />
        ) : <Txt kind="small">Reminders are managed from the "Reminders" button on the list.</Txt>}
        <Input label="Notes" value={notes} onChangeText={setNotes} multiline maxLength={1000} placeholder="Account number, where to pay, what to bring" />
        <Btn title={id ? 'Save changes' : 'Add'} kind="primary" disabled={create.isPending || update.isPending} onPress={save} />
        {item ? (
          <Btn title="Delete" kind="danger"
            onPress={() => confirm('Delete', `Delete "${item.name}"? Its upcoming task and reminders are removed too.`, 'Delete',
              () => remove.mutate(item.id, { onSuccess: () => { toast.show('Deleted'); navigation.goBack(); }, onError: setError }))} />
        ) : null}
      </Card>
    </Screen>
  );
}
