import { describe, expect, it } from 'vitest';
import { buildRrule, describeRrule, parseRrule, presetOf, presetRule } from './rrule';

describe('rrule', () => {
  it('round-trips a weekly rule with days and an end date', () => {
    const rule = 'FREQ=WEEKLY;INTERVAL=2;BYDAY=MO,WE;UNTIL=20270228';
    const parsed = parseRrule(rule)!;
    expect(parsed).toEqual({ freq: 'WEEKLY', interval: 2, byDay: ['MO', 'WE'], until: '2027-02-28', count: undefined });
    expect(buildRrule(parsed)).toBe(rule);
  });

  it('writes COUNT only when there is no end date', () => {
    expect(buildRrule({ freq: 'DAILY', interval: 1, byDay: [], count: 5 })).toBe('FREQ=DAILY;COUNT=5');
    expect(buildRrule({ freq: 'DAILY', interval: 1, byDay: [], count: 5, until: '2027-01-01' })).toBe('FREQ=DAILY;UNTIL=20270101');
  });

  it('ignores BYDAY unless the rule is weekly', () => {
    expect(buildRrule({ freq: 'MONTHLY', interval: 1, byDay: ['MO'] })).toBe('FREQ=MONTHLY');
  });

  it('describes rules in plain words', () => {
    expect(describeRrule(undefined)).toBe('Does not repeat');
    expect(describeRrule('FREQ=DAILY')).toBe('Every day');
    expect(describeRrule('FREQ=WEEKLY;BYDAY=MO,TU,WE,TH,FR')).toBe('Every weekday');
    expect(describeRrule('FREQ=WEEKLY;BYDAY=TH')).toBe('Every week on Thursday');
    expect(describeRrule('FREQ=MONTHLY;INTERVAL=3;COUNT=4')).toBe('Every 3 months, 4 times');
  });

  it('maps presets both ways', () => {
    for (const p of ['DAILY', 'WEEKDAYS', 'WEEKLY', 'MONTHLY'] as const) {
      expect(presetOf(presetRule(p))).toBe(p);
    }
    expect(presetOf(undefined)).toBe('NONE');
    expect(presetOf('FREQ=WEEKLY;BYDAY=SA')).toBe('CUSTOM');
  });
});
