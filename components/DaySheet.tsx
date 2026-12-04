/* Detalle de un día: inicio de ciclo, descanso adicional, turno extra y horario propio del día. */
import React from 'react';
import type { AppState, CycleConfig, DayInfo, ExtraType, ShiftType } from '../types';
import { Engine, flowMsg } from '../lib/engine';
import { EXTRA_TYPES, crossesMidnight, fmtH, fmtShort, isTime, patternName, shiftHours } from '../lib/dates';
import { buzz, getState, toast, toastUndo, update } from '../lib/store';
import { Icon, Label, Segmented } from './ui';

const draftCfg = (d: AppState, ds: string): CycleConfig => {
  const ym = ds.slice(0, 7);
  return d.mode === 'independent' && d.months[ym] ? d.months[ym] : d.global;
};

const SHIFT_OPTS: Array<{ v: ShiftType; label: string }> = [{ v: 'dia', label: 'Turno día' }, { v: 'noche', label: '☾ Turno noche' }];

function Pill({ i }: { i: DayInfo }) {
  if (i.kind === 'work') return <span className={'pill ' + (i.shift!.shiftType === 'noche' ? 'night' : 'work')}>{i.shift!.shiftType === 'noche' ? '☾ Noche' : 'Trabajo'} · {i.shift!.startTime}–{i.shift!.endTime} · {fmtH(i.hours)}</span>;
  if (i.kind === 'rest') return <span className="pill rest">Libre según la pauta {patternName(i.cfg)}</span>;
  if (i.kind === 'extra') return <span className="pill extra">{EXTRA_TYPES[i.extra!.type].icon} {EXTRA_TYPES[i.extra!.type].label}</span>;
  if (i.kind === 'ot') return <span className="pill ot">Turno extra · {i.ot!.startTime}–{i.ot!.endTime} · {fmtH(i.hours)}</span>;
  if (i.kind === 'off') return <span className="pill off">Mes sin turnos</span>;
  return <span className="pill off">Antes del inicio del ciclo</span>;
}

