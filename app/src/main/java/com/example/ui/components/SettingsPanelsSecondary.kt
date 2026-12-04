package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.ShiftEngine
import com.example.model.AppState
import com.example.model.AppThemeMode
import com.example.model.DayKind
import com.example.model.ExtraBehavior
import com.example.model.ShiftType
import com.example.ui.theme.LocalShiftPalette
import com.example.ui.theme.LocalTurnosColors
import com.example.ui.theme.RobotoFlexFontFamily
import kotlin.math.max
import kotlin.math.roundToInt

/* ---------------- Registro Tab ---------------- */
@Composable
fun PanelRegistro(
    state: AppState,
    engine: ShiftEngine,
    onOpenDay: (String) -> Unit,
    onDeleteDayOverride: (String) -> Unit,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val year = state.view.y
    val yearStats = remember(engine, year) { engine.yearStats(year) }
    val maxHours = remember(yearStats) { max(1.0, yearStats.months.maxOfOrNull { it.hours } ?: 1.0) }

    val editedKeys = remember(state.extras, state.overtime, state.dayEdits, year) {
        val prefix = "$year-"
        (state.extras.keys + state.overtime.keys + state.dayEdits.keys)
            .filter { it.startsWith(prefix) }
            .distinct()
            .sorted()
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Horas por mes · $year")

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            yearStats.months.forEachIndexed { idx, ms ->
                val isCurrent = idx == state.view.m
                val fraction = (ms.hours / maxHours).toFloat().coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = DateUtils.MONTHS_SHORT[idx],
                        fontFamily = RobotoFlexFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrent) tc.text else tc.muted,
                        modifier = Modifier.width(34.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(tc.surface2),
                    ) {
                        if (fraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (isCurrent) tc.accent else palette.work.legendDot),
                            )
                        }
                    }
                    Text(
                        text = DateUtils.fmtH(ms.hours),
                        fontFamily = RobotoFlexFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrent) tc.text else tc.muted,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(46.dp),
                    )
                }
            }
        }

        SectionLabel("Días editados · $year (${editedKeys.size})")
        if (editedKeys.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tc.surface2)
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Sin descansos adicionales ni turnos extra en $year.",
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 13.5.sp,
                    color = tc.muted,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            editedKeys.forEach { ds ->
                val ex = state.extras[ds]
                val ot = state.overtime[ds]
                val (title, subtitle, dotColor) = when {
                    ex != null -> {
                        val beh = if (ex.behavior == ExtraBehavior.SHIFT) "↻ Desplaza el ciclo" else "Reemplazo puntual"
                        val notePart = if (ex.note.isNotBlank()) " · ${ex.note}" else ""
                        Triple(ex.type.label, "$beh$notePart", palette.extra.foreground)
                    }
                    ot != null -> {
                        val notePart = if (ot.note.isNotBlank()) " · ${ot.note}" else ""
                        Triple(
                            "Turno extra ${ot.startTime}–${ot.endTime}",
                            "${DateUtils.fmtH(DateUtils.shiftHours(ot.startTime, ot.endTime))}$notePart",
                            palette.ot.foreground,
                        )
                    }
                    else -> {
                        val info = engine.info(ds)
                        val sub = if (info.kind == DayKind.WORK && info.shift != null) {
                            val prefix = if (info.shift.shiftType == ShiftType.NOCHE) "☾ Noche " else "Día "
                            "$prefix${info.shift.startTime}–${info.shift.endTime} · ${DateUtils.fmtH(info.hours)}"
                        } else {
                            "Sin efecto: ya no es día de trabajo"
                        }
                        Triple("Turno modificado", sub, palette.work.foreground)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tc.surface2)
                        .padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenDay(ds) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("log_row_$ds"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ColorDotSquare(color = dotColor)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${DateUtils.fmtShort(ds)} · $title",
                                fontFamily = RobotoFlexFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tc.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitle,
                                fontFamily = RobotoFlexFontFamily,
                                fontSize = 12.5.sp,
                                color = tc.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    IconButton(
                        onClick = { onDeleteDayOverride(ds) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("log_delete_$ds"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete),
                            tint = tc.danger,
                        )
                    }
                }
            }
        }
    }
}

