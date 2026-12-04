/* Encabezado: mes y año, flechas, botón Hoy, aviso de guardado y tira de meses. */
import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import type { AppState } from '../types';
import { MONTHS, MONTHS_S, patternName, ymKey } from '../lib/dates';
import { onSaved } from '../lib/store';
import { Icon } from './ui';

interface Props {
  S: AppState;
  onPrev: () => void;
  onNext: () => void;
  onToday: () => void;
  onPicker: () => void;
  onMonth: (m: number) => void;
}

export function Header({ S, onPrev, onNext, onToday, onPicker, onMonth }: Props) {
  const { y, m } = S.view;
  const [saved, setSaved] = useState(false);
  const chips = useRef<HTMLDivElement>(null);
  const ind = useRef<HTMLSpanElement>(null);
  const first = useRef(true);

  useEffect(() => {
    let t: number | undefined;
    const off = onSaved(() => { setSaved(true); clearTimeout(t); t = window.setTimeout(() => setSaved(false), 1500); });
    return () => { off(); clearTimeout(t); };
  }, []);

  useLayoutEffect(() => {
    const box = chips.current, el = box?.querySelector<HTMLElement>('.mchip.active'), i = ind.current;
    if (!box || !el || !i) return;
    if (first.current) i.style.transition = 'none';
    i.style.width = el.offsetWidth + 'px';
    i.style.transform = `translateX(${el.offsetLeft}px)`;
    const left = el.offsetLeft - (box.clientWidth - el.offsetWidth) / 2;
    box.scrollTo({ left, behavior: first.current ? 'auto' : 'smooth' });
    if (first.current) { void i.offsetWidth; i.style.transition = ''; first.current = false; }
  }, [y, m]);

  const marks = new Set<number>();
  Object.keys(S.extras).concat(Object.keys(S.overtime)).forEach(k => { if (k.startsWith(y + '-')) marks.add(+k.slice(5, 7) - 1); });
  const mc = S.mode === 'independent' ? S.months[ymKey(y, m)] : null;

  return (
    <header className="top">
      <div className="top-row">
        <button type="button" className="title-btn" onClick={onPicker} aria-label="Elegir mes y año">
          <span className="mt" key={m}>{MONTHS[m]}</span>
          <span className="yt">
            {y}{mc ? (mc.enabled !== false ? ' · independiente ' + patternName(mc) : ' · sin turnos') : ''}
            <Icon name="down" size={18} />
            <span className={'saved' + (saved ? ' show' : '')}>✓ Guardado</span>
          </span>
        </button>
        <button type="button" className="icon-btn rp" onClick={onPrev} aria-label="Mes anterior"><Icon name="left" /></button>
        <button type="button" className="icon-btn rp" onClick={onNext} aria-label="Mes siguiente"><Icon name="right" /></button>
        <button type="button" className="today-btn rp" onClick={onToday}>Hoy</button>
      </div>
      <div className="months" ref={chips} role="tablist" aria-label="Meses">
        <span className="mchip-ind" ref={ind} aria-hidden="true" />
        {MONTHS_S.map((s, i) => (
          <button key={i} type="button" role="tab" aria-selected={i === m} className={'mchip' + (i === m ? ' active' : '')} onClick={() => onMonth(i)}>
            {s}{marks.has(i) && <i className="dot" />}
          </button>
        ))}
      </div>
    </header>
  );
}
