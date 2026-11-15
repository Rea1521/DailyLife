// Builds and reads the RRULE subset the API supports (spec 8.3, DEC-11):
// FREQ, INTERVAL, BYDAY (weekly), BYMONTHDAY (monthly), UNTIL, COUNT.

export type Freq = 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY';
export const DAY_CODES = ['MO', 'TU', 'WE', 'TH', 'FR', 'SA', 'SU'] as const;
export type DayCode = (typeof DAY_CODES)[number];
const DAY_NAMES: Record<DayCode, string> = {
  MO: 'Monday', TU: 'Tuesday', WE: 'Wednesday', TH: 'Thursday', FR: 'Friday', SA: 'Saturday', SU: 'Sunday',
};

export interface Repeat {
  freq: Freq;
  interval: number;
  byDay: DayCode[];
  /** yyyy-MM-dd */
  until?: string;
  count?: number;
}

export function parseRrule(rule?: string | null): Repeat | null {
  if (!rule) return null;
  const parts = Object.fromEntries(
    rule.replace(/^RRULE:/i, '').split(';').filter(Boolean).map((p) => {
      const [k, v = ''] = p.split('=');
      return [k.toUpperCase(), v.toUpperCase()];
    }),
  );
  const freq = parts.FREQ as Freq;
  if (!['DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY'].includes(freq)) return null;
  const until = parts.UNTIL ? `${parts.UNTIL.slice(0, 4)}-${parts.UNTIL.slice(4, 6)}-${parts.UNTIL.slice(6, 8)}` : undefined;
  return {
    freq,
    interval: Math.max(1, Number.parseInt(parts.INTERVAL ?? '1', 10) || 1),
    byDay: (parts.BYDAY ? parts.BYDAY.split(',') : []).filter((d): d is DayCode => (DAY_CODES as readonly string[]).includes(d)),
    until,
    count: parts.COUNT ? Number.parseInt(parts.COUNT, 10) : undefined,
  };
}

export function buildRrule(r: Repeat | null): string | undefined {
  if (!r) return undefined;
  const out = [`FREQ=${r.freq}`];
  if (r.interval > 1) out.push(`INTERVAL=${r.interval}`);
  if (r.freq === 'WEEKLY' && r.byDay.length > 0) {
    out.push(`BYDAY=${DAY_CODES.filter((d) => r.byDay.includes(d)).join(',')}`);
  }
  if (r.until) out.push(`UNTIL=${r.until.replaceAll('-', '')}`);
  else if (r.count && r.count > 0) out.push(`COUNT=${r.count}`);
  return out.join(';');
}

const WEEKDAYS: DayCode[] = ['MO', 'TU', 'WE', 'TH', 'FR'];
const UNIT: Record<Freq, string> = { DAILY: 'day', WEEKLY: 'week', MONTHLY: 'month', YEARLY: 'year' };

/** "Every week on Monday, Wednesday", "Every 2 days until 2027-02-28", "Does not repeat". */
export function describeRrule(rule?: string | null): string {
  const r = parseRrule(rule);
  if (!r) return rule ? 'Custom repeat' : 'Does not repeat';
  let text = r.interval > 1 ? `Every ${r.interval} ${UNIT[r.freq]}s` : `Every ${UNIT[r.freq]}`;
  if (r.freq === 'WEEKLY' && r.byDay.length > 0) {
    const isWeekdays = r.byDay.length === 5 && WEEKDAYS.every((d) => r.byDay.includes(d));
    text = isWeekdays && r.interval === 1
      ? 'Every weekday'
      : `${text} on ${DAY_CODES.filter((d) => r.byDay.includes(d)).map((d) => DAY_NAMES[d]).join(', ')}`;
  }
  if (r.until) text += ` until ${r.until}`;
  else if (r.count) text += `, ${r.count} times`;
  return text;
}

export type Preset = 'NONE' | 'DAILY' | 'WEEKDAYS' | 'WEEKLY' | 'MONTHLY' | 'CUSTOM';

export function presetOf(rule?: string | null): Preset {
  const r = parseRrule(rule);
  if (!r) return rule ? 'CUSTOM' : 'NONE';
  if (r.interval !== 1 || r.until || r.count) return 'CUSTOM';
  if (r.freq === 'DAILY') return 'DAILY';
  if (r.freq === 'MONTHLY') return 'MONTHLY';
  if (r.freq === 'WEEKLY') {
    if (r.byDay.length === 0) return 'WEEKLY';
    if (r.byDay.length === 5 && WEEKDAYS.every((d) => r.byDay.includes(d))) return 'WEEKDAYS';
  }
  return 'CUSTOM';
}

export function presetRule(p: Preset): string | undefined {
  switch (p) {
    case 'DAILY': return 'FREQ=DAILY';
    case 'WEEKDAYS': return 'FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR';
    case 'WEEKLY': return 'FREQ=WEEKLY';
    case 'MONTHLY': return 'FREQ=MONTHLY';
    default: return undefined;
  }
}
