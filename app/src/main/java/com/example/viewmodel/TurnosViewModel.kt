package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.TurnosRepository
import com.example.domain.DateUtils
import com.example.domain.ShiftEngine
import com.example.model.AppState
import com.example.model.AppThemeMode
import com.example.model.ColorChoice
import com.example.model.ColorKey
import com.example.model.ColorStyle
import com.example.model.CycleConfig
import com.example.model.DayEdit
import com.example.model.ExtraBehavior
import com.example.model.ExtraRest
import com.example.model.ExtraType
import com.example.model.Overtime
import com.example.model.PanelTab
import com.example.model.ScheduleMode
import com.example.model.SheetState
import com.example.model.ShiftType
import com.example.model.StatScope
import com.example.model.YearMonthView
import com.example.ui.components.DaySheetMode
import com.example.ui.theme.ShiftColorCatalog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TurnosUiState(
    val state: AppState,
    val engine: ShiftEngine,
    val activeSheet: SheetState? = null,
    val today: String = DateUtils.todayStr(),
    val showSaved: Boolean = false,
    val isLoaded: Boolean = false,
)

data class TurnosSnackbarEvent(
    val message: String,
    val undoSnapshot: AppState? = null,
)

class TurnosViewModel(
    private val repository: TurnosRepository,
) : ViewModel() {

    private val initial = TurnosRepository.defaultState()
    private val _uiState = MutableStateFlow(
        TurnosUiState(
            state = initial,
            engine = ShiftEngine(initial),
        ),
    )
    val uiState: StateFlow<TurnosUiState> = _uiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<TurnosSnackbarEvent>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<TurnosSnackbarEvent> = _snackbarEvents.asSharedFlow()

    private var saveJob: Job? = null
    private var savedBadgeJob: Job? = null

    init {
        viewModelScope.launch {
            val loaded = repository.loadState()
            _uiState.update { cur ->
                cur.copy(
                    state = loaded,
                    engine = ShiftEngine(loaded),
                    today = DateUtils.todayStr(),
                    isLoaded = true,
                )
            }
        }
    }

    fun refreshToday() {
        val now = DateUtils.todayStr()
        if (_uiState.value.today != now) {
            _uiState.update { it.copy(today = now) }
        }
    }

    fun flushSave() {
        saveJob?.cancel()
        val snapshot = _uiState.value.state
        viewModelScope.launch {
            repository.saveState(snapshot)
        }
    }

    private fun applyState(
        next: AppState,
        silent: Boolean = false,
        sheetOverride: SheetState? = _uiState.value.activeSheet,
    ) {
        _uiState.update { cur ->
            cur.copy(
                state = next,
                engine = ShiftEngine(next),
                activeSheet = sheetOverride,
            )
        }
        scheduleSave(next, flashSaved = !silent)
    }

    private fun mutate(silent: Boolean = false, transform: (AppState) -> AppState) {
        val next = transform(_uiState.value.state)
        applyState(next, silent = silent)
    }

    private fun scheduleSave(snapshot: AppState, flashSaved: Boolean) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(140L)
            repository.saveState(snapshot)
            if (flashSaved) {
                flashSavedIndicator()
            }
        }
    }

    private fun flashSavedIndicator() {
        savedBadgeJob?.cancel()
        _uiState.update { it.copy(showSaved = true) }
        savedBadgeJob = viewModelScope.launch {
            delay(1500L)
            _uiState.update { it.copy(showSaved = false) }
        }
    }

    fun emitToast(message: String, undoSnapshot: AppState? = null) {
        _snackbarEvents.tryEmit(TurnosSnackbarEvent(message = message, undoSnapshot = undoSnapshot))
    }

    fun restoreSnapshot(snapshot: AppState) {
        applyState(snapshot, silent = false)
    }

    /* ---------------- Navigation & Sheets ---------------- */

    fun setView(y: Int, m: Int) {
        val cur = _uiState.value.state.view
        if (cur.y == y && cur.m == m) return
        mutate(silent = true) { it.copy(view = YearMonthView(y, m)) }
    }

    fun goToday() {
        val t = LocalDate.now()
        setView(t.year, t.monthValue - 1)
    }

    fun openSheet(sheet: SheetState) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = null) }
    }

    fun gotoMonthFromSettings(y: Int, m: Int) {
        _uiState.update { cur ->
            val next = cur.state.copy(view = YearMonthView(y, m))
            scheduleSave(next, flashSaved = false)
            cur.copy(state = next, engine = ShiftEngine(next), activeSheet = null)
        }
    }

    fun openDayFromLog(ds: String) {
        val parts = ds.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull()
        val m = parts.getOrNull(1)?.toIntOrNull()?.minus(1)
        _uiState.update { cur ->
            val next = if (y != null && m != null && m in 0..11) {
                cur.state.copy(view = YearMonthView(y, m))
            } else {
                cur.state
            }
            scheduleSave(next, flashSaved = false)
            cur.copy(state = next, engine = ShiftEngine(next), activeSheet = SheetState.Day(ds))
        }
    }

    /* ---------------- Density, Theme, Tabs, Stats ---------------- */

    fun stepCellSize(delta: Int) {
        val cur = _uiState.value.state.cellSize
        val next = (cur + delta).coerceIn(0, DateUtils.CELL_SIZES.lastIndex)
        if (next == cur) return
        mutate { it.copy(cellSize = next) }
        emitToast("Tamaño de los días: ${DateUtils.CELL_SIZES[next].name}")
    }

    fun setCellSize(size: Int) {
        val clamped = size.coerceIn(0, DateUtils.CELL_SIZES.lastIndex)
        if (clamped == _uiState.value.state.cellSize) return
        mutate { it.copy(cellSize = clamped) }
    }

    fun setStatScope(scope: StatScope) {
        mutate(silent = true) { it.copy(statScope = scope) }
    }

    fun setPanelTab(tab: PanelTab) {
        mutate(silent = true) { it.copy(ptab = tab) }
    }

    fun setTheme(theme: AppThemeMode) {
        mutate { it.copy(theme = theme) }
    }

    fun setHaptics(enabled: Boolean) {
        mutate { it.copy(haptics = enabled) }
    }

    /* ---------------- Day Sheet Mutations ---------------- */

    private fun activeConfigFor(state: AppState, ds: String): CycleConfig {
        val ym = ds.substring(0, 7)
        return if (state.mode == ScheduleMode.INDEPENDENT && state.months.containsKey(ym)) {
            state.months.getValue(ym)
        } else {
            state.global
        }
    }

    fun toggleAnchor(ds: String) {
        val before = _uiState.value.state
        val engine = _uiState.value.engine
        val isAnchor = before.anchors.containsKey(ds)
        val isStart = engine.isStartDay(ds)
        val cfgRef = engine.cfgFor(ds)

        if (isAnchor) {
            mutate { it.copy(anchors = it.anchors - ds) }
            emitToast("Reinicio eliminado", before)
            return
        }
        if (isStart) {
            emitToast("Es el inicio principal: cámbialo en Ajustes › Turno")
            return
        }
        if (cfgRef.indep && !cfgRef.cfg.enabled) {
            emitToast("Este mes está desactivado")
            return
        }

        mutate { s ->
            val ym = ds.substring(0, 7)
            val useIndep = s.mode == ScheduleMode.INDEPENDENT && s.months.containsKey(ym)
            val curCfg = if (useIndep) s.months.getValue(ym) else s.global
            if (ds < curCfg.start) {
                if (useIndep) {
                    s.copy(months = s.months + (ym to curCfg.copy(start = ds)))
                } else {
                    s.copy(global = curCfg.copy(start = ds))
                }
            } else {
                s.copy(anchors = s.anchors + (ds to 1))
            }
        }
        emitToast(
            "Ciclo ${DateUtils.patternName(cfgRef.cfg)} iniciado el ${DateUtils.fmtShort(ds)} · días siguientes reajustados",
            before,
        )
    }

    fun setDayMode(ds: String, mode: DaySheetMode) {
        val before = _uiState.value.state
        mutate { s ->
            val oldEx = s.extras[ds]
            val oldOt = s.overtime[ds]
            val nextExtras = s.extras - ds
            val nextOt = s.overtime - ds
            when (mode) {
                DaySheetMode.NORMAL -> s.copy(extras = nextExtras, overtime = nextOt)
                DaySheetMode.REST -> s.copy(
                    extras = nextExtras + (
                        ds to ExtraRest(
                            type = ExtraType.LIBRE,
                            note = oldOt?.note.orEmpty(),
                            behavior = ExtraBehavior.REPLACE,
                        )
                        ),
                    overtime = nextOt,
                )
                DaySheetMode.OT -> {
                    val cfg = activeConfigFor(s, ds)
                    s.copy(
                        extras = nextExtras,
                        overtime = nextOt + (
                            ds to Overtime(
                                startTime = cfg.startTime,
                                endTime = cfg.endTime,
                                shiftType = cfg.shiftType,
                                note = oldEx?.note.orEmpty(),
                            )
                            ),
                    )
                }
            }
        }
        if (mode == DaySheetMode.NORMAL) {
            emitToast("Día restaurado según el ciclo", before)
        }
    }

    fun editDayShift(ds: String, startTime: String?, endTime: String?, shiftType: ShiftType?) {
        mutate { s ->
            val cfg = activeConfigFor(s, ds)
            val prev = s.dayEdits[ds] ?: DayEdit()
            val nextStart = when {
                startTime == null -> prev.startTime
                startTime == cfg.startTime -> null
                else -> startTime
            }
            val nextEnd = when {
                endTime == null -> prev.endTime
                endTime == cfg.endTime -> null
                else -> endTime
            }
            val nextType = when {
                shiftType == null -> prev.shiftType
                shiftType == cfg.shiftType -> null
                else -> shiftType
            }
            val updated = DayEdit(startTime = nextStart, endTime = nextEnd, shiftType = nextType)
            val nextEdits = if (updated.isEmpty()) s.dayEdits - ds else s.dayEdits + (ds to updated)
            s.copy(dayEdits = nextEdits)
        }
    }

    fun restoreDayShift(ds: String) {
        val before = _uiState.value.state
        mutate { it.copy(dayEdits = it.dayEdits - ds) }
        emitToast("Horario de la pauta restaurado", before)
    }

    fun updateExtraType(ds: String, type: ExtraType) {
        mutate { s ->
            val cur = s.extras[ds] ?: return@mutate s
            s.copy(extras = s.extras + (ds to cur.copy(type = type)))
        }
    }

    fun updateExtraBehavior(ds: String, behavior: ExtraBehavior) {
        mutate { s ->
            val cur = s.extras[ds] ?: return@mutate s
            s.copy(extras = s.extras + (ds to cur.copy(behavior = behavior)))
        }
    }

    fun updateOvertimeShift(ds: String, startTime: String, endTime: String, shiftType: ShiftType) {
        mutate { s ->
            val cur = s.overtime[ds] ?: return@mutate s
            s.copy(
                overtime = s.overtime + (
                    ds to cur.copy(
                        startTime = startTime,
                        endTime = endTime,
                        shiftType = shiftType,
                    )
                    ),
            )
        }
    }

    fun updateDayNote(ds: String, note: String) {
        val trimmed = note.take(300)
        mutate { s ->
            when {
                s.extras.containsKey(ds) -> s.copy(
                    extras = s.extras + (ds to s.extras.getValue(ds).copy(note = trimmed)),
                )
                s.overtime.containsKey(ds) -> s.copy(
                    overtime = s.overtime + (ds to s.overtime.getValue(ds).copy(note = trimmed)),
                )
                else -> s
            }
        }
    }

    /* ---------------- Settings Mutations ---------------- */

    fun updateGlobalConfig(cfg: CycleConfig) {
        mutate { it.copy(global = cfg) }
    }

    fun deleteAnchor(ds: String) {
        val before = _uiState.value.state
        mutate { it.copy(anchors = it.anchors - ds) }
        emitToast("Reinicio eliminado", before)
    }

    fun setScheduleMode(mode: ScheduleMode) {
        mutate { it.copy(mode = mode) }
    }

    fun toggleMonthIndependent(ymKey: String, enable: Boolean, fallbackStart: String) {
        mutate { s ->
            if (enable) {
                val created = s.global.copy(start = fallbackStart, enabled = true)
                s.copy(months = s.months + (ymKey to created))
            } else {
                s.copy(months = s.months - ymKey)
            }
        }
    }

    fun updateMonthConfig(ymKey: String, cfg: CycleConfig) {
        mutate { s -> s.copy(months = s.months + (ymKey to cfg)) }
    }

    fun setShiftColor(key: ColorKey, hex: String, style: ColorStyle) {
        mutate { s ->
            val current = s.colors.orEmpty()
            s.copy(colors = current + (key to ColorChoice(c = hex.lowercase(), s = style)))
        }
    }

    fun applyStyleToAll(style: ColorStyle) {
        val swatches = ShiftColorCatalog.FAMILIES.getValue(style)
        mutate { s ->
            val mapped = linkedMapOf<ColorKey, ColorChoice>()
            ColorKey.entries.forEachIndexed { idx, key ->
                mapped[key] = ColorChoice(c = swatches[idx].hex, s = style)
            }
            s.copy(colors = mapped)
        }
        emitToast("Estilo ${style.title.lowercase()} aplicado")
    }

    fun resetColors() {
        val before = _uiState.value.state
        mutate { it.copy(colors = null) }
        emitToast("Colores originales restaurados", before)
    }

    fun deleteDayOverride(ds: String) {
        val before = _uiState.value.state
        mutate { s ->
            s.copy(
                extras = s.extras - ds,
                overtime = s.overtime - ds,
                dayEdits = s.dayEdits - ds,
            )
        }
        emitToast("Eliminado (${DateUtils.fmtShort(ds)})", before)
    }

    /* ---------------- Backup & Reset ---------------- */

    fun buildBackupJson(): String = TurnosRepository.backupJson(_uiState.value.state)

    fun buildSummaryText(): String = _uiState.value.engine.buildSummaryText()

    fun tryParseAndOpenImport(rawText: String) {
        val parsed = TurnosRepository.parseBackup(rawText)
        if (parsed == null) {
            emitToast("No es un respaldo válido")
            return
        }
        openSheet(SheetState.ImportConfirm(parsed))
    }

    fun confirmImport(data: AppState) {
        applyState(data, silent = false, sheetOverride = null)
        emitToast("Respaldo importado")
    }

    fun confirmResetAll() {
        val currentTheme = _uiState.value.state.theme
        val fresh = TurnosRepository.defaultState().copy(theme = currentTheme)
        applyState(fresh, silent = false, sheetOverride = null)
        emitToast("Datos borrados")
    }

    class Factory(private val repository: TurnosRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TurnosViewModel(repository) as T
        }
    }
}
