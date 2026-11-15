import * as Notifications from 'expo-notifications';
import { Platform } from 'react-native';
import type { Reminder } from '../api/types';

// DEC-13: reminders on the phone are local notifications, scheduled on the device from the user's pending
// reminders. They fire even when the API is asleep and work in Expo Go.

const CHANNEL = 'reminders';

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowBanner: true, shouldShowList: true, shouldPlaySound: true, shouldSetBadge: false,
  }),
});

async function allowed(ask: boolean): Promise<boolean> {
  const current = await Notifications.getPermissionsAsync();
  if (current.granted) return true;
  if (!ask || !current.canAskAgain) return false;
  return (await Notifications.requestPermissionsAsync()).granted;
}

/** Replaces everything scheduled on the device with the given pending reminders. Returns how many were set. */
export async function syncReminderNotifications(reminders: Reminder[], ask = true): Promise<number> {
  try {
    if (!(await allowed(ask))) return 0;
    if (Platform.OS === 'android') {
      await Notifications.setNotificationChannelAsync(CHANNEL, {
        name: 'Reminders', importance: Notifications.AndroidImportance.HIGH,
      });
    }
    await Notifications.cancelAllScheduledNotificationsAsync();
    const soon = Date.now() + 5_000;
    // The operating systems cap scheduled notifications (64 on iOS): keep the soonest ones.
    const upcoming = reminders
      .filter((r) => r.status === 'PENDING' && new Date(r.remindAt).getTime() > soon)
      .sort((a, b) => a.remindAt.localeCompare(b.remindAt))
      .slice(0, 50);
    for (const r of upcoming) {
      await Notifications.scheduleNotificationAsync({
        content: {
          title: r.title ?? 'Reminder',
          body: r.taskId ? 'Task reminder' : 'Event reminder',
          data: { taskId: r.taskId ?? null, eventId: r.eventId ?? null },
        },
        trigger: { type: Notifications.SchedulableTriggerInputTypes.DATE, date: new Date(r.remindAt), channelId: CHANNEL },
      });
    }
    return upcoming.length;
  } catch {
    return 0;   // notifications are a convenience; never break the app over them
  }
}

export async function clearReminderNotifications(): Promise<void> {
  try { await Notifications.cancelAllScheduledNotificationsAsync(); } catch { /* nothing scheduled */ }
}
