/* Calendario mensual que sigue al dedo: desliza para cambiar de mes, pellizca para cambiar el tamaño. */
import React, { forwardRef, memo, useImperativeHandle, useRef } from 'react';
import { flushSync } from 'react-dom';
import type { DayInfo } from '../types';
import { Engine } from '../lib/engine';
import { EXTRA_TYPES, WD_SHORT, addMonths, crossesMidnight, daysIn, dnum, dstr, fmtH, fmtLong, tShort, weekdayMon, ymKey } from '../lib/dates';

const reduceMotion = () => window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;

export interface PagerHandle {
  /** Cambia de mes con animación: dir = -1 anterior, 1 siguiente. */
  go: (dir: -1 | 1) => void;
  /** Animación de entrada tras un salto directo a otro mes. */
  enter: (dir: number) => void;
}

interface Props {
  E: Engine;
  y: number;
  m: number;
  today: string;
  onMonth: (dir: -1 | 1) => void;
  onDay: (ds: string) => void;
  onPinch: (delta: 1 | -1) => void;
}

function cellView(info: DayInfo, E: Engine) {
  const f = E.flow(info.ds);
  let cls = '', lbl = '', aria = fmtLong(info.ds), marks: string[] = [];
  if (info.kind === 'work') {
    const s = info.shift!, night = s.shiftType === 'noche', entry = f.firstEntry && crossesMidnight(s);
    cls = 'work' + (night ? ' night' : '');
    lbl = entry ? 'Entra ' + tShort(s.startTime) : (night ? '☾ ' : '') + fmtH(info.hours);
    if (entry) aria += ', descansas de día e ingresas a las ' + s.startTime;
    if (f.exit) aria += ', sales a las ' + f.exit + ' y vuelves a ingresar';
    aria += ', ' + (night ? 'turno noche ' : 'turno día ') + s.startTime + ' a ' + s.endTime;
    if (info.edited) { marks.push('edit-mark'); aria += ', horario modificado'; }
  } else if (info.kind === 'rest') {
    cls = 'rest';
    lbl = f.exit ? 'Sale ' + tShort(f.exit) : 'Libre';
    aria += f.exit ? ', sales a las ' + f.exit + ' y descansas' : ', día libre';
  } else if (info.kind === 'extra') {
    const t = EXTRA_TYPES[info.extra!.type];
    cls = 'extra';
    lbl = t.short;
    if (info.extra!.note) marks.push('note-dot');
    if (info.extra!.behavior === 'shift') marks.push('shift-mark');
    aria += ', descanso adicional: ' + t.label;
  } else if (info.kind === 'ot') {
    cls = 'ot';
    lbl = (info.ot!.shiftType === 'noche' ? '☾ ' : '') + '+' + fmtH(info.hours);
    if (info.ot!.note) marks.push('note-dot');
    aria += ', turno extra ' + info.ot!.startTime + ' a ' + info.ot!.endTime;
  } else if (info.kind === 'off') {
    cls = 'off';
    aria += ', mes desactivado';
  } else cls = 'none';
  if (info.anchor) { marks.push('start-mark'); aria += ', inicio de ciclo'; }
  return { cls, lbl, aria, marks };
}

const MonthGrid = memo(function MonthGrid({ E, y, m, today, active }: { E: Engine; y: number; m: number; today: string; active: boolean }) {
  const key = ymKey(y, m), lead = weekdayMon(key + '-01'), n = daysIn(y, m);
  const first = dnum(key + '-01');
  const cells: React.ReactNode[] = [];
  for (let i = 0; i < 42; i++) {
    const dn = first - lead + i, ds = dstr(dn), inMonth = i >= lead && i < lead + n;
    if (!inMonth) {
      cells.push(<div key={i} className="cell out" aria-hidden="true"><span className="dn">{+ds.slice(8)}</span></div>);
      continue;
    }
    const info = E.info(ds), v = cellView(info, E);
    cells.push(
      <button key={i} type="button" data-d={ds} tabIndex={active ? 0 : -1}
        className={'cell rp ' + v.cls + (ds === today ? ' today' : '')} aria-label={v.aria + (ds === today ? ', hoy' : '')}
        style={{ '--i': i } as React.CSSProperties}>
        <span className="dn">{i - lead + 1}</span>
        {v.lbl && <span className="lbl">{v.lbl}</span>}
        {v.marks.map(k => <i key={k} className={k}>{k === 'shift-mark' ? '↻' : null}</i>)}
      </button>,
    );
  }
  return <div className="grid">{cells}</div>;
});

