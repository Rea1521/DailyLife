// Places timed events inside one day column: overlapping events share the width side by side.

export interface Segment<T> { item: T; start: number; end: number }   // minutes from midnight
export interface Placed<T> extends Segment<T> { column: number; columns: number }

/** The part of [startMs, endMs) that falls on the day starting at dayStartMs, in minutes; null if none. */
export function clipToDay(startMs: number, endMs: number, dayStartMs: number): { start: number; end: number } | null {
  const dayEnd = dayStartMs + 24 * 60 * 60_000;
  const s = Math.max(startMs, dayStartMs);
  const e = Math.min(endMs, dayEnd);
  if (e <= s) return null;
  return { start: Math.round((s - dayStartMs) / 60_000), end: Math.round((e - dayStartMs) / 60_000) };
}

export function layoutDay<T>(segments: Segment<T>[]): Placed<T>[] {
  const sorted = [...segments].sort((a, b) => a.start - b.start || b.end - a.end);
  const out: Placed<T>[] = [];
  let cluster: Placed<T>[] = [];
  let clusterEnd = -1;
  let columnEnds: number[] = [];

  const flush = () => {
    for (const p of cluster) p.columns = columnEnds.length;
    out.push(...cluster);
    cluster = [];
    columnEnds = [];
  };

  for (const seg of sorted) {
    if (cluster.length > 0 && seg.start >= clusterEnd) flush();
    let column = columnEnds.findIndex((end) => end <= seg.start);
    if (column === -1) { column = columnEnds.length; columnEnds.push(seg.end); } else columnEnds[column] = seg.end;
    cluster.push({ ...seg, column, columns: 1 });
    clusterEnd = Math.max(clusterEnd, seg.end);
  }
  flush();
  return out;
}
