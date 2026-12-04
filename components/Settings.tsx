/* Panel de ajustes con pestañas: Turno, Meses, Colores, Registro y Datos. */
import React, { useLayoutEffect, useRef, useState } from 'react';
import type { AppState, ColorKey, ColorStyle, CycleConfig, PanelTab, SheetState } from '../types';
import { Engine } from '../lib/engine';
import { EXTRA_TYPES, MONTHS, MONTHS_S, daysIn, fmtH, fmtShort, pad, patternName, shiftHours, todayStr, ymKey } from '../lib/dates';
import { CTYPES, FAMS, applyColors, curColor, swatchStyle } from '../lib/colors';
import { SIZES, backupJSON, parseBackup } from '../lib/state';
import { buzz, flush, getState, toast, toastUndo, update } from '../lib/store';
import { canShareFiles, copyText, downloadFile, promptInstall, usePWA } from '../lib/device';
import { PatternEditor } from './PatternEditor';
import { Icon, Label, Segmented, Switch } from './ui';

export const TABS: Array<{ k: PanelTab; n: string }> = [
  { k: 'turno', n: 'Turno' }, { k: 'meses', n: 'Meses' }, { k: 'colores', n: 'Colores' }, { k: 'registro', n: 'Registro' }, { k: 'datos', n: 'Datos' },
];

interface Ctx {
  S: AppState;
  E: Engine;
  openDay: (ds: string) => void;
  goto: (y: number, m: number) => void;
  openSheet: (s: SheetState) => void;
}

/** Barra de pestañas con indicador deslizante (va en la cabecera arrastrable de la hoja). */
export function SettingsTabs({ tab }: { tab: PanelTab }) {
  const i = TABS.findIndex(t => t.k === tab);
  return (
    <div className="ptabs" role="tablist" style={{ '--n': TABS.length, '--i': i } as React.CSSProperties}>
      <span className="ptab-ind" aria-hidden="true" />
      {TABS.map(t => (
        <button key={t.k} type="button" role="tab" aria-selected={t.k === tab} className={t.k === tab ? 'active' : ''}
          onClick={() => { if (t.k !== tab) { buzz(); update(d => { d.ptab = t.k; }, { silent: true }); } }}>{t.n}</button>
      ))}
    </div>
  );
}

export function SettingsBody(ctx: Ctx) {
  const tab = ctx.S.ptab;
  const prev = useRef(tab);
  const pane = useRef<HTMLDivElement>(null);
  const dir = TABS.findIndex(t => t.k === tab) >= TABS.findIndex(t => t.k === prev.current) ? 1 : -1;
  prev.current = tab;
  useLayoutEffect(() => {
    const body = pane.current?.closest('.sheet-body');
    if (body) body.scrollTop = 0;
  }, [tab]);
  return (
    <div ref={pane} className={'tab-pane ' + (dir > 0 ? 'from-right' : 'from-left')} key={tab}>
      {tab === 'turno' && <PanelTurno {...ctx} />}
      {tab === 'meses' && <PanelMeses {...ctx} />}
      {tab === 'colores' && <PanelColores {...ctx} />}
      {tab === 'registro' && <PanelRegistro {...ctx} />}
      {tab === 'datos' && <PanelDatos {...ctx} />}
    </div>
  );
}

/* ---------------- Turno ---------------- */
function PanelTurno({ S }: Ctx) {
  const anchors = Object.keys(S.anchors).sort();
  return (
    <>
      <PatternEditor cfg={S.global} onChange={p => update(d => { Object.assign(d.global, p); })} />
      <Label>Reinicios manuales de ciclo</Label>
      {anchors.length ? anchors.map(k => (
        <div className="list-row" key={k}>
          <div className="list-main"><span className="sq dark" />
            <span><b>{fmtShort(k)}</b><small>El ciclo vuelve a empezar este día</small></span></div>
          <button type="button" className="icon-btn danger rp" aria-label="Quitar reinicio"
            onClick={() => { const b = getState(); update(d => { delete d.anchors[k]; }); toastUndo('Reinicio eliminado', b); }}><Icon name="del" /></button>
        </div>
      )) : <p className="note">Toca cualquier día del calendario y pulsa <b>«Iniciar turno aquí»</b> para marcar el inicio de forma manual. Los días siguientes se reajustan solos según la pauta elegida.</p>}
    </>
  );
}

