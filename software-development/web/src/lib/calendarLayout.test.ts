import { describe, expect, it } from 'vitest';
import { clipToDay, layoutDay } from './calendarLayout';

describe('calendar layout', () => {
  it('gives overlapping events their own columns and lets later ones reuse space', () => {
    const placed = layoutDay([
      { item: 'a', start: 540, end: 660 },   // 09:00 - 11:00
      { item: 'b', start: 600, end: 720 },   // 10:00 - 12:00 overlaps a
      { item: 'c', start: 660, end: 690 },   // 11:00 - 11:30 fits under a
      { item: 'd', start: 840, end: 900 },   // 14:00 alone
    ]);
    const by = Object.fromEntries(placed.map((p) => [p.item, p]));
    expect([by.a.column, by.a.columns]).toEqual([0, 2]);
    expect([by.b.column, by.b.columns]).toEqual([1, 2]);
    expect([by.c.column, by.c.columns]).toEqual([0, 2]);
    expect([by.d.column, by.d.columns]).toEqual([0, 1]);
  });

  it('clips an event that runs past midnight to each day', () => {
    const day = new Date(2026, 10, 12).getTime();
    const start = new Date(2026, 10, 12, 22, 0).getTime();
    const end = new Date(2026, 10, 13, 1, 0).getTime();
    expect(clipToDay(start, end, day)).toEqual({ start: 1320, end: 1440 });
    expect(clipToDay(start, end, day + 86_400_000)).toEqual({ start: 0, end: 60 });
    expect(clipToDay(start, end, day - 86_400_000)).toBeNull();
  });
});
