import { useId } from 'react';
import {
  buildRrule, DAY_CODES, describeRrule, parseRrule, presetOf, presetRule, type DayCode, type Freq, type Preset, type Repeat,
} from '../lib/rrule';

const DAY_SHORT: Record<DayCode, string> = { MO: 'Mon', TU: 'Tue', WE: 'Wed', TH: 'Thu', FR: 'Fri', SA: 'Sat', SU: 'Sun' };
const UNITS: Record<Freq, string> = { DAILY: 'days', WEEKLY: 'weeks', MONTHLY: 'months', YEARLY: 'years' };

/** W-11: presets plus a custom rule (every N, days of the week, ends never / on a date / after N times). */
export function RepeatPicker({ value, onChange, disabled }: {
  value: string | undefined; onChange: (rule: string | undefined) => void; disabled?: boolean;
}) {
  const id = useId();
  const preset = presetOf(value);
  const custom: Repeat = parseRrule(value) ?? { freq: 'WEEKLY', interval: 1, byDay: [] };
  const update = (patch: Partial<Repeat>) => onChange(buildRrule({ ...custom, ...patch }));
  const ends = custom.until ? 'ON' : custom.count ? 'AFTER' : 'NEVER';

  const choose = (p: Preset) => {
    if (p === 'NONE') onChange(undefined);
    else if (p === 'CUSTOM') onChange(buildRrule({ freq: 'WEEKLY', interval: 2, byDay: [] }));
    else onChange(presetRule(p));
  };

  return (
    <div>
      <label htmlFor={id} className="label">Repeat</label>
      <select id={id} className="input" value={preset} disabled={disabled} onChange={(e) => choose(e.target.value as Preset)}>
        <option value="NONE">Does not repeat</option>
        <option value="DAILY">Every day</option>
        <option value="WEEKDAYS">Every weekday (Mon to Fri)</option>
        <option value="WEEKLY">Every week</option>
        <option value="MONTHLY">Every month</option>
        <option value="CUSTOM">Custom</option>
      </select>

      {preset === 'CUSTOM' && (
        <div className="mt-3 flex flex-col gap-3 rounded-[10px] border border-line p-3">
          <div className="flex flex-wrap items-center gap-2 text-sm">
            <label htmlFor={`${id}-n`}>Every</label>
            <input id={`${id}-n`} type="number" min={1} max={999} className="input w-20" disabled={disabled}
              value={custom.interval} onChange={(e) => update({ interval: Math.max(1, Number(e.target.value) || 1) })} />
            <select aria-label="Unit" className="input w-32" disabled={disabled} value={custom.freq}
              onChange={(e) => update({ freq: e.target.value as Freq })}>
              {(Object.keys(UNITS) as Freq[]).map((f) => <option key={f} value={f}>{UNITS[f]}</option>)}
            </select>
          </div>

          {custom.freq === 'WEEKLY' && (
            <fieldset className="m-0 border-0 p-0">
              <legend className="mb-1 text-sm text-muted">On these days (leave empty to use the start day)</legend>
              <div className="flex flex-wrap gap-2">
                {DAY_CODES.map((d) => {
                  const on = custom.byDay.includes(d);
                  return (
                    <button key={d} type="button" aria-pressed={on} disabled={disabled}
                      className={`btn min-w-12 rounded-full px-3 ${on ? 'border-ink bg-ink text-surface hover:!bg-ink' : ''}`}
                      onClick={() => update({ byDay: on ? custom.byDay.filter((x) => x !== d) : [...custom.byDay, d] })}>
                      {DAY_SHORT[d]}
                    </button>
                  );
                })}
              </div>
            </fieldset>
          )}

          <div className="flex flex-wrap items-center gap-2 text-sm">
            <label htmlFor={`${id}-end`}>Ends</label>
            <select id={`${id}-end`} className="input w-36" disabled={disabled} value={ends}
              onChange={(e) => {
                const v = e.target.value;
                if (v === 'NEVER') update({ until: undefined, count: undefined });
                if (v === 'AFTER') update({ until: undefined, count: 10 });
                if (v === 'ON') {
                  const d = new Date(); d.setMonth(d.getMonth() + 3);
                  update({ count: undefined, until: d.toISOString().slice(0, 10) });
                }
              }}>
              <option value="NEVER">Never</option>
              <option value="ON">On a date</option>
              <option value="AFTER">After</option>
            </select>
            {ends === 'ON' && (
              <input type="date" aria-label="End date" className="input w-44" disabled={disabled} value={custom.until ?? ''}
                onChange={(e) => update({ until: e.target.value || undefined, count: undefined })} />
            )}
            {ends === 'AFTER' && (
              <>
                <input type="number" min={1} max={1000} aria-label="Number of times" className="input w-24" disabled={disabled}
                  value={custom.count ?? 10} onChange={(e) => update({ count: Math.max(1, Number(e.target.value) || 1), until: undefined })} />
                <span>times</span>
              </>
            )}
          </div>
          <p className="m-0 text-sm text-muted">{describeRrule(value)}</p>
        </div>
      )}
    </div>
  );
}
