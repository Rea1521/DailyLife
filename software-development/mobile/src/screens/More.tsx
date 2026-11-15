import { Pressable, View } from 'react-native';
import { useInbox, useUnreadCount } from '../api/hooks';
import { useAuth } from '../auth/AuthContext';
import { useNav, type RootStack } from '../nav';
import { useTheme } from '../theme';
import { Btn, Card, Screen, Txt } from '../ui';

const ITEMS: { to: keyof RootStack; label: string; note: string }[] = [
  { to: 'Inbox', label: 'Inbox', note: 'Thoughts waiting to be sorted' },
  { to: 'Notes', label: 'Notes', note: 'Lists, codes and ideas' },
  { to: 'Goals', label: 'Goals', note: 'Milestones, tasks and progress' },
  { to: 'Habits', label: 'Habits', note: 'Check-ins and streaks' },
  { to: 'Bills', label: 'Bills and renewals', note: 'Rent, electricity, licences' },
  { to: 'Review', label: 'Weekly review', note: 'What got done and what slipped' },
  { to: 'Notifications', label: 'Notifications', note: 'Reminders that were due' },
  { to: 'Settings', label: 'Settings', note: 'Profile, theme, password, your data' },
];

export function More() {
  const nav = useNav();
  const t = useTheme();
  const { user, logout } = useAuth();
  const unread = useUnreadCount();
  const inbox = useInbox();
  const badge = (to: string) => (to === 'Notifications' ? unread.data?.unread ?? 0 : to === 'Inbox' ? inbox.data?.length ?? 0 : 0);

  return (
    <Screen edges={['top']}>
      <Txt kind="h1">More</Txt>
      <Card style={{ paddingVertical: 4 }}>
        {ITEMS.map((item, i) => (
          <Pressable key={item.to} accessibilityRole="button" accessibilityLabel={`${item.label}${badge(item.to) ? `, ${badge(item.to)} waiting` : ''}`}
            onPress={() => nav.navigate(item.to as never)}
            style={{ flexDirection: 'row', alignItems: 'center', minHeight: 60, borderBottomWidth: i === ITEMS.length - 1 ? 0 : 1, borderBottomColor: t.lineSoft }}>
            <View style={{ flex: 1 }}>
              <Txt style={{ fontWeight: '500' }}>{item.label}</Txt>
              <Txt kind="small">{item.note}</Txt>
            </View>
            {badge(item.to) > 0 ? (
              <View style={{ backgroundColor: t.badge, borderRadius: 999, paddingHorizontal: 8, paddingVertical: 2 }}>
                <Txt kind="small" color={t.onBadge} style={{ fontWeight: '600' }}>{badge(item.to)}</Txt>
              </View>
            ) : null}
          </Pressable>
        ))}
      </Card>
      <Txt kind="small">Signed in as {user?.email}</Txt>
      <Btn title="Sign out" onPress={() => void logout()} />
    </Screen>
  );
}
