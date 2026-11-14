import type { TokenResponse } from './types';

/**
 * API client (spec 11.5). The access token lives in memory only; the refresh token is an httpOnly cookie
 * the browser sends to /auth/refresh. One shared refresh promise avoids tripping reuse detection.
 */
const BASE: string = import.meta.env.VITE_API_BASE ?? '/api/v1';

export class ApiError extends Error {
  constructor(
    public status: number,
    public code: string,
    message: string,
    public details: { field: string; message: string }[] = [],
  ) {
    super(message);
  }
  fieldMessage(field: string): string | undefined {
    return this.details.find((d) => d.field === field)?.message;
  }
}

let accessToken: string | null = null;
let refreshing: Promise<TokenResponse> | null = null;
let sessionLostHandler: (() => void) | null = null;

export function setAccessToken(token: string | null) { accessToken = token; }
export function onSessionLost(handler: () => void) { sessionLostHandler = handler; }

async function toError(res: Response): Promise<ApiError> {
  try {
    const body = await res.json();
    return new ApiError(res.status, body.error ?? 'ERROR', body.message ?? 'Something went wrong.', body.details ?? []);
  } catch {
    return new ApiError(res.status, 'ERROR', res.status >= 500
      ? 'The server had a problem. Please try again.' : 'Something went wrong.');
  }
}

/** Exchanges the refresh cookie for a new access token. Concurrent callers share one request. */
export function refreshSession(): Promise<TokenResponse> {
  if (!refreshing) {
    refreshing = (async () => {
      const res = await fetch(`${BASE}/auth/refresh`, {
        method: 'POST', credentials: 'include', headers: { 'X-CSRF': '1' },
      });
      if (!res.ok) throw await toError(res);
      const session = (await res.json()) as TokenResponse;
      accessToken = session.accessToken;
      return session;
    })().finally(() => { refreshing = null; });
  }
  return refreshing;
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE';
  body?: unknown;
  query?: Record<string, string | number | boolean | undefined | null>;
  /** false for the public /auth endpoints */
  auth?: boolean;
  /** send and accept the refresh cookie (login, logout) */
  cookies?: boolean;
  headers?: Record<string, string>;
}

function url(path: string, query?: RequestOptions['query']): string {
  const params = new URLSearchParams();
  for (const [k, v] of Object.entries(query ?? {})) {
    if (v !== undefined && v !== null && v !== '') params.set(k, String(v));
  }
  const qs = params.toString();
  return `${BASE}${path}${qs ? `?${qs}` : ''}`;
}

async function send(path: string, o: RequestOptions): Promise<Response> {
  const headers: Record<string, string> = { ...(o.headers ?? {}) };
  if (o.body !== undefined) headers['Content-Type'] = 'application/json';
  if (o.auth !== false && accessToken) headers.Authorization = `Bearer ${accessToken}`;
  try {
    return await fetch(url(path, o.query), {
      method: o.method ?? 'GET',
      headers,
      body: o.body !== undefined ? JSON.stringify(o.body) : undefined,
      credentials: o.cookies ? 'include' : 'same-origin',
    });
  } catch {
    throw new ApiError(0, 'OFFLINE', 'Cannot reach DailyLife. Check your connection and try again.');
  }
}

async function request(path: string, o: RequestOptions): Promise<Response> {
  let res = await send(path, o);
  if (res.status === 401 && o.auth !== false) {
    try {
      await refreshSession();
    } catch {
      accessToken = null;
      sessionLostHandler?.();
      throw new ApiError(401, 'SESSION_EXPIRED', 'Your session has expired. Please sign in again.');
    }
    res = await send(path, o);
  }
  if (!res.ok) throw await toError(res);
  return res;
}

export async function api<T = void>(path: string, o: RequestOptions = {}): Promise<T> {
  const res = await request(path, o);
  if (res.status === 204 || res.headers.get('content-length') === '0') return undefined as T;
  const text = await res.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

/** Downloads a file from an authenticated endpoint (data export). */
export async function download(path: string, fallbackName: string) {
  const res = await request(path, {});
  const blob = await res.blob();
  const name = /filename="?([^";]+)"?/.exec(res.headers.get('content-disposition') ?? '')?.[1] ?? fallbackName;
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = name;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}

export function errorMessage(e: unknown): string {
  return e instanceof Error ? e.message : 'Something went wrong.';
}
