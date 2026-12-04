/* Aviso de hoy (ingreso/salida), leyenda y estadísticas del mes o del año. */
import React from 'react';
import type { AppState, Stats as StatsT } from '../types';
import { Engine, flowMsg } from '../lib/engine';
import { MONTHS, fmtH } from '../lib/dates';
import { update } from '../lib/store';
import { Segmented } from './ui';

export function TodayFlow({ E, today, onOpen }: { E: Engine; today: string; onOpen: (ds: string) => void }) {
  const f = E.flow(today);
  let m = flowMsg(f);
  const next = f.cur ? '' : E.nextEntry(today);
  if (!m && next) m = { ic: '→', tone: 'work', t: 'Sin turno hoy', s: '' };
  if (!m) return null;
  return (
    <button type="button" className="flow rp" onClick={() => onOpen(today)}>
      <span className={'flow-ic ' + m.tone}>{m.ic}</span>
      <span className="flow-txt"><b>Hoy · {m.t}</b><small>{next || m.s}</small></span>
    </button>
  );
}

export const Legend = () => (
  <div className="legend" aria-label="Leyenda">
    <span><i className="sq work" />Día</span>
    <span><i className="sq night" />Noche</span>
    <span><i className="sq rest" />Libre</span>
    <span><i className="sq extra" />Adicional</span>
    <span><i className="sq ot" />Extra</span>
  </div>
);

export function Stats({ S, E }: { S: AppState; E: Engine }) {
  const { y, m } = S.view, yr = S.statScope === 'year';
  const r: StatsT = yr ? E.yearStats(y).total : E.monthStats(y, m);
  const cells: Array<[string, string, string]> = [
    ['c-work', String(r.work), 'Trabajo'],
    ['', fmtH(r.hours), 'Horas'],
    ['c-rest', String(r.rest), 'Libres'],
    ['c-extra', String(r.extra), 'Adicion.'],
    ['c-ot', String(r.ot), 'Extra'],
  ];
  return (
    <section className="stats card">
      <div className="stats-h">
        <span>{yr ? 'Año ' + y : MONTHS[m] + ' ' + y}</span>
        <Segmented small label="Periodo" value={S.statScope} onChange={v => update(d => { d.statScope = v; }, { silent: true })}
          options={[{ v: 'month', label: 'Mes' }, { v: 'year', label: 'Año' }]} />
      </div>
      <div className="stats-row">
        {cells.map(([c, v, l]) => (
          <div key={l}><b className={c} key={v}>{v}</b><span>{l}</span></div>
        ))}
      </div>
    </section>
  );
}
