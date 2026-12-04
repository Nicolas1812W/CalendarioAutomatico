package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.ShiftEngine
import com.example.model.AppState
import com.example.model.CellSizeSpec
import com.example.model.DayInfo
import com.example.model.DayKind
import com.example.model.ExtraBehavior
import com.example.model.FlowTone
import com.example.model.ScheduleMode
import com.example.model.ShiftType
import com.example.model.StatScope
import com.example.ui.theme.DerivedShiftStyle
import com.example.ui.theme.LocalShiftPalette
import com.example.ui.theme.LocalTurnosColors
import com.example.ui.theme.RobotoFlexFontFamily

const val PAGER_BASE_YEAR = 1970
const val PAGER_PAGE_COUNT = 2400 // 200 years (1970..2169)

fun yearMonthToPage(y: Int, m: Int): Int =
    ((y - PAGER_BASE_YEAR) * 12 + m).coerceIn(0, PAGER_PAGE_COUNT - 1)

fun pageToYearMonth(page: Int): Pair<Int, Int> {
    val y = PAGER_BASE_YEAR + (page / 12)
    val m = page % 12
    return y to m
}

@Composable
fun TurnosHeader(
    state: AppState,
    showSaved: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onOpenPicker: () -> Unit,
    onSelectMonth: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val context = LocalContext.current
    val y = state.view.y
    val m = state.view.m

    val markedMonths = remember(state.extras, state.overtime, y) {
        val prefix = "$y-"
        buildSet {
            (state.extras.keys + state.overtime.keys).forEach { k ->
                if (k.startsWith(prefix)) {
                    k.substring(5, 7).toIntOrNull()?.let { add(it - 1) }
                }
            }
        }
    }

    val monthCfg = if (state.mode == ScheduleMode.INDEPENDENT) state.months[DateUtils.ymKey(y, m)] else null
    val listState = rememberLazyListState()
    LaunchedEffect(m) {
        val target = (m - 2).coerceAtLeast(0)
        listState.animateScrollToItem(target)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(tc.bg.copy(alpha = 0.94f))
            .padding(top = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .padding(start = 18.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenPicker)
                    .padding(vertical = 4.dp, horizontal = 2.dp)
                    .testTag("header_month_picker_button"),
            ) {
                AnimatedContent(
                    targetState = DateUtils.MONTHS[m],
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "monthTitle",
                ) { monthName ->
                    Text(
                        text = monthName,
                        style = MaterialTheme.typography.displaySmall,
                        color = tc.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val indepSuffix = when {
                        monthCfg == null -> ""
                        monthCfg.enabled -> " · independiente ${DateUtils.patternName(monthCfg)}"
                        else -> " · sin turnos"
                    }
                    Text(
                        text = "$y$indepSuffix",
                        fontFamily = RobotoFlexFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = tc.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_pick_month_year),
                        tint = tc.muted,
                        modifier = Modifier.size(18.dp),
                    )
                    AnimatedVisibility(visible = showSaved, enter = fadeIn(), exit = fadeOut()) {
                        Text(
                            text = stringResource(R.string.saved_indicator),
                            fontFamily = RobotoFlexFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.rest.foreground,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    HapticUtil.buzz(context, state.haptics, 5)
                    onPrev()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("prev_month_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_prev_month),
                    tint = tc.text,
                )
            }

            IconButton(
                onClick = {
                    HapticUtil.buzz(context, state.haptics, 5)
                    onNext()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("next_month_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_month),
                    tint = tc.text,
                )
            }

            Box(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, tc.border, RoundedCornerShape(20.dp))
                    .clickable {
                        HapticUtil.buzz(context, state.haptics, 6)
                        onToday()
                    }
                    .padding(horizontal = 16.dp)
                    .testTag("today_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.action_today),
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tc.text,
                )
            }
        }

        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            itemsIndexed(DateUtils.MONTHS_SHORT) { index, label ->
                val active = index == m
                val chipBg by animateColorAsState(
                    targetValue = if (active) tc.accent else Color.Transparent,
                    label = "mchipBg",
                )
                val chipFg by animateColorAsState(
                    targetValue = if (active) tc.onAccent else tc.muted,
                    label = "mchipFg",
                )
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .widthIn(min = 52.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(chipBg)
                        .clickable {
                            HapticUtil.buzz(context, state.haptics, 5)
                            onSelectMonth(index)
                        }
                        .padding(horizontal = 13.dp)
                        .testTag("month_chip_$index"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        fontFamily = RobotoFlexFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = chipFg,
                    )
                    if (markedMonths.contains(index)) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(if (active) tc.onAccent else palette.rest.legendDot),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TodayFlowCard(
    engine: ShiftEngine,
    today: String,
    onOpenDay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current

    val flow = remember(engine, today) { engine.flow(today) }
    val rawMsg = remember(flow) { ShiftEngine.flowMsg(flow) }
    val nextText = remember(engine, flow, today) {
        if (flow.cur != null) "" else engine.nextEntry(today)
    }
    val msg = rawMsg ?: if (nextText.isNotEmpty()) {
        com.example.model.FlowMsg("→", FlowTone.WORK, "Sin turno hoy", "")
    } else {
        null
    }
    if (msg == null) return

    val badgeStyle = if (msg.tone == FlowTone.WORK) palette.work else palette.rest

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(tc.surface2)
            .clickable { onOpenDay(today) }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("today_flow_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeStyle.background),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = msg.icon,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = badgeStyle.foreground,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Hoy · ${msg.title}",
                fontFamily = RobotoFlexFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = tc.text,
            )
            val sub = nextText.ifEmpty { msg.subtitle }
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 12.5.sp,
                    color = tc.muted,
                )
            }
        }
    }
}

@Composable
fun MonthPagerCalendar(
    pagerState: PagerState,
    engine: ShiftEngine,
    today: String,
    sizeSpec: CellSizeSpec,
    onDayClick: (String) -> Unit,
    onPinchDelta: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tc = LocalTurnosColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    var cumulativeZoom = 1f
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.count { it.pressed }
                        if (pressed == 0) break
                        if (pressed == 2) {
                            val zoomChange = event.calculateZoom()
                            if (zoomChange != 1f) {
                                cumulativeZoom *= zoomChange
                                event.changes.forEach { it.consume() }
                                if (cumulativeZoom > 1.18f) {
                                    onPinchDelta(1)
                                    cumulativeZoom = 1f
                                } else if (cumulativeZoom < 0.85f) {
                                    onPinchDelta(-1)
                                    cumulativeZoom = 1f
                                }
                            }
                        }
                    }
                }
            },
    ) {
        // Weekday Header (L M X J V S D)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(sizeSpec.gapDp.dp),
        ) {
            DateUtils.WD_SHORT.forEachIndexed { idx, wd ->
                Text(
                    text = wd,
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = if (idx > 4) tc.muted.copy(alpha = 0.7f) else tc.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("month_pager"),
        ) { page ->
            val (py, pm) = pageToYearMonth(page)
            MonthGrid(
                engine = engine,
                year = py,
                month = pm,
                today = today,
                sizeSpec = sizeSpec,
                onDayClick = onDayClick,
            )
        }
    }
}

