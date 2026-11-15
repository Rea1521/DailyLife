import { useState } from 'react';
import { Pressable, View } from 'react-native';
import { useNotificationMutations, useNotifications } from '../api/hooks';
import type { AppNotification } from '../api/types';
import { formatWhen } from '../lib/dates';
import { useNav } from '../nav';
import { useTheme } from '../theme';
import { Btn, Card, Chips, Empty, ErrorNote, Loading, Screen, Txt } from '../ui';

export function Notifications() {
  const [unreadOnly, setUnreadOnly] = useState<'all' | 'unread'>('all');
  const list = useNotifications(unreadOnly === 'unread');
  const { read, readAll } = useNotificationMutations();
  const nav = useNav();
  const t = useTheme();
  const items = list.data?.items ?? [];

  function open(n: AppNotification) {
    if (!n.read) read.mutate(n.id);
    if (n.linkType === 'TASK' && n.linkId) nav.navigate('TaskEditor', { id: n.linkId });
    if (n.linkType === 'EVENT' && n.linkId) nav.navigate('EventEditor', { id: n.linkId });
  }

  return (
    <Screen onRefresh={() => void list.refetch()} refreshing={list.isRefetching}>
      <Chips value={unreadOnly} onChange={setUnreadOnly} options={[{ value: 'all', label: 'All' }, { value: 'unread', label: 'Unread' }]} />
      <Btn title="Mark all read" disabled={readAll.isPending || items.every((n) => n.read)} onPress={() => readAll.mutate()} />
      {list.isLoading && <Loading />}
      <ErrorNote error={list.error} retry={() => void list.refetch()} />
      {list.data && items.length === 0 ? <Card><Empty title={unreadOnly === 'unread' ? 'Nothing unread' : 'No notifications yet'}>Reminders show up here when they are due.</Empty></Card> : null}
      {items.length > 0 ? (
        <Card style={{ paddingVertical: 4 }}>
          {items.map((n) => (
            <Pressable key={n.id} accessibilityRole="button" accessibilityLabel={`${n.title}${n.read ? '' : ', unread'}`} onPress={() => open(n)}
              style={{ flexDirection: 'row', alignItems: 'center', gap: 10, minHeight: 60, borderBottomWidth: 1, borderBottomColor: t.lineSoft, paddingVertical: 8 }}>
              <View style={{ width: 10, height: 10, borderRadius: 5, backgroundColor: n.read ? 'transparent' : t.primary }} />
              <View style={{ flex: 1 }}>
                <Txt style={n.read ? undefined : { fontWeight: '600' }}>{n.title}</Txt>
                {n.body ? <Txt kind="small">{n.body}</Txt> : null}
                <Txt kind="small">{formatWhen(n.createdAt)}</Txt>
              </View>
            </Pressable>
          ))}
        </Card>
      ) : null}
    </Screen>
  );
}