/* ---------------- Datos Tab ---------------- */
@Composable
fun PanelDatos(
    state: AppState,
    onShareSummary: () -> Unit,
    onExportJsonFile: () -> Unit,
    onImportJsonFile: () -> Unit,
    onCopyBackup: () -> Unit,
    onOpenPasteBackup: () -> Unit,
    onShareBackupFile: () -> Unit,
    onSetTheme: (AppThemeMode) -> Unit,
    onSetCellSize: (Int) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onOpenReset: () -> Unit,
) {
    val tc = LocalTurnosColors.current
    val context = LocalContext.current
    val sizeSpec = DateUtils.CELL_SIZES[state.cellSize.coerceIn(0, DateUtils.CELL_SIZES.lastIndex)]

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Compartir y respaldo")

        TurnosButton(
            text = "Compartir resumen",
            onClick = onShareSummary,
            variant = TurnosButtonVariant.PRIMARY,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = tc.onAccent,
                    modifier = Modifier.size(18.dp),
                )
            },
            modifier = Modifier.fillMaxWidth(),
            testTag = "share_summary_button",
        )

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TurnosButton(
                text = "Exportar .json",
                onClick = onExportJsonFile,
                variant = TurnosButtonVariant.SOFT,
                modifier = Modifier.weight(1f),
                testTag = "export_json_button",
            )
            TurnosButton(
                text = "Importar .json",
                onClick = onImportJsonFile,
                variant = TurnosButtonVariant.SOFT,
                modifier = Modifier.weight(1f),
                testTag = "import_json_button",
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TurnosButton(
                text = "Copiar respaldo",
                onClick = onCopyBackup,
                variant = TurnosButtonVariant.SOFT,
                modifier = Modifier.weight(1f),
                testTag = "copy_backup_button",
            )
            TurnosButton(
                text = "Pegar respaldo",
                onClick = onOpenPasteBackup,
                variant = TurnosButtonVariant.SOFT,
                modifier = Modifier.weight(1f),
                testTag = "paste_backup_button",
            )
        }

        Spacer(Modifier.height(8.dp))
        TurnosButton(
            text = "Enviar archivo de respaldo",
            onClick = onShareBackupFile,
            variant = TurnosButtonVariant.SOFT,
            modifier = Modifier.fillMaxWidth(),
            testTag = "share_backup_file_button",
        )

        Text(
            text = "✓ Guardado automático activo: cada cambio queda guardado al instante en este teléfono.",
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.sp,
            color = tc.muted,
            modifier = Modifier.padding(top = 10.dp),
        )

        SectionLabel("Apariencia")
        SlidingSegmentedControl(
            options = AppThemeMode.entries.map { SegmentOption(it, it.label) },
            selected = state.theme,
            onSelect = onSetTheme,
            hapticsEnabled = state.haptics,
            modifier = Modifier.fillMaxWidth(),
            testTagPrefix = "theme_mode",
        )

        SectionLabel("Tamaño de los días")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "A",
                fontFamily = RobotoFlexFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = tc.muted,
            )
            Slider(
                value = state.cellSize.toFloat(),
                onValueChange = { raw ->
                    val next = raw.roundToInt().coerceIn(0, DateUtils.CELL_SIZES.lastIndex)
                    if (next != state.cellSize) {
                        HapticUtil.buzz(context, state.haptics, 4)
                        onSetCellSize(next)
                    }
                },
                valueRange = 0f..DateUtils.CELL_SIZES.lastIndex.toFloat(),
                steps = DateUtils.CELL_SIZES.size - 2,
                colors = SliderDefaults.colors(
                    thumbColor = tc.accent,
                    activeTrackColor = tc.accent,
                    inactiveTrackColor = tc.surface3,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("cell_size_slider"),
            )
            Text(
                text = "A",
                fontFamily = RobotoFlexFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tc.text,
            )
        }
        Text(
            text = "Tamaño: ${sizeSpec.name} · También puedes pellizcar el calendario con dos dedos",
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.sp,
            color = tc.muted,
        )

        Spacer(Modifier.height(10.dp))
        TurnosSwitchRow(
            title = "Vibración al tocar",
            subtitle = "Respuesta háptica suave en Android",
            checked = state.haptics,
            onCheckedChange = onSetHaptics,
            hapticsEnabled = state.haptics,
            testTag = "haptics_switch",
        )

        SectionLabel("Restablecer")
        TurnosButton(
            text = "Borrar todos los datos",
            onClick = onOpenReset,
            variant = TurnosButtonVariant.DANGER_SOFT,
            modifier = Modifier.fillMaxWidth(),
            testTag = "reset_all_button",
        )
    }
}

