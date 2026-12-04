/* Motor de turnos: calcula qué es cada día según la pauta, reinicios y días especiales. */
import type { AppState, CycleConfig, DayInfo, Flow, FlowMsg, Shift, Stats } from '../types';
import { MONTHS_S, WD_LONG, crossesMidnight, daysIn, dnum, dstr, fmtH, pad, shiftHours, weekdayMon, ymKey } from './dates';

interface Mark { n: number; ym: string }
interface CfgRef { cfg: CycleConfig; indep: boolean; ym: string }

export class Engine {
  private shiftList: Mark[];
  private anchorList: Mark[];
  private memo = new Map<string, DayInfo>();

  constructor(public readonly S: AppState) {
    this.shiftList = Object.keys(S.extras)
      .filter(k => S.extras[k].behavior === 'shift')
      .map(k => ({ n: dnum(k), ym: k.slice(0, 7) }))
      .sort((a, b) => a.n - b.n);
    this.anchorList = Object.keys(S.anchors)
      .map(k => ({ n: dnum(k), ym: k.slice(0, 7) }))
      .sort((a, b) => a.n - b.n);
  }

  cfgFor(ds: string): CfgRef {
    const ym = ds.slice(0, 7);
    if (this.S.mode === 'independent' && this.S.months[ym]) return { cfg: this.S.months[ym], indep: true, ym };
    return { cfg: this.S.global, indep: false, ym };
  }

  /** Un reinicio o desplazamiento afecta a la pauta c. */
  private applies(x: Mark, c: CfgRef) {
    if (c.indep) return x.ym === c.ym;
    return !(this.S.mode === 'independent' && this.S.months[x.ym]);
  }

  info(ds: string): DayInfo {
    const hit = this.memo.get(ds);
    if (hit) return hit;
    const r = this.compute(ds);
    this.memo.set(ds, r);
    return r;
  }

  private compute(ds: string): DayInfo {
    const S = this.S, c = this.cfgFor(ds), cfg = c.cfg, n = dnum(ds);
    const base: DayInfo = { ds, kind: 'none', cfg, indep: c.indep, hours: 0, anchor: false };
    const ot = S.overtime[ds];
    if (ot) return { ...base, kind: 'ot', ot, hours: shiftHours(ot) };
    const extra = S.extras[ds];
    if (extra) return { ...base, kind: 'extra', extra };
    if (c.indep && cfg.enabled === false) return { ...base, kind: 'off' };
    const st0 = dnum(cfg.start);
    if (n < st0) return base;
    let st = st0;
    for (const a of this.anchorList) {
      if (a.n > n) break;
      if (a.n < st0 || !this.applies(a, c)) continue;
      st = a.n;
    }
    base.anchor = n === st;
    let sh = 0;
    for (const x of this.shiftList) {
      if (x.n >= n) break;
      if (x.n < st || !this.applies(x, c)) continue;
      sh++;
    }
    const L = cfg.work + cfg.rest, pos = (((n - st - sh) % L) + L) % L;
    if (pos < cfg.work) {
      const ed = S.dayEdits[ds];
      const shift: Shift = {
        startTime: ed?.startTime || cfg.startTime,
        endTime: ed?.endTime || cfg.endTime,
        shiftType: ed?.shiftType || cfg.shiftType,
      };
      return { ...base, kind: 'work', shift, edited: !!ed, hours: shiftHours(shift) };
    }
    return { ...base, kind: 'rest' };
  }

  /** Lo que sería el día sin descanso adicional ni turno extra. */
  natural(ds: string): DayInfo {
    const extras = { ...this.S.extras }, overtime = { ...this.S.overtime };
    delete extras[ds];
    delete overtime[ds];
    return new Engine({ ...this.S, extras, overtime }).info(ds);
  }

  flow(ds: string): Flow {
    const i = this.info(ds), p = this.info(dstr(dnum(ds) - 1));
    const ps = shiftOf(p), cs = shiftOf(i);
    return { info: i, exit: ps && crossesMidnight(ps) ? ps.endTime : null, cur: cs, firstEntry: !!cs && !ps };
  }

