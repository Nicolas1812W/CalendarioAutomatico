package com.example.domain

import com.example.model.AppState
import com.example.model.CycleConfig
import com.example.model.DayFlow
import com.example.model.DayInfo
import com.example.model.DayKind
import com.example.model.ExtraBehavior
import com.example.model.FlowMsg
import com.example.model.FlowTone
import com.example.model.ScheduleMode
import com.example.model.Shift
import com.example.model.ShiftStats
import com.example.model.ShiftType
import com.example.model.YearStatsResult

data class CfgRef(
    val cfg: CycleConfig,
    val indep: Boolean,
    val ym: String,
)

private data class Mark(val n: Long, val ym: String)

/**
 * Pure shift calculation engine matching lib/engine.ts.
 * Computes day status, overnight flows, cycle anchors, cycle-shifting extra rest days, and stats.
 */
class ShiftEngine(val state: AppState) {
    private val shiftList: List<Mark> = state.extras.entries
        .asSequence()
        .filter { it.value.behavior == ExtraBehavior.SHIFT }
        .map { Mark(DateUtils.dnum(it.key), it.key.substring(0, 7)) }
        .sortedBy { it.n }
        .toList()

    private val anchorList: List<Mark> = state.anchors.keys
        .asSequence()
        .map { Mark(DateUtils.dnum(it), it.substring(0, 7)) }
        .sortedBy { it.n }
        .toList()

    private val memo = HashMap<String, DayInfo>(128)

    fun cfgFor(ds: String): CfgRef {
        val ym = ds.substring(0, 7)
        val monthCfg = if (state.mode == ScheduleMode.INDEPENDENT) state.months[ym] else null
        return if (monthCfg != null) {
            CfgRef(cfg = monthCfg, indep = true, ym = ym)
        } else {
            CfgRef(cfg = state.global, indep = false, ym = ym)
        }
    }

    private fun applies(mark: Mark, cfgRef: CfgRef): Boolean {
        if (cfgRef.indep) return mark.ym == cfgRef.ym
        return !(state.mode == ScheduleMode.INDEPENDENT && state.months.containsKey(mark.ym))
    }

    fun info(ds: String): DayInfo = memo.getOrPut(ds) { compute(ds) }

    private fun compute(ds: String): DayInfo {
        val cfgRef = cfgFor(ds)
        val cfg = cfgRef.cfg
        val n = DateUtils.dnum(ds)
        val base = DayInfo(
            ds = ds,
            kind = DayKind.NONE,
            cfg = cfg,
            indep = cfgRef.indep,
        )

        val ot = state.overtime[ds]
        if (ot != null) {
            return base.copy(
                kind = DayKind.OT,
                ot = ot,
                hours = DateUtils.shiftHours(ot.startTime, ot.endTime),
            )
        }

        val extra = state.extras[ds]
        if (extra != null) {
            return base.copy(kind = DayKind.EXTRA, extra = extra)
        }

        if (cfgRef.indep && !cfg.enabled) {
            return base.copy(kind = DayKind.OFF)
        }

        val st0 = DateUtils.dnum(cfg.start)
        if (n < st0) return base

        var st = st0
        for (a in anchorList) {
            if (a.n > n) break
            if (a.n < st0 || !applies(a, cfgRef)) continue
            st = a.n
        }
        val isAnchor = n == st

        var sh = 0L
        for (x in shiftList) {
            if (x.n >= n) break
            if (x.n < st || !applies(x, cfgRef)) continue
            sh++
        }

        val cycleLen = (cfg.work + cfg.rest).coerceAtLeast(1)
        val pos = (((n - st - sh) % cycleLen) + cycleLen) % cycleLen
        return if (pos < cfg.work) {
            val ed = state.dayEdits[ds]
            val shift = Shift(
                startTime = ed?.startTime ?: cfg.startTime,
                endTime = ed?.endTime ?: cfg.endTime,
                shiftType = ed?.shiftType ?: cfg.shiftType,
            )
            base.copy(
                kind = DayKind.WORK,
                anchor = isAnchor,
                shift = shift,
                edited = ed != null,
                hours = DateUtils.shiftHours(shift),
            )
        } else {
            base.copy(kind = DayKind.REST, anchor = isAnchor)
        }
    }

