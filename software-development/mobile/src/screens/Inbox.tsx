import { useState } from 'react';
import { View } from 'react-native';
import { useInbox, useInboxMutations } from '../api/hooks';
import type { InboxItem } from '../api/types';
import { formatWhen } from '../lib/dates';
import { useNav } from '../nav';
import { useTheme } from '../theme';
import { Btn, Card, Empty, ErrorNote, Input, Loading, Row, Screen, Txt, useToast } from '../ui';

export function Inbox() {
  const inbox = useInbox();
  const { capture, convert, remove } = useInboxMutations();
  const nav = useNav();
  const t = useTheme();
  const toast = useToast();
  const [text, setText] = useState('');

  const add = () => { const v = text.trim(); if (v) capture.mutate(v, { onSuccess: () => setText('') }); };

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
        if (type === 'TASK') { toast.show('Saved as a task'); nav.navigate('TaskEditor', { id: done.convertedId }); }
        if (type === 'EVENT') { toast.show('Saved as an event. Set the right time.'); nav.navigate('EventEditor', { id: done.convertedId }); }
        if (type === 'NOTE') { toast.show('Saved as a note'); nav.navigate('NoteEditor', { id: done.convertedId }); }
      },
      onError: (e) => toast.show(e.message),
    });
  }

  return (
    <Screen onRefresh={() => void inbox.refetch()} refreshing={inbox.isRefetching}>
      <Txt kind="small">Write it down the moment you think of it. Sort it into a task, an event or a note when you have time.</Txt>
      <Card style={{ gap: 8 }}>
        <Input placeholder="What is on your mind?" value={text} onChangeText={setText} maxLength={1000} onSubmitEditing={add} />
        <Btn title="Capture" kind="primary" disabled={!text.trim() || capture.isPending} onPress={add} />
        <ErrorNote error={capture.error} />
      </Card>
      {inbox.isLoading && <Loading />}
      <ErrorNote error={inbox.error} retry={() => void inbox.refetch()} />
      {inbox.data && inbox.data.length === 0 ? <Card><Empty title="Inbox is empty">Everything you captured has been sorted.</Empty></Card> : null}
      {inbox.data?.map((item) => (
        <Card key={item.id} style={{ gap: 8 }}>
          <View>
            <Txt>{item.text}</Txt>
            <Txt kind="small">Captured {formatWhen(item.createdAt)}</Txt>
          </View>
          <Row style={{ flexWrap: 'wrap' }}>
            <Btn title="Task" disabled={convert.isPending} onPress={() => turnInto(item, 'TASK')} accessibilityLabel={`Make "${item.text}" a task`} />
            <Btn title="Event" disabled={convert.isPending} onPress={() => turnInto(item, 'EVENT')} accessibilityLabel={`Make "${item.text}" an event`} />
            <Btn title="Note" disabled={convert.isPending} onPress={() => turnInto(item, 'NOTE')} accessibilityLabel={`Make "${item.text}" a note`} />
            <Btn title="Delete" kind="danger" onPress={() => remove.mutate(item.id)} accessibilityLabel={`Delete "${item.text}"`} />
          </Row>
        </Card>
      ))}
      <View style={{ height: 1, backgroundColor: t.bg }} />
    </Screen>
  );
}