/* ---------------- Utility Sheets ---------------- */
@Composable
fun MonthYearPickerSheetContent(
    currentYear: Int,
    currentMonth: Int,
    hapticsEnabled: Boolean,
    onPick: (Int, Int) -> Unit,
) {
    val tc = LocalTurnosColors.current
    val context = LocalContext.current
    var year by remember { mutableIntStateOf(currentYear) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 26.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { year-- },
                modifier = Modifier.size(48.dp).testTag("picker_prev_year"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_prev_year),
                    tint = tc.text,
                )
            }
            Text(
                text = year.toString(),
                fontFamily = RobotoFlexFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = tc.text,
            )
            IconButton(
                onClick = { year++ },
                modifier = Modifier.size(48.dp).testTag("picker_next_year"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_next_year),
                    tint = tc.text,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (0 until 12).chunked(4).forEach { rowMonths ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowMonths.forEach { mIdx ->
                        val active = year == currentYear && mIdx == currentMonth
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) tc.accent else tc.surface2)
                                .clickable {
                                    HapticUtil.buzz(context, hapticsEnabled)
                                    onPick(year, mIdx)
                                }
                                .testTag("picker_month_$mIdx"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = DateUtils.MONTHS_SHORT[mIdx],
                                fontFamily = RobotoFlexFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) tc.onAccent else tc.text,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImportConfirmSheetContent(
    data: AppState,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val tc = LocalTurnosColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InfoPillLine(
            "Pauta ${DateUtils.patternName(data.global)} desde ${DateUtils.fmtShort(data.global.start)} · ${data.global.startTime}–${data.global.endTime}",
        )
        InfoPillLine(
            "${data.extras.size} descansos adicionales · ${data.overtime.size} turnos extra · ${data.anchors.size} reinicios",
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TurnosButton(
                text = stringResource(R.string.action_cancel),
                onClick = onCancel,
                variant = TurnosButtonVariant.SOFT,
                modifier = Modifier.weight(1f),
                testTag = "import_cancel_button",
            )
            TurnosButton(
                text = "Importar",
                onClick = onConfirm,
                variant = TurnosButtonVariant.PRIMARY,
                modifier = Modifier.weight(1f),
                testTag = "import_confirm_button",
            )
        }
    }
}

@Composable
fun PasteBackupSheetContent(
    onCancel: () -> Unit,
    onContinue: (String) -> Unit,
    onEmptyWarning: () -> Unit,
) {
    val tc = LocalTurnosColors.current
    var text by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 26.dp),
    ) {
        Text(
            text = "Contenido JSON del respaldo",
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = tc.muted,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            minLines = 6,
            maxLines = 10,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                color = tc.text,
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = tc.surface,
                unfocusedContainerColor = tc.surface2,
                focusedBorderColor = tc.accent,
                unfocusedBorderColor = Color.Transparent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("paste_backup_input"),
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TurnosButton(
                text = stringResource(R.string.action_cancel),
                onClick = onCancel,
                variant = TurnosButtonVariant.SOFT,
                modifier = Modifier.weight(1f),
                testTag = "paste_cancel_button",
            )
            TurnosButton(
                text = "Continuar",
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isEmpty()) onEmptyWarning() else onContinue(trimmed)
                },
                variant = TurnosButtonVariant.PRIMARY,
                modifier = Modifier.weight(1f),
                testTag = "paste_continue_button",
            )
        }
    }
}

@Composable
fun ResetConfirmSheetContent(
    onExportFirst: () -> Unit,
    onCancel: () -> Unit,
    onConfirmReset: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 26.dp),
    ) {
        TurnosButton(
            text = "Exportar respaldo antes",
            onClick = onExportFirst,
            variant = TurnosButtonVariant.SOFT,
            modifier = Modifier.fillMaxWidth(),
            testTag = "reset_export_first_button",
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TurnosButton(
                text = stringResource(R.string.action_cancel),
                onClick = onCancel,
                variant = TurnosButtonVariant.SOFT,
                modifier = Modifier.weight(1f),
                testTag = "reset_cancel_button",
            )
            TurnosButton(
                text = "Borrar todo",
                onClick = onConfirmReset,
                variant = TurnosButtonVariant.DANGER,
                modifier = Modifier.weight(1f),
                testTag = "reset_confirm_button",
            )
        }
    }
}

@Composable
private fun InfoPillLine(text: String) {
    val tc = LocalTurnosColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tc.surface2)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = text,
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.5.sp,
            color = tc.text,
        )
    }
}
