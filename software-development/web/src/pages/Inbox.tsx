import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { useInbox, useInboxMutations } from '../api/hooks';
import type { InboxItem } from '../api/types';
import { useEditors } from '../components/editors';
import { Empty, ErrorNote, FormError, Spinner, useToast } from '../components/ui';
import { formatWhen } from '../lib/dates';

/** Life Inbox: capture a thought in one line now, decide later what it is. */
export function Inbox() {
  const inbox = useInbox();
  const { capture, convert, remove } = useInboxMutations();
  const editors = useEditors();
  const navigate = useNavigate();
  const toast = useToast();
  const [text, setText] = useState('');

  function add(e: FormEvent) {
    e.preventDefault();
    const t = text.trim();
    if (t) capture.mutate(t, { onSuccess: () => setText('') });
  }

  function turnInto(item: InboxItem, type: 'TASK' | 'EVENT' | 'NOTE') {
    const body: Parameters<typeof convert.mutate>[0] = { id: item.id, type };
    if (type === 'EVENT') {
      const start = new Date(); start.setMinutes(0, 0, 0); start.setHours(start.getHours() + 1);
      body.startAt = start.toISOString();
      body.endAt = new Date(start.getTime() + 3_600_000).toISOString();
    }
    convert.mutate(body, {
      onSuccess: (done) => {
        if (!done.convertedId) return;
        // Open what was created so the details (date, repeat, reminder) can be filled in straight away.
        if (type === 'TASK') { toast.show('Saved as a task'); editors.openTask(done.convertedId); }
        if (type === 'EVENT') { toast.show('Saved as an event. Set the right time.'); editors.openEvent(done.convertedId); }
        if (type === 'NOTE') { toast.show('Saved as a note'); navigate(`/notes?note=${done.convertedId}`); }
      },
      onError: (err) => toast.show(err.message, { tone: 'warn' }),
    });
  }

  return (
    <div className="flex max-w-[820px] flex-col gap-5">
      <header>
        <h1 className="h-display m-0 text-[32px] font-bold">Inbox</h1>
        <p className="mt-1 mb-0 text-sm text-muted">Write it down the moment you think of it. Sort it into a task, an event or a note when you have time.</p>
      </header>

      <form onSubmit={add} className="card flex gap-2 p-4">
        <input className="input" aria-label="Capture a thought" placeholder="What is on your mind?" maxLength={1000} autoFocus
          value={text} onChange={(e) => setText(e.target.value)} />
        <button type="submit" className="btn btn-primary" disabled={capture.isPending || !text.trim()}>Capture</button>
      </form>
      <FormError error={capture.error} />

      <section className="card px-5 py-2">
        {inbox.isLoading && <Spinner />}
        {inbox.error && <div className="py-3"><ErrorNote error={inbox.error} retry={() => void inbox.refetch()} /></div>}
        {inbox.data && inbox.data.length === 0 && <Empty title="Inbox is empty">Everything you captured has been sorted.</Empty>}
        <ul className="m-0 list-none p-0">
          {inbox.data?.map((item) => (
            <li key={item.id} className="flex flex-wrap items-center gap-x-4 gap-y-2 border-b border-line-soft py-3 last:border-b-0">
              <div className="min-w-0 flex-[1_1_260px]">
                <p className="m-0 text-[15px] break-words">{item.text}</p>
                <p className="m-0 mt-0.5 text-[13px] text-muted">Captured {formatWhen(item.createdAt)}</p>
              </div>
              <div className="flex flex-wrap gap-2" role="group" aria-label={`Sort "${item.text}"`}>
                <button type="button" className="btn" disabled={convert.isPending} onClick={() => turnInto(item, 'TASK')}>Task</button>
                <button type="button" className="btn" disabled={convert.isPending} onClick={() => turnInto(item, 'EVENT')}>Event</button>
                <button type="button" className="btn" disabled={convert.isPending} onClick={() => turnInto(item, 'NOTE')}>Note</button>
                <button type="button" className="btn btn-danger" aria-label={`Delete "${item.text}"`} onClick={() => remove.mutate(item.id)}>Delete</button>
              </div>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
