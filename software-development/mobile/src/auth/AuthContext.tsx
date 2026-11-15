import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { ApiError, forgetSession, onSessionLost, refreshSession, signIn, signOut } from '../api/client';
import type { User } from '../api/types';
import { clearReminderNotifications } from '../lib/notifications';

type Status = 'loading' | 'signedIn' | 'signedOut' | 'offline';

interface AuthValue {
  status: Status;
  user: User | null;
  login(email: string, password: string): Promise<void>;
  logout(): Promise<void>;
  setUser(user: User): void;
  /** clears the local session only (after a password change or account deletion) */
  forget(): Promise<void>;
  retry(): void;
}

const AuthContext = createContext<AuthValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const qc = useQueryClient();
  const [status, setStatus] = useState<Status>('loading');
  const [user, setUser] = useState<User | null>(null);

  const reset = useCallback(() => {
    setUser(null);
    setStatus('signedOut');
    qc.clear();
    void clearReminderNotifications();
  }, [qc]);

  const start = useCallback(() => {
    setStatus('loading');
    refreshSession()
      .then((s) => { setUser(s.user); setStatus('signedIn'); })
      .catch((e) => setStatus(e instanceof ApiError && e.status === 0 ? 'offline' : 'signedOut'));
  }, []);

  useEffect(() => {
    start();
    onSessionLost(reset);
  }, [start, reset]);

  const login = useCallback(async (email: string, password: string) => {
    const s = await signIn(email, password);
    setUser(s.user);
    setStatus('signedIn');
  }, []);

  const logout = useCallback(async () => { await signOut(); reset(); }, [reset]);
  const forget = useCallback(async () => { await forgetSession(); reset(); }, [reset]);

  const value = useMemo(
    () => ({ status, user, login, logout, setUser, forget, retry: start }),
    [status, user, login, logout, forget, start],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthValue {
  const v = useContext(AuthContext);
  if (!v) throw new Error('useAuth must be used inside AuthProvider');
  return v;
}
