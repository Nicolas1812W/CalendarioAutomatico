/* Almacén global con autoguardado: cada cambio crea un estado nuevo y se guarda solo. */
import { useSyncExternalStore } from 'react';
import type { AppState } from '../types';
import { Engine } from './engine';
import { loadState, storage } from './state';

interface Snapshot { S: AppState; E: Engine }

let snap: Snapshot = (() => { const S = loadState(); return { S, E: new Engine(S) }; })();
const subs = new Set<() => void>();
const subscribe = (fn: () => void) => { subs.add(fn); return () => { subs.delete(fn); }; };
const getSnap = () => snap;

export const useApp = () => useSyncExternalStore(subscribe, getSnap, getSnap);
export const getState = () => snap.S;

const clone = <T,>(o: T): T => (typeof structuredClone === 'function' ? structuredClone(o) : JSON.parse(JSON.stringify(o)));

/** Reemplaza el estado completo (importar, deshacer, restablecer). */
export function setState(next: AppState, opts: { silent?: boolean } = {}) {
  snap = { S: next, E: new Engine(next) };
  scheduleSave(!opts.silent);
  subs.forEach(f => f());
}

/** Modifica una copia del estado. silent = cambio de navegación, sin aviso de "Guardado". */
export function update(fn: (draft: AppState) => void, opts: { silent?: boolean } = {}) {
  const d = clone(snap.S);
  fn(d);
  setState(d, opts);
}

/* ---------- Autoguardado ---------- */
let saveTimer: number | undefined;
let flashPending = false;
const savedSubs = new Set<() => void>();
export const onSaved = (fn: () => void) => { savedSubs.add(fn); return () => { savedSubs.delete(fn); }; };

function scheduleSave(flash: boolean) {
  if (flash) flashPending = true;
  clearTimeout(saveTimer);
  saveTimer = window.setTimeout(flush, 120);
}
export function flush() {
  clearTimeout(saveTimer);
  storage.set(JSON.stringify(snap.S));
  if (flashPending) { flashPending = false; savedSubs.forEach(f => f()); }
}
if (typeof window !== 'undefined') {
  document.addEventListener('visibilitychange', () => { if (document.hidden) flush(); });
  window.addEventListener('pagehide', flush);
  window.addEventListener('beforeunload', flush);
}

/* ---------- Avisos (snackbar) ---------- */
export interface ToastMsg { id: number; text: string; action?: { label: string; run: () => void } }
let toastSeq = 0;
const toastSubs = new Set<(t: ToastMsg) => void>();
export const onToast = (fn: (t: ToastMsg) => void) => { toastSubs.add(fn); return () => { toastSubs.delete(fn); }; };
export function toast(text: string, action?: ToastMsg['action']) {
  const t = { id: ++toastSeq, text, action };
  toastSubs.forEach(f => f(t));
}
/** Aviso con "Deshacer" que vuelve al estado anterior al cambio. */
export function toastUndo(text: string, before: AppState) {
  toast(text, { label: 'Deshacer', run: () => setState(before) });
}

/* ---------- Vibración háptica suave (Android) ---------- */
export function buzz(ms = 8) {
  if (!snap.S.haptics) return;
  try { navigator.vibrate?.(ms); } catch { /* no disponible */ }
}
