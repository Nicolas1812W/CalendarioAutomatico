package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.model.CycleConfig
import com.example.model.PresetKey
import com.example.model.ShiftType
import com.example.ui.theme.LocalShiftPalette
import com.example.ui.theme.LocalTurnosColors
import com.example.ui.theme.RobotoFlexFontFamily

@Composable
fun PatternEditor(
    cfg: CycleConfig,
    hapticsEnabled: Boolean,
    onChange: (CycleConfig) -> Unit,
    modifier: Modifier = Modifier,
    minDate: String? = null,
    maxDate: String? = null,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val context = LocalContext.current

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    val cycleLen = (cfg.work + cfg.rest).coerceAtLeast(1)
    val isNight = cfg.shiftType == ShiftType.NOCHE
    val hours = DateUtils.shiftHours(cfg)
    val weeklyAvg = hours * cfg.work * 7.0 / cycleLen

    Column(modifier = modifier.fillMaxWidth()) {
        PickerFieldButton(
            label = "Inicio del turno (primer día de trabajo)",
            valueText = DateUtils.fmtShort(cfg.start),
            onClick = { showStartDatePicker = true },
            testTag = "pattern_start_date_button",
        )

        SectionLabel("Pauta de trabajo")

        val presetOrder = listOf(
            PresetKey.P4X4,
            PresetKey.P5X2,
            PresetKey.P6X1,
            PresetKey.P7X7,
            PresetKey.P14X14,
            PresetKey.CUSTOM,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presetOrder.chunked(3).forEach { rowPresets ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowPresets.forEach { preset ->
                        val active = cfg.preset == preset
                        val pair = DateUtils.PRESETS[preset]
                        val subtitle = if (pair != null) "${pair.first} trab · ${pair.second} libre" else "Personalizada"
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) tc.surface else tc.surface2)
                                .border(
                                    width = 1.5.dp,
                                    color = if (active) tc.accent else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable {
                                    HapticUtil.buzz(context, hapticsEnabled)
                                    if (preset == PresetKey.CUSTOM) {
                                        onChange(cfg.copy(preset = PresetKey.CUSTOM))
                                    } else {
                                        val (w, r) = DateUtils.PRESETS.getValue(preset)
                                        onChange(cfg.copy(preset = preset, work = w, rest = r))
                                    }
                                }
                                .testTag("preset_${preset.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = preset.label,
                                fontFamily = RobotoFlexFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = tc.text,
                            )
                            Text(
                                text = subtitle,
                                fontFamily = RobotoFlexFontFamily,
                                fontSize = 11.sp,
                                color = tc.muted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = cfg.preset == PresetKey.CUSTOM) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NumberStepper(
                    label = "Días de trabajo",
                    value = cfg.work,
                    min = 1,
                    max = 99,
                    onValueChange = { onChange(cfg.copy(work = it)) },
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTagPrefix = "custom_work",
                )
                NumberStepper(
                    label = "Días libres",
                    value = cfg.rest,
                    min = 0,
                    max = 99,
                    onValueChange = { onChange(cfg.copy(rest = it)) },
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.weight(1f),
                    testTagPrefix = "custom_rest",
                )
            }
        }

        // Visual Cycle Preview Strip (up to 28 segments)
        val previewCount = cycleLen.coerceAtMost(28)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            for (i in 0 until previewCount) {
                val barColor = when {
                    i < cfg.work && isNight -> palette.night.foreground
                    i < cfg.work -> palette.work.foreground
                    else -> palette.rest.legendDot
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(barColor),
                )
            }
        }

        Text(
            text = "Ciclo de $cycleLen días: ${cfg.work} de trabajo + ${cfg.rest} libres" +
                if (cycleLen > 28) " (vista parcial)" else "",
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.sp,
            color = tc.muted,
            modifier = Modifier.padding(top = 8.dp),
        )

        SectionLabel("Horario")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PickerFieldButton(
                label = "Entrada",
                valueText = cfg.startTime,
                onClick = { showStartTimePicker = true },
                modifier = Modifier.weight(1f),
                testTag = "pattern_start_time",
            )
            PickerFieldButton(
                label = "Salida",
                valueText = cfg.endTime,
                onClick = { showEndTimePicker = true },
                modifier = Modifier.weight(1f),
                testTag = "pattern_end_time",
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = tc.text, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)) {
                    append(DateUtils.fmtH(hours))
                }
                append(" por jornada")
                if (DateUtils.crossesMidnight(cfg)) append(" · termina al día siguiente")
                append(" · ≈ ${DateUtils.fmtH(weeklyAvg)} / semana")
            },
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.5.sp,
            color = tc.muted,
        )

        SectionLabel("Tipo de turno")
        SlidingSegmentedControl(
            options = listOf(
                SegmentOption(ShiftType.DIA, "Turno día"),
                SegmentOption(ShiftType.NOCHE, "☾ Turno noche"),
            ),
            selected = cfg.shiftType,
            onSelect = { onChange(cfg.copy(shiftType = it)) },
            hapticsEnabled = hapticsEnabled,
            modifier = Modifier.fillMaxWidth(),
            testTagPrefix = "pattern_shift_type",
        )
    }

    if (showStartDatePicker) {
        TurnosDatePickerDialog(
            initialDate = cfg.start,
            minDate = minDate,
            maxDate = maxDate,
            onDismiss = { showStartDatePicker = false },
            onConfirm = { picked ->
                showStartDatePicker = false
                onChange(cfg.copy(start = picked))
            },
        )
    }
    if (showStartTimePicker) {
        TurnosTimePickerDialog(
            title = "Hora de entrada",
            initialTime = cfg.startTime,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { picked ->
                showStartTimePicker = false
                onChange(cfg.copy(startTime = picked))
            },
        )
    }
    if (showEndTimePicker) {
        TurnosTimePickerDialog(
            title = "Hora de salida",
            initialTime = cfg.endTime,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { picked ->
                showEndTimePicker = false
                onChange(cfg.copy(endTime = picked))
            },
        )
    }
}