/* ---------------- Meses ---------------- */
function PanelMeses({ S, E, goto }: Ctx) {
  const indep = S.mode === 'independent';
  const [year, setYear] = useState(S.view.y);
  const [sel, setSel] = useState<{ y: number; m: number } | null>(null);
  const key = sel ? ymKey(sel.y, sel.m) : '';
  const mc: CycleConfig | undefined = sel ? S.months[key] : undefined;
  return (
    <>
      <Segmented label="Modo" value={S.mode} onChange={v => update(d => { d.mode = v; })}
        options={[{ v: 'global', label: 'Todos los meses' }, { v: 'independent', label: 'Independientes' }]} />
      <p className="note">{indep ? 'Los meses marcados usan su propia pauta; el resto sigue la pauta global.' : 'La pauta se proyecta de forma continua en todos los meses y años siguientes.'}</p>
      {indep && (
        <div className="fade-in">
          <div className="yearnav">
            <button type="button" className="icon-btn rp" aria-label="Año anterior" onClick={() => { setYear(year - 1); setSel(null); }}><Icon name="left" /></button>
            <b>{year}</b>
            <button type="button" className="icon-btn rp" aria-label="Año siguiente" onClick={() => { setYear(year + 1); setSel(null); }}><Icon name="right" /></button>
          </div>
          <div className="month-chips">
            {MONTHS_S.map((s, i) => {
              const c = S.months[ymKey(year, i)], on = sel?.y === year && sel.m === i;
              return (
                <button key={i} type="button" className={'rp ' + (c ? (c.enabled !== false ? 'indep' : 'inactive') : '') + (on ? ' sel' : '')}
                  onClick={() => { buzz(); setSel(on ? null : { y: year, m: i }); }}>
                  {s}<small>{c ? (c.enabled !== false ? patternName(c) : 'Sin turnos') : 'Global'}</small>
                </button>
              );
            })}
          </div>
          {sel && (
            <div className="sub-box fade-in" key={key}>
              <b className="sub-title">{MONTHS[sel.m]} {sel.y}</b>
              <Switch title="Pauta independiente" sub="Inicio, pauta y horario propios para este mes" checked={!!mc}
                onChange={v => update(d => {
                  if (v) d.months[key] = { ...d.global, start: E.firstWorkDay(sel.y, sel.m) || key + '-01', enabled: true };
                  else delete d.months[key];
                })} />
              {mc && (
                <>
                  <Switch title="Mes con turnos" sub="Desactívalo para dejar el mes sin turnos" checked={mc.enabled !== false}
                    onChange={v => update(d => { d.months[key].enabled = v; })} />
                  <div className={mc.enabled === false ? 'disabled' : ''}>
                    <PatternEditor cfg={mc} min={key + '-01'} max={key + '-' + pad(daysIn(sel.y, sel.m))}
                      onChange={p => update(d => { Object.assign(d.months[key], p); })} />
                  </div>
                </>
              )}
              <button type="button" className="btn btn-soft btn-block rp" onClick={() => goto(sel.y, sel.m)}>Ver {MONTHS[sel.m].toLowerCase()} en el calendario</button>
            </div>
          )}
        </div>
      )}
    </>
  );
}

