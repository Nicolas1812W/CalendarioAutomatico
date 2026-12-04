package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.domain.DateUtils
import com.example.ui.theme.LocalTurnosColors
import com.example.ui.theme.RobotoFlexFontFamily
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

object HapticUtil {
    fun buzz(context: Context, enabled: Boolean, ms: Long = 8L) {
        if (!enabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms.coerceAtLeast(1L), VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val tc = LocalTurnosColors.current
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
        ),
        color = tc.muted,
        modifier = modifier.padding(top = 18.dp, bottom = 8.dp),
    )
}

data class SegmentOption<T>(val value: T, val label: String)

@Composable
fun <T> SlidingSegmentedControl(
    options: List<SegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    testTagPrefix: String = "seg",
) {
    val tc = LocalTurnosColors.current
    val context = LocalContext.current
    val selectedIndex = options.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val outerPad = if (small) 3.dp else 4.dp
    val height = if (small) 36.dp else 48.dp

    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(tc.surface2)
            .padding(outerPad),
    ) {
        val segmentWidth = if (options.isNotEmpty()) maxWidth / options.size else maxWidth
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMediumLow,
            ),
            label = "segThumbOffset",
        )

        val thumbColor = if (tc.isDark) tc.surface3 else tc.surface
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .then(
                    if (!tc.isDark) Modifier.shadow(1.5.dp, RoundedCornerShape(999.dp)) else Modifier,
                )
                .clip(RoundedCornerShape(999.dp))
                .background(thumbColor),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, opt ->
                val active = idx == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (active) tc.text else tc.muted,
                    label = "segTextColor",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.RadioButton) {
                            if (!active) {
                                HapticUtil.buzz(context, hapticsEnabled)
                                onSelect(opt.value)
                            }
                        }
                        .testTag("${testTagPrefix}_$idx"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = opt.label,
                        color = textColor,
                        fontFamily = RobotoFlexFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (small) 12.5.sp else 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TurnosSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val tc = LocalTurnosColors.current
    val context = LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Switch) {
                HapticUtil.buzz(context, hapticsEnabled)
                onCheckedChange(!checked)
            }
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = tc.text,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = tc.muted,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                HapticUtil.buzz(context, hapticsEnabled)
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = tc.onAccent,
                checkedTrackColor = tc.accent,
                uncheckedThumbColor = if (tc.isDark) tc.text else tc.surface,
                uncheckedTrackColor = tc.surface3,
                uncheckedBorderColor = tc.surface3,
            ),
        )
    }
}

@Composable
fun NumberStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int = 99,
    onValueChange: (Int) -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "stepper",
) {
    val tc = LocalTurnosColors.current
    val context = LocalContext.current
    var textValue by remember(value) { mutableStateOf(value.toString()) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = tc.muted,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tc.surface2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    HapticUtil.buzz(context, hapticsEnabled)
                    onValueChange((value - 1).coerceIn(min, max))
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_minus"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = stringResource(R.string.cd_decrease),
                    tint = tc.text,
                )
            }
            BasicTextField(
                value = textValue,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() }.take(2)
                    textValue = filtered
                    filtered.toIntOrNull()?.let { parsed ->
                        onValueChange(parsed.coerceIn(min, max))
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                cursorBrush = SolidColor(tc.accent),
                textStyle = TextStyle(
                    fontFamily = RobotoFlexFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = tc.text,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_input"),
            )
            IconButton(
                onClick = {
                    HapticUtil.buzz(context, hapticsEnabled)
                    onValueChange((value + 1).coerceIn(min, max))
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("${testTagPrefix}_plus"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_increase),
                    tint = tc.text,
                )
            }
        }
    }
}

@Composable
fun PickerFieldButton(
    label: String,
    valueText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val tc = LocalTurnosColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = tc.muted,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tc.surface2)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp)
                .let { if (testTag != null) it.testTag(testTag) else it },
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = valueText,
                fontFamily = RobotoFlexFontFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = tc.text,
            )
        }
    }
}

@Composable
fun SheetHeader(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    val tc = LocalTurnosColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 10.dp, top = 2.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = tc.text,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = tc.muted,
                )
            }
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .size(48.dp)
                .testTag("sheet_close_button"),
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.action_close),
                tint = tc.text,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnosDatePickerDialog(
    initialDate: String,
    minDate: String? = null,
    maxDate: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val initMillis = remember(initialDate) {
        LocalDate.parse(initialDate).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val minMillis = remember(minDate) {
        minDate?.let { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
    }
    val maxMillis = remember(maxDate) {
        maxDate?.let { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
    }

    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val afterMin = minMillis == null || utcTimeMillis >= minMillis
                val beforeMax = maxMillis == null || utcTimeMillis <= maxMillis
                return afterMin && beforeMax
            }
        },
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val ms = pickerState.selectedDateMillis
                    if (ms != null) {
                        var selected = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        if (minDate != null && selected < minDate) selected = minDate
                        if (maxDate != null && selected > maxDate) selected = maxDate
                        onConfirm(selected)
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurnosTimePickerDialog(
    title: String,
    initialTime: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val tc = LocalTurnosColors.current
    val parts = initialTime.split(":")
    val initH = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
    val initM = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val timeState = rememberTimePickerState(
        initialHour = initH,
        initialMinute = initM,
        is24Hour = true,
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = tc.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.border(1.dp, tc.border, RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = tc.text,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                )
                TimePicker(state = timeState)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_cancel), color = tc.muted)
                    }
                    Spacer(Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            onConfirm("${DateUtils.pad2(timeState.hour)}:${DateUtils.pad2(timeState.minute)}")
                        },
                    ) {
                        Text("Aceptar", color = tc.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun TurnosButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: TurnosButtonVariant = TurnosButtonVariant.SOFT,
    leadingIcon: (@Composable () -> Unit)? = null,
    testTag: String? = null,
) {
    val tc = LocalTurnosColors.current
    val bg = when (variant) {
        TurnosButtonVariant.PRIMARY -> tc.accent
        TurnosButtonVariant.SOFT -> tc.surface2
        TurnosButtonVariant.DANGER -> tc.danger
        TurnosButtonVariant.DANGER_SOFT -> tc.dangerContainer
    }
    val fg = when (variant) {
        TurnosButtonVariant.PRIMARY -> tc.onAccent
        TurnosButtonVariant.SOFT -> tc.text
        TurnosButtonVariant.DANGER -> androidx.compose.ui.graphics.Color.White
        TurnosButtonVariant.DANGER_SOFT -> tc.danger
    }

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = fg,
            fontFamily = RobotoFlexFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

enum class TurnosButtonVariant { PRIMARY, SOFT, DANGER, DANGER_SOFT }

@Composable
fun ColorDotSquare(
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(11.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(color),
    )
}