    /** What this day would be without extra rest or overtime override. */
    fun natural(ds: String): DayInfo {
        val nextState = state.copy(
            extras = state.extras - ds,
            overtime = state.overtime - ds,
        )
        return ShiftEngine(nextState).info(ds)
    }

    fun flow(ds: String): DayFlow {
        val currentInfo = info(ds)
        val prevInfo = info(DateUtils.dstr(DateUtils.dnum(ds) - 1))
        val prevShift = shiftOf(prevInfo)
        val curShift = shiftOf(currentInfo)
        val exitTime = if (prevShift != null && DateUtils.crossesMidnight(prevShift)) prevShift.endTime else null
        return DayFlow(
            info = currentInfo,
            exit = exitTime,
            cur = curShift,
            firstEntry = curShift != null && prevShift == null,
        )
    }

    fun isStartDay(ds: String): Boolean =
        ds == cfgFor(ds).cfg.start || state.anchors.containsKey(ds)

    fun statsRange(startEpoch: Long, endEpoch: Long): ShiftStats {
        var work = 0
        var hours = 0.0
        var rest = 0
        var extra = 0
        var ot = 0
        var n = startEpoch
        while (n <= endEpoch) {
            val i = info(DateUtils.dstr(n))
            when (i.kind) {
                DayKind.WORK -> {
                    work++
                    hours += i.hours
                }
                DayKind.OT -> {
                    ot++
                    hours += i.hours
                }
                DayKind.REST -> rest++
                DayKind.EXTRA -> extra++
                DayKind.OFF, DayKind.NONE -> Unit
            }
            n++
        }
        return ShiftStats(work = work, hours = hours, rest = rest, extra = extra, ot = ot)
    }

    /** m is 0-indexed (0..11). */
    fun monthStats(y: Int, m: Int): ShiftStats {
        val start = DateUtils.dnum("${DateUtils.ymKey(y, m)}-01")
        return statsRange(start, start + DateUtils.daysIn(y, m) - 1)
    }

    fun yearStats(y: Int): YearStatsResult {
        val months = ArrayList<ShiftStats>(12)
        var totalWork = 0
        var totalHours = 0.0
        var totalRest = 0
        var totalExtra = 0
        var totalOt = 0
        for (m in 0 until 12) {
            val ms = monthStats(y, m)
            months.add(ms)
            totalWork += ms.work
            totalHours += ms.hours
            totalRest += ms.rest
            totalExtra += ms.extra
            totalOt += ms.ot
        }
        return YearStatsResult(
            months = months,
            total = ShiftStats(totalWork, totalHours, totalRest, totalExtra, totalOt),
        )
    }

    fun firstWorkDay(y: Int, m: Int): String? {
        val days = DateUtils.daysIn(y, m)
        val prefix = DateUtils.ymKey(y, m)
        for (d in 1..days) {
            val ds = "$prefix-${DateUtils.pad2(d)}"
            if (info(ds).kind == DayKind.WORK) return ds
        }
        return null
    }

    fun nextEntry(ds: String): String {
        val tn = DateUtils.dnum(ds)
        for (k in 1..120) {
            val d = DateUtils.dstr(tn + k)
            val cs = shiftOf(info(d))
            if (cs != null) {
                val whenStr = if (k == 1) {
                    "mañana"
                } else {
                    val wdShort = DateUtils.WD_LONG[DateUtils.weekdayMon(d)].take(3).lowercase()
                    val dayNum = d.substring(8, 10).toInt()
                    val monShort = DateUtils.MONTHS_SHORT[d.substring(5, 7).toInt() - 1].lowercase()
                    "$wdShort $dayNum $monShort"
                }
                val suffix = if (k > 1) " (en $k días)" else ""
                return "Próximo ingreso: $whenStr a las ${cs.startTime}$suffix"
            }
        }
        return ""
    }

