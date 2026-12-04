/* Editor de pauta: inicio, 4x4/5x2/6x1/7x7/14x14 o personalizada, horario y tipo de turno. */
import React from 'react';
import type { CycleConfig, PresetKey } from '../types';
import { PRESETS, crossesMidnight, fmtH, isDate, isTime, shiftHours } from '../lib/dates';
import { buzz } from '../lib/store';
import { Label, Segmented, Stepper } from './ui';

interface Props {
  cfg: CycleConfig;
  onChange: (patch: Partial<CycleConfig>) => void;
  min?: string;
  max?: string;
}

export function PatternEditor({ cfg, onChange, min, max }: Props) {
  const L = cfg.work + cfg.rest, night = cfg.shiftType === 'noche', h = shiftHours(cfg);
  const setPreset = (p: PresetKey) => {
    buzz();
    if (p === 'custom') onChange({ preset: p });
    else onChange({ preset: p, work: PRESETS[p][0], rest: PRESETS[p][1] });
  };
  return (
    <div className="pattern">
      <label className="field"><span>Inicio del turno (primer día de trabajo)</span>
        <input type="date" value={cfg.start} min={min} max={max}
          onChange={e => {
            let v = e.target.value;
            if (!isDate(v)) return;
            if (min && v < min) v = min;
            if (max && v > max) v = max;
            onChange({ start: v });
          }} />
      </label>

      <Label>Pauta de trabajo</Label>
      <div className="preset-grid">
        {(Object.keys(PRESETS) as Array<keyof typeof PRESETS>).map(k => (
          <button key={k} type="button" className={'preset rp' + (cfg.preset === k ? ' active' : '')} onClick={() => setPreset(k)}>
            <b>{k}</b><small>{PRESETS[k][0]} trab · {PRESETS[k][1]} libre</small>
          </button>
        ))}
        <button type="button" className={'preset rp' + (cfg.preset === 'custom' ? ' active' : '')} onClick={() => setPreset('custom')}>
          <b>X×Y</b><small>Personalizada</small>
        </button>
      </div>

      <div className={'collapse' + (cfg.preset === 'custom' ? ' show' : '')}>
        <div className="collapse-in">
          <div className="custom-box">
            <Stepper label="Días de trabajo" value={cfg.work} min={1} onChange={v => onChange({ work: v })} />
            <Stepper label="Días libres" value={cfg.rest} min={0} onChange={v => onChange({ rest: v })} />
          </div>
        </div>
      </div>

      <div className="preview-strip">
        {Array.from({ length: Math.min(L, 28) }, (_, i) => (
          <i key={i} className={i < cfg.work ? (night ? 'n' : 'w') : 'r'} style={{ '--i': i } as React.CSSProperties} />
        ))}
      </div>
      <p className="note">Ciclo de {L} días: {cfg.work} de trabajo + {cfg.rest} libres{L > 28 ? ' (vista parcial)' : ''}</p>

      <Label>Horario</Label>
      <div className="row2">
        <label className="field"><span>Entrada</span>
          <input type="time" value={cfg.startTime} onChange={e => isTime(e.target.value) && onChange({ startTime: e.target.value })} /></label>
        <label className="field"><span>Salida</span>
          <input type="time" value={cfg.endTime} onChange={e => isTime(e.target.value) && onChange({ endTime: e.target.value })} /></label>
      </div>
      <p className="hours-out"><b>{fmtH(h)}</b> por jornada{crossesMidnight(cfg) ? ' · termina al día siguiente' : ''} · ≈ {fmtH(h * cfg.work * 7 / L)} / semana</p>

      <Label>Tipo de turno</Label>
      <Segmented label="Tipo de turno" value={cfg.shiftType} onChange={v => onChange({ shiftType: v })}
        options={[{ v: 'dia', label: 'Turno día' }, { v: 'noche', label: '☾ Turno noche' }]} />
    </div>
  );
}
