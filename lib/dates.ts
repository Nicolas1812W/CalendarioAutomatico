/* Fechas como texto YYYY-MM-DD y números de día UTC (sin problemas de horario de verano). */
import type { ExtraType, PresetKey, Shift } from '../types';

export const MONTHS = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre'];
export const MONTHS_S = ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic'];
export const WD_LONG = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];
export const WD_SHORT = ['L', 'M', 'X', 'J', 'V', 'S', 'D'];

export const PRESETS: Record<Exclude<PresetKey, 'custom'>, [number, number]> = {
  '4x4': [4, 4],
  '5x2': [5, 2],
  '6x1': [6, 1],
  '7x7': [7, 7],
  '14x14': [14, 14],
};

export const EXTRA_TYPES: Record<ExtraType, { label: string; short: string; icon: string }> = {
  libre: { label: 'Día libre pedido', short: 'Libre+', icon: '🙋' },
  permiso: { label: 'Permiso administrativo', short: 'Permiso', icon: '📝' },
  feriado: { label: 'Feriado', short: 'Feriado', icon: '🎉' },
  vacaciones: { label: 'Vacaciones extra', short: 'Vacac.', icon: '🏖️' },
};

export const pad = (n: number) => String(n).padStart(2, '0');
export const todayStr = () => {
  const d = new Date();
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
};
export const dnum = (s: string) => {
  const p = s.split('-').map(Number);
  return Math.round(Date.UTC(p[0], p[1] - 1, p[2]) / 864e5);
};
export const dstr = (n: number) => new Date(n * 864e5).toISOString().slice(0, 10);
export const ymKey = (y: number, m: number) => y + '-' + pad(m + 1);
export const daysIn = (y: number, m: number) => new Date(Date.UTC(y, m + 1, 0)).getUTCDate();
export const weekdayMon = (ds: string) => (new Date(dnum(ds) * 864e5).getUTCDay() + 6) % 7;
export const clamp = (v: number, a: number, b: number) => Math.max(a, Math.min(b, v));
export const isDate = (s: unknown): s is string => typeof s === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(s) && !isNaN(dnum(s));
export const isTime = (s: unknown): s is string => typeof s === 'string' && /^\d{2}:\d{2}$/.test(s);
export const addMonths = (y: number, m: number, d: number) => {
  const t = y * 12 + m + d;
  return { y: Math.floor(t / 12), m: ((t % 12) + 12) % 12 };
};

const minutes = (t: string) => {
  const p = (t || '00:00').split(':').map(Number);
  return p[0] * 60 + p[1];
};
export const shiftHours = (c: Shift) => {
  let d = minutes(c.endTime) - minutes(c.startTime);
  if (d <= 0) d += 1440;
  return d / 60;
};
export const crossesMidnight = (c: Shift) => minutes(c.endTime) <= minutes(c.startTime);
export const fmtH = (h: number) => {
  const tm = Math.round(h * 60), H = Math.floor(tm / 60), M = tm % 60;
  return M ? H + 'h' + pad(M) : H + 'h';
};
export const tShort = (t: string) => (t.endsWith(':00') ? t.slice(0, 2) : t);
export const fmtLong = (ds: string) => {
  const p = ds.split('-').map(Number);
  return WD_LONG[weekdayMon(ds)] + ' ' + p[2] + ' de ' + MONTHS[p[1] - 1].toLowerCase() + ' de ' + p[0];
};
export const fmtShort = (ds: string) => {
  const p = ds.split('-');
  return p[2] + '/' + p[1] + '/' + p[0];
};
export const patternName = (c: { work: number; rest: number }) => c.work + 'x' + c.rest;
export const detectPreset = (w: number, r: number): PresetKey => {
  for (const k of Object.keys(PRESETS) as Array<keyof typeof PRESETS>) {
    if (PRESETS[k][0] === w && PRESETS[k][1] === r) return k;
  }
  return 'custom';
};
