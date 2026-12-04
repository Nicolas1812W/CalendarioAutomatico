package com.example.domain

import com.example.model.CellSizeSpec
import com.example.model.CycleConfig
import com.example.model.PresetKey
import com.example.model.Shift
import com.example.model.YearMonthView
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.floor
import kotlin.math.roundToInt

object DateUtils {
    val MONTHS = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
    )
    val MONTHS_SHORT = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic",
    )
    val WD_LONG = listOf(
        "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo",
    )
    val WD_SHORT = listOf("L", "M", "X", "J", "V", "S", "D")

    val PRESETS: Map<PresetKey, Pair<Int, Int>> = linkedMapOf(
        PresetKey.P4X4 to (4 to 4),
        PresetKey.P5X2 to (5 to 2),
        PresetKey.P6X1 to (6 to 1),
        PresetKey.P7X7 to (7 to 7),
        PresetKey.P14X14 to (14 to 14),
    )

    val CELL_SIZES = listOf(
        CellSizeSpec(heightDp = 42, dayNumberSp = 13f, labelSp = 8.5f, gapDp = 3, radiusDp = 10, name = "Mínimo"),
        CellSizeSpec(heightDp = 48, dayNumberSp = 14.5f, labelSp = 9.5f, gapDp = 4, radiusDp = 12, name = "Pequeño"),
        CellSizeSpec(heightDp = 54, dayNumberSp = 15.5f, labelSp = 10f, gapDp = 5, radiusDp = 14, name = "Mediano"),
        CellSizeSpec(heightDp = 60, dayNumberSp = 16.5f, labelSp = 10.5f, gapDp = 5, radiusDp = 16, name = "Grande"),
        CellSizeSpec(heightDp = 68, dayNumberSp = 17.5f, labelSp = 11f, gapDp = 6, radiusDp = 18, name = "Muy grande"),
    )

    private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val TIME_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    fun pad2(n: Int): String = n.toString().padStart(2, '0')

    fun todayStr(): String = LocalDate.now().toString()

    fun isValidDate(s: String?): Boolean {
        if (s == null || !DATE_REGEX.matches(s)) return false
        return runCatching { LocalDate.parse(s) }.isSuccess
    }

    fun isValidTime(s: String?): Boolean = s != null && TIME_REGEX.matches(s)

    fun dnum(ds: String): Long = LocalDate.parse(ds).toEpochDay()

    fun dstr(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).toString()

    /** m is 0-indexed (0..11). */
    fun ymKey(y: Int, m: Int): String = "$y-${pad2(m + 1)}"

    /** m is 0-indexed (0..11). */
    fun daysIn(y: Int, m: Int): Int = YearMonth.of(y, m + 1).lengthOfMonth()

    /** Returns 0 = Monday .. 6 = Sunday. */
    fun weekdayMon(ds: String): Int = LocalDate.parse(ds).dayOfWeek.value - 1

    /** m is 0-indexed (0..11). */
    fun addMonths(y: Int, m: Int, delta: Int): YearMonthView {
        val total = y * 12 + m + delta
        val newY = floor(total / 12.0).toInt()
        val newM = ((total % 12) + 12) % 12
        return YearMonthView(newY, newM)
    }

    fun toMinutes(time: String): Int {
        val parts = time.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }

    fun shiftHours(startTime: String, endTime: String): Double {
        var diff = toMinutes(endTime) - toMinutes(startTime)
        if (diff <= 0) diff += 1440
        return diff / 60.0
    }

    fun shiftHours(shift: Shift): Double = shiftHours(shift.startTime, shift.endTime)

    fun shiftHours(cfg: CycleConfig): Double = shiftHours(cfg.startTime, cfg.endTime)

    fun crossesMidnight(startTime: String, endTime: String): Boolean =
        toMinutes(endTime) <= toMinutes(startTime)

    fun crossesMidnight(shift: Shift): Boolean = crossesMidnight(shift.startTime, shift.endTime)

    fun crossesMidnight(cfg: CycleConfig): Boolean = crossesMidnight(cfg.startTime, cfg.endTime)

    fun fmtH(hours: Double): String {
        val totalMinutes = (hours * 60.0).roundToInt()
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return if (m != 0) "${h}h${pad2(m)}" else "${h}h"
    }

    fun tShort(time: String): String =
        if (time.endsWith(":00")) time.substring(0, 2) else time

    fun fmtLong(ds: String): String {
        val date = LocalDate.parse(ds)
        val wd = WD_LONG[date.dayOfWeek.value - 1]
        val month = MONTHS[date.monthValue - 1].lowercase()
        return "$wd ${date.dayOfMonth} de $month de ${date.year}"
    }

    fun fmtShort(ds: String): String {
        val p = ds.split("-")
        if (p.size != 3) return ds
        return "${p[2]}/${p[1]}/${p[0]}"
    }

    fun patternName(work: Int, rest: Int): String = "${work}x${rest}"

    fun patternName(cfg: CycleConfig): String = patternName(cfg.work, cfg.rest)

    fun detectPreset(work: Int, rest: Int): PresetKey {
        for ((key, pair) in PRESETS) {
            if (pair.first == work && pair.second == rest) return key
        }
        return PresetKey.CUSTOM
    }

    fun defaultConfig(start: String): CycleConfig = CycleConfig(
        start = start,
        preset = PresetKey.P4X4,
        work = 4,
        rest = 4,
        startTime = "08:00",
        endTime = "20:00",
        shiftType = com.example.model.ShiftType.DIA,
        enabled = true,
    )
}
