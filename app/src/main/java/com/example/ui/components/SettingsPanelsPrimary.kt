package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.domain.DateUtils
import com.example.domain.ShiftEngine
import com.example.model.AppState
import com.example.model.ColorKey
import com.example.model.ColorStyle
import com.example.model.CycleConfig
import com.example.model.PanelTab
import com.example.model.ScheduleMode
import com.example.ui.theme.DerivedShiftStyle
import com.example.ui.theme.LocalShiftPalette
import com.example.ui.theme.LocalTurnosColors
import com.example.ui.theme.RobotoFlexFontFamily
import com.example.ui.theme.ShiftColorCatalog

@Composable
fun SettingsTabBar(
    selectedTab: PanelTab,
    hapticsEnabled: Boolean,
    onSelectTab: (PanelTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tc = LocalTurnosColors.current
    val context = LocalContext.current
    val tabs = PanelTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "tabIndOffset",
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEach { tab ->
                    val active = tab == selectedTab
                    val color by animateColorAsState(
                        targetValue = if (active) tc.text else tc.muted,
                        label = "tabTextColor",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clickable {
                                if (!active) {
                                    HapticUtil.buzz(context, hapticsEnabled)
                                    onSelectTab(tab)
                                }
                            }
                            .testTag("settings_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = tab.title,
                            fontFamily = RobotoFlexFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = indicatorOffset)
                    .width(tabWidth),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                        .background(tc.accent),
                )
            }
        }
        HorizontalDivider(color = tc.border, thickness = 1.dp)
    }
}

/* ---------------- Turno Tab ---------------- */
@Composable
fun PanelTurno(
    state: AppState,
    onUpdateGlobal: (CycleConfig) -> Unit,
    onDeleteAnchor: (String) -> Unit,
) {
    val tc = LocalTurnosColors.current
    val anchors = remember(state.anchors) { state.anchors.keys.sorted() }

    Column(modifier = Modifier.fillMaxWidth()) {
        PatternEditor(
            cfg = state.global,
            hapticsEnabled = state.haptics,
            onChange = onUpdateGlobal,
        )

        SectionLabel("Reinicios manuales de ciclo")
        if (anchors.isEmpty()) {
            Text(
                text = "Toca cualquier día del calendario y pulsa «Iniciar turno aquí» para marcar el inicio de forma manual. Los días siguientes se reajustan solos según la pauta elegida.",
                fontFamily = RobotoFlexFontFamily,
                fontSize = 13.sp,
                color = tc.muted,
                lineHeight = 19.sp,
            )
        } else {
            anchors.forEach { ds ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tc.surface2)
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ColorDotSquare(color = tc.text)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateUtils.fmtShort(ds),
                            fontFamily = RobotoFlexFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tc.text,
                        )
                        Text(
                            text = "El ciclo vuelve a empezar este día",
                            fontFamily = RobotoFlexFontFamily,
                            fontSize = 12.5.sp,
                            color = tc.muted,
                        )
                    }
                    IconButton(
                        onClick = { onDeleteAnchor(ds) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_anchor_$ds"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_remove_anchor),
                            tint = tc.danger,
                        )
                    }
                }
            }
        }
    }
}

