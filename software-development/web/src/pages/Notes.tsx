import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useNoteMutations, useNotes } from '../api/hooks';
import type { Note } from '../api/types';
import { Markdown } from '../components/Markdown';
import { Empty, ErrorNote, FormError, Spinner, useToast } from '../components/ui';
import { formatWhen } from '../lib/dates';

/** W-08 notes: searchable list with pinned notes first, and a Markdown editor with preview. */
export function Notes() {
  const [params, setParams] = useSearchParams();
  const selectedId = params.get('note');
  const [search, setSearch] = useState('');
  const [q, setQ] = useState('');
  useEffect(() => { const t = setTimeout(() => setQ(search.trim()), 300); return () => clearTimeout(t); }, [search]);

  const notes = useNotes(q);
  const { create } = useNoteMutations();
  const toast = useToast();
  const items = [...(notes.data?.items ?? [])].sort((a, b) => Number(b.pinned) - Number(a.pinned) || b.updatedAt.localeCompare(a.updatedAt));
  const selected = items.find((n) => n.id === selectedId);
  const select = (id: string | null) => setParams(id ? { note: id } : {}, { replace: true });

  const add = () => create.mutate({ title: 'Untitled note', content: '' }, {
    onSuccess: (n) => select(n.id),
    onError: (e) => toast.show(e.message, { tone: 'warn' }),
  });

  return (
    <div className="flex flex-col gap-5">
      <header className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="h-display m-0 text-[32px] font-bold">Notes</h1>
        <div className="flex flex-wrap items-center gap-3">
          <input type="search" aria-label="Search notes" placeholder="Search notes" className="input w-60 max-w-full"
            value={search} onChange={(e) => setSearch(e.target.value)} />
          <button type="button" className="btn btn-primary text-[15px]" disabled={create.isPending} onClick={add}>+ New note</button>
        </div>
      </header>

      <div className="flex flex-wrap items-start gap-6">
        <section aria-label="Notes list" className={`card min-w-0 flex-[1_1_280px] p-2 ${selected ? 'hidden md:block' : ''}`}>
          {notes.isLoading && <div className="px-3"><Spinner /></div>}
          {notes.error && <div className="p-2"><ErrorNote error={notes.error} retry={() => void notes.refetch()} /></div>}
          {notes.data && items.length === 0 && (
            q ? <Empty title="No notes match" /> : <Empty title="No notes yet">Keep lists, codes and ideas here. Pin the ones you need on the dashboard.</Empty>
          )}
          <ul className="m-0 list-none p-0">
            {items.map((n) => (
              <li key={n.id}>
                <button type="button" onClick={() => select(n.id)} aria-current={n.id === selectedId}
                  className={`block min-h-14 w-full cursor-pointer rounded-[10px] border-0 px-3 py-2 text-left text-ink ${n.id === selectedId ? 'bg-accent-soft' : 'bg-transparent hover:bg-line-soft'}`}>
                  <span className="flex items-center justify-between gap-2">
                    <span className="truncate text-[15px] font-semibold">{n.title || 'Untitled'}</span>
                    {n.pinned && <span className="chip">Pinned</span>}
                  </span>
                  <span className="block truncate text-[13px] text-muted">{n.content?.split('\n')[0] || 'Empty note'}</span>
                </button>
              </li>
            ))}
          </ul>
        </section>

        <section aria-label="Note" className="card min-w-0 flex-[2_1_420px] p-5">
          {selected
            ? <NoteEditor key={selected.id} note={selected} onClose={() => select(null)} />
            : <Empty title="Choose a note">Select a note from the list, or start a new one.</Empty>}
        </section>
      </div>
    </div>
  );
}

function NoteEditor({ note, onClose }: { note: Note; onClose: () => void }) {
  const { update, pin, remove } = useNoteMutations();
  const toast = useToast();
  const [title, setTitle] = useState(note.title ?? '');
  const [content, setContent] = useState(note.content ?? '');
  const [preview, setPreview] = useState(false);
  const dirty = title !== (note.title ?? '') || content !== (note.content ?? '');

  const save = () => update.mutate({ id: note.id, title, content }, { onSuccess: () => toast.show('Note saved') });
  const del = () => {
    if (!window.confirm('Delete this note? This cannot be undone.')) return;
    remove.mutate(note.id, { onSuccess: () => { toast.show('Note deleted'); onClose(); } });
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <button type="button" className="btn md:hidden" onClick={onClose}>Back to list</button>
        <span className="text-[13px] text-muted">Last saved {formatWhen(note.updatedAt)}</span>
        <div className="flex flex-wrap gap-2">
          <button type="button" className="btn" aria-pressed={preview} onClick={() => setPreview((p) => !p)}>{preview ? 'Edit' : 'Preview'}</button>
          <button type="button" className="btn" onClick={() => pin.mutate({ id: note.id, pinned: !note.pinned })}>{note.pinned ? 'Unpin' : 'Pin'}</button>
          <button type="button" className="btn btn-danger" onClick={del}>Delete</button>
        </div>
      </div>
      <FormError error={update.error ?? pin.error ?? remove.error} />
      <input className="input h-display text-xl font-semibold" aria-label="Title" placeholder="Title" maxLength={200}
        value={title} onChange={(e) => setTitle(e.target.value)} />
      {preview
        ? <div className="min-h-[320px] rounded-[10px] border border-line p-4">{content.trim() ? <Markdown text={content} /> : <p className="m-0 text-sm text-muted">Nothing to preview yet.</p>}</div>
        : <textarea className="input min-h-[320px] font-mono text-sm" aria-label="Note text" placeholder="Write here. Markdown works: # heading, - list, **bold**"
            value={content} onChange={(e) => setContent(e.target.value)}
            onKeyDown={(e) => { if ((e.ctrlKey || e.metaKey) && e.key === 's') { e.preventDefault(); save(); } }} />}
      <div className="flex items-center gap-3">
        <button type="button" className="btn btn-primary" disabled={!dirty || update.isPending} onClick={save}>Save</button>
        {dirty && <span className="text-sm text-muted">Unsaved changes</span>}
      </div>
    </div>
  );
}
