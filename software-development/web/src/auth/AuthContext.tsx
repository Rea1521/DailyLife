import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { api, onSessionLost, refreshSession, setAccessToken } from '../api/client';
import type { TokenResponse, User } from '../api/types';

type Status = 'loading' | 'signedIn' | 'signedOut';

interface AuthValue {
  status: Status;
  user: User | null;
  /** true when the session ended on its own (expired or revoked), to explain the sign-in screen */
  expired: boolean;
  login(email: string, password: string): Promise<void>;
  logout(): Promise<void>;
  setUser(user: User): void;
  /** clears the local session without calling the API (after account deletion) */
  forget(): void;
}

const AuthContext = createContext<AuthValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const qc = useQueryClient();
  const [status, setStatus] = useState<Status>('loading');
  const [user, setUser] = useState<User | null>(null);
  const [expired, setExpired] = useState(false);

  const forget = useCallback(() => {
    setAccessToken(null);
    setUser(null);
    setStatus('signedOut');
    qc.clear();
  }, [qc]);

  // On load (and reload) the access token is gone: get a new one silently from the refresh cookie.
  useEffect(() => {
    let cancelled = false;
    refreshSession()
      .then((s) => { if (!cancelled) { setUser(s.user); setStatus('signedIn'); } })
      .catch(() => { if (!cancelled) setStatus('signedOut'); });
    onSessionLost(() => { setExpired(true); forget(); });
    return () => { cancelled = true; };
  }, [forget]);

  const login = useCallback(async (email: string, password: string) => {
    const s = await api<TokenResponse>('/auth/login', {
      method: 'POST', body: { email, password }, auth: false, cookies: true, headers: { 'X-Client': 'web' },
    });
    setAccessToken(s.accessToken);
    setExpired(false);
    setUser(s.user);
    setStatus('signedIn');
  }, []);

  const logout = useCallback(async () => {
    try {
      await api('/auth/logout', { method: 'POST', auth: false, cookies: true, headers: { 'X-CSRF': '1' } });
    } finally {
      forget();
    }
  }, [forget]);

  const value = useMemo(
    () => ({ status, user, expired, login, logout, setUser, forget }),
    [status, user, expired, login, logout, forget],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthValue {
  const v = useContext(AuthContext);
  if (!v) throw new Error('useAuth must be used inside AuthProvider');
  return v;
}