/* ---------------- Colores ---------------- */
function PanelColores({ S }: Ctx) {
  const [type, setType] = useState<ColorKey>('work');
  const cur = curColor(S, type);
  const [fam, setFam] = useState<ColorStyle>(cur.s);
  const setColor = (k: ColorKey, c: string, s: ColorStyle) => update(d => { d.colors = { ...(d.colors || {}), [k]: { c, s } }; });
  const dark = document.documentElement.dataset.mode === 'dark';
  return (
    <>
      <Label>Vista previa</Label>
      <div className="cprev">
        <div className="cell work"><span className="dn">5</span><span className="lbl">12h</span></div>
        <div className="cell work night"><span className="dn">6</span><span className="lbl">☾ 12h</span></div>
        <div className="cell rest"><span className="dn">7</span><span className="lbl">Libre</span></div>
        <div className="cell extra"><span className="dn">8</span><span className="lbl">Permiso</span></div>
        <div className="cell ot"><span className="dn">9</span><span className="lbl">+12h</span></div>
      </div>
      <Label>¿Qué quieres colorear?</Label>
      <div className="ctype-grid">
        {CTYPES.map(t => {
          const v = curColor(S, t.k);
          return (
            <button key={t.k} type="button" className={'ctype rp' + (t.k === type ? ' active' : '')}
              onClick={() => { buzz(); setType(t.k); setFam(v.s); }}>
              <i style={swatchStyle(v.c, v.s)} />{t.n}
            </button>
          );
        })}
      </div>
      <Label>Estilo e intensidad</Label>
      <Segmented label="Estilo" value={fam} onChange={setFam}
        options={(Object.keys(FAMS) as ColorStyle[]).map(f => ({ v: f, label: FAMS[f].n }))} />
      <div className="swatches" key={fam}>
        {FAMS[fam].c.map(([c, n], i) => (
          <button key={c} type="button" className={'swatch' + (cur.c === c && cur.s === fam ? ' sel' : '')} aria-label={n}
            style={{ ...swatchStyle(c, fam), '--i': i } as React.CSSProperties}
            onClick={() => { buzz(); setColor(type, c, fam); }}>
            <span>{n}</span>
          </button>
        ))}
      </div>
      <label className="custom-color rp">
        <span>Color personalizado ({FAMS[fam].n.toLowerCase()})</span>
        <input type="color" value={cur.c}
          onInput={e => { const c = (e.target as HTMLInputElement).value.toLowerCase(); applyColors({ ...S, colors: { ...(S.colors || {}), [type]: { c, s: fam } } }, dark); }}
          onChange={e => setColor(type, e.target.value.toLowerCase(), fam)} />
      </label>
      <Label>Aplicar un estilo a todo</Label>
      <div className="btn-grid">
        {(['pastel', 'metalico', 'neon', 'sobrio'] as ColorStyle[]).map(f => (
          <button key={f} type="button" className="btn btn-soft rp" onClick={() => {
            buzz();
            update(d => { const c: AppState['colors'] = {}; CTYPES.forEach((t, i) => { c![t.k] = { c: FAMS[f].c[i][0], s: f }; }); d.colors = c; });
            setFam(f);
            toast('Estilo ' + FAMS[f].n.toLowerCase() + ' aplicado');
          }}>Todo {FAMS[f].n.toLowerCase()}</button>
        ))}
        <button type="button" className="btn btn-danger-soft full rp" onClick={() => {
          const b = getState(); update(d => { d.colors = null; }); setFam('sobrio'); toastUndo('Colores originales restaurados', b);
        }}>Restablecer colores originales</button>
      </div>
      <p className="note">Los colores se adaptan solos al modo claro y oscuro, y se guardan automáticamente.</p>
    </>
  );
}

/* ---------------- Registro ---------------- */
function PanelRegistro({ S, E, openDay }: Ctx) {
  const y = S.view.y, ys = E.yearStats(y), max = Math.max(1, ...ys.months.map(r => r.hours));
  const keys = Array.from(new Set([...Object.keys(S.extras), ...Object.keys(S.overtime), ...Object.keys(S.dayEdits)]))
    .filter(k => k.startsWith(y + '-')).sort();
  return (
    <>
      <Label>Horas por mes · {y}</Label>
      <div className="bars">
        {ys.months.map((r, i) => (
          <div key={i} className={'bar-row' + (i === S.view.m ? ' cur' : '')}>
            <span>{MONTHS_S[i]}</span>
            <div className="tr"><div className="fi" style={{ '--w': (r.hours / max).toFixed(3), '--i': i } as React.CSSProperties} /></div>
            <span className="v">{fmtH(r.hours)}</span>
          </div>
        ))}
      </div>
      <Label>Días editados · {y} ({keys.length})</Label>
      {keys.length ? keys.map(k => {
        const e = S.extras[k], o = S.overtime[k];
        let title: string, sub: string, color: string;
        if (e) { title = EXTRA_TYPES[e.type].label; sub = (e.behavior === 'shift' ? '↻ Desplaza el ciclo' : 'Reemplazo puntual') + (e.note ? ' · ' + e.note : ''); color = 'var(--extra-fg)'; }
        else if (o) { title = 'Turno extra ' + o.startTime + '–' + o.endTime; sub = fmtH(shiftHours(o)) + (o.note ? ' · ' + o.note : ''); color = 'var(--ot-fg)'; }
        else {
          const i = E.info(k);
          title = 'Turno modificado';
          sub = i.kind === 'work' ? (i.shift!.shiftType === 'noche' ? '☾ Noche ' : 'Día ') + i.shift!.startTime + '–' + i.shift!.endTime + ' · ' + fmtH(i.hours) : 'Sin efecto: ya no es día de trabajo';
          color = 'var(--work-fg)';
        }
        return (
          <div className="list-row" key={k}>
            <button type="button" className="list-main rp" onClick={() => openDay(k)}>
              <span className="sq" style={{ background: color }} />
              <span><b>{fmtShort(k)} · {title}</b><small>{sub}</small></span>
            </button>
            <button type="button" className="icon-btn danger rp" aria-label="Eliminar" onClick={() => {
              const b = getState();
              update(d => { delete d.extras[k]; delete d.overtime[k]; delete d.dayEdits[k]; });
              toastUndo('Eliminado (' + fmtShort(k) + ')', b);
            }}><Icon name="del" /></button>
          </div>
        );
      }) : <div className="empty-msg">Sin descansos adicionales ni turnos extra en {y}.</div>}
    </>
  );
}

