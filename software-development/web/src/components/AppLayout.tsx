import { useCallback, useEffect, useMemo, useState } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import { useInbox, useSettings, useUnreadCount } from '../api/hooks';
import type { CalendarEvent, Theme } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { EditorsContext, type Editors } from './editors';
import { EventEditor } from './EventEditor';
import { TaskEditor } from './TaskEditor';

type Open =
  | { kind: 'task'; id?: string; defaults?: { dueAt?: string } }
  | { kind: 'event'; id?: string; seed?: CalendarEvent; start?: Date }
  | null;

export function applyTheme(theme: Theme) {
  try { localStorage.setItem('dl-theme', theme); } catch { /* private mode */ }
  const dark = theme === 'DARK' || (theme === 'SYSTEM' && window.matchMedia('(prefers-color-scheme: dark)').matches);
  document.documentElement.dataset.theme = dark ? 'dark' : 'light';
}

const NAV = [
  { to: '/', label: 'Today', end: true },
  { to: '/inbox', label: 'Inbox' },
  { to: '/tasks', label: 'Tasks' },
  { to: '/calendar', label: 'Calendar' },
  { to: '/notes', label: 'Notes' },
  { to: '/goals', label: 'Goals' },
  { to: '/habits', label: 'Habits' },
  { to: '/responsibilities', label: 'Bills and renewals' },
  { to: '/review', label: 'Weekly review' },
  { to: '/notifications', label: 'Notifications' },
];

export function AppLayout() {
  const { user, logout } = useAuth();
  const unread = useUnreadCount();
  const inbox = useInbox();
  const badge = (to: string) => (to === '/notifications' ? unread.data?.unread ?? 0 : to === '/inbox' ? inbox.data?.length ?? 0 : 0);
  const settings = useSettings();
  const [open, setOpen] = useState<Open>(null);
  const [online, setOnline] = useState(navigator.onLine);

  const editors = useMemo<Editors>(() => ({
    newTask: (defaults) => setOpen({ kind: 'task', defaults }),
    openTask: (id) => setOpen({ kind: 'task', id }),
    newEvent: (start) => setOpen({ kind: 'event', start }),
    openEvent: (id, seed) => setOpen({ kind: 'event', id, seed }),
  }), []);
  const close = useCallback(() => setOpen(null), []);

  // Theme follows Settings (and the system when set to SYSTEM).
  const theme = settings.data?.theme;
  useEffect(() => {
    if (!theme) return;
    applyTheme(theme);
    const media = window.matchMedia('(prefers-color-scheme: dark)');
    const onChange = () => applyTheme(theme);
    media.addEventListener('change', onChange);
    return () => media.removeEventListener('change', onChange);
  }, [theme]);

  // Usability rule (spec 13.3): N starts a new task from anywhere.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const el = e.target as HTMLElement;
      const typing = el.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(el.tagName);
      if (!typing && !e.metaKey && !e.ctrlKey && !e.altKey && e.key.toLowerCase() === 'n') {
        e.preventDefault();
        setOpen((o) => o ?? { kind: 'task' });
      }
    };
    const up = () => setOnline(true);
    const down = () => setOnline(false);
    document.addEventListener('keydown', onKey);
    window.addEventListener('online', up);
    window.addEventListener('offline', down);
    return () => {
      document.removeEventListener('keydown', onKey);
      window.removeEventListener('online', up);
      window.removeEventListener('offline', down);
    };
  }, []);

  const initials = (user?.name ?? '').split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0]?.toUpperCase()).join('') || '?';
  const link = ({ isActive }: { isActive: boolean }) =>
    `flex min-h-11 items-center justify-between rounded-[10px] px-3 text-[15px] no-underline ${isActive ? 'bg-side-active font-semibold text-white' : 'font-medium text-side-text hover:text-white'}`;

  return (
    <EditorsContext.Provider value={editors}>
      <div className="flex min-h-full flex-wrap bg-bg">
        <nav aria-label="Main" className="flex max-w-full flex-[1_1_232px] flex-col gap-6 bg-side px-4 py-6 md:sticky md:top-0 md:h-screen md:max-w-[232px] md:overflow-y-auto">
          <div className="flex items-center gap-2.5 px-2">
            <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-primary" aria-hidden="true">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#fff" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round"><path d="M5 12.5l4.5 4.5L19 7.5" /></svg>
            </span>
            <span className="h-display text-xl font-bold text-white">DailyLife</span>
          </div>
          <div className="flex flex-row flex-wrap gap-1 md:flex-col">
            {NAV.map((n) => (
              <NavLink key={n.to} to={n.to} end={n.end} className={link}>
                {n.label}
                {badge(n.to) > 0 && (
                  <span className="ml-3 rounded-full bg-badge px-2 py-0.5 text-xs font-semibold text-[#171a21]"
                    aria-label={`${badge(n.to)} ${n.to === '/inbox' ? 'to sort' : 'unread'}`}>
                    {badge(n.to)}
                  </span>
                )}
              </NavLink>
            ))}
          </div>
          <div className="flex flex-row flex-wrap items-center gap-1 md:mt-auto md:flex-col md:items-stretch">
            <NavLink to="/settings" className={link}>Settings</NavLink>
            <div className="hidden items-center gap-2.5 px-3 py-2 md:flex">
              <span className="flex h-8 w-8 items-center justify-center rounded-full bg-side-active text-[13px] font-semibold text-white" aria-hidden="true">{initials}</span>
              <span className="min-w-0 flex-1 truncate text-sm text-side-text">{user?.name}</span>
            </div>
            <button type="button" onClick={() => void logout()}
              className="flex min-h-11 cursor-pointer items-center rounded-[10px] border-0 bg-transparent px-3 text-left text-[15px] font-medium text-side-text hover:text-white">
              Sign out
            </button>
          </div>
        </nav>

        <main className="min-w-0 flex-[999_1_560px] p-5 sm:p-8">
          {!online && (
            <div role="status" className="mb-4 rounded-[10px] border border-warn-line bg-warn-soft px-4 py-3 text-sm text-warn">
              You are offline. Changes cannot be saved until the connection is back.
            </div>
          )}
          <Outlet />
        </main>
      </div>

      {open?.kind === 'task' && <TaskEditor key={open.id ?? 'new'} id={open.id} defaults={open.defaults} onClose={close} />}
      {open?.kind === 'event' && (
        <EventEditor key={`${open.id ?? 'new'}-${open.seed?.occurrenceStart ?? ''}`} id={open.id} seed={open.seed} start={open.start} onClose={close} />
      )}
    </EditorsContext.Provider>
  );
}