/* ---------------- Meses Tab ---------------- */
@Composable
fun PanelMeses(
    state: AppState,
    engine: ShiftEngine,
    onSetMode: (ScheduleMode) -> Unit,
    onToggleMonthIndependent: (ymKey: String, enable: Boolean, fallbackStart: String) -> Unit,
    onUpdateMonthConfig: (ymKey: String, cfg: CycleConfig) -> Unit,
    onGotoMonth: (y: Int, m: Int) -> Unit,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val context = LocalContext.current
    val isIndep = state.mode == ScheduleMode.INDEPENDENT

    var year by remember { mutableIntStateOf(state.view.y) }
    var selectedMonth by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SlidingSegmentedControl(
            options = listOf(
                SegmentOption(ScheduleMode.GLOBAL, "Todos los meses"),
                SegmentOption(ScheduleMode.INDEPENDENT, "Independientes"),
            ),
            selected = state.mode,
            onSelect = onSetMode,
            hapticsEnabled = state.haptics,
            modifier = Modifier.fillMaxWidth(),
            testTagPrefix = "schedule_mode",
        )

        Text(
            text = if (isIndep) {
                "Los meses marcados usan su propia pauta; el resto sigue la pauta global."
            } else {
                "La pauta se proyecta de forma continua en todos los meses y años siguientes."
            },
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.sp,
            color = tc.muted,
            modifier = Modifier.padding(top = 10.dp),
        )

        AnimatedVisibility(visible = isIndep) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = {
                            year--
                            selectedMonth = null
                        },
                        modifier = Modifier.size(48.dp),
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
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = tc.text,
                    )
                    IconButton(
                        onClick = {
                            year++
                            selectedMonth = null
                        },
                        modifier = Modifier.size(48.dp),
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
                                val ym = DateUtils.ymKey(year, mIdx)
                                val cfg = state.months[ym]
                                val isSelected = selectedMonth?.first == year && selectedMonth?.second == mIdx
                                val bg = when {
                                    cfg != null && cfg.enabled -> palette.work.background
                                    else -> tc.surface2
                                }
                                val fg = when {
                                    cfg != null && cfg.enabled -> palette.work.foreground
                                    else -> tc.text
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .alpha(if (cfg != null && !cfg.enabled) 0.6f else 1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(bg)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isSelected) tc.accent else Color.Transparent,
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .clickable {
                                            HapticUtil.buzz(context, state.haptics)
                                            selectedMonth = if (isSelected) null else (year to mIdx)
                                        }
                                        .testTag("indep_month_$mIdx"),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = DateUtils.MONTHS_SHORT[mIdx],
                                        fontFamily = RobotoFlexFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg,
                                    )
                                    Text(
                                        text = when {
                                            cfg == null -> "Global"
                                            cfg.enabled -> DateUtils.patternName(cfg)
                                            else -> "Sin turnos"
                                        },
                                        fontFamily = RobotoFlexFontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (cfg != null && cfg.enabled) fg.copy(alpha = 0.85f) else tc.muted,
                                    )
                                }
                            }
                        }
                    }
                }

                selectedMonth?.let { (sy, sm) ->
                    val key = DateUtils.ymKey(sy, sm)
                    val mc = state.months[key]
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, tc.border, RoundedCornerShape(20.dp))
                            .padding(14.dp),
                    ) {
                        Text(
                            text = "${DateUtils.MONTHS[sm]} $sy",
                            fontFamily = RobotoFlexFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = tc.text,
                        )
                        TurnosSwitchRow(
                            title = "Pauta independiente",
                            subtitle = "Inicio, pauta y horario propios para este mes",
                            checked = mc != null,
                            onCheckedChange = { checked ->
                                val fallback = engine.firstWorkDay(sy, sm) ?: "$key-01"
                                onToggleMonthIndependent(key, checked, fallback)
                            },
                            hapticsEnabled = state.haptics,
                            testTag = "month_indep_switch",
                        )
                        if (mc != null) {
                            TurnosSwitchRow(
                                title = "Mes con turnos",
                                subtitle = "Desactívalo para dejar el mes sin turnos",
                                checked = mc.enabled,
                                onCheckedChange = { enabled ->
                                    onUpdateMonthConfig(key, mc.copy(enabled = enabled))
                                },
                                hapticsEnabled = state.haptics,
                                testTag = "month_enabled_switch",
                            )
                            Box(modifier = Modifier.alpha(if (mc.enabled) 1f else 0.45f)) {
                                PatternEditor(
                                    cfg = mc,
                                    hapticsEnabled = state.haptics,
                                    minDate = "$key-01",
                                    maxDate = "$key-${DateUtils.pad2(DateUtils.daysIn(sy, sm))}",
                                    onChange = { updated ->
                                        if (mc.enabled) onUpdateMonthConfig(key, updated)
                                    },
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        TurnosButton(
                            text = "Ver ${DateUtils.MONTHS[sm].lowercase()} en el calendario",
                            onClick = { onGotoMonth(sy, sm) },
                            variant = TurnosButtonVariant.SOFT,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "goto_month_button",
                        )
                    }
                }
            }
        }
    }
}

