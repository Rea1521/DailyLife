import { useEffect, useState } from 'react';
import { Pressable, View } from 'react-native';
import { useNoteMutations, useNotes } from '../api/hooks';
import { formatWhen } from '../lib/dates';
import type { ScreenProps } from '../nav';
import { useTheme } from '../theme';
import { Btn, Card, confirm, Empty, ErrorNote, Input, Loading, Row, Screen, Tag, Txt, useToast } from '../ui';

export function Notes({ navigation }: ScreenProps<'Notes'>) {
  const t = useTheme();
  const [search, setSearch] = useState('');
  const [q, setQ] = useState('');
  useEffect(() => { const id = setTimeout(() => setQ(search.trim()), 300); return () => clearTimeout(id); }, [search]);
  const notes = useNotes(q);
  const items = [...(notes.data?.items ?? [])].sort((a, b) => Number(b.pinned) - Number(a.pinned) || b.updatedAt.localeCompare(a.updatedAt));

  return (
    <Screen onRefresh={() => void notes.refetch()} refreshing={notes.isRefetching}>
      <Row>
        <View style={{ flex: 1 }}><Input placeholder="Search notes" value={search} onChangeText={setSearch} /></View>
        <Btn title="+ New" kind="primary" onPress={() => navigation.navigate('NoteEditor')} accessibilityLabel="New note" />
      </Row>
      {notes.isLoading && <Loading />}
      <ErrorNote error={notes.error} retry={() => void notes.refetch()} />
      {notes.data && items.length === 0 ? <Card><Empty title={q ? 'No notes match' : 'No notes yet'}>{q ? undefined : 'Keep lists, codes and ideas here.'}</Empty></Card> : null}
      {items.length > 0 ? (
        <Card style={{ paddingVertical: 4 }}>
          {items.map((n) => (
            <Pressable key={n.id} accessibilityRole="button" onPress={() => navigation.navigate('NoteEditor', { id: n.id })}
              style={{ minHeight: 60, justifyContent: 'center', borderBottomWidth: 1, borderBottomColor: t.lineSoft, paddingVertical: 8 }}>
              <Row style={{ justifyContent: 'space-between' }}>
                <Txt style={{ flex: 1, fontWeight: '600' }} numberOfLines={1}>{n.title || 'Untitled'}</Txt>
                {n.pinned ? <Tag text="Pinned" /> : null}
              </Row>
              <Txt kind="small" numberOfLines={1}>{n.content?.split('\n')[0] || 'Empty note'}</Txt>
            </Pressable>
          ))}
        </Card>
      ) : null}
    </Screen>
  );
}

export function NoteEditor({ navigation, route }: ScreenProps<'NoteEditor'>) {
  const id = route.params?.id;
  const notes = useNotes('');
  const note = notes.data?.items.find((n) => n.id === id);
  const { create, update, pin, remove } = useNoteMutations();
  const toast = useToast();
  const [title, setTitle] = useState('');
  const [content, setContent] = useState('');
  const [error, setError] = useState<unknown>(null);

  useEffect(() => { if (note) { setTitle(note.title ?? ''); setContent(note.content ?? ''); } }, [note?.id]); // eslint-disable-line react-hooks/exhaustive-deps
  useEffect(() => { navigation.setOptions({ title: id ? 'Note' : 'New note' }); }, [navigation, id]);

  function save() {
    setError(null);
    if (!title.trim() && !content.trim()) return setError(new Error('Give the note a title or some text.'));
    const done = { onSuccess: () => { toast.show('Note saved'); navigation.goBack(); }, onError: setError };
    if (id) update.mutate({ id, title, content }, done); else create.mutate({ title, content }, done);
  }

  if (id && notes.isLoading) return <Screen><Loading /></Screen>;
  if (id && notes.data && !note) return <Screen><Empty title="Note not found">It may have been deleted.</Empty></Screen>;

  return (
    <Screen>
      <ErrorNote error={error} />
      <Card style={{ gap: 12 }}>
        <Input label="Title" value={title} onChangeText={setTitle} maxLength={200} />
        <Input label="Text" value={content} onChangeText={setContent} multiline style={{ minHeight: 260 }} />
        {note ? <Txt kind="small">Last saved {formatWhen(note.updatedAt)}</Txt> : null}
        <Btn title="Save" kind="primary" disabled={create.isPending || update.isPending} onPress={save} />
        {note ? (
          <Row>
            <Btn title={note.pinned ? 'Unpin' : 'Pin'} style={{ flex: 1 }} onPress={() => pin.mutate({ id: note.id, pinned: !note.pinned }, { onError: setError })} />
            <Btn title="Delete" kind="danger" style={{ flex: 1 }}
              onPress={() => confirm('Delete note', 'Delete this note?', 'Delete', () => remove.mutate(note.id, { onSuccess: () => { toast.show('Note deleted'); navigation.goBack(); }, onError: setError }))} />
          </Row>
        ) : null}
      </Card>
    </Screen>
  );
}
