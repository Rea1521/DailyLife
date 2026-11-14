// Small date helpers. The web app shows and edits times in the browser's local timezone.

const pad = (n: number) => String(n).padStart(2, '0');

export const DAY_MS = 86_400_000;

export function startOfDay(d: Date): Date { return new Date(d.getFullYear(), d.getMonth(), d.getDate()); }
export function addDays(d: Date, n: number): Date { return new Date(d.getFullYear(), d.getMonth(), d.getDate() + n, d.getHours(), d.getMinutes()); }
export function addMonths(d: Date, n: number): Date { return new Date(d.getFullYear(), d.getMonth() + n, 1); }
/** Monday as the first day of the week. */
export function startOfWeek(d: Date): Date { const s = startOfDay(d); return addDays(s, -((s.getDay() + 6) % 7)); }
export function startOfMonth(d: Date): Date { return new Date(d.getFullYear(), d.getMonth(), 1); }
export function sameDay(a: Date, b: Date): boolean {
  return a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate();
}

/** yyyy-MM-dd in local time. */
export function dateKey(d: Date): string { return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`; }
/** Value for <input type="datetime-local">. */
export function toLocalInput(iso?: string | Date | null): string {
  if (!iso) return '';
  const d = typeof iso === 'string' ? new Date(iso) : iso;
  return `${dateKey(d)}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}
export function toDateInput(iso?: string | Date | null): string {
  if (!iso) return '';
  return dateKey(typeof iso === 'string' ? new Date(iso) : iso);
}
/** datetime-local or date value -> ISO instant (interpreted in local time). */
export function fromLocalInput(value: string): string | undefined {
  if (!value) return undefined;
  const d = new Date(value.length === 10 ? `${value}T00:00` : value);
  return Number.isNaN(d.getTime()) ? undefined : d.toISOString();
}

const timeFmt = new Intl.DateTimeFormat('en-GB', { hour: '2-digit', minute: '2-digit' });
const dayFmt = new Intl.DateTimeFormat('en-GB', { weekday: 'short', day: 'numeric', month: 'short' });
const longFmt = new Intl.DateTimeFormat('en-GB', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });
const monthFmt = new Intl.DateTimeFormat('en-GB', { month: 'long', year: 'numeric' });

export function formatTime(iso: string | Date): string { return timeFmt.format(typeof iso === 'string' ? new Date(iso) : iso); }
export function formatDay(d: Date): string { return dayFmt.format(d); }
export function formatLongDate(d: Date): string { return longFmt.format(d); }
export function formatMonth(d: Date): string { return monthFmt.format(d); }

/** "Today, 14:00", "Tomorrow, 09:00", "Yesterday, 16:00", "Fri 13 Nov, 08:00". */
export function formatWhen(iso: string, now: Date = new Date()): string {
  const d = new Date(iso);
  const diff = Math.round((startOfDay(d).getTime() - startOfDay(now).getTime()) / DAY_MS);
  const day = diff === 0 ? 'Today' : diff === 1 ? 'Tomorrow' : diff === -1 ? 'Yesterday' : formatDay(d);
  return `${day}, ${formatTime(d)}`;
}

export function greeting(now: Date = new Date()): string {
  const h = now.getHours();
  return h < 12 ? 'Good morning' : h < 18 ? 'Good afternoon' : 'Good evening';
}

export function offsetLabel(minutes: number): string {
  if (minutes === 0) return 'At the time';
  if (minutes % 1440 === 0) return `${minutes / 1440} day${minutes === 1440 ? '' : 's'} before`;
  if (minutes % 60 === 0) return `${minutes / 60} hour${minutes === 60 ? '' : 's'} before`;
  return `${minutes} minutes before`;
}
