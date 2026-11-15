import { useEffect, useState } from 'react';
import { Share } from 'react-native';
import { api, errorMessage } from '../api/client';
import { useAccountMutations, useSettings } from '../api/hooks';
import type { Reminder, Theme } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { offsetLabel } from '../lib/dates';
import { syncReminderNotifications } from '../lib/notifications';
import { REMINDER_OFFSETS } from '../shared';
import { Btn, Card, Check, Chips, confirm, ErrorNote, Input, Loading, Row, Screen, Select, Txt, useToast } from '../ui';

export function Settings() {
  const { user, setUser, forget } = useAuth();
  const settings = useSettings();
  const m = useAccountMutations();
  const toast = useToast();
  const [name, setName] = useState(user?.name ?? '');
  const [email, setEmail] = useState(user?.email ?? '');
  const [current, setCurrent] = useState('');
  const [next, setNext] = useState('');
  const [deletePw, setDeletePw] = useState('');
  const [error, setError] = useState<unknown>(null);
  const s = settings.data;

  useEffect(() => { setName(user?.name ?? ''); setEmail(user?.email ?? ''); }, [user?.name, user?.email]);

  const change = (patch: Parameters<typeof m.settings.mutate>[0]) =>
    m.settings.mutate(patch, { onSuccess: () => toast.show('Saved'), onError: (e) => toast.show(errorMessage(e)) });

  const saveProfile = () => m.profile.mutate({ name: name.trim(), email: email.trim() },
    { onSuccess: (u) => { setUser(u); toast.show('Profile saved'); }, onError: setError });

  function changePassword() {
    setError(null);
    if (next.length < 10) return setError(new Error('Use at least 10 characters for the new password.'));
    m.password.mutate({ currentPassword: current, newPassword: next }, {
      onSuccess: () => { toast.show('Password changed. Sign in again.'); void forget(); }, onError: setError,
    });
  }

  async function resync() {
    try {
      const pending = await api<Reminder[]>('/reminders');
      const count = await syncReminderNotifications(pending, true);
      toast.show(count > 0 ? `${count} reminder${count === 1 ? '' : 's'} set on this phone` : 'No upcoming reminders, or notifications are not allowed');
    } catch (e) { toast.show(errorMessage(e)); }
  }

  async function exportData() {
    try {
      const data = await api<unknown>('/users/me/export');
      await Share.share({ title: 'DailyLife export', message: JSON.stringify(data, null, 2) });
    } catch (e) { toast.show(errorMessage(e)); }
  }

  const deleteAccount = () => confirm('Delete account',
    'You will be signed out and everything is removed after 30 days. The email we send you has a link to restore it before then.', 'Delete my account',
    () => m.remove.mutate(deletePw, { onSuccess: () => { toast.show('Account scheduled for deletion'); void forget(); }, onError: setError }));

  return (
    <Screen>
      <ErrorNote error={error} />
      <Card style={{ gap: 12 }}>
        <Txt kind="h2">Profile</Txt>
        <Input label="Name" value={name} onChangeText={setName} autoComplete="name" />
        <Input label="Email" value={email} onChangeText={setEmail} autoCapitalize="none" keyboardType="email-address" />
        <Btn title="Save profile" kind="primary" disabled={m.profile.isPending || !name.trim()} onPress={saveProfile} />
      </Card>

      <Card style={{ gap: 12 }}>
        <Txt kind="h2">Preferences</Txt>
        {settings.isLoading && <Loading />}
        <ErrorNote error={settings.error} retry={() => void settings.refetch()} />
        {s ? (
          <>
            <Chips label="Theme" value={s.theme} onChange={(theme: Theme) => change({ theme })}
              options={[{ value: 'SYSTEM', label: 'Match my phone' }, { value: 'LIGHT', label: 'Light' }, { value: 'DARK', label: 'Dark' }]} />
            <Select label="Default reminder" value={s.defaultReminderMinutes} onChange={(defaultReminderMinutes) => change({ defaultReminderMinutes })}
              options={[...new Set([...REMINDER_OFFSETS, s.defaultReminderMinutes])].sort((a, b) => a - b).map((x) => ({ value: x, label: offsetLabel(x) }))} />
            <Row>
              <Check checked={s.emailEnabled} label="Also email my reminders" onPress={() => change({ emailEnabled: !s.emailEnabled })} />
              <Txt style={{ flex: 1 }}>Also email my reminders</Txt>
            </Row>
            <Txt kind="small">Timezone: {s.timezone}. Change it on the web app.</Txt>
          </>
        ) : null}
      </Card>

      <Card style={{ gap: 12 }}>
        <Txt kind="h2">Reminders on this phone</Txt>
        <Txt kind="small">Reminders are set on this phone as notifications each time you open the app. Use this if they seem out of date.</Txt>
        <Btn title="Set reminders again" onPress={() => void resync()} />
      </Card>

      <Card style={{ gap: 12 }}>
        <Txt kind="h2">Password</Txt>
        <Txt kind="small">Changing your password signs you out everywhere, including here.</Txt>
        <Input label="Current password" value={current} onChangeText={setCurrent} secureTextEntry />
        <Input label="New password (at least 10 characters)" value={next} onChangeText={setNext} secureTextEntry />
        <Btn title="Change password" disabled={!current || !next || m.password.isPending} onPress={changePassword} />
      </Card>

      <Card style={{ gap: 12 }}>
        <Txt kind="h2">Your data</Txt>
        <Btn title="Export my data" onPress={() => void exportData()} />
        <Txt kind="small">Deleting your account needs your password.</Txt>
        <Input label="Password" value={deletePw} onChangeText={setDeletePw} secureTextEntry />
        <Btn title="Delete my account" kind="danger" disabled={!deletePw || m.remove.isPending} onPress={deleteAccount} />
      </Card>
    </Screen>
  );
}