export const MonthPager = forwardRef<PagerHandle, Props>(function MonthPager({ E, y, m, today, onMonth, onDay, onPinch }, ref) {
  const wrap = useRef<HTMLDivElement>(null);
  const track = useRef<HTMLDivElement>(null);
  const busy = useRef(false);
  const g = useRef<{ x0: number; y0: number; dx: number; lastX: number; lastT: number; v: number; mode: '' | 'h' | 'v' } | null>(null);
  const suppressClick = useRef(0);
  const pointers = useRef(new Map<number, { x: number; y: number }>());
  const pinch0 = useRef(0);

  const setX = (px: number, animate: boolean) => {
    const t = track.current!;
    t.style.transition = animate ? 'transform .34s cubic-bezier(.2,.8,.2,1)' : 'none';
    t.style.transform = `translate3d(calc(-33.3333% + ${px}px),0,0)`;
  };

  const settle = (dir: -1 | 0 | 1) => {
    const t = track.current!, w = wrap.current!.clientWidth;
    if (!dir) { setX(0, true); return; }
    if (reduceMotion()) { onMonth(dir); return; }
    busy.current = true;
    setX(-dir * w, true);
    const done = () => {
      t.removeEventListener('transitionend', done);
      clearTimeout(timer);
      flushSync(() => onMonth(dir));
      setX(0, false);
      busy.current = false;
    };
    const timer = setTimeout(done, 450);
    t.addEventListener('transitionend', done);
  };

  useImperativeHandle(ref, () => ({
    go: dir => { if (!busy.current) settle(dir); },
    enter: dir => {
      const el = track.current?.children[1] as HTMLElement | undefined;
      if (!el || reduceMotion()) return;
      el.animate(
        [{ transform: `translateX(${dir * 28}px)`, opacity: 0 }, { transform: 'none', opacity: 1 }],
        { duration: 320, easing: 'cubic-bezier(.05,.7,.1,1)' },
      );
    },
  }));

  const onDown = (e: React.PointerEvent) => {
    pointers.current.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (pointers.current.size === 2) {
      g.current = null;
      setX(0, true);
      const [a, b] = [...pointers.current.values()];
      pinch0.current = Math.hypot(a.x - b.x, a.y - b.y);
      return;
    }
    if (busy.current || pointers.current.size > 1) return;
    g.current = { x0: e.clientX, y0: e.clientY, dx: 0, lastX: e.clientX, lastT: performance.now(), v: 0, mode: '' };
  };

  const onMove = (e: React.PointerEvent) => {
    if (pointers.current.has(e.pointerId)) pointers.current.set(e.pointerId, { x: e.clientX, y: e.clientY });
    if (pointers.current.size === 2 && pinch0.current) {
      const [a, b] = [...pointers.current.values()];
      const d = Math.hypot(a.x - b.x, a.y - b.y), r = d / pinch0.current;
      if (r > 1.18 || r < 0.85) { onPinch(r > 1 ? 1 : -1); pinch0.current = d; }
      return;
    }
    const s = g.current;
    if (!s) return;
    const dx = e.clientX - s.x0, dy = e.clientY - s.y0;
    if (!s.mode) {
      if (Math.abs(dx) < 8 && Math.abs(dy) < 8) return;
      s.mode = Math.abs(dx) > Math.abs(dy) ? 'h' : 'v';
      if (s.mode === 'h') (e.currentTarget as Element).setPointerCapture(e.pointerId);
    }
    if (s.mode !== 'h') return;
    const now = performance.now();
    s.v = (e.clientX - s.lastX) / Math.max(1, now - s.lastT);
    s.lastX = e.clientX;
    s.lastT = now;
    s.dx = dx;
    setX(dx, false);
  };

  const onUp = (e: React.PointerEvent) => {
    pointers.current.delete(e.pointerId);
    if (pointers.current.size < 2) pinch0.current = 0;
    const s = g.current;
    g.current = null;
    if (!s || s.mode !== 'h') return;
    suppressClick.current = Date.now();
    const w = wrap.current!.clientWidth;
    const dir: -1 | 0 | 1 = s.dx < -w * 0.2 || s.v < -0.45 ? 1 : s.dx > w * 0.2 || s.v > 0.45 ? -1 : 0;
    settle(dir);
  };

  const onClick = (e: React.MouseEvent) => {
    if (Date.now() - suppressClick.current < 350) return;
    const b = (e.target as HTMLElement).closest('[data-d]') as HTMLElement | null;
    if (b?.dataset.d) onDay(b.dataset.d);
  };

  const months = [addMonths(y, m, -1), { y, m }, addMonths(y, m, 1)];
  return (
    <div className="pager">
      <div className="weekdays">{WD_SHORT.map((w, i) => <span key={i} className={i > 4 ? 'we' : ''}>{w}</span>)}</div>
      <div ref={wrap} className="pager-wrap" onPointerDown={onDown} onPointerMove={onMove} onPointerUp={onUp} onPointerCancel={onUp} onClick={onClick}>
        <div ref={track} className="pager-track">
          {months.map((p, i) => (
            <div key={ymKey(p.y, p.m)} className="pager-page" aria-hidden={i !== 1}>
              <MonthGrid E={E} y={p.y} m={p.m} today={today} active={i === 1} />
            </div>
          ))}
        </div>
      </div>
    </div>
  );
});
