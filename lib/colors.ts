/* Paletas personalizables (sobrio, pastel, metálico y neón) adaptadas a modo claro y oscuro. */
import type { CSSProperties } from 'react';
import type { AppState, ColorChoice, ColorKey, ColorStyle } from '../types';

export const CTYPES: Array<{ k: ColorKey; n: string }> = [
  { k: 'work', n: 'Trabajo día' },
  { k: 'night', n: 'Trabajo noche' },
  { k: 'rest', n: 'Libre' },
  { k: 'extra', n: 'Descanso adicional' },
  { k: 'ot', n: 'Turno extra' },
];

/** Los 5 primeros colores de cada familia corresponden a: día, noche, libre, adicional, extra. */
export const FAMS: Record<ColorStyle, { n: string; c: Array<[string, string]> }> = {
  sobrio: { n: 'Sobrio', c: [['#5b7fc0', 'Pizarra'], ['#6c74b4', 'Índigo'], ['#5f9e7a', 'Salvia'], ['#4f9696', 'Petróleo'], ['#c4665c', 'Terracota'], ['#c2a26a', 'Arena'], ['#9a72a4', 'Ciruela'], ['#80868f', 'Gris']] },
  pastel: { n: 'Pastel', c: [['#a7cbf2', 'Cielo'], ['#c9b6f2', 'Lavanda'], ['#a8e6c4', 'Menta'], ['#a6e3e0', 'Aqua'], ['#f4a7b2', 'Rosa'], ['#f8c9a4', 'Durazno'], ['#f3e8a0', 'Limón'], ['#e3b5e8', 'Lila']] },
  metalico: { n: 'Metálico', c: [['#6f87a6', 'Acero'], ['#5b6270', 'Grafito'], ['#3f8f74', 'Esmeralda'], ['#a8adb4', 'Plata'], ['#b8643f', 'Cobre'], ['#c9a227', 'Oro'], ['#c48b8b', 'Oro rosa'], ['#8c6a3f', 'Bronce']] },
  neon: { n: 'Neón', c: [['#2979ff', 'Azul'], ['#b026ff', 'Violeta'], ['#39ff14', 'Verde'], ['#00e5ff', 'Cian'], ['#ff1744', 'Rojo'], ['#ff2bd6', 'Rosa'], ['#f5ff00', 'Amarillo'], ['#ff8a00', 'Naranja']] },
};

const hx = (h: string) => [1, 3, 5].map(i => parseInt(h.slice(i, i + 2), 16));
const toHex = (a: number[]) => '#' + a.map(v => Math.round(Math.max(0, Math.min(255, v))).toString(16).padStart(2, '0')).join('');
const mix = (c: string, t: string, f: number) => { const a = hx(c), b = hx(t); return toHex(a.map((v, i) => v + (b[i] - v) * f)); };
const rgba = (c: string, a: number) => 'rgba(' + hx(c).join(',') + ',' + a + ')';
const W = '#ffffff', K = '#000000';

interface Derived { bg: string; fg: string; bd: string; glow?: string }

function derive(c: string, s: ColorStyle, dark: boolean): Derived {
  if (s === 'pastel') return dark ? { bg: mix(c, K, .62), fg: mix(c, W, .15), bd: c } : { bg: mix(c, W, .45), fg: mix(c, K, .62), bd: mix(c, K, .15) };
  if (s === 'metalico') {
    const g = (a: string, b: string, x: string, d: string) => `linear-gradient(140deg,${a} 0%,${b} 42%,${x} 52%,${d} 100%)`;
    return dark
      ? { bg: g(mix(c, K, .45), mix(c, K, .72), mix(c, K, .35), mix(c, K, .65)), fg: mix(c, W, .6), bd: c }
      : { bg: g(mix(c, W, .55), mix(c, W, .22), mix(c, W, .78), mix(c, W, .4)), fg: mix(c, K, .62), bd: mix(c, K, .1) };
  }
  if (s === 'neon') return dark
    ? { bg: mix(c, K, .84), fg: c, bd: c, glow: `inset 0 0 0 1px ${rgba(c, .85)},0 0 10px ${rgba(c, .35)}` }
    : { bg: mix(c, W, .84), fg: mix(c, K, .32), bd: c, glow: `inset 0 0 0 1.5px ${c},0 0 8px ${rgba(c, .45)}` };
  return dark ? { bg: mix(c, K, .82), fg: mix(c, W, .35), bd: mix(c, K, .2) } : { bg: mix(c, W, .86), fg: mix(c, K, .38), bd: c };
}

export function swatchStyle(c: string, s: ColorStyle): CSSProperties {
  if (s === 'metalico') return { background: `linear-gradient(135deg,${mix(c, W, .55)},${c} 45%,${mix(c, W, .7)} 55%,${mix(c, K, .25)})` };
  if (s === 'neon') return { background: c, boxShadow: `0 0 12px ${rgba(c, .7)}` };
  return { background: c };
}

export const curColor = (S: AppState, k: ColorKey): ColorChoice =>
  S.colors?.[k] || { c: FAMS.sobrio.c[CTYPES.findIndex(t => t.k === k)][0], s: 'sobrio' };

/** Escribe las variables CSS --{tipo}-bg/fg/bd/glow en <html>. */
export function applyColors(S: AppState, dark: boolean) {
  const st = document.documentElement.style;
  CTYPES.forEach(t => {
    ['bg', 'fg', 'bd', 'glow'].forEach(p => st.removeProperty(`--${t.k}-${p}`));
    const v = S.colors?.[t.k];
    if (!v) return;
    const d = derive(v.c, v.s, dark);
    st.setProperty(`--${t.k}-bg`, d.bg);
    st.setProperty(`--${t.k}-fg`, d.fg);
    st.setProperty(`--${t.k}-bd`, d.bd);
    if (d.glow) st.setProperty(`--${t.k}-glow`, d.glow);
  });
}
