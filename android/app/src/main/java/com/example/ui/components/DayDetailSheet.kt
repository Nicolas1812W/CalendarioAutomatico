package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.ShiftEngine
import com.example.model.AppState
import com.example.model.DayInfo
import com.example.model.DayKind
import com.example.model.ExtraBehavior
import com.example.model.ExtraType
import com.example.model.FlowTone
import com.example.model.ShiftType
import com.example.ui.theme.LocalShiftPalette
import com.example.ui.theme.LocalTurnosColors
import com.example.ui.theme.RobotoFlexFontFamily

enum class DaySheetMode { NORMAL, REST, OT }

@Composable
fun DayDetailSheetContent(
    state: AppState,
    engine: ShiftEngine,
    ds: String,
    onToggleStart: (String) -> Unit,
    onSetMode: (String, DaySheetMode) -> Unit,
    onEditDayShift: (ds: String, startTime: String?, endTime: String?, shiftType: ShiftType?) -> Unit,
    onRestoreDayShift: (String) -> Unit,
    onUpdateExtraType: (String, ExtraType) -> Unit,
    onUpdateExtraBehavior: (String, ExtraBehavior) -> Unit,
    onUpdateOvertimeShift: (ds: String, startTime: String, endTime: String, shiftType: ShiftType) -> Unit,
    onUpdateNote: (String, String) -> Unit,
    onClose: () -> Unit,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val context = LocalContext.current

    val ex = state.extras[ds]
    val ot = state.overtime[ds]
    val mode = when {
        ex != null -> DaySheetMode.REST
        ot != null -> DaySheetMode.OT
        else -> DaySheetMode.NORMAL
    }
    val info = remember(engine, ds) { engine.info(ds) }
    val natural = remember(engine, ds, ex, ot) { if (ex != null || ot != null) engine.natural(ds) else null }
    val isStart = remember(engine, ds) { engine.isStartDay(ds) }
    val isAnchor = state.anchors.containsKey(ds)
    val cfg = remember(engine, ds) { engine.cfgFor(ds).cfg }
    val flowMsg = remember(engine, ds) { ShiftEngine.flowMsg(engine.flow(ds)) }

    var showDayStartTime by remember { mutableStateOf(false) }
    var showDayEndTime by remember { mutableStateOf(false) }
    var showOtStartTime by remember { mutableStateOf(false) }
    var showOtEndTime by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
    ) {
        // Status pill & natural comparison
        DayStatusPill(info = info)
        if (natural != null) {
            val natLabel = when (natural.kind) {
                DayKind.WORK -> "trabajo (${DateUtils.fmtH(natural.hours)})"
                DayKind.REST -> "libre"
                else -> "sin turno"
            }
            Text(
                text = "Según el ciclo sería: $natLabel",
                fontFamily = RobotoFlexFontFamily,
                fontSize = 13.sp,
                color = tc.muted,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        // Static flow card
        if (flowMsg != null) {
            Spacer(Modifier.height(12.dp))
            val badgeStyle = if (flowMsg.tone == FlowTone.WORK) palette.work else palette.rest
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tc.surface2)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        text = flowMsg.icon,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeStyle.foreground,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = flowMsg.title,
                        fontFamily = RobotoFlexFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tc.text,
                    )
                    Text(
                        text = flowMsg.subtitle,
                        fontFamily = RobotoFlexFontFamily,
                        fontSize = 12.5.sp,
                        color = tc.muted,
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Start / Restart cycle anchor card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .border(
                    width = 1.5.dp,
                    color = if (isStart) tc.accent else tc.surface3,
                    shape = RoundedCornerShape(18.dp),
                )
                .clickable {
                    HapticUtil.buzz(context, state.haptics, 12)
                    onToggleStart(ds)
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("day_anchor_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (isStart) tc.accent else tc.surface2),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isAnchor) Icons.AutoMirrored.Filled.Undo else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (isStart) tc.onAccent else tc.text,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isAnchor -> "Quitar reinicio de ciclo aquí"
                        isStart -> "Inicio principal del ciclo"
                        else -> "Iniciar turno aquí"
                    },
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tc.text,
                )
                Text(
                    text = when {
                        isAnchor -> "Los días siguientes volverán a la secuencia anterior"
                        isStart -> "El ciclo ${DateUtils.patternName(cfg)} comienza este día"
                        else -> "El ciclo ${DateUtils.patternName(cfg)} empezará este día y se reajustarán los siguientes"
                    },
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 12.5.sp,
                    color = tc.muted,
                )
            }
        }

        SectionLabel("Este día")
        SlidingSegmentedControl(
            options = listOf(
                SegmentOption(DaySheetMode.NORMAL, "Según ciclo"),
                SegmentOption(DaySheetMode.REST, "Descanso adic."),
                SegmentOption(DaySheetMode.OT, "Turno extra"),
            ),
            selected = mode,
            onSelect = { onSetMode(ds, it) },
            hapticsEnabled = state.haptics,
            modifier = Modifier.fillMaxWidth(),
            testTagPrefix = "day_mode",
        )

        AnimatedContent(targetState = mode, label = "dayModeBody") { curMode ->
            Column(modifier = Modifier.fillMaxWidth()) {
                when (curMode) {
                    DaySheetMode.NORMAL -> {
                        if (info.kind == DayKind.WORK && info.shift != null) {
                            val shift = info.shift
                            SectionLabel("Turno de este día" + if (info.edited) " · modificado" else "")
                            SlidingSegmentedControl(
                                options = listOf(
                                    SegmentOption(ShiftType.DIA, "Turno día"),
                                    SegmentOption(ShiftType.NOCHE, "☾ Turno noche"),
                                ),
                                selected = shift.shiftType,
                                onSelect = { onEditDayShift(ds, null, null, it) },
                                hapticsEnabled = state.haptics,
                                modifier = Modifier.fillMaxWidth(),
                                testTagPrefix = "day_shift_type",
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PickerFieldButton(
                                    label = "Hora de inicio",
                                    valueText = shift.startTime,
                                    onClick = { showDayStartTime = true },
                                    modifier = Modifier.weight(1f),
                                    testTag = "day_start_time",
                                )
                                PickerFieldButton(
                                    label = "Hora de término",
                                    valueText = shift.endTime,
                                    onClick = { showDayEndTime = true },
                                    modifier = Modifier.weight(1f),
                                    testTag = "day_end_time",
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = tc.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)) {
                                        append(DateUtils.fmtH(info.hours))
                                    }
                                    append(" este día")
                                    if (DateUtils.crossesMidnight(shift)) append(" · termina al día siguiente")
                                },
                                fontFamily = RobotoFlexFontFamily,
                                fontSize = 13.5.sp,
                                color = tc.muted,
                            )
                            Spacer(Modifier.height(10.dp))
                            if (info.edited) {
                                TurnosButton(
                                    text = "Volver al horario de la pauta (${cfg.startTime}–${cfg.endTime})",
                                    onClick = { onRestoreDayShift(ds) },
                                    variant = TurnosButtonVariant.SOFT,
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Undo,
                                            contentDescription = null,
                                            tint = tc.text,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "restore_day_shift_button",
                                )
                            } else {
                                Text(
                                    text = "Cambia solo este día; la pauta general no se modifica.",
                                    fontFamily = RobotoFlexFontFamily,
                                    fontSize = 13.sp,
                                    color = tc.muted,
                                )
                            }
                        }
                    }

                    DaySheetMode.REST -> if (ex != null) {
                        SectionLabel("Tipo de descanso")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExtraType.entries.chunked(2).forEach { rowTypes ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    rowTypes.forEach { t ->
                                        val active = ex.type == t
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 54.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (active) palette.extra.background else tc.surface2)
                                                .border(
                                                    width = 1.5.dp,
                                                    color = if (active) palette.extra.border else Color.Transparent,
                                                    shape = RoundedCornerShape(14.dp),
                                                )
                                                .clickable {
                                                    HapticUtil.buzz(context, state.haptics)
                                                    onUpdateExtraType(ds, t)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                                .testTag("extra_type_${t.name.lowercase()}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(text = t.emoji, fontSize = 18.sp)
                                            Text(
                                                text = t.label,
                                                fontFamily = RobotoFlexFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (active) palette.extra.foreground else tc.text,
                                                lineHeight = 16.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SectionLabel("Comportamiento del ciclo")
                        val behaviors = listOf(
                            Triple(
                                ExtraBehavior.REPLACE,
                                "Reemplazo puntual",
                                "El día pasa a descanso (0 h). La secuencia posterior no cambia.",
                            ),
                            Triple(
                                ExtraBehavior.SHIFT,
                                "Desplazamiento automático",
                                "Pausa el ciclo: los siguientes días de trabajo y descanso se recorren un día.",
                            ),
                        )
                        behaviors.forEach { (beh, title, desc) ->
                            val active = ex.behavior == beh
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (active) tc.surface else tc.surface2)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (active) tc.accent else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp),
                                    )
                                    .clickable {
                                        HapticUtil.buzz(context, state.haptics)
                                        onUpdateExtraBehavior(ds, beh)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("extra_beh_${beh.name.lowercase()}"),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                RadioButton(
                                    selected = active,
                                    onClick = {
                                        HapticUtil.buzz(context, state.haptics)
                                        onUpdateExtraBehavior(ds, beh)
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = tc.accent,
                                        unselectedColor = tc.muted,
                                    ),
                                )
                                Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
                                    Text(
                                        text = title,
                                        fontFamily = RobotoFlexFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tc.text,
                                    )
                                    Text(
                                        text = desc,
                                        fontFamily = RobotoFlexFontFamily,
                                        fontSize = 12.5.sp,
                                        color = tc.muted,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        NoteField(
                            label = "Nota o motivo (opcional)",
                            placeholder = "Ej.: trámite médico",
                            value = ex.note,
                            onValueChange = { onUpdateNote(ds, it) },
                        )
                    }

                    DaySheetMode.OT -> if (ot != null) {
                        SectionLabel("Tipo y horario del turno extra")
                        SlidingSegmentedControl(
                            options = listOf(
                                SegmentOption(ShiftType.DIA, "Turno día"),
                                SegmentOption(ShiftType.NOCHE, "☾ Turno noche"),
                            ),
                            selected = ot.shiftType,
                            onSelect = { onUpdateOvertimeShift(ds, ot.startTime, ot.endTime, it) },
                            hapticsEnabled = state.haptics,
                            modifier = Modifier.fillMaxWidth(),
                            testTagPrefix = "ot_shift_type",
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PickerFieldButton(
                                label = "Inicio",
                                valueText = ot.startTime,
                                onClick = { showOtStartTime = true },
                                modifier = Modifier.weight(1f),
                                testTag = "ot_start_time",
                            )
                            PickerFieldButton(
                                label = "Término",
                                valueText = ot.endTime,
                                onClick = { showOtEndTime = true },
                                modifier = Modifier.weight(1f),
                                testTag = "ot_end_time",
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = tc.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)) {
                                    append(DateUtils.fmtH(DateUtils.shiftHours(ot.startTime, ot.endTime)))
                                }
                                append(" extra")
                                if (DateUtils.crossesMidnight(ot.startTime, ot.endTime)) append(" · termina al día siguiente")
                                append(" · no altera el ciclo")
                            },
                            fontFamily = RobotoFlexFontFamily,
                            fontSize = 13.5.sp,
                            color = tc.muted,
                        )
                        Spacer(Modifier.height(10.dp))
                        NoteField(
                            label = "Nota (opcional)",
                            placeholder = "Ej.: reemplazo de compañero",
                            value = ot.note,
                            onValueChange = { onUpdateNote(ds, it) },
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "✓ Los cambios se guardan automáticamente",
                fontFamily = RobotoFlexFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.rest.foreground,
                modifier = Modifier.weight(1f).padding(end = 10.dp),
            )
            TurnosButton(
                text = stringResource(R.string.action_done),
                onClick = onClose,
                variant = TurnosButtonVariant.PRIMARY,
                testTag = "day_sheet_done_button",
            )
        }
    }

    if (showDayStartTime && info.shift != null) {
        TurnosTimePickerDialog(
            title = "Hora de inicio",
            initialTime = info.shift.startTime,
            onDismiss = { showDayStartTime = false },
            onConfirm = {
                showDayStartTime = false
                onEditDayShift(ds, it, null, null)
            },
        )
    }
    if (showDayEndTime && info.shift != null) {
        TurnosTimePickerDialog(
            title = "Hora de término",
            initialTime = info.shift.endTime,
            onDismiss = { showDayEndTime = false },
            onConfirm = {
                showDayEndTime = false
                onEditDayShift(ds, null, it, null)
            },
        )
    }
    if (showOtStartTime && ot != null) {
        TurnosTimePickerDialog(
            title = "Inicio turno extra",
            initialTime = ot.startTime,
            onDismiss = { showOtStartTime = false },
            onConfirm = {
                showOtStartTime = false
                onUpdateOvertimeShift(ds, it, ot.endTime, ot.shiftType)
            },
        )
    }
    if (showOtEndTime && ot != null) {
        TurnosTimePickerDialog(
            title = "Término turno extra",
            initialTime = ot.endTime,
            onDismiss = { showOtEndTime = false },
            onConfirm = {
                showOtEndTime = false
                onUpdateOvertimeShift(ds, ot.startTime, it, ot.shiftType)
            },
        )
    }
}

@Composable
private fun DayStatusPill(info: DayInfo) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val (bg, fg, text) = when (info.kind) {
        DayKind.WORK -> {
            val s = info.shift!!
            val night = s.shiftType == ShiftType.NOCHE
            val st = if (night) palette.night else palette.work
            Triple(
                st.background,
                st.foreground,
                "${if (night) "☾ Noche" else "Trabajo"} · ${s.startTime}–${s.endTime} · ${DateUtils.fmtH(info.hours)}",
            )
        }
        DayKind.REST -> Triple(
            palette.rest.background,
            palette.rest.foreground,
            "Libre según la pauta ${DateUtils.patternName(info.cfg)}",
        )
        DayKind.EXTRA -> {
            val t = info.extra!!.type
            Triple(palette.extra.background, palette.extra.foreground, "${t.emoji} ${t.label}")
        }
        DayKind.OT -> {
            val o = info.ot!!
            Triple(
                palette.ot.background,
                palette.ot.foreground,
                "Turno extra · ${o.startTime}–${o.endTime} · ${DateUtils.fmtH(info.hours)}",
            )
        }
        DayKind.OFF -> Triple(tc.surface2, tc.muted, "Mes sin turnos")
        DayKind.NONE -> Triple(tc.surface2, tc.muted, "Antes del inicio del ciclo")
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = fg,
        )
    }
}

@Composable
private fun NoteField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val tc = LocalTurnosColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = tc.muted,
        )
        OutlinedTextField(
            value = value,
            onValueChange = { onValueChange(it.take(300)) },
            placeholder = { Text(placeholder, color = tc.muted) },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tc.surface,
                unfocusedContainerColor = tc.surface2,
                focusedBorderColor = tc.accent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = tc.text,
                unfocusedTextColor = tc.text,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("day_note_input"),
        )
    }
}