/* ---------------- Datos ---------------- */
function summaryText(S: AppState, E: Engine) {
  const { y, m } = S.view, ys = E.yearStats(y), ms = ys.months[m], c = E.cfgFor(ymKey(y, m) + '-01').cfg, L: string[] = [];
  L.push('📅 Turnos — ' + MONTHS[m] + ' ' + y);
  L.push('Pauta ' + patternName(c) + ' · ' + (c.shiftType === 'noche' ? 'Noche' : 'Día') + ' ' + c.startTime + '–' + c.endTime + ' (' + fmtH(shiftHours(c)) + ')');
  L.push('Inicio: ' + fmtShort(c.start), '');
  L.push('▸ ' + MONTHS[m] + ': ' + ms.work + ' días de trabajo · ' + fmtH(ms.hours) + ' · ' + ms.rest + ' libres · ' + ms.extra + ' adicionales · ' + ms.ot + ' turnos extra');
  L.push('▸ Año ' + y + ': ' + ys.total.work + ' días de trabajo · ' + fmtH(ys.total.hours) + ' · ' + ys.total.rest + ' libres · ' + ys.total.extra + ' adicionales · ' + ys.total.ot + ' turnos extra');
  const w: number[] = [];
  for (let d = 1; d <= daysIn(y, m); d++) if (E.info(ymKey(y, m) + '-' + pad(d)).kind === 'work') w.push(d);
  if (w.length) L.push('', 'Trabajo: ' + w.join(', '));
  const ks = [...Object.keys(S.extras), ...Object.keys(S.overtime)].filter(k => k.startsWith(ymKey(y, m))).sort();
  if (ks.length) {
    L.push('', 'Días especiales:');
    ks.forEach(k => {
      const e = S.extras[k], o = S.overtime[k], note = (e || o).note;
      L.push('• ' + fmtShort(k) + ' — ' + (e ? EXTRA_TYPES[e.type].label : 'Turno extra ' + o.startTime + '–' + o.endTime) + (note ? ' (' + note + ')' : ''));
    });
  }
  return L.join('\n');
}

async function exportBackup() {
  flush();
  const json = backupJSON(getState());
  if (downloadFile('respaldo-turnos-' + todayStr() + '.json', json, 'application/json')) { toast('Respaldo exportado'); return; }
  toast((await copyText(json)) ? 'No se pudo descargar; copiado al portapapeles' : 'No se pudo exportar');
}

export function openImport(text: string, openSheet: Ctx['openSheet']) {
  try {
    const data = parseBackup(JSON.parse(text));
    if (!data) { toast('No es un respaldo válido'); return; }
    openSheet({ kind: 'import', data });
  } catch {
    toast('El contenido no es JSON válido');
  }
}

