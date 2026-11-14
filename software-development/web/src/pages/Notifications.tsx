import { useState } from 'react';
import { useNotificationMutations, useNotifications } from '../api/hooks';
import type { AppNotification } from '../api/types';
import { useEditors } from '../components/editors';
import { Empty, ErrorNote, Spinner } from '../components/ui';
import { formatWhen } from '../lib/dates';

/** W-09 notification inbox. */
export function Notifications() {
  const [unreadOnly, setUnreadOnly] = useState(false);
  const list = useNotifications(unreadOnly);
  const { read, readAll } = useNotificationMutations();
  const editors = useEditors();
  const items = list.data?.items ?? [];

  function open(n: AppNotification) {
    if (!n.read) read.mutate(n.id);
    if (n.linkType === 'TASK' && n.linkId) editors.openTask(n.linkId);
    if (n.linkType === 'EVENT' && n.linkId) editors.openEvent(n.linkId);
  }

  return (
    <div className="flex flex-col gap-5">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="h-display m-0 text-[32px] font-bold">Notifications</h1>
        <div className="flex flex-wrap items-center gap-3">
          <div role="group" aria-label="Show" className="flex overflow-hidden rounded-[10px] border border-line-strong bg-surface">
            {[{ label: 'All', value: false }, { label: 'Unread', value: true }].map((o) => (
              <button key={o.label} type="button" aria-pressed={unreadOnly === o.value} onClick={() => setUnreadOnly(o.value)}
                className={`min-h-11 cursor-pointer border-0 px-4 text-sm ${unreadOnly === o.value ? 'bg-ink font-semibold text-surface' : 'bg-transparent font-medium text-ink'}`}>{o.label}</button>
            ))}
          </div>
          <button type="button" className="btn" disabled={readAll.isPending || items.every((n) => n.read)} onClick={() => readAll.mutate()}>Mark all read</button>
        </div>
      </header>

      <section className="card px-5 py-2">
        {list.isLoading && <Spinner />}
        {list.error && <div className="py-3"><ErrorNote error={list.error} retry={() => void list.refetch()} /></div>}
        {list.data && items.length === 0 && (
          <Empty title={unreadOnly ? 'Nothing unread' : 'No notifications yet'}>Reminders you set on tasks and events show up here when they are due.</Empty>
        )}
        <ul className="m-0 list-none p-0">
          {items.map((n) => (
            <li key={n.id} className="flex items-center gap-3 border-b border-line-soft py-1 last:border-b-0">
              <span className={`h-2.5 w-2.5 flex-none rounded-full ${n.read ? 'bg-transparent' : 'bg-primary'}`} aria-hidden="true" />
              <button type="button" onClick={() => open(n)}
                className="min-h-14 min-w-0 flex-1 cursor-pointer border-0 bg-transparent p-0 text-left text-ink">
                <span className={`block text-[15px] ${n.read ? '' : 'font-semibold'}`}>{n.title}{!n.read && <span className="sr-only"> (unread)</span>}</span>
                {n.body && <span className="block text-[13px] text-muted">{n.body}</span>}
              </button>
              <span className="text-[13px] whitespace-nowrap text-muted">{formatWhen(n.createdAt)}</span>
              {!n.read && <button type="button" className="btn btn-ghost px-2" onClick={() => read.mutate(n.id)}>Mark read</button>}
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
