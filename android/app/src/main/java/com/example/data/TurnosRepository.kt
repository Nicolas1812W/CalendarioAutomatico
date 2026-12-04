package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.DateUtils
import com.example.model.AppState
import com.example.model.AppThemeMode
import com.example.model.BackupEnvelope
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
import com.example.model.PresetKey
import com.example.model.ScheduleMode
import com.example.model.ShiftType
import com.example.model.StatScope
import com.example.model.YearMonthView
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import java.time.LocalDate

private val Context.turnosDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "turnos_calendario_store",
)

class TurnosRepository(private val context: Context) {
    private val stateKey = stringPreferencesKey("turnos_calendario_v1")

    suspend fun loadState(): AppState {
        val raw = runCatching { context.turnosDataStore.data.first()[stateKey] }.getOrNull()
        if (raw.isNullOrBlank()) return defaultState()
        return runCatching { sanitizeElement(jsonParser.parseToJsonElement(raw)) }
            .getOrElse { defaultState() }
    }

    suspend fun saveState(state: AppState) {
        val serialized = jsonCompact.encodeToString(state)
        context.turnosDataStore.edit { prefs ->
            prefs[stateKey] = serialized
        }
    }

    companion object {
        private val HEX_COLOR_REGEX = Regex("^#[0-9a-fA-F]{6}$")
        private val YM_REGEX = Regex("^\\d{4}-\\d{2}$")

        private val jsonParser = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        private val jsonCompact = Json {
            encodeDefaults = true
        }

        private val jsonPretty = Json {
            encodeDefaults = true
            prettyPrint = true
        }

        fun defaultState(): AppState {
            val today = LocalDate.now()
            return AppState(
                v = 3,
                theme = AppThemeMode.AUTO,
                global = DateUtils.defaultConfig(today.toString()),
                mode = ScheduleMode.GLOBAL,
                months = emptyMap(),
                extras = emptyMap(),
                overtime = emptyMap(),
                anchors = emptyMap(),
                dayEdits = emptyMap(),
                cellSize = 1,
                colors = null,
                view = YearMonthView(y = today.year, m = today.monthValue - 1),
                ptab = PanelTab.TURNO,
                statScope = StatScope.MONTH,
                haptics = true,
            )
        }

        fun backupJson(state: AppState): String {
            val envelope = BackupEnvelope(
                app = "turnos-calendario",
                version = 3,
                exportedAt = Instant.now().toString(),
                data = state,
            )
            return jsonPretty.encodeToString(envelope)
        }

        /** Accepts a wrapped backup ({ data: ... }) or raw state JSON object. */
        fun parseBackup(rawText: String): AppState? {
            val parsed = runCatching { jsonParser.parseToJsonElement(rawText) }.getOrNull() ?: return null
            val root = parsed as? JsonObject ?: return null
            val candidate = (root["data"] as? JsonObject) ?: root
            if (candidate["global"] !is JsonObject) return null
            return sanitizeElement(candidate)
        }

        fun sanitizeElement(element: JsonElement): AppState {
            val base = defaultState()
            val obj = element as? JsonObject ?: return base

            val theme = when (obj.str("theme")) {
                "light" -> AppThemeMode.LIGHT
                "dark" -> AppThemeMode.DARK
                else -> AppThemeMode.AUTO
            }
            val global = sanitizeConfig(obj["global"], base.global)
            val mode = if (obj.str("mode") == "independent") ScheduleMode.INDEPENDENT else ScheduleMode.GLOBAL

            val months = linkedMapOf<String, CycleConfig>()
            (obj["months"] as? JsonObject)?.forEach { (k, v) ->
                if (YM_REGEX.matches(k)) {
                    val rawCfg = sanitizeConfig(v, DateUtils.defaultConfig("$k-01"))
                    val fixedStart = if (rawCfg.start.startsWith(k)) rawCfg.start else "$k-01"
                    val enabled = (v as? JsonObject)?.bool("enabled") ?: true
                    months[k] = rawCfg.copy(start = fixedStart, enabled = enabled)
                }
            }

            val extras = linkedMapOf<String, ExtraRest>()
            (obj["extras"] as? JsonObject)?.forEach { (k, v) ->
                if (DateUtils.isValidDate(k)) {
                    val eo = v as? JsonObject
                    val type = when (eo?.str("type")) {
                        "permiso" -> ExtraType.PERMISO
                        "feriado" -> ExtraType.FERIADO
                        "vacaciones" -> ExtraType.VACACIONES
                        else -> ExtraType.LIBRE
                    }
                    val behavior = if (eo?.str("behavior") == "shift") ExtraBehavior.SHIFT else ExtraBehavior.REPLACE
                    val note = (eo?.str("note") ?: "").take(300)
                    extras[k] = ExtraRest(type = type, note = note, behavior = behavior)
                }
            }

            val overtime = linkedMapOf<String, Overtime>()
            (obj["overtime"] as? JsonObject)?.forEach { (k, v) ->
                if (DateUtils.isValidDate(k) && !extras.containsKey(k)) {
                    val oo = v as? JsonObject
                    val st = oo?.str("startTime").takeIf { DateUtils.isValidTime(it) } ?: global.startTime
                    val et = oo?.str("endTime").takeIf { DateUtils.isValidTime(it) } ?: global.endTime
                    val shiftType = if (oo?.str("shiftType") == "noche") ShiftType.NOCHE else ShiftType.DIA
                    val note = (oo?.str("note") ?: "").take(300)
                    overtime[k] = Overtime(startTime = st, endTime = et, shiftType = shiftType, note = note)
                }
            }

            val dayEdits = linkedMapOf<String, DayEdit>()
            (obj["dayEdits"] as? JsonObject)?.forEach { (k, v) ->
                if (DateUtils.isValidDate(k)) {
                    val eo = v as? JsonObject
                    val st = eo?.str("startTime").takeIf { DateUtils.isValidTime(it) }
                    val et = eo?.str("endTime").takeIf { DateUtils.isValidTime(it) }
                    val shiftType = when (eo?.str("shiftType")) {
                        "dia" -> ShiftType.DIA
                        "noche" -> ShiftType.NOCHE
                        else -> null
                    }
                    val edit = DayEdit(startTime = st, endTime = et, shiftType = shiftType)
                    if (!edit.isEmpty()) dayEdits[k] = edit
                }
            }

            val anchors = linkedMapOf<String, Int>()
            (obj["anchors"] as? JsonObject)?.keys?.forEach { k ->
                if (DateUtils.isValidDate(k)) anchors[k] = 1
            }

            val cellSize = (obj.int("cellSize") ?: 1).coerceIn(0, DateUtils.CELL_SIZES.lastIndex)

            val colorsObj = obj["colors"] as? JsonObject
            val colors: Map<ColorKey, ColorChoice>? = if (colorsObj != null) {
                val parsedColors = linkedMapOf<ColorKey, ColorChoice>()
                for (ck in ColorKey.entries) {
                    val keyName = ck.name.lowercase()
                    val co = colorsObj[keyName] as? JsonObject ?: continue
                    val hex = co.str("c")?.lowercase()
                    val style = parseColorStyle(co.str("s"))
                    if (hex != null && HEX_COLOR_REGEX.matches(hex) && style != null) {
                        parsedColors[ck] = ColorChoice(c = hex, s = style)
                    }
                }
                parsedColors.takeIf { it.isNotEmpty() }
            } else {
                null
            }

            val viewObj = obj["view"] as? JsonObject
            val viewY = viewObj?.int("y")
            val viewM = viewObj?.int("m")
            val view = if (viewY != null && viewY in 1901..2199 && viewM != null && viewM in 0..11) {
                YearMonthView(viewY, viewM)
            } else {
                base.view
            }

            val ptab = when (obj.str("ptab")) {
                "meses" -> PanelTab.MESES
                "colores" -> PanelTab.COLORES
                "registro" -> PanelTab.REGISTRO
                "datos" -> PanelTab.DATOS
                else -> PanelTab.TURNO
            }
            val statScope = if (obj.str("statScope") == "year") StatScope.YEAR else StatScope.MONTH
            val haptics = obj.bool("haptics") ?: true

            return AppState(
                v = 3,
                theme = theme,
                global = global,
                mode = mode,
                months = months,
                extras = extras,
                overtime = overtime,
                anchors = anchors,
                dayEdits = dayEdits,
                cellSize = cellSize,
                colors = colors,
                view = view,
                ptab = ptab,
                statScope = statScope,
                haptics = haptics,
            )
        }

        private fun sanitizeConfig(element: JsonElement?, fallback: CycleConfig): CycleConfig {
            val obj = element as? JsonObject ?: return fallback
            val start = obj.str("start").takeIf { DateUtils.isValidDate(it) } ?: fallback.start
            var work = (obj.int("work") ?: fallback.work).coerceIn(1, 99)
            var rest = (obj.int("rest") ?: fallback.rest).coerceIn(0, 99)
            val startTime = obj.str("startTime").takeIf { DateUtils.isValidTime(it) } ?: fallback.startTime
            val endTime = obj.str("endTime").takeIf { DateUtils.isValidTime(it) } ?: fallback.endTime
            val shiftType = if (obj.str("shiftType") == "noche") ShiftType.NOCHE else ShiftType.DIA

            val preset = when (obj.str("preset")) {
                "4x4" -> PresetKey.P4X4
                "5x2" -> PresetKey.P5X2
                "6x1" -> PresetKey.P6X1
                "7x7" -> PresetKey.P7X7
                "14x14" -> PresetKey.P14X14
                "custom" -> PresetKey.CUSTOM
                else -> DateUtils.detectPreset(work, rest)
            }
            if (preset != PresetKey.CUSTOM) {
                DateUtils.PRESETS[preset]?.let { (pw, pr) ->
                    work = pw
                    rest = pr
                }
            }
            return CycleConfig(
                start = start,
                preset = preset,
                work = work,
                rest = rest,
                startTime = startTime,
                endTime = endTime,
                shiftType = shiftType,
                enabled = obj.bool("enabled") ?: true,
            )
        }

        private fun parseColorStyle(s: String?): ColorStyle? = when (s) {
            "sobrio" -> ColorStyle.SOBRIO
            "pastel" -> ColorStyle.PASTEL
            "metalico" -> ColorStyle.METALICO
            "neon" -> ColorStyle.NEON
            else -> null
        }

        private fun JsonObject.str(key: String): String? =
            (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.content

        private fun JsonObject.int(key: String): Int? =
            (this[key] as? JsonPrimitive)?.intOrNull

        private fun JsonObject.bool(key: String): Boolean? =
            (this[key] as? JsonPrimitive)?.booleanOrNull
    }
}