    fun buildSummaryText(): String {
        val y = state.view.y
        val m = state.view.m
        val ys = yearStats(y)
        val ms = ys.months[m]
        val ym = DateUtils.ymKey(y, m)
        val cfg = cfgFor("$ym-01").cfg
        val lines = mutableListOf<String>()

        lines.add("📅 Turnos — ${DateUtils.MONTHS[m]} $y")
        lines.add(
            "Pauta ${DateUtils.patternName(cfg)} · " +
                "${if (cfg.shiftType == ShiftType.NOCHE) "Noche" else "Día"} " +
                "${cfg.startTime}–${cfg.endTime} (${DateUtils.fmtH(DateUtils.shiftHours(cfg))})",
        )
        lines.add("Inicio: ${DateUtils.fmtShort(cfg.start)}")
        lines.add("")
        lines.add(
            "▸ ${DateUtils.MONTHS[m]}: ${ms.work} días de trabajo · ${DateUtils.fmtH(ms.hours)} · " +
                "${ms.rest} libres · ${ms.extra} adicionales · ${ms.ot} turnos extra",
        )
        lines.add(
            "▸ Año $y: ${ys.total.work} días de trabajo · ${DateUtils.fmtH(ys.total.hours)} · " +
                "${ys.total.rest} libres · ${ys.total.extra} adicionales · ${ys.total.ot} turnos extra",
        )

        val workDays = mutableListOf<Int>()
        for (d in 1..DateUtils.daysIn(y, m)) {
            if (info("$ym-${DateUtils.pad2(d)}").kind == DayKind.WORK) workDays.add(d)
        }
        if (workDays.isNotEmpty()) {
            lines.add("")
            lines.add("Trabajo: ${workDays.joinToString(", ")}")
        }

        val specialKeys = (state.extras.keys + state.overtime.keys)
            .filter { it.startsWith(ym) }
            .distinct()
            .sorted()
        if (specialKeys.isNotEmpty()) {
            lines.add("")
            lines.add("Días especiales:")
            specialKeys.forEach { k ->
                val ex = state.extras[k]
                val ot = state.overtime[k]
                val note = (ex?.note ?: ot?.note).orEmpty()
                val desc = if (ex != null) {
                    ex.type.label
                } else {
                    "Turno extra ${ot!!.startTime}–${ot.endTime}"
                }
                val notePart = if (note.isNotBlank()) " ($note)" else ""
                lines.add("• ${DateUtils.fmtShort(k)} — $desc$notePart")
            }
        }
        return lines.joinToString("\n")
    }

    companion object {
        fun shiftOf(info: DayInfo): Shift? = when (info.kind) {
            DayKind.WORK -> info.shift
            DayKind.OT -> info.ot?.toShift()
            else -> null
        }

        fun flowMsg(flow: DayFlow): FlowMsg? {
            val cs = flow.cur
            val night = cs != null && DateUtils.crossesMidnight(cs)
            if (flow.exit != null && cs != null) {
                return FlowMsg(
                    icon = "⇄",
                    tone = FlowTone.WORK,
                    title = "Sales a las ${flow.exit} y vuelves a ingresar a las ${cs.startTime}",
                    subtitle = "Mismo día de salida e ingreso" +
                        if (night) " · sales a las ${cs.endTime} del día siguiente" else "",
                )
            }
            if (flow.exit != null) {
                return FlowMsg(
                    icon = "↗",
                    tone = FlowTone.REST,
                    title = "Sales a las ${flow.exit} y luego descansas",
                    subtitle = "Día de salida del turno de noche y descanso",
                )
            }
            if (cs != null && flow.firstEntry) {
                return if (night) {
                    FlowMsg(
                        icon = "☾",
                        tone = FlowTone.WORK,
                        title = "Descansas de día e ingresas a las ${cs.startTime}",
                        subtitle = "Mismo día de descanso e ingreso · sales a las ${cs.endTime} del día siguiente",
                    )
                } else {
                    FlowMsg(
                        icon = "→",
                        tone = FlowTone.WORK,
                        title = "Ingresas a las ${cs.startTime}",
                        subtitle = "Primer día del bloque de trabajo · sales a las ${cs.endTime}",
                    )
                }
            }
            if (cs != null) {
                return FlowMsg(
                    icon = if (night) "☾" else "•",
                    tone = FlowTone.WORK,
                    title = "Trabajas de ${cs.startTime} a ${cs.endTime}",
                    subtitle = if (night) "Sales al día siguiente" else "Jornada de ${DateUtils.fmtH(DateUtils.shiftHours(cs))}",
                )
            }
            if (flow.info.kind == DayKind.REST || flow.info.kind == DayKind.EXTRA) {
                return FlowMsg(
                    icon = "✓",
                    tone = FlowTone.REST,
                    title = "Día libre completo",
                    subtitle = "No ingresas a trabajar",
                )
            }
            return null
        }
    }
}