  isStartDay(ds: string) {
    return ds === this.cfgFor(ds).cfg.start || !!this.S.anchors[ds];
  }

  statsRange(a: number, b: number): Stats {
    const r: Stats = { work: 0, hours: 0, rest: 0, extra: 0, ot: 0 };
    for (let n = a; n <= b; n++) {
      const i = this.info(dstr(n));
      if (i.kind === 'work') { r.work++; r.hours += i.hours; }
      else if (i.kind === 'ot') { r.ot++; r.hours += i.hours; }
      else if (i.kind === 'rest') r.rest++;
      else if (i.kind === 'extra') r.extra++;
    }
    return r;
  }

  monthStats(y: number, m: number) {
    const a = dnum(ymKey(y, m) + '-01');
    return this.statsRange(a, a + daysIn(y, m) - 1);
  }

  yearStats(y: number) {
    const months: Stats[] = [];
    const total: Stats = { work: 0, hours: 0, rest: 0, extra: 0, ot: 0 };
    for (let m = 0; m < 12; m++) {
      const r = this.monthStats(y, m);
      months.push(r);
      (Object.keys(total) as Array<keyof Stats>).forEach(k => { total[k] += r[k]; });
    }
    return { months, total };
  }

  firstWorkDay(y: number, m: number) {
    for (let d = 1; d <= daysIn(y, m); d++) {
      const ds = ymKey(y, m) + '-' + pad(d);
      if (this.info(ds).kind === 'work') return ds;
    }
    return null;
  }

  /** Texto del próximo ingreso a partir de mañana. */
  nextEntry(ds: string) {
    const tn = dnum(ds);
    for (let k = 1; k <= 120; k++) {
      const d = dstr(tn + k), cs = shiftOf(this.info(d));
      if (cs) {
        const when = k === 1 ? 'mañana' : WD_LONG[weekdayMon(d)].slice(0, 3).toLowerCase() + ' ' + +d.slice(8) + ' ' + MONTHS_S[+d.slice(5, 7) - 1].toLowerCase();
        return 'Próximo ingreso: ' + when + ' a las ' + cs.startTime + (k > 1 ? ' (en ' + k + ' días)' : '');
      }
    }
    return '';
  }
}

export const shiftOf = (i: DayInfo): Shift | null => (i.kind === 'work' ? i.shift! : i.kind === 'ot' ? i.ot! : null);

export function flowMsg(f: Flow): FlowMsg | null {
  const cs = f.cur, night = !!cs && crossesMidnight(cs);
  if (f.exit && cs) return { ic: '⇄', tone: 'work', t: 'Sales a las ' + f.exit + ' y vuelves a ingresar a las ' + cs.startTime, s: 'Mismo día de salida e ingreso' + (night ? ' · sales a las ' + cs.endTime + ' del día siguiente' : '') };
  if (f.exit) return { ic: '↗', tone: 'rest', t: 'Sales a las ' + f.exit + ' y luego descansas', s: 'Día de salida del turno de noche y descanso' };
  if (cs && f.firstEntry) return night
    ? { ic: '☾', tone: 'work', t: 'Descansas de día e ingresas a las ' + cs.startTime, s: 'Mismo día de descanso e ingreso · sales a las ' + cs.endTime + ' del día siguiente' }
    : { ic: '→', tone: 'work', t: 'Ingresas a las ' + cs.startTime, s: 'Primer día del bloque de trabajo · sales a las ' + cs.endTime };
  if (cs) return { ic: night ? '☾' : '•', tone: 'work', t: 'Trabajas de ' + cs.startTime + ' a ' + cs.endTime, s: night ? 'Sales al día siguiente' : 'Jornada de ' + fmtH(shiftHours(cs)) };
  if (f.info.kind === 'rest' || f.info.kind === 'extra') return { ic: '✓', tone: 'rest', t: 'Día libre completo', s: 'No ingresas a trabajar' };
  return null;
}