export function DaySheet({ S, E, ds, onClose }: { S: AppState; E: Engine; ds: string; onClose: () => void }) {
  const ex = S.extras[ds], ot = S.overtime[ds];
  const mode: 'normal' | 'rest' | 'ot' = ex ? 'rest' : ot ? 'ot' : 'normal';
  const info = E.info(ds), nat = ex || ot ? E.natural(ds) : null;
  const start = E.isStartDay(ds), isAnchor = !!S.anchors[ds];
  const cfg = E.cfgFor(ds).cfg;
  const fm = flowMsg(E.flow(ds));

  const toggleStart = () => {
    const before = getState();
    if (isAnchor) { update(d => { delete d.anchors[ds]; }); toastUndo('Reinicio eliminado', before); return; }
    if (start) { toast('Es el inicio principal: cámbialo en Ajustes › Turno'); return; }
    if (E.cfgFor(ds).indep && cfg.enabled === false) { toast('Este mes está desactivado'); return; }
    update(d => { const c = draftCfg(d, ds); if (ds < c.start) c.start = ds; else d.anchors[ds] = 1; });
    buzz(14);
    toastUndo('Ciclo ' + patternName(cfg) + ' iniciado el ' + fmtShort(ds) + ' · días siguientes reajustados', before);
  };

  const setMode = (v: typeof mode) => {
    const before = getState();
    update(d => {
      const oldEx = d.extras[ds], oldOt = d.overtime[ds];
      delete d.extras[ds];
      delete d.overtime[ds];
      if (v === 'rest') d.extras[ds] = { type: 'libre', note: oldOt?.note || '', behavior: 'replace' };
      if (v === 'ot') { const c = draftCfg(d, ds); d.overtime[ds] = { startTime: c.startTime, endTime: c.endTime, shiftType: c.shiftType, note: oldEx?.note || '' }; }
    });
    if (v === 'normal') toastUndo('Día restaurado según el ciclo', before);
  };

  const setEdit = (k: 'startTime' | 'endTime' | 'shiftType', v: string) => update(d => {
    const c = draftCfg(d, ds), e = { ...(d.dayEdits[ds] || {}) } as Record<string, string>;
    if (v === (c as unknown as Record<string, string>)[k]) delete e[k]; else e[k] = v;
    if (Object.keys(e).length) d.dayEdits[ds] = e; else delete d.dayEdits[ds];
  });

  const setNote = (v: string) => update(d => { const t = d.extras[ds] || d.overtime[ds]; if (t) t.note = v.slice(0, 300); });

  return (
    <div className="day-sheet">
      <div className="day-sub">
        <Pill i={info} />
        {nat && <p className="muted small">Según el ciclo sería: {nat.kind === 'work' ? 'trabajo (' + fmtH(nat.hours) + ')' : nat.kind === 'rest' ? 'libre' : 'sin turno'}</p>}
      </div>

      {fm && (
        <div className="flow static">
          <span className={'flow-ic ' + fm.tone}>{fm.ic}</span>
          <span className="flow-txt"><b>{fm.t}</b><small>{fm.s}</small></span>
        </div>
      )}

      <button type="button" className={'start-card rp' + (start ? ' on' : '')} onClick={toggleStart}>
        <span className="ic"><Icon name={isAnchor ? 'undo' : 'play'} /></span>
        <span>
          <b>{start ? (isAnchor ? 'Quitar reinicio de ciclo aquí' : 'Inicio principal del ciclo') : 'Iniciar turno aquí'}</b>
          <small>{start
            ? (isAnchor ? 'Los días siguientes volverán a la secuencia anterior' : 'El ciclo ' + patternName(cfg) + ' comienza este día')
            : 'El ciclo ' + patternName(cfg) + ' empezará este día y se reajustarán los siguientes'}</small>
        </span>
      </button>

      <Label>Este día</Label>
      <Segmented label="Tipo de día" value={mode} onChange={setMode}
        options={[{ v: 'normal', label: 'Según ciclo' }, { v: 'rest', label: 'Descanso adic.' }, { v: 'ot', label: 'Turno extra' }]} />

      <div className="mode-body" key={mode}>
        {mode === 'normal' && info.kind === 'work' && (
          <>
            <Label>Turno de este día{info.edited ? ' · modificado' : ''}</Label>
            <Segmented label="Tipo de turno" value={info.shift!.shiftType} onChange={v => setEdit('shiftType', v)} options={SHIFT_OPTS} />
            <div className="row2">
              <label className="field"><span>Hora de inicio</span>
                <input type="time" value={info.shift!.startTime} onChange={e => isTime(e.target.value) && setEdit('startTime', e.target.value)} /></label>
              <label className="field"><span>Hora de término</span>
                <input type="time" value={info.shift!.endTime} onChange={e => isTime(e.target.value) && setEdit('endTime', e.target.value)} /></label>
            </div>
            <p className="hours-out"><b>{fmtH(info.hours)}</b> este día{crossesMidnight(info.shift!) ? ' · termina al día siguiente' : ''}</p>
            {info.edited
              ? <button type="button" className="btn btn-soft btn-block rp" onClick={() => { const b = getState(); update(d => { delete d.dayEdits[ds]; }); toastUndo('Horario de la pauta restaurado', b); }}>
                  <Icon name="undo" />Volver al horario de la pauta ({cfg.startTime}–{cfg.endTime})</button>
              : <p className="note">Cambia solo este día; la pauta general no se modifica.</p>}
          </>
        )}

        {mode === 'rest' && ex && (
          <>
            <Label>Tipo de descanso</Label>
            <div className="type-grid">
              {(Object.keys(EXTRA_TYPES) as ExtraType[]).map(k => (
                <button key={k} type="button" className={'type-btn rp' + (ex.type === k ? ' active' : '')}
                  onClick={() => { buzz(); update(d => { d.extras[ds].type = k; }); }}>
                  <span className="e">{EXTRA_TYPES[k].icon}</span>{EXTRA_TYPES[k].label}
                </button>
              ))}
            </div>
            <Label>Comportamiento del ciclo</Label>
            {([['replace', 'Reemplazo puntual', 'El día pasa a descanso (0 h). La secuencia posterior no cambia.'],
              ['shift', 'Desplazamiento automático', 'Pausa el ciclo: los siguientes días de trabajo y descanso se recorren un día.']] as const).map(([v, t, s]) => (
              <label key={v} className={'radio-card rp' + (ex.behavior === v ? ' active' : '')}>
                <input type="radio" name="beh" checked={ex.behavior === v} onChange={() => { buzz(); update(d => { d.extras[ds].behavior = v; }); }} />
                <div><b>{t}</b><small>{s}</small></div>
              </label>
            ))}
            <label className="field"><span>Nota o motivo (opcional)</span>
              <textarea maxLength={300} placeholder="Ej.: trámite médico" value={ex.note} onChange={e => setNote(e.target.value)} /></label>
          </>
        )}

        {mode === 'ot' && ot && (
          <>
            <Label>Tipo y horario del turno extra</Label>
            <Segmented label="Tipo de turno extra" value={ot.shiftType} onChange={v => update(d => { d.overtime[ds].shiftType = v; })} options={SHIFT_OPTS} />
            <div className="row2">
              <label className="field"><span>Inicio</span>
                <input type="time" value={ot.startTime} onChange={e => isTime(e.target.value) && update(d => { d.overtime[ds].startTime = e.target.value; })} /></label>
              <label className="field"><span>Término</span>
                <input type="time" value={ot.endTime} onChange={e => isTime(e.target.value) && update(d => { d.overtime[ds].endTime = e.target.value; })} /></label>
            </div>
            <p className="hours-out"><b>{fmtH(shiftHours(ot))}</b> extra{crossesMidnight(ot) ? ' · termina al día siguiente' : ''} · no altera el ciclo</p>
            <label className="field"><span>Nota (opcional)</span>
              <textarea maxLength={300} placeholder="Ej.: reemplazo de compañero" value={ot.note} onChange={e => setNote(e.target.value)} /></label>
          </>
        )}
      </div>

      <div className="autosave">
        <span>✓ Los cambios se guardan automáticamente</span>
        <button type="button" className="btn btn-primary rp" onClick={onClose}>Listo</button>
      </div>
    </div>
  );
}
