/* Piezas de interfaz reutilizables con estilo Material 3 para Android. */
import React, { CSSProperties, ReactNode } from 'react';
import { buzz } from '../lib/store';

const PATHS = {
  close: 'M19 6.4 17.6 5 12 10.6 6.4 5 5 6.4 10.6 12 5 17.6 6.4 19 12 13.4 17.6 19 19 17.6 13.4 12z',
  del: 'M6 19a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z',
  tune: 'M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z',
  play: 'M8 5v14l11-7z',
  undo: 'M12.5 8c-2.65 0-5.05 1-6.9 2.6L2 7v9h9l-3.62-3.62A7.96 7.96 0 0 1 12.5 10c3.54 0 6.55 2.31 7.6 5.5l2.37-.78C21.08 10.53 17.15 8 12.5 8z',
  share: 'M18 16.1c-.8 0-1.4.3-2 .8l-7.1-4.2c.1-.2.1-.5.1-.7s0-.5-.1-.7L16 7.2c.5.5 1.2.8 2 .8a3 3 0 1 0-3-3c0 .2 0 .5.1.7L8 9.8A3 3 0 1 0 8 14.2l7.1 4.2c-.1.2-.1.4-.1.6a2.9 2.9 0 1 0 2.9-2.9z',
  left: 'M15.4 7.4 14 6l-6 6 6 6 1.4-1.4-4.6-4.6z',
  right: 'M8.6 16.6 10 18l6-6-6-6-1.4 1.4 4.6 4.6z',
  down: 'M7.4 8.6 12 13.2l4.6-4.6L18 10l-6 6-6-6z',
  check: 'M9 16.2 4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4z',
  cal: 'M19 4h-1V2h-2v2H8V2H6v2H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2zm0 16H5V10h14v10zm0-12H5V6h14v2z',
  install: 'M5 20h14v-2H5v2zm7-18v10.2l-3.6-3.6L7 10l5 5 5-5-1.4-1.4-3.6 3.6V2h-2z',
};
export type IconName = keyof typeof PATHS;

export const Icon = ({ name, size = 22 }: { name: IconName; size?: number }) => (
  <svg viewBox="0 0 24 24" width={size} height={size} aria-hidden="true"><path d={PATHS[name]} /></svg>
);

interface SegOpt<T extends string> { v: T; label: ReactNode }

/** Control segmentado con indicador que se desliza. */
export function Segmented<T extends string>({ options, value, onChange, small, label }: {
  options: SegOpt<T>[]; value: T; onChange: (v: T) => void; small?: boolean; label?: string;
}) {
  const i = Math.max(0, options.findIndex(o => o.v === value));
  return (
    <div className={'seg' + (small ? ' mini' : '')} role="radiogroup" aria-label={label}
      style={{ '--n': options.length, '--i': i } as CSSProperties}>
      <span className="seg-thumb" aria-hidden="true" />
      {options.map(o => (
        <button key={o.v} type="button" role="radio" aria-checked={o.v === value} className={o.v === value ? 'active' : ''}
          onClick={() => { if (o.v !== value) { buzz(); onChange(o.v); } }}>
          {o.label}
        </button>
      ))}
    </div>
  );
}

export function Switch({ checked, onChange, title, sub }: { checked: boolean; onChange: (v: boolean) => void; title: string; sub?: string }) {
  return (
    <label className="switch-row rp">
      <span><b>{title}</b>{sub && <small>{sub}</small>}</span>
      <input type="checkbox" className="sw" checked={checked} onChange={e => { buzz(); onChange(e.target.checked); }} />
    </label>
  );
}

export function Stepper({ label, value, min, max = 99, onChange }: { label: string; value: number; min: number; max?: number; onChange: (v: number) => void }) {
  const set = (v: number) => onChange(Math.max(min, Math.min(max, v)));
  return (
    <div className="stepper-wrap">
      <span>{label}</span>
      <div className="stepper">
        <button type="button" className="rp" aria-label="Restar" onClick={() => { buzz(); set(value - 1); }}>−</button>
        <input type="number" inputMode="numeric" min={min} max={max} value={value} aria-label={label}
          onFocus={e => e.target.select()}
          onChange={e => { const v = parseInt(e.target.value, 10); if (!isNaN(v)) set(v); }} />
        <button type="button" className="rp" aria-label="Sumar" onClick={() => { buzz(); set(value + 1); }}>+</button>
      </div>
    </div>
  );
}

export const Label = ({ children }: { children: ReactNode }) => <div className="label">{children}</div>;

export const SheetTop = ({ title, onClose, children }: { title: ReactNode; onClose: () => void; children?: ReactNode }) => (
  <div className="sheet-top">
    <div className="sheet-title"><h3>{title}</h3>{children}</div>
    <button type="button" className="icon-btn rp" onClick={onClose} aria-label="Cerrar"><Icon name="close" /></button>
  </div>
);

/** Onda táctil (ripple) de Android para todo elemento con la clase .rp */
export function setupRipple() {
  const reduce = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
  if (reduce) return;
  document.addEventListener('pointerdown', e => {
    const el = (e.target as HTMLElement).closest?.('.rp') as HTMLElement | null;
    if (!el || (el as HTMLButtonElement).disabled) return;
    const r = el.getBoundingClientRect();
    const size = Math.max(r.width, r.height) * 2.2;
    const s = document.createElement('span');
    s.className = 'ripple';
    s.style.cssText = `width:${size}px;height:${size}px;left:${e.clientX - r.left - size / 2}px;top:${e.clientY - r.top - size / 2}px`;
    el.appendChild(s);
    const end = () => {
      s.classList.add('out');
      setTimeout(() => s.remove(), 420);
      window.removeEventListener('pointerup', end);
      window.removeEventListener('pointercancel', end);
    };
    window.addEventListener('pointerup', end);
    window.addEventListener('pointercancel', end);
  }, { passive: true });
}
