/* Estado por defecto, validación de datos guardados o importados y almacenamiento local. */
import type { AppState, ColorChoice, ColorKey, CycleConfig, DayEdit, ExtraType, PanelTab } from '../types';
import { EXTRA_TYPES, PRESETS, clamp, detectPreset, isDate, isTime, todayStr } from './dates';
import { CTYPES, FAMS } from './colors';

export const STORAGE_KEY = 'turnos-calendario-v1';

export const SIZES = [
  { h: 38, dn: 13, lbl: 8.5, g: 3, r: 10, n: 'Mínimo' },
  { h: 46, dn: 14.5, lbl: 9.5, g: 4, r: 12, n: 'Pequeño' },
  { h: 52, dn: 15.5, lbl: 10, g: 5, r: 14, n: 'Mediano' },
  { h: 58, dn: 16.5, lbl: 10.5, g: 5, r: 16, n: 'Grande' },
  { h: 66, dn: 17.5, lbl: 11, g: 6, r: 18, n: 'Muy grande' },
];

export const defCfg = (start: string): CycleConfig => ({
  start, preset: '4x4', work: 4, rest: 4, startTime: '08:00', endTime: '20:00', shiftType: 'dia',
});

export function defaultState(): AppState {
  const t = new Date();
  return {
    v: 3, theme: 'auto', global: defCfg(todayStr()), mode: 'global', months: {}, extras: {}, overtime: {},
    anchors: {}, dayEdits: {}, cellSize: 1, colors: null, view: { y: t.getFullYear(), m: t.getMonth() },
    ptab: 'turno', statScope: 'month', haptics: true,
  };
}

const toInt = (v: unknown, a: number, b: number, d: number) => {
  const n = parseInt(String(v), 10);
  return isNaN(n) ? d : clamp(n, a, b);
};
const isObj = (o: unknown): o is Record<string, any> => !!o && typeof o === 'object';

function sanitizeCfg(c: unknown, d: CycleConfig): CycleConfig {
  const o = isObj(c) ? c : {};
  const r: CycleConfig = { ...d };
  if (isDate(o.start)) r.start = o.start;
  r.work = toInt(o.work, 1, 99, d.work);
  r.rest = toInt(o.rest, 0, 99, d.rest);
  if (isTime(o.startTime)) r.startTime = o.startTime;
  if (isTime(o.endTime)) r.endTime = o.endTime;
  r.shiftType = o.shiftType === 'noche' ? 'noche' : 'dia';
  r.preset = o.preset === 'custom' || o.preset in PRESETS ? o.preset : detectPreset(r.work, r.rest);
  if (r.preset !== 'custom') [r.work, r.rest] = PRESETS[r.preset];
  return r;
}

export function sanitize(o: unknown): AppState {
  const s = defaultState();
  if (!isObj(o)) return s;
  s.theme = ['auto', 'light', 'dark'].includes(o.theme) ? o.theme : 'auto';
  s.global = sanitizeCfg(o.global, s.global);
  s.mode = o.mode === 'independent' ? 'independent' : 'global';
  for (const k of Object.keys(isObj(o.months) ? o.months : {})) {
    if (!/^\d{4}-\d{2}$/.test(k)) continue;
    const mc = sanitizeCfg(o.months[k], defCfg(k + '-01'));
    if (mc.start.slice(0, 7) !== k) mc.start = k + '-01';
    mc.enabled = o.months[k]?.enabled !== false;
    s.months[k] = mc;
  }
  for (const k of Object.keys(isObj(o.extras) ? o.extras : {})) {
    if (!isDate(k)) continue;
    const e = isObj(o.extras[k]) ? o.extras[k] : {};
    s.extras[k] = {
      type: (e.type in EXTRA_TYPES ? e.type : 'libre') as ExtraType,
      note: String(e.note || '').slice(0, 300),
      behavior: e.behavior === 'shift' ? 'shift' : 'replace',
    };
  }
  for (const k of Object.keys(isObj(o.overtime) ? o.overtime : {})) {
    if (!isDate(k) || s.extras[k]) continue;
    const e = isObj(o.overtime[k]) ? o.overtime[k] : {};
    s.overtime[k] = {
      startTime: isTime(e.startTime) ? e.startTime : s.global.startTime,
      endTime: isTime(e.endTime) ? e.endTime : s.global.endTime,
      shiftType: e.shiftType === 'noche' ? 'noche' : 'dia',
      note: String(e.note || '').slice(0, 300),
    };
  }
  for (const k of Object.keys(isObj(o.dayEdits) ? o.dayEdits : {})) {
    if (!isDate(k)) continue;
    const e = isObj(o.dayEdits[k]) ? o.dayEdits[k] : {};
    const r: DayEdit = {};
    if (isTime(e.startTime)) r.startTime = e.startTime;
    if (isTime(e.endTime)) r.endTime = e.endTime;
    if (e.shiftType === 'dia' || e.shiftType === 'noche') r.shiftType = e.shiftType;
    if (Object.keys(r).length) s.dayEdits[k] = r;
  }
  for (const k of Object.keys(isObj(o.anchors) ? o.anchors : {})) if (isDate(k)) s.anchors[k] = 1;
  s.cellSize = Number.isInteger(o.cellSize) ? clamp(o.cellSize, 0, SIZES.length - 1) : 1;
  if (isObj(o.colors)) {
    const c: Partial<Record<ColorKey, ColorChoice>> = {};
    CTYPES.forEach(t => {
      const v = o.colors[t.k];
      if (isObj(v) && /^#[0-9a-f]{6}$/i.test(v.c) && v.s in FAMS) c[t.k] = { c: v.c.toLowerCase(), s: v.s };
    });
    if (Object.keys(c).length) s.colors = c;
  }
  if (isObj(o.view) && Number.isInteger(o.view.y) && o.view.y > 1900 && o.view.y < 2200 && Number.isInteger(o.view.m) && o.view.m >= 0 && o.view.m < 12) {
    s.view = { y: o.view.y, m: o.view.m };
  }
  s.ptab = (['turno', 'meses', 'colores', 'registro', 'datos'] as PanelTab[]).includes(o.ptab) ? o.ptab : 'turno';
  s.statScope = o.statScope === 'year' ? 'year' : 'month';
  s.haptics = o.haptics !== false;
  return s;
}

let memoryCopy: string | null = null;
export const storage = {
  get(): string | null {
    try { return window.localStorage.getItem(STORAGE_KEY); } catch { return memoryCopy; }
  },
  set(v: string) {
    memoryCopy = v;
    try { window.localStorage.setItem(STORAGE_KEY, v); return true; } catch { return false; }
  },
};

export function loadState(): AppState {
  try {
    const raw = storage.get();
    if (raw) return sanitize(JSON.parse(raw));
  } catch { /* datos dañados: se empieza de cero */ }
  return defaultState();
}

export const backupJSON = (S: AppState) =>
  JSON.stringify({ app: 'turnos-calendario', version: 3, exportedAt: new Date().toISOString(), data: S }, null, 2);

/** Acepta un respaldo exportado ({data: …}) o el estado directamente. */
export function parseBackup(obj: unknown): AppState | null {
  const raw = isObj(obj) && isObj(obj.data) ? obj.data : obj;
  if (!isObj(raw) || !raw.global) return null;
  return sanitize(raw);
}
