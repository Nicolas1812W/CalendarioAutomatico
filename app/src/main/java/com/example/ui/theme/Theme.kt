package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ColorChoice
import com.example.model.ColorKey

val RobotoFlexFontFamily = FontFamily(
    Font(R.font.roboto_flex, FontWeight.Normal),
    Font(R.font.roboto_flex, FontWeight.Medium),
    Font(R.font.roboto_flex, FontWeight.SemiBold),
    Font(R.font.roboto_flex, FontWeight.Bold),
)

@Immutable
data class TurnosColors(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val todayRing: Color,
    val danger: Color,
    val dangerContainer: Color,
    val inverseBg: Color,
    val inverseFg: Color,
    val inverseAction: Color,
    val isDark: Boolean,
)

val LightTurnosColors = TurnosColors(
    bg = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF3F4F7),
    surface3 = Color(0xFFE8E9EE),
    border = Color(0xFFE7E8EC),
    text = Color(0xFF121316),
    muted = Color(0xFF6E727D),
    accent = Color(0xFF121316),
    onAccent = Color(0xFFFFFFFF),
    todayRing = Color(0xFF121316),
    danger = Color(0xFFB3423A),
    dangerContainer = Color(0xFFFBEAE8),
    inverseBg = Color(0xFF2C2D31),
    inverseFg = Color(0xFFF2F2F5),
    inverseAction = Color(0xFFA9C3FF),
    isDark = false,
)

val DarkTurnosColors = TurnosColors(
    bg = Color(0xFF000000),
    surface = Color(0xFF0D0D0F),
    surface2 = Color(0xFF17171A),
    surface3 = Color(0xFF222226),
    border = Color(0xFF1E1E22),
    text = Color(0xFFF4F4F6),
    muted = Color(0xFF8B8D96),
    accent = Color(0xFFF4F4F6),
    onAccent = Color(0xFF000000),
    todayRing = Color(0xFFF4F4F6),
    danger = Color(0xFFE8968D),
    dangerContainer = Color(0xFF251210),
    inverseBg = Color(0xFFE6E6EA),
    inverseFg = Color(0xFF17171A),
    inverseAction = Color(0xFF2F5592),
    isDark = true,
)

val LocalTurnosColors = staticCompositionLocalOf { LightTurnosColors }
val LocalShiftPalette = staticCompositionLocalOf {
    ShiftColorCatalog.resolvePalette(null, dark = false)
}

private val TurnosTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = RobotoFlexFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = RobotoFlexFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = RobotoFlexFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = RobotoFlexFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = RobotoFlexFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = RobotoFlexFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = RobotoFlexFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = RobotoFlexFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun TurnosTheme(
    darkTheme: Boolean,
    customColors: Map<ColorKey, ColorChoice>?,
    content: @Composable () -> Unit,
) {
    val turnosColors = if (darkTheme) DarkTurnosColors else LightTurnosColors
    val shiftPalette = remember(customColors, darkTheme) {
        ShiftColorCatalog.resolvePalette(customColors, darkTheme)
    }

    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = turnosColors.accent,
            onPrimary = turnosColors.onAccent,
            secondary = shiftPalette.work.foreground,
            onSecondary = Color.Black,
            background = turnosColors.bg,
            onBackground = turnosColors.text,
            surface = turnosColors.surface,
            onSurface = turnosColors.text,
            surfaceVariant = turnosColors.surface2,
            onSurfaceVariant = turnosColors.muted,
            surfaceContainerHigh = turnosColors.surface,
            surfaceContainerHighest = turnosColors.surface2,
            outline = turnosColors.border,
            error = turnosColors.danger,
            errorContainer = turnosColors.dangerContainer,
            inverseSurface = turnosColors.inverseBg,
            inverseOnSurface = turnosColors.inverseFg,
            inversePrimary = turnosColors.inverseAction,
        )
    } else {
        lightColorScheme(
            primary = turnosColors.accent,
            onPrimary = turnosColors.onAccent,
            secondary = shiftPalette.work.foreground,
            onSecondary = Color.White,
            background = turnosColors.bg,
            onBackground = turnosColors.text,
            surface = turnosColors.surface,
            onSurface = turnosColors.text,
            surfaceVariant = turnosColors.surface2,
            onSurfaceVariant = turnosColors.muted,
            surfaceContainerHigh = turnosColors.surface,
            surfaceContainerHighest = turnosColors.surface2,
            outline = turnosColors.border,
            error = turnosColors.danger,
            errorContainer = turnosColors.dangerContainer,
            inverseSurface = turnosColors.inverseBg,
            inverseOnSurface = turnosColors.inverseFg,
            inversePrimary = turnosColors.inverseAction,
        )
    }

    CompositionLocalProvider(
        LocalTurnosColors provides turnosColors,
        LocalShiftPalette provides shiftPalette,
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = TurnosTypography,
            content = content,
        )
    }
}
