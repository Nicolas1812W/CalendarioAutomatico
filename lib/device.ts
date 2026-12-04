/* Integración con Android: instalación (PWA), modo sin conexión, compartir, copiar y descargar. */
import { useSyncExternalStore } from 'react';

interface InstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: string }>;
}

type SwState = 'pending' | 'ok' | 'missing' | 'unsupported';
interface PwaSnap { canInstall: boolean; installed: boolean; sw: SwState }

let deferred: InstallPromptEvent | null = null;
let pwa: PwaSnap = { canInstall: false, installed: false, sw: 'pending' };
const subs = new Set<() => void>();
const set = (p: Partial<PwaSnap>) => { pwa = { ...pwa, ...p }; subs.forEach(f => f()); };

export const isStandalone = () =>
  window.matchMedia?.('(display-mode: standalone)').matches || (navigator as any).standalone === true;

export function setupPWA(onInstalled: () => void) {
  set({ installed: isStandalone() });
  window.addEventListener('beforeinstallprompt', e => {
    e.preventDefault();
    deferred = e as InstallPromptEvent;
    set({ canInstall: true });
  });
  window.addEventListener('appinstalled', () => {
    deferred = null;
    set({ canInstall: false, installed: true });
    onInstalled();
  });
  const httpOk = /^https?:$/.test(location.protocol);
  if ('serviceWorker' in navigator && httpOk) {
    navigator.serviceWorker.register('./sw.js').then(() => set({ sw: 'ok' }), () => set({ sw: 'missing' }));
  } else {
    set({ sw: 'unsupported' });
  }
}

export async function promptInstall() {
  if (!deferred) return;
  await deferred.prompt();
  try { await deferred.userChoice; } catch { /* cancelado */ }
  deferred = null;
  set({ canInstall: false });
}

export const usePWA = () => useSyncExternalStore(
  fn => { subs.add(fn); return () => { subs.delete(fn); }; },
  () => pwa,
  () => pwa,
);

export function downloadFile(name: string, text: string, mime: string) {
  try {
    const url = URL.createObjectURL(new Blob([text], { type: mime }));
    const a = document.createElement('a');
    a.href = url;
    a.download = name;
    a.style.display = 'none';
    document.body.appendChild(a);
    a.click();
    setTimeout(() => { URL.revokeObjectURL(url); a.remove(); }, 2000);
    return true;
  } catch {
    return false;
  }
}

export async function copyText(t: string) {
  try {
    if (navigator.clipboard && window.isSecureContext) { await navigator.clipboard.writeText(t); return true; }
  } catch { /* se intenta el método antiguo */ }
  try {
    const ta = document.createElement('textarea');
    ta.value = t;
    ta.setAttribute('readonly', '');
    ta.style.cssText = 'position:fixed;top:0;left:0;opacity:0';
    document.body.appendChild(ta);
    ta.select();
    const ok = document.execCommand('copy');
    ta.remove();
    return ok;
  } catch {
    return false;
  }
}

export function canShareFiles() {
  try {
    const f = new File(['{}'], 't.json', { type: 'application/json' });
    return !!navigator.canShare?.({ files: [f] });
  } catch {
    return false;
  }
}