function PanelDatos({ S, E, openSheet }: Ctx) {
  const file = useRef<HTMLInputElement>(null);
  const pwa = usePWA();
  const share = async () => {
    const text = summaryText(S, E);
    if (navigator.share) {
      try { await navigator.share({ title: 'Resumen de turnos', text }); return; } catch (e) { if ((e as Error)?.name === 'AbortError') return; }
    }
    if (await copyText(text)) { toast('Resumen copiado al portapapeles'); return; }
    if (downloadFile('resumen-turnos.txt', text, 'text/plain')) toast('Resumen descargado');
  };
  const shareFile = async () => {
    try {
      await navigator.share({ files: [new File([backupJSON(S)], 'respaldo-turnos-' + todayStr() + '.json', { type: 'application/json' })], title: 'Respaldo de turnos' });
    } catch (e) { if ((e as Error)?.name !== 'AbortError') exportBackup(); }
  };
  return (
    <>
      <Label>Compartir y respaldo</Label>
      <div className="btn-grid">
        <button type="button" className="btn btn-primary full rp" onClick={share}><Icon name="share" />Compartir resumen</button>
        <button type="button" className="btn btn-soft rp" onClick={exportBackup}>Exportar .json</button>
        <button type="button" className="btn btn-soft rp" onClick={() => { if (file.current) { file.current.value = ''; file.current.click(); } }}>Importar .json</button>
        <button type="button" className="btn btn-soft rp" onClick={async () => toast((await copyText(backupJSON(S))) ? 'Respaldo copiado' : 'No se pudo copiar')}>Copiar respaldo</button>
        <button type="button" className="btn btn-soft rp" onClick={() => openSheet({ kind: 'paste' })}>Pegar respaldo</button>
        {canShareFiles() && <button type="button" className="btn btn-soft full rp" onClick={shareFile}>Enviar archivo de respaldo</button>}
      </div>
      <input ref={file} type="file" accept="application/json,.json" hidden onChange={e => {
        const f = e.target.files?.[0];
        if (!f) return;
        const r = new FileReader();
        r.onload = () => openImport(String(r.result), openSheet);
        r.readAsText(f);
      }} />
      <p className="note">✓ Guardado automático activo: cada cambio queda guardado al instante en este teléfono.</p>

      <Label>Apariencia</Label>
      <Segmented label="Tema" value={S.theme} onChange={v => update(d => { d.theme = v; })}
        options={[{ v: 'auto', label: 'Automático' }, { v: 'light', label: 'Claro' }, { v: 'dark', label: 'Oscuro' }]} />

      <Label>Tamaño de los días</Label>
      <div className="size-row">
        <span className="a-small">A</span>
        <input type="range" min={0} max={SIZES.length - 1} step={1} value={S.cellSize} aria-label="Tamaño de los días"
          onChange={e => { buzz(4); update(d => { d.cellSize = +e.target.value; }); }} />
        <span className="a-big">A</span>
      </div>
      <p className="note">Tamaño: {SIZES[S.cellSize].n} · También puedes pellizcar el calendario con dos dedos</p>

      <Switch title="Vibración al tocar" sub="Respuesta háptica suave en Android" checked={S.haptics}
        onChange={v => update(d => { d.haptics = v; })} />

      <Label>Instalar y sin conexión</Label>
      {pwa.installed
        ? <div className="info-line"><span className="ok">✓</span><span>Funcionando como app instalada.</span></div>
        : pwa.canInstall
          ? <button type="button" className="btn btn-primary btn-block rp" onClick={promptInstall}><Icon name="install" />Instalar app en el teléfono</button>
          : <div className="info-line"><span>📲</span><span>En Chrome: menú <b>⋮</b> → <b>Instalar app</b> o <b>Agregar a pantalla principal</b>.</span></div>}
      {pwa.sw === 'ok' && <div className="info-line"><span className="ok">✓</span><span>Funciona sin internet.</span></div>}
      {pwa.sw === 'missing' && <div className="info-line"><span>ℹ️</span><span>Modo sin conexión disponible cuando la app esté publicada (GitHub Pages o Cloud Run).</span></div>}

      <Label>Restablecer</Label>
      <button type="button" className="btn btn-danger-soft btn-block rp" onClick={() => openSheet({ kind: 'reset' })}>Borrar todos los datos</button>
    </>
  );
}

export { exportBackup };
