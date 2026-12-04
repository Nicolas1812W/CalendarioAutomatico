/* Tipos del dominio: turnos, ciclos, días especiales y preferencias. */

export type ShiftType = 'dia' | 'noche';
export type PresetKey = '4x4' | '5x2' | '6x1' | '7x7' | '14x14' | 'custom';
export type ExtraType = 'libre' | 'permiso' | 'feriado' | 'vacaciones';
export type ExtraBehavior = 'replace' | 'shift';
export type ColorKey = 'work' | 'night' | 'rest' | 'extra' | 'ot';
export type ColorStyle = 'sobrio' | 'pastel' | 'metalico' | 'neon';
export type Theme = 'auto' | 'light' | 'dark';
export type PanelTab = 'turno' | 'meses' | 'colores' | 'registro' | 'datos';
export type DayKind = 'work' | 'rest' | 'extra' | 'ot' | 'off' | 'none';

/** Horario de un turno. Si endTime <= startTime, termina al día siguiente. */
export interface Shift {
  startTime: string;
  endTime: string;
  shiftType: ShiftType;
}

/** Pauta de trabajo (global o de un mes independiente). */
export interface CycleConfig extends Shift {
  start: string;
  preset: PresetKey;
  work: number;
  rest: number;
  /** Solo en meses independientes: false = mes sin turnos. */
  enabled?: boolean;
}

export interface ExtraRest {
  type: ExtraType;
  note: string;
  behavior: ExtraBehavior;
}

export interface Overtime extends Shift {
  note: string;
}

export type DayEdit = Partial<Shift>;

export interface ColorChoice {
  c: string;
  s: ColorStyle;
}

export interface AppState {
  v: number;
  theme: Theme;
  global: CycleConfig;
  mode: 'global' | 'independent';
  months: Record<string, CycleConfig>;
  extras: Record<string, ExtraRest>;
  overtime: Record<string, Overtime>;
  anchors: Record<string, 1>;
  dayEdits: Record<string, DayEdit>;
  cellSize: number;
  colors: Partial<Record<ColorKey, ColorChoice>> | null;
  view: { y: number; m: number };
  ptab: PanelTab;
  statScope: 'month' | 'year';
  haptics: boolean;
}

export interface DayInfo {
  ds: string;
  kind: DayKind;
  cfg: CycleConfig;
  indep: boolean;
  hours: number;
  anchor: boolean;
  shift?: Shift;
  edited?: boolean;
  extra?: ExtraRest;
  ot?: Overtime;
}

export interface Flow {
  info: DayInfo;
  /** Hora de salida de un turno que empezó el día anterior. */
  exit: string | null;
  cur: Shift | null;
  firstEntry: boolean;
}

export interface FlowMsg {
  ic: string;
  tone: 'work' | 'rest';
  t: string;
  s: string;
}

export interface Stats {
  work: number;
  hours: number;
  rest: number;
  extra: number;
  ot: number;
}

export type SheetState =
  | { kind: 'day'; ds: string }
  | { kind: 'settings' }
  | { kind: 'picker' }
  | { kind: 'import'; data: AppState }
  | { kind: 'paste' }
  | { kind: 'reset' };
