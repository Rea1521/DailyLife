import { describe, expect, it } from 'vitest';
import { formatWhen, fromLocalInput, offsetLabel, startOfWeek, toLocalInput } from './dates';

describe('dates', () => {
  it('starts the week on Monday', () => {
    const thursday = new Date(2026, 10, 12, 15, 30);
    const monday = startOfWeek(thursday);
    expect([monday.getFullYear(), monday.getMonth(), monday.getDate(), monday.getHours()]).toEqual([2026, 10, 9, 0]);
    expect(startOfWeek(new Date(2026, 10, 15)).getDate()).toBe(9); // Sunday belongs to the same week
  });

  it('round-trips datetime-local values', () => {
    const iso = fromLocalInput('2026-11-12T14:05')!;
    expect(toLocalInput(iso)).toBe('2026-11-12T14:05');
    expect(fromLocalInput('')).toBeUndefined();
  });

  it('names nearby days', () => {
    const now = new Date(2026, 10, 12, 10, 0);
    expect(formatWhen(new Date(2026, 10, 12, 14, 0).toISOString(), now)).toBe('Today, 14:00');
    expect(formatWhen(new Date(2026, 10, 13, 9, 0).toISOString(), now)).toBe('Tomorrow, 09:00');
    expect(formatWhen(new Date(2026, 10, 11, 16, 0).toISOString(), now)).toBe('Yesterday, 16:00');
  });

  it('labels reminder offsets', () => {
    expect(offsetLabel(0)).toBe('At the time');
    expect(offsetLabel(30)).toBe('30 minutes before');
    expect(offsetLabel(60)).toBe('1 hour before');
    expect(offsetLabel(2880)).toBe('2 days before');
  });
});
