import { useState } from 'react';
import { KeyboardAvoidingView, Platform, View } from 'react-native';
import { api, errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import type { AuthProps } from '../nav';
import { useTheme } from '../theme';
import { Btn, Card, ErrorNote, Input, Screen, Txt } from '../ui';

const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function Frame({ title, intro, children }: { title: string; intro?: string; children: React.ReactNode }) {
  const t = useTheme();
  return (
    <KeyboardAvoidingView style={{ flex: 1 }} behavior={Platform.OS === 'ios' ? 'padding' : undefined}>
      <Screen edges={['top', 'bottom']}>
        <View style={{ alignItems: 'center', marginTop: 24, marginBottom: 8 }}>
          <Txt kind="h1" color={t.accent}>DailyLife</Txt>
        </View>
        <Card style={{ gap: 14 }}>
          <Txt kind="h1" style={{ fontSize: 24 }}>{title}</Txt>
          {intro ? <Txt kind="small">{intro}</Txt> : null}
          {children}
        </Card>
      </Screen>
    </KeyboardAvoidingView>
  );
}

export function Login({ navigation, route }: AuthProps<'Login'>) {
  const { login } = useAuth();
  const t = useTheme();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);

  async function submit() {
    if (!EMAIL.test(email.trim()) || !password) { setError(new Error('Enter your email and password.')); return; }
    setBusy(true); setError(null);
    try { await login(email.trim(), password); } catch (e) { setError(e); } finally { setBusy(false); }
  }

  return (
    <Frame title="Sign in">
      {route.params?.notice && !error ? (
        <View style={{ backgroundColor: t.accentSoft, borderRadius: 10, padding: 12 }}><Txt kind="small" color={t.accentInk}>{route.params.notice}</Txt></View>
      ) : null}
      <ErrorNote error={error} />
      <Input label="Email" value={email} onChangeText={setEmail} autoCapitalize="none" autoComplete="email" keyboardType="email-address" />
      <Input label="Password" value={password} onChangeText={setPassword} secureTextEntry autoComplete="current-password" onSubmitEditing={() => void submit()} />
      <Btn title={busy ? 'Signing in' : 'Sign in'} kind="primary" disabled={busy} onPress={() => void submit()} />
      <Btn title="Forgot your password?" kind="ghost" onPress={() => navigation.navigate('Forgot')} />
      <Btn title="Create an account" onPress={() => navigation.navigate('Register')} />
    </Frame>
  );
}

export function Register({ navigation }: AuthProps<'Register'>) {
  const { login } = useAuth();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<unknown>(null);
  const [busy, setBusy] = useState(false);

  async function submit() {
    if (!name.trim()) return setError(new Error('Name is required.'));
    if (!EMAIL.test(email.trim())) return setError(new Error('Enter a valid email address.'));
    if (password.length < 10) return setError(new Error('Use at least 10 characters for the password.'));
    setBusy(true); setError(null);
    try {
      const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone;
      await api('/auth/register', { method: 'POST', auth: false, body: { name: name.trim(), email: email.trim(), password, timezone } });
      await login(email.trim(), password);
    } catch (e) { setError(e); } finally { setBusy(false); }
  }

  return (
    <Frame title="Create your account" intro="Tasks, calendar, notes and reminders in one place.">
      <ErrorNote error={error} />
      <Input label="Name" value={name} onChangeText={setName} autoComplete="name" />
      <Input label="Email" value={email} onChangeText={setEmail} autoCapitalize="none" autoComplete="email" keyboardType="email-address" />
      <Input label="Password (at least 10 characters)" value={password} onChangeText={setPassword} secureTextEntry autoComplete="new-password" />
      <Btn title={busy ? 'Creating account' : 'Create account'} kind="primary" disabled={busy} onPress={() => void submit()} />
      <Btn title="I already have an account" kind="ghost" onPress={() => navigation.navigate('Login')} />
    </Frame>
  );
}

export function Forgot({ navigation }: AuthProps<'Forgot'>) {
  const [email, setEmail] = useState('');
  const [error, setError] = useState<unknown>(null);
  const [sent, setSent] = useState(false);

  async function submit() {
    if (!EMAIL.test(email.trim())) return setError(new Error('Enter a valid email address.'));
    setError(null);
    try { await api('/auth/forgot-password', { method: 'POST', auth: false, body: { email: email.trim() } }); setSent(true); }
    catch (e) { setError(new Error(errorMessage(e))); }
  }

  return (
    <Frame title="Reset your password" intro="We will email a link to choose a new password. Open it in a browser; it works once and expires in 30 minutes.">
      <ErrorNote error={error} />
      {sent
        ? <Txt>If an account exists for that email, a reset link is on its way.</Txt>
        : (
          <>
            <Input label="Email" value={email} onChangeText={setEmail} autoCapitalize="none" autoComplete="email" keyboardType="email-address" />
            <Btn title="Send reset link" kind="primary" onPress={() => void submit()} />
          </>
        )}
      <Btn title="Back to sign in" kind="ghost" onPress={() => navigation.navigate('Login')} />
    </Frame>
  );
}