/* ---------------- Colores Tab ---------------- */
@Composable
fun PanelColores(
    state: AppState,
    onSetColor: (ColorKey, String, ColorStyle) -> Unit,
    onApplyStyleAll: (ColorStyle) -> Unit,
    onResetColors: () -> Unit,
) {
    val tc = LocalTurnosColors.current
    val palette = LocalShiftPalette.current
    val context = LocalContext.current

    var activeType by remember { mutableStateOf(ColorKey.WORK) }
    val currentChoice = ShiftColorCatalog.currentChoice(state.colors, activeType)
    var activeFamily by remember(activeType, state.colors) { mutableStateOf(currentChoice.s) }
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionLabel("Vista previa")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PreviewCell("5", "12h", palette.work, Modifier.weight(1f))
            PreviewCell("6", "☾ 12h", palette.night, Modifier.weight(1f))
            PreviewCell("7", "Libre", palette.rest, Modifier.weight(1f))
            PreviewCell("8", "Permiso", palette.extra, Modifier.weight(1f))
            PreviewCell("9", "+12h", palette.ot, Modifier.weight(1f))
        }

        SectionLabel("¿Qué quieres colorear?")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ColorKey.entries.chunked(2).forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowKeys.forEach { key ->
                        val choice = ShiftColorCatalog.currentChoice(state.colors, key)
                        val selected = key == activeType
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) tc.surface else tc.surface2)
                                .border(
                                    width = 1.5.dp,
                                    color = if (selected) tc.accent else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    HapticUtil.buzz(context, state.haptics)
                                    activeType = key
                                    activeFamily = choice.s
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("color_key_${key.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(ShiftColorCatalog.swatchBrush(choice.c, choice.s)),
                            )
                            Text(
                                text = key.title,
                                fontFamily = RobotoFlexFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = tc.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (rowKeys.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        SectionLabel("Estilo e intensidad")
        SlidingSegmentedControl(
            options = ColorStyle.entries.map { SegmentOption(it, it.title) },
            selected = activeFamily,
            onSelect = { activeFamily = it },
            hapticsEnabled = state.haptics,
            modifier = Modifier.fillMaxWidth(),
            testTagPrefix = "color_style",
        )

        Spacer(Modifier.height(12.dp))
        val swatches = ShiftColorCatalog.FAMILIES.getValue(activeFamily)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            swatches.chunked(4).forEach { rowSwatches ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowSwatches.forEach { sw ->
                        val isSel = currentChoice.c.equals(sw.hex, ignoreCase = true) && currentChoice.s == activeFamily
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val neonBorder = if (activeFamily == ColorStyle.NEON) {
                                ShiftColorCatalog.parseHex(sw.hex).copy(alpha = 0.55f)
                            } else {
                                Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .then(
                                        if (activeFamily == ColorStyle.NEON) {
                                            Modifier.drawBehind {
                                                drawCircle(color = neonBorder, radius = size.minDimension / 2f + 2.5.dp.toPx())
                                            }
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clip(CircleShape)
                                    .background(ShiftColorCatalog.swatchBrush(sw.hex, activeFamily))
                                    .then(
                                        if (isSel) {
                                            Modifier
                                                .border(2.5.dp, tc.accent, CircleShape)
                                                .padding(3.dp)
                                                .border(2.dp, tc.surface, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable {
                                        HapticUtil.buzz(context, state.haptics)
                                        onSetColor(activeType, sw.hex, activeFamily)
                                    }
                                    .testTag("swatch_${sw.hex.removePrefix("#")}"),
                            )
                            Text(
                                text = sw.name,
                                fontFamily = RobotoFlexFontFamily,
                                fontSize = 11.sp,
                                color = if (isSel) tc.text else tc.muted,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tc.surface2)
                .clickable { showCustomDialog = true }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("custom_color_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = tc.muted,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Color personalizado (${activeFamily.title.lowercase()})",
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = tc.text,
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(ShiftColorCatalog.parseHex(currentChoice.c))
                    .border(1.dp, tc.border, CircleShape),
            )
        }

        SectionLabel("Aplicar un estilo a todo")
        val quickOrder = listOf(ColorStyle.PASTEL, ColorStyle.METALICO, ColorStyle.NEON, ColorStyle.SOBRIO)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            quickOrder.chunked(2).forEach { rowStyles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowStyles.forEach { st ->
                        TurnosButton(
                            text = "Todo ${st.title.lowercase()}",
                            onClick = {
                                HapticUtil.buzz(context, state.haptics)
                                activeFamily = st
                                onApplyStyleAll(st)
                            },
                            variant = TurnosButtonVariant.SOFT,
                            modifier = Modifier.weight(1f),
                            testTag = "apply_all_${st.name.lowercase()}",
                        )
                    }
                }
            }
            TurnosButton(
                text = "Restablecer colores originales",
                onClick = {
                    activeFamily = ColorStyle.SOBRIO
                    onResetColors()
                },
                variant = TurnosButtonVariant.DANGER_SOFT,
                modifier = Modifier.fillMaxWidth(),
                testTag = "reset_colors_button",
            )
        }

        Text(
            text = "Los colores se adaptan solos al modo claro y oscuro, y se guardan automáticamente.",
            fontFamily = RobotoFlexFontFamily,
            fontSize = 13.sp,
            color = tc.muted,
            modifier = Modifier.padding(top = 10.dp),
        )
    }

    if (showCustomDialog) {
        CustomColorPickerDialog(
            initialHex = currentChoice.c,
            style = activeFamily,
            onDismiss = { showCustomDialog = false },
            onConfirm = { newHex ->
                showCustomDialog = false
                onSetColor(activeType, newHex, activeFamily)
            },
        )
    }
}

@Composable
private fun PreviewCell(
    day: String,
    label: String,
    style: DerivedShiftStyle,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val bgMod = if (style.brush != null) {
        Modifier.background(style.brush, shape)
    } else {
        Modifier.background(style.background, shape)
    }
    val glowMod = if (style.neonGlow != null) {
        Modifier.drawBehind {
            drawRoundRect(
                color = style.neonGlow,
                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                style = Stroke(width = 3.dp.toPx()),
            )
        }
    } else {
        Modifier
    }
    val borderMod = if (style.hasBorder && style.borderWidthDp > 0f) {
        Modifier.border(style.borderWidthDp.dp, style.border, shape)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .height(48.dp)
            .then(glowMod)
            .clip(shape)
            .then(bgMod)
            .then(borderMod),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = day,
            fontFamily = RobotoFlexFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = style.foreground,
            lineHeight = 14.sp,
        )
        Text(
            text = label,
            fontFamily = RobotoFlexFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = style.foreground.copy(alpha = 0.92f),
            maxLines = 1,
        )
    }
}

@Composable
private fun CustomColorPickerDialog(
    initialHex: String,
    style: ColorStyle,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val tc = LocalTurnosColors.current
    val initialColor = remember(initialHex) { ShiftColorCatalog.parseHex(initialHex) }
    var r by remember { mutableFloatStateOf(initialColor.red) }
    var g by remember { mutableFloatStateOf(initialColor.green) }
    var b by remember { mutableFloatStateOf(initialColor.blue) }

    val selectedColor = Color(r, g, b, 1f)
    val hex = ShiftColorCatalog.toHex(selectedColor)
    val previewStyle = ShiftColorCatalog.derive(hex, style, tc.isDark)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = tc.surface,
            modifier = Modifier.border(1.dp, tc.border, RoundedCornerShape(24.dp)),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Color personalizado",
                    style = MaterialTheme.typography.titleMedium,
                    color = tc.text,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PreviewCell("12", "12h", previewStyle, Modifier.width(72.dp))
                    Column {
                        Text(
                            text = hex.uppercase(),
                            fontFamily = RobotoFlexFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = tc.text,
                        )
                        Text(
                            text = "Estilo: ${style.title}",
                            fontFamily = RobotoFlexFontFamily,
                            fontSize = 12.5.sp,
                            color = tc.muted,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                ColorChannelSlider("Rojo", r, Color(0xFFE53935)) { r = it }
                ColorChannelSlider("Verde", g, Color(0xFF43A047)) { g = it }
                ColorChannelSlider("Azul", b, Color(0xFF1E88E5)) { b = it }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel), color = tc.muted)
                    }
                    TextButton(onClick = { onConfirm(hex) }) {
                        Text("Aplicar", color = tc.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorChannelSlider(
    label: String,
    value: Float,
    tint: Color,
    onChange: (Float) -> Unit,
) {
    val tc = LocalTurnosColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            fontFamily = RobotoFlexFontFamily,
            fontSize = 12.5.sp,
            color = tc.muted,
            modifier = Modifier.width(44.dp),
        )
        Slider(
            value = value,
            onValueChange = onChange,
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint,
                inactiveTrackColor = tc.surface3,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}