@Composable
private fun MonthGrid(
    engine: ShiftEngine,
    year: Int,
    month: Int,
    today: String,
    sizeSpec: CellSizeSpec,
    onDayClick: (String) -> Unit,
) {
    val ym = DateUtils.ymKey(year, month)
    val firstStr = "$ym-01"
    val lead = DateUtils.weekdayMon(firstStr)
    val totalDays = DateUtils.daysIn(year, month)
    val firstEpoch = DateUtils.dnum(firstStr)
    val gap = sizeSpec.gapDp.dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (row in 0 until 6) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
                for (col in 0 until 7) {
                    val i = row * 7 + col
                    val epoch = firstEpoch - lead + i
                    val ds = DateUtils.dstr(epoch)
                    val inMonth = i >= lead && i < lead + totalDays
                    if (!inMonth) {
                        OutOfMonthCell(
                            dayNum = ds.substring(8, 10).toInt(),
                            sizeSpec = sizeSpec,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        val info = engine.info(ds)
                        CalendarDayCell(
                            info = info,
                            engine = engine,
                            isToday = ds == today,
                            dayNum = i - lead + 1,
                            sizeSpec = sizeSpec,
                            onClick = { onDayClick(ds) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutOfMonthCell(
    dayNum: Int,
    sizeSpec: CellSizeSpec,
    modifier: Modifier = Modifier,
) {
    val tc = LocalTurnosColors.current
    Box(
        modifier = modifier
            .height(sizeSpec.heightDp.dp)
            .alpha(0.32f),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = dayNum.toString(),
            fontFamily = RobotoFlexFontFamily,
            fontSize = sizeSpec.dayNumberSp.sp,
            fontWeight = FontWeight.SemiBold,
            color = tc.muted,
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
fun CalendarDayCell(
    info: DayInfo,
    engine: ShiftEngine,
    isToday: Boolean,
    dayNum: Int,
    sizeSpec: CellSizeSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val flow = remember(engine, info.ds) { engine.flow(info.ds) }

    val (style: DerivedShiftStyle?, label: String, hasEditMark: Boolean, hasNoteDot: Boolean, hasShiftMark: Boolean, alphaVal: Float, a11y: String) =
        when (info.kind) {
            DayKind.WORK -> {
                val s = info.shift!!
                val night = s.shiftType == ShiftType.NOCHE
                val entry = flow.firstEntry && DateUtils.crossesMidnight(s)
                val lbl = if (entry) {
                    "Entra ${DateUtils.tShort(s.startTime)}"
                } else {
                    (if (night) "☾ " else "") + DateUtils.fmtH(info.hours)
                }
                val st = if (night) palette.night else palette.work
                CellRenderData(
                    style = st,
                    label = lbl,
                    hasEditMark = info.edited,
                    hasNoteDot = false,
                    hasShiftMark = false,
                    alpha = 1f,
                    a11y = "${DateUtils.fmtLong(info.ds)}, ${if (night) "turno noche" else "turno día"} ${s.startTime} a ${s.endTime}",
                )
            }
            DayKind.REST -> {
                val lbl = if (flow.exit != null) "Sale ${DateUtils.tShort(flow.exit)}" else "Libre"
                CellRenderData(
                    style = palette.rest,
                    label = lbl,
                    hasEditMark = false,
                    hasNoteDot = false,
                    hasShiftMark = false,
                    alpha = 1f,
                    a11y = "${DateUtils.fmtLong(info.ds)}, ${if (flow.exit != null) "sales a las ${flow.exit} y descansas" else "día libre"}",
                )
            }
            DayKind.EXTRA -> {
                val ex = info.extra!!
                CellRenderData(
                    style = palette.extra,
                    label = ex.type.shortLabel,
                    hasEditMark = false,
                    hasNoteDot = ex.note.isNotBlank(),
                    hasShiftMark = ex.behavior == ExtraBehavior.SHIFT,
                    alpha = 1f,
                    a11y = "${DateUtils.fmtLong(info.ds)}, descanso adicional: ${ex.type.label}",
                )
            }
            DayKind.OT -> {
                val ot = info.ot!!
                val lbl = (if (ot.shiftType == ShiftType.NOCHE) "☾ " else "") + "+" + DateUtils.fmtH(info.hours)
                CellRenderData(
                    style = palette.ot,
                    label = lbl,
                    hasEditMark = false,
                    hasNoteDot = ot.note.isNotBlank(),
                    hasShiftMark = false,
                    alpha = 1f,
                    a11y = "${DateUtils.fmtLong(info.ds)}, turno extra ${ot.startTime} a ${ot.endTime}",
                )
            }
            DayKind.OFF -> CellRenderData(
                style = null,
                label = "",
                hasEditMark = false,
                hasNoteDot = false,
                hasShiftMark = false,
                alpha = 0.38f,
                a11y = "${DateUtils.fmtLong(info.ds)}, mes desactivado",
            )
            DayKind.NONE -> CellRenderData(
                style = null,
                label = "",
                hasEditMark = false,
                hasNoteDot = false,
                hasShiftMark = false,
                alpha = 1f,
                a11y = DateUtils.fmtLong(info.ds),
            )
        }

    val shape = RoundedCornerShape(sizeSpec.radiusDp.dp)
    val fgColor = style?.foreground ?: tc.muted
    val bgModifier = when {
        style?.brush != null -> Modifier.background(style.brush, shape)
        style != null -> Modifier.background(style.background, shape)
        info.kind == DayKind.OFF -> Modifier.background(tc.surface2, shape)
        else -> Modifier
    }

    val glowModifier = if (style?.neonGlow != null) {
        val glow = style.neonGlow
        val radiusPx = sizeSpec.radiusDp.dp
        Modifier.drawBehind {
            drawRoundRect(
                color = glow,
                cornerRadius = CornerRadius(radiusPx.toPx(), radiusPx.toPx()),
                style = Stroke(width = 3.dp.toPx()),
            )
        }
    } else {
        Modifier
    }

    val borderModifier = when {
        isToday -> Modifier.border(2.dp, tc.todayRing, shape)
        style != null && style.hasBorder && style.borderWidthDp > 0f ->
            Modifier.border(style.borderWidthDp.dp, style.border, shape)
        else -> Modifier
    }

    Box(
        modifier = modifier
            .height(sizeSpec.heightDp.dp)
            .alpha(alphaVal)
            .then(glowModifier)
            .clip(shape)
            .then(bgModifier)
            .then(borderModifier)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = a11y + if (isToday) ", hoy" else ""
            }
            .testTag("day_cell_${info.ds}"),
    ) {
        // Top-left triangle marker for cycle start / anchor
        if (info.anchor) {
            Canvas(modifier = Modifier.size(11.dp).align(Alignment.TopStart)) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path, color = fgColor.copy(alpha = 0.85f))
            }
        }

        // Top-right dot for single-day edited schedule
        if (hasEditMark) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 5.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(fgColor),
            )
        }

        // Top-right shift arrow for cycle-shifting extra rest
        if (hasShiftMark) {
            Text(
                text = "↻",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = fgColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 3.dp),
            )
        }

        // Bottom-right dot for notes
        if (hasNoteDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 4.dp, end = 5.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(fgColor.copy(alpha = 0.8f)),
            )
        }

        // Centered Day Number & Compact Label
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = dayNum.toString(),
                fontFamily = RobotoFlexFontFamily,
                fontSize = sizeSpec.dayNumberSp.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = sizeSpec.dayNumberSp.sp,
                color = fgColor,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
            if (label.isNotEmpty()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    text = label,
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = sizeSpec.labelSp.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = (sizeSpec.labelSp + 1f).sp,
                    color = fgColor.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

private data class CellRenderData(
    val style: DerivedShiftStyle?,
    val label: String,
    val hasEditMark: Boolean,
    val hasNoteDot: Boolean,
    val hasShiftMark: Boolean,
    val alpha: Float,
    val a11y: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftLegend(modifier: Modifier = Modifier) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val items = listOf(
        palette.work.legendDot to "Día",
        palette.night.legendDot to "Noche",
        palette.rest.legendDot to "Libre",
        palette.extra.legendDot to "Adicional",
        palette.ot.legendDot to "Extra",
    )
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { (dotColor, label) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ColorDotSquare(color = dotColor)
                Text(
                    text = label,
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 12.sp,
                    color = tc.muted,
                )
            }
        }
    }
}

@Composable
fun StatsCard(
    state: AppState,
    engine: ShiftEngine,
    onScopeChange: (StatScope) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val y = state.view.y
    val m = state.view.m
    val isYear = state.statScope == StatScope.YEAR
    val stats = remember(engine, y, m, isYear) {
        if (isYear) engine.yearStats(y).total else engine.monthStats(y, m)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(tc.surface2)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (isYear) "Año $y" else "${DateUtils.MONTHS[m]} $y",
                fontFamily = RobotoFlexFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = tc.text,
            )
            SlidingSegmentedControl(
                options = listOf(
                    SegmentOption(StatScope.MONTH, "Mes"),
                    SegmentOption(StatScope.YEAR, "Año"),
                ),
                selected = state.statScope,
                onSelect = onScopeChange,
                hapticsEnabled = state.haptics,
                small = true,
                modifier = Modifier.width(128.dp),
                testTagPrefix = "stats_scope",
            )
        }

        Spacer(Modifier.height(12.dp))

        val cols = listOf(
            Triple(palette.work.foreground, stats.work.toString(), "Trabajo"),
            Triple(tc.text, DateUtils.fmtH(stats.hours), "Horas"),
            Triple(palette.rest.foreground, stats.rest.toString(), "Libres"),
            Triple(palette.extra.foreground, stats.extra.toString(), "Adicion."),
            Triple(palette.ot.foreground, stats.ot.toString(), "Extra"),
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            cols.forEach { (color, value, label) ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = value,
                        fontFamily = RobotoFlexFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = color,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                    )
                    Text(
                        text = label,
                        fontFamily = RobotoFlexFontFamily,
                        fontSize = 11.5.sp,
                        color = tc.muted,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun PatternFooter(
    state: AppState,
    engine: ShiftEngine,
    today: String,
    modifier: Modifier = Modifier,
) {
    val tc = LocalTurnosColors.current
    val cfg = remember(engine, today) { engine.cfgFor(today).cfg }
    Text(
        text = "Pauta ${DateUtils.patternName(cfg)} desde ${DateUtils.fmtShort(cfg.start)} · ${DateUtils.MONTHS[state.view.m]} ${state.view.y}",
        fontFamily = RobotoFlexFontFamily,
        fontSize = 12.sp,
        color = tc.muted,
        textAlign = TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp),
    )
}
