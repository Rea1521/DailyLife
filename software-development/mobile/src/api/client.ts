import * as SecureStore from 'expo-secure-store';
import { API_URL } from '../config';
import type { TokenResponse } from './types';

/**
 * API client for the mobile app (spec 11.5). The access token lives in memory; the refresh token is kept
 * in the device's secure storage (Keychain / Keystore) and sent in the request body. One shared refresh
 * call avoids tripping the server's reuse detection.
 */
const REFRESH_KEY = 'dl_refresh';
const MOBILE = { 'X-Client': 'mobile' };

export class ApiError extends Error {
  constructor(
    public status: number,
    public code: string,
    message: string,
    public details: { field: string; message: string }[] = [],
  ) {
    super(message);
  }
}

let accessToken: string | null = null;
let refreshing: Promise<TokenResponse> | null = null;
let sessionLostHandler: (() => void) | null = null;

export function onSessionLost(handler: () => void) { sessionLostHandler = handler; }

async function toError(res: Response): Promise<ApiError> {
  try {
    const body = await res.json();
    const details: { field: string; message: string }[] = body.details ?? [];
    // On a phone there is no room for a field list: show the first field message.
    const message = details.length > 0 ? details[0].message : body.message ?? 'Something went wrong.';
    return new ApiError(res.status, body.error ?? 'ERROR', message, details);
  } catch {
    return new ApiError(res.status, 'ERROR', res.status >= 500 ? 'The server had a problem. Please try again.' : 'Something went wrong.');
  }
}

async function rawPost(path: string, body: unknown): Promise<Response> {
  try {
    return await fetch(`${API_URL}${path}`, {
      method: 'POST', headers: { 'Content-Type': 'application/json', ...MOBILE }, body: JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, 'OFFLINE', 'Cannot reach DailyLife. Check your connection and try again.');
  }
}

async function keep(session: TokenResponse): Promise<TokenResponse> {
  accessToken = session.accessToken;
  if (session.refreshToken) await SecureStore.setItemAsync(REFRESH_KEY, session.refreshToken);
  return session;
}

export async function signIn(email: string, password: string): Promise<TokenResponse> {
  const res = await rawPost('/auth/login', { email, password });
  if (!res.ok) throw await toError(res);
  return keep((await res.json()) as TokenResponse);
}

/** Exchanges the stored refresh token for a new session. Concurrent callers share one request. */
export function refreshSession(): Promise<TokenResponse> {
  if (!refreshing) {
    refreshing = (async () => {
      const refreshToken = await SecureStore.getItemAsync(REFRESH_KEY);
      if (!refreshToken) throw new ApiError(401, 'SESSION_EXPIRED', 'Please sign in.');
      const res = await rawPost('/auth/refresh', { refreshToken });
      if (!res.ok) {
        // Only forget the token when the server rejected it, not when the network failed.
        if (res.status === 401) await SecureStore.deleteItemAsync(REFRESH_KEY);
        throw await toError(res);
      }
      return keep((await res.json()) as TokenResponse);
    })().finally(() => { refreshing = null; });
  }
  return refreshing;
}

export async function signOut(): Promise<void> {
  const refreshToken = await SecureStore.getItemAsync(REFRESH_KEY);
  accessToken = null;
  await SecureStore.deleteItemAsync(REFRESH_KEY);
  if (refreshToken) {
    try { await rawPost('/auth/logout', { refreshToken }); } catch { /* signed out locally either way */ }
  }
}

/** Clears the local session without calling the API (after a password change or account deletion). */
export async function forgetSession(): Promise<void> {
  accessToken = null;
  await SecureStore.deleteItemAsync(REFRESH_KEY);
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE';
  body?: unknown;
  query?: Record<string, string | number | boolean | undefined | null>;
  auth?: boolean;
}

function url(path: string, query?: RequestOptions['query']): string {
  const parts: string[] = [];
  for (const [k, v] of Object.entries(query ?? {})) {
    if (v !== undefined && v !== null && v !== '') parts.push(`${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`);
  }
  return `${API_URL}${path}${parts.length ? `?${parts.join('&')}` : ''}`;
}

async function send(path: string, o: RequestOptions): Promise<Response> {
  const headers: Record<string, string> = { ...MOBILE };
  if (o.body !== undefined) headers['Content-Type'] = 'application/json';
  if (o.auth !== false && accessToken) headers.Authorization = `Bearer ${accessToken}`;
  try {
    return await fetch(url(path, o.query), {
      method: o.method ?? 'GET', headers, body: o.body !== undefined ? JSON.stringify(o.body) : undefined,
    });
  } catch {
    throw new ApiError(0, 'OFFLINE', 'Cannot reach DailyLife. Check your connection and try again.');
  }
}

export async function api<T = void>(path: string, o: RequestOptions = {}): Promise<T> {
  let res = await send(path, o);
  if (res.status === 401 && o.auth !== false) {
    try {
      await refreshSession();
    } catch (e) {
      if (e instanceof ApiError && e.status === 0) throw e;   // offline: keep the session
      accessToken = null;
      sessionLostHandler?.();
      throw new ApiError(401, 'SESSION_EXPIRED', 'Your session has expired. Please sign in again.');
    }
    res = await send(path, o);
  }
  if (!res.ok) throw await toError(res);
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export function errorMessage(e: unknown): string {
  return e instanceof Error ? e.message : 'Something went wrong.';
}
