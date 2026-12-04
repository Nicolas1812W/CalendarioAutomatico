/* Turnos · Calendario laboral — pantalla principal y gestión de hojas (con botón Atrás de Android). */
import React, { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { flushSync } from 'react-dom';
import type { AppState, SheetState } from './types';
import { MONTHS, addMonths, clamp, fmtLong, fmtShort, patternName, todayStr } from './lib/dates';
import { applyColors } from './lib/colors';
import { SIZES, defaultState } from './lib/state';
import { buzz, getState, setState, toast, update, useApp } from './lib/store';
import { setupPWA } from './lib/device';
import { Header } from './components/Header';
import { MonthPager, PagerHandle } from './components/MonthPager';
import { Legend, Stats, TodayFlow } from './components/Summary';
import { Sheet } from './components/Sheet';
import { DaySheet } from './components/DaySheet';
import { SettingsBody, SettingsTabs, exportBackup, openImport } from './components/Settings';
import { Toast } from './components/Toast';
import { Icon, SheetTop, setupRipple } from './components/ui';
import { STYLES } from './styles';

let booted = false;
const darkQuery = typeof window !== 'undefined' ? window.matchMedia?.('(prefers-color-scheme: dark)') : undefined;

export default function App() {
  const { S, E } = useApp();
  const [today, setToday] = useState(todayStr);
  const [sheet, setSheet] = useState<SheetState | null>(null);
  const [open, setOpen] = useState(false);
  const [sysDark, setSysDark] = useState(!!darkQuery?.matches);
  const pager = useRef<PagerHandle>(null);
  const pushed = useRef(false);
  const ignorePop = useRef(false);

  /* ---------- Arranque ---------- */
  useEffect(() => {
    if (booted) return;
    booted = true;
    setupRipple();
    setupPWA(() => toast('App instalada'));
  }, []);

  useEffect(() => {
    const onVis = () => { if (!document.hidden) setToday(todayStr()); };
    const onTheme = () => setSysDark(!!darkQuery?.matches);
    document.addEventListener('visibilitychange', onVis);
    darkQuery?.addEventListener?.('change', onTheme);
    return () => { document.removeEventListener('visibilitychange', onVis); darkQuery?.removeEventListener?.('change', onTheme); };
  }, []);

  /* ---------- Tema, colores y tamaño ---------- */
  const dark = S.theme === 'dark' || (S.theme === 'auto' && sysDark);
  useLayoutEffect(() => {
    document.documentElement.dataset.mode = dark ? 'dark' : 'light';
    document.querySelector('meta[name=theme-color]')?.setAttribute('content', dark ? '#000000' : '#ffffff');
    applyColors(S, dark);
  }, [dark, S.colors]);

  useLayoutEffect(() => {
    const z = SIZES[S.cellSize] || SIZES[1], st = document.documentElement.style;
    st.setProperty('--cell-h', z.h + 'px');
    st.setProperty('--cell-dn', z.dn + 'px');
    st.setProperty('--cell-lbl', z.lbl + 'px');
    st.setProperty('--cell-gap', z.g + 'px');
    st.setProperty('--cell-r', z.r + 'px');
  }, [S.cellSize]);

  /* ---------- Hojas + botón Atrás ---------- */
  useEffect(() => {
    const onPop = () => {
      if (ignorePop.current) { ignorePop.current = false; return; }
      if (pushed.current) { pushed.current = false; setOpen(false); }
    };
    window.addEventListener('popstate', onPop);
    return () => window.removeEventListener('popstate', onPop);
  }, []);

  const openSheet = (s: SheetState) => {
    buzz(6);
    setSheet(s);
    setOpen(true);
    if (!pushed.current) {
      try { history.pushState({ turnosLayer: 1 }, ''); pushed.current = true; } catch { /* sin historial */ }
    }
  };
  const closeSheet = () => {
    setOpen(false);
    if (pushed.current) {
      pushed.current = false;
      ignorePop.current = true;
      history.back();
      setTimeout(() => { ignorePop.current = false; }, 600);
    }
  };

  /* ---------- Navegación de meses ---------- */
  const setView = (y: number, m: number) => update(d => { d.view = { y, m }; }, { silent: true });
  const step = (dir: -1 | 1) => {
    const v = getState().view, n = addMonths(v.y, v.m, dir);
    buzz(5);
    setView(n.y, n.m);
  };
  const jump = (y: number, m: number) => {
    const v = getState().view, diff = y * 12 + m - (v.y * 12 + v.m);
    if (!diff) return;
    if (Math.abs(diff) === 1) { pager.current?.go(diff as -1 | 1); return; }
    flushSync(() => setView(y, m));
    pager.current?.enter(Math.sign(diff));
  };
  const goToday = () => {
    const t = new Date();
    jump(t.getFullYear(), t.getMonth());
  };

  /* ---------- Contenido de la hoja ---------- */
  const ctx = { S, E, openSheet, openDay: (ds: string) => { const p = ds.split('-').map(Number); jump(p[0], p[1] - 1); openSheet({ kind: 'day', ds }); }, goto: (y: number, m: number) => { closeSheet(); setTimeout(() => jump(y, m), 120); } };
  let head: React.ReactNode = null, body: React.ReactNode = null, tall = false, key = '';
  if (sheet) {
    key = sheet.kind + (sheet.kind === 'day' ? sheet.ds : '');
    switch (sheet.kind) {
      case 'day':
        head = <SheetTop title={fmtLong(sheet.ds)} onClose={closeSheet} />;
        body = <DaySheet S={S} E={E} ds={sheet.ds} onClose={closeSheet} />;
        break;
      case 'settings':
        tall = true;
        head = <><SheetTop title="Ajustes" onClose={closeSheet} /><SettingsTabs tab={S.ptab} /></>;
        body = <SettingsBody {...ctx} />;
        break;
      case 'picker':
        head = <SheetTop title="Ir a…" onClose={closeSheet} />;
        body = <Picker S={S} onPick={(y, m) => { closeSheet(); setTimeout(() => jump(y, m), 120); }} />;
        break;
      case 'import':
        head = <SheetTop title="Importar respaldo" onClose={closeSheet}><p className="muted small">Reemplazará los datos actuales.</p></SheetTop>;
        body = <ImportBody data={sheet.data} onCancel={closeSheet} onOk={() => { setState(sheet.data); closeSheet(); toast('Respaldo importado'); }} />;
        break;
      case 'paste':
        head = <SheetTop title="Pegar respaldo" onClose={closeSheet} />;
        body = <PasteBody onCancel={closeSheet} onOk={t => openImport(t, openSheet)} />;
        break;
      case 'reset':
        head = <SheetTop title="¿Borrar todos los datos?" onClose={closeSheet}>
          <p className="muted small">Se eliminarán la pauta, los meses independientes, los reinicios, los descansos adicionales y los turnos extra. No se puede deshacer.</p>
        </SheetTop>;
        body = <ResetBody onCancel={closeSheet} onOk={() => {
          const theme = getState().theme;
          const s = defaultState();
          s.theme = theme;
          setState(s);
          closeSheet();
          toast('Datos borrados');
        }} />;
        break;
    }
  }

  const fabHidden = open;
  return (
    <>
      <style>{STYLES}</style>
      <Header S={S} onPrev={() => pager.current?.go(-1)} onNext={() => pager.current?.go(1)} onToday={goToday}
        onPicker={() => openSheet({ kind: 'picker' })} onMonth={m => jump(S.view.y, m)} />
      <main>
        <TodayFlow E={E} today={today} onOpen={ds => openSheet({ kind: 'day', ds })} />
        <MonthPager ref={pager} E={E} y={S.view.y} m={S.view.m} today={today} onMonth={step}
          onDay={ds => openSheet({ kind: 'day', ds })}
          onPinch={delta => {
            const v = clamp(getState().cellSize + delta, 0, SIZES.length - 1);
            if (v === getState().cellSize) return;
            buzz(6);
            update(d => { d.cellSize = v; });
            toast('Tamaño de los días: ' + SIZES[v].n);
          }} />
        <Legend />
        <Stats S={S} E={E} />
        <p className="foot">Pauta {patternName(E.cfgFor(today).cfg)} desde {fmtShort(E.cfgFor(today).cfg.start)} · {MONTHS[S.view.m]} {S.view.y}</p>
      </main>
      <button type="button" className={'fab rp' + (fabHidden ? ' hidden' : '')} onClick={() => openSheet({ kind: 'settings' })} aria-label="Ajustes">
        <Icon name="tune" /><span>Ajustes</span>
      </button>
      {sheet && (
        <Sheet open={open} onClose={closeSheet} onExited={() => setSheet(null)} head={head} tall={tall} contentKey={key}>
          {body}
        </Sheet>
      )}
      <Toast lifted={!fabHidden} />
    </>
  );
}

/* ---------- Hojas pequeñas ---------- */
function Picker({ S, onPick }: { S: AppState; onPick: (y: number, m: number) => void }) {
  const [y, setY] = useState(S.view.y);
  return (
    <>
      <div className="yearnav">
        <button type="button" className="icon-btn rp" aria-label="Año anterior" onClick={() => setY(y - 1)}><Icon name="left" /></button>
        <b key={y} className="pop">{y}</b>
        <button type="button" className="icon-btn rp" aria-label="Año siguiente" onClick={() => setY(y + 1)}><Icon name="right" /></button>
      </div>
      <div className="month-grid">
        {MONTHS.map((n, i) => (
          <button key={i} type="button" className={'rp' + (y === S.view.y && i === S.view.m ? ' active' : '')} onClick={() => onPick(y, i)}>{n.slice(0, 3)}</button>
        ))}
      </div>
    </>
  );
}

function ImportBody({ data, onCancel, onOk }: { data: AppState; onCancel: () => void; onOk: () => void }) {
  return (
    <>
      <div className="info-line">Pauta {patternName(data.global)} desde {fmtShort(data.global.start)} · {data.global.startTime}–{data.global.endTime}</div>
      <div className="info-line">{Object.keys(data.extras).length} descansos adicionales · {Object.keys(data.overtime).length} turnos extra · {Object.keys(data.anchors).length} reinicios</div>
      <div className="autosave">
        <button type="button" className="btn btn-soft rp grow" onClick={onCancel}>Cancelar</button>
        <button type="button" className="btn btn-primary rp grow" onClick={onOk}>Importar</button>
      </div>
    </>
  );
}

function PasteBody({ onCancel, onOk }: { onCancel: () => void; onOk: (text: string) => void }) {
  const [t, setT] = useState('');
  return (
    <>
      <label className="field"><span>Contenido JSON del respaldo</span>
        <textarea className="mono" value={t} onChange={e => setT(e.target.value)} /></label>
      <div className="autosave">
        <button type="button" className="btn btn-soft rp grow" onClick={onCancel}>Cancelar</button>
        <button type="button" className="btn btn-primary rp grow" onClick={() => (t.trim() ? onOk(t.trim()) : toast('Pega el contenido primero'))}>Continuar</button>
      </div>
    </>
  );
}

function ResetBody({ onCancel, onOk }: { onCancel: () => void; onOk: () => void }) {
  return (
    <>
      <button type="button" className="btn btn-soft btn-block rp" onClick={exportBackup}>Exportar respaldo antes</button>
      <div className="autosave">
        <button type="button" className="btn btn-soft rp grow" onClick={onCancel}>Cancelar</button>
        <button type="button" className="btn btn-danger rp grow" onClick={onOk}>Borrar todo</button>
      </div>
    </>
  );
}
