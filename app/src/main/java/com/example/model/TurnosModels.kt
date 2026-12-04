package com.example.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ShiftType {
    @SerialName("dia") DIA,
    @SerialName("noche") NOCHE,
}

@Serializable
enum class PresetKey(val label: String) {
    @SerialName("4x4") P4X4("4x4"),
    @SerialName("5x2") P5X2("5x2"),
    @SerialName("6x1") P6X1("6x1"),
    @SerialName("7x7") P7X7("7x7"),
    @SerialName("14x14") P14X14("14x14"),
    @SerialName("custom") CUSTOM("X×Y"),
}

@Serializable
enum class ExtraType(val label: String, val shortLabel: String, val emoji: String) {
    @SerialName("libre") LIBRE("Día libre pedido", "Libre+", "🙋"),
    @SerialName("permiso") PERMISO("Permiso administrativo", "Permiso", "📝"),
    @SerialName("feriado") FERIADO("Feriado", "Feriado", "🎉"),
    @SerialName("vacaciones") VACACIONES("Vacaciones extra", "Vacac.", "🏖️"),
}

@Serializable
enum class ExtraBehavior {
    @SerialName("replace") REPLACE,
    @SerialName("shift") SHIFT,
}

@Serializable
enum class ColorKey(val title: String) {
    @SerialName("work") WORK("Trabajo día"),
    @SerialName("night") NIGHT("Trabajo noche"),
    @SerialName("rest") REST("Libre"),
    @SerialName("extra") EXTRA("Descanso adicional"),
    @SerialName("ot") OT("Turno extra"),
}

@Serializable
enum class ColorStyle(val title: String) {
    @SerialName("sobrio") SOBRIO("Sobrio"),
    @SerialName("pastel") PASTEL("Pastel"),
    @SerialName("metalico") METALICO("Metálico"),
    @SerialName("neon") NEON("Neón"),
}

@Serializable
enum class AppThemeMode(val label: String) {
    @SerialName("auto") AUTO("Automático"),
    @SerialName("light") LIGHT("Claro"),
    @SerialName("dark") DARK("Oscuro"),
}

@Serializable
enum class PanelTab(val title: String) {
    @SerialName("turno") TURNO("Turno"),
    @SerialName("meses") MESES("Meses"),
    @SerialName("colores") COLORES("Colores"),
    @SerialName("registro") REGISTRO("Registro"),
    @SerialName("datos") DATOS("Datos"),
}

@Serializable
enum class ScheduleMode {
    @SerialName("global") GLOBAL,
    @SerialName("independent") INDEPENDENT,
}

@Serializable
enum class StatScope {
    @SerialName("month") MONTH,
    @SerialName("year") YEAR,
}

enum class DayKind {
    WORK, REST, EXTRA, OT, OFF, NONE
}

@Serializable
data class Shift(
    val startTime: String,
    val endTime: String,
    val shiftType: ShiftType,
)

@Serializable
data class CycleConfig(
    val start: String,
    val preset: PresetKey = PresetKey.P4X4,
    val work: Int = 4,
    val rest: Int = 4,
    val startTime: String = "08:00",
    val endTime: String = "20:00",
    val shiftType: ShiftType = ShiftType.DIA,
    val enabled: Boolean = true,
) {
    fun toShift(): Shift = Shift(startTime = startTime, endTime = endTime, shiftType = shiftType)
}

@Serializable
data class ExtraRest(
    val type: ExtraType = ExtraType.LIBRE,
    val note: String = "",
    val behavior: ExtraBehavior = ExtraBehavior.REPLACE,
)

@Serializable
data class Overtime(
    val startTime: String,
    val endTime: String,
    val shiftType: ShiftType,
    val note: String = "",
) {
    fun toShift(): Shift = Shift(startTime = startTime, endTime = endTime, shiftType = shiftType)
}

@Serializable
data class DayEdit(
    val startTime: String? = null,
    val endTime: String? = null,
    val shiftType: ShiftType? = null,
) {
    fun isEmpty(): Boolean = startTime == null && endTime == null && shiftType == null
}

@Serializable
data class ColorChoice(
    val c: String,
    val s: ColorStyle,
)

@Serializable
data class YearMonthView(
    val y: Int,
    /** 0-indexed month (0 = Enero .. 11 = Diciembre) for v3 JSON backup compatibility. */
    val m: Int,
)

@Serializable
data class AppState(
    val v: Int = 3,
    val theme: AppThemeMode = AppThemeMode.AUTO,
    val global: CycleConfig,
    val mode: ScheduleMode = ScheduleMode.GLOBAL,
    val months: Map<String, CycleConfig> = emptyMap(),
    val extras: Map<String, ExtraRest> = emptyMap(),
    val overtime: Map<String, Overtime> = emptyMap(),
    val anchors: Map<String, Int> = emptyMap(),
    val dayEdits: Map<String, DayEdit> = emptyMap(),
    val cellSize: Int = 1,
    val colors: Map<ColorKey, ColorChoice>? = null,
    val view: YearMonthView,
    val ptab: PanelTab = PanelTab.TURNO,
    val statScope: StatScope = StatScope.MONTH,
    val haptics: Boolean = true,
)

@Serializable
data class BackupEnvelope(
    val app: String = "turnos-calendario",
    val version: Int = 3,
    val exportedAt: String,
    val data: AppState,
)

data class DayInfo(
    val ds: String,
    val kind: DayKind,
    val cfg: CycleConfig,
    val indep: Boolean,
    val hours: Double = 0.0,
    val anchor: Boolean = false,
    val shift: Shift? = null,
    val edited: Boolean = false,
    val extra: ExtraRest? = null,
    val ot: Overtime? = null,
)

data class DayFlow(
    val info: DayInfo,
    /** Exit time of a shift that started the previous day and crossed midnight. */
    val exit: String?,
    val cur: Shift?,
    val firstEntry: Boolean,
)

enum class FlowTone { WORK, REST }

data class FlowMsg(
    val icon: String,
    val tone: FlowTone,
    val title: String,
    val subtitle: String,
)

data class ShiftStats(
    val work: Int = 0,
    val hours: Double = 0.0,
    val rest: Int = 0,
    val extra: Int = 0,
    val ot: Int = 0,
)

data class YearStatsResult(
    val months: List<ShiftStats>,
    val total: ShiftStats,
)

data class CellSizeSpec(
    val heightDp: Int,
    val dayNumberSp: Float,
    val labelSp: Float,
    val gapDp: Int,
    val radiusDp: Int,
    val name: String,
)

sealed interface SheetState {
    data class Day(val ds: String) : SheetState
    data object Settings : SheetState
    data object Picker : SheetState
    data class ImportConfirm(val data: AppState) : SheetState
    data object PasteBackup : SheetState
    data object ResetConfirm : SheetState
}
