package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.model.ColorChoice
import com.example.model.ColorKey
import com.example.model.ColorStyle
import kotlin.math.roundToInt

data class SwatchSpec(val hex: String, val name: String)

@Immutable
data class DerivedShiftStyle(
    val background: Color,
    val brush: Brush? = null,
    val foreground: Color,
    val border: Color,
    val hasBorder: Boolean = false,
    val borderWidthDp: Float = 0f,
    val neonGlow: Color? = null,
    val legendDot: Color = foreground,
)

@Immutable
data class ResolvedShiftPalette(
    val work: DerivedShiftStyle,
    val night: DerivedShiftStyle,
    val rest: DerivedShiftStyle,
    val extra: DerivedShiftStyle,
    val ot: DerivedShiftStyle,
) {
    fun forKey(key: ColorKey): DerivedShiftStyle = when (key) {
        ColorKey.WORK -> work
        ColorKey.NIGHT -> night
        ColorKey.REST -> rest
        ColorKey.EXTRA -> extra
        ColorKey.OT -> ot
    }
}

object ShiftColorCatalog {
    val FAMILIES: Map<ColorStyle, List<SwatchSpec>> = linkedMapOf(
        ColorStyle.SOBRIO to listOf(
            SwatchSpec("#5b7fc0", "Pizarra"),
            SwatchSpec("#6c74b4", "Índigo"),
            SwatchSpec("#5f9e7a", "Salvia"),
            SwatchSpec("#4f9696", "Petróleo"),
            SwatchSpec("#c4665c", "Terracota"),
            SwatchSpec("#c2a26a", "Arena"),
            SwatchSpec("#9a72a4", "Ciruela"),
            SwatchSpec("#80868f", "Gris"),
        ),
        ColorStyle.PASTEL to listOf(
            SwatchSpec("#a7cbf2", "Cielo"),
            SwatchSpec("#c9b6f2", "Lavanda"),
            SwatchSpec("#a8e6c4", "Menta"),
            SwatchSpec("#a6e3e0", "Aqua"),
            SwatchSpec("#f4a7b2", "Rosa"),
            SwatchSpec("#f8c9a4", "Durazno"),
            SwatchSpec("#f3e8a0", "Limón"),
            SwatchSpec("#e3b5e8", "Lila"),
        ),
        ColorStyle.METALICO to listOf(
            SwatchSpec("#6f87a6", "Acero"),
            SwatchSpec("#5b6270", "Grafito"),
            SwatchSpec("#3f8f74", "Esmeralda"),
            SwatchSpec("#a8adb4", "Plata"),
            SwatchSpec("#b8643f", "Cobre"),
            SwatchSpec("#c9a227", "Oro"),
            SwatchSpec("#c48b8b", "Oro rosa"),
            SwatchSpec("#8c6a3f", "Bronce"),
        ),
        ColorStyle.NEON to listOf(
            SwatchSpec("#2979ff", "Azul"),
            SwatchSpec("#b026ff", "Violeta"),
            SwatchSpec("#39ff14", "Verde"),
            SwatchSpec("#00e5ff", "Cian"),
            SwatchSpec("#ff1744", "Rojo"),
            SwatchSpec("#ff2bd6", "Rosa"),
            SwatchSpec("#f5ff00", "Amarillo"),
            SwatchSpec("#ff8a00", "Naranja"),
        ),
    )

    fun currentChoice(custom: Map<ColorKey, ColorChoice>?, key: ColorKey): ColorChoice {
        custom?.get(key)?.let { return it }
        val index = ColorKey.entries.indexOf(key).coerceIn(0, 4)
        return ColorChoice(c = FAMILIES.getValue(ColorStyle.SOBRIO)[index].hex, s = ColorStyle.SOBRIO)
    }

    fun parseHex(hex: String): Color {
        val clean = hex.removePrefix("#")
        val rgb = clean.toLongOrNull(16) ?: 0x5B7FC0L
        val r = ((rgb shr 16) and 0xFF).toInt()
        val g = ((rgb shr 8) and 0xFF).toInt()
        val b = (rgb and 0xFF).toInt()
        return Color(r, g, b)
    }

    fun toHex(color: Color): String {
        val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
        val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
        val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
        return "#%02x%02x%02x".format(r, g, b)
    }

    private fun mix(base: Color, target: Color, fraction: Float): Color {
        val f = fraction.coerceIn(0f, 1f)
        return Color(
            red = base.red + (target.red - base.red) * f,
            green = base.green + (target.green - base.green) * f,
            blue = base.blue + (target.blue - base.blue) * f,
            alpha = 1f,
        )
    }

    fun swatchBrush(hex: String, style: ColorStyle): Brush {
        val base = parseHex(hex)
        return if (style == ColorStyle.METALICO) {
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to mix(base, Color.White, 0.55f),
                    0.45f to base,
                    0.55f to mix(base, Color.White, 0.70f),
                    1.0f to mix(base, Color.Black, 0.25f),
                ),
            )
        } else {
            Brush.linearGradient(listOf(base, base))
        }
    }

    fun derive(hex: String, style: ColorStyle, dark: Boolean, isExtraDefaultBorder: Boolean = false): DerivedShiftStyle {
        val c = parseHex(hex)
        val w = Color.White
        val k = Color.Black
        return when (style) {
            ColorStyle.PASTEL -> if (dark) {
                DerivedShiftStyle(
                    background = mix(c, k, 0.62f),
                    foreground = mix(c, w, 0.15f),
                    border = c,
                    hasBorder = isExtraDefaultBorder,
                    borderWidthDp = if (isExtraDefaultBorder) 1.5f else 0f,
                    legendDot = c,
                )
            } else {
                val bd = mix(c, k, 0.15f)
                DerivedShiftStyle(
                    background = mix(c, w, 0.45f),
                    foreground = mix(c, k, 0.62f),
                    border = bd,
                    hasBorder = isExtraDefaultBorder,
                    borderWidthDp = if (isExtraDefaultBorder) 1.5f else 0f,
                    legendDot = bd,
                )
            }

            ColorStyle.METALICO -> {
                val stops = if (dark) {
                    arrayOf(
                        0.0f to mix(c, k, 0.45f),
                        0.42f to mix(c, k, 0.72f),
                        0.52f to mix(c, k, 0.35f),
                        1.0f to mix(c, k, 0.65f),
                    )
                } else {
                    arrayOf(
                        0.0f to mix(c, w, 0.55f),
                        0.42f to mix(c, w, 0.22f),
                        0.52f to mix(c, w, 0.78f),
                        1.0f to mix(c, w, 0.40f),
                    )
                }
                val bd = if (dark) c else mix(c, k, 0.10f)
                DerivedShiftStyle(
                    background = stops[0].second,
                    brush = Brush.linearGradient(
                        colorStops = stops,
                        start = Offset.Zero,
                        end = Offset(180f, 220f),
                    ),
                    foreground = if (dark) mix(c, w, 0.60f) else mix(c, k, 0.62f),
                    border = bd,
                    hasBorder = isExtraDefaultBorder,
                    borderWidthDp = if (isExtraDefaultBorder) 1.5f else 0f,
                    legendDot = bd,
                )
            }

            ColorStyle.NEON -> if (dark) {
                DerivedShiftStyle(
                    background = mix(c, k, 0.84f),
                    foreground = c,
                    border = c.copy(alpha = 0.88f),
                    hasBorder = true,
                    borderWidthDp = 1.25f,
                    neonGlow = c.copy(alpha = 0.35f),
                    legendDot = c,
                )
            } else {
                DerivedShiftStyle(
                    background = mix(c, w, 0.84f),
                    foreground = mix(c, k, 0.32f),
                    border = c,
                    hasBorder = true,
                    borderWidthDp = 1.5f,
                    neonGlow = c.copy(alpha = 0.40f),
                    legendDot = c,
                )
            }

            ColorStyle.SOBRIO -> if (dark) {
                val bd = mix(c, k, 0.20f)
                DerivedShiftStyle(
                    background = mix(c, k, 0.82f),
                    foreground = mix(c, w, 0.35f),
                    border = bd,
                    hasBorder = isExtraDefaultBorder,
                    borderWidthDp = if (isExtraDefaultBorder) 1.5f else 0f,
                    legendDot = bd,
                )
            } else {
                DerivedShiftStyle(
                    background = mix(c, w, 0.86f),
                    foreground = mix(c, k, 0.38f),
                    border = c,
                    hasBorder = isExtraDefaultBorder,
                    borderWidthDp = if (isExtraDefaultBorder) 1.5f else 0f,
                    legendDot = c,
                )
            }
        }
    }

    fun resolvePalette(custom: Map<ColorKey, ColorChoice>?, dark: Boolean): ResolvedShiftPalette {
        val defaultWork = if (dark) {
            DerivedShiftStyle(
                background = Color(0xFF111A29),
                foreground = Color(0xFF9FB7E0),
                border = Color(0xFF9FB7E0),
                legendDot = Color(0xFF9FB7E0),
            )
        } else {
            DerivedShiftStyle(
                background = Color(0xFFEAF0FA),
                foreground = Color(0xFF2F5592),
                border = Color(0xFF2F5592),
                legendDot = Color(0xFF2F5592),
            )
        }

        val defaultNight = if (dark) {
            DerivedShiftStyle(
                background = Color(0xFF141728),
                foreground = Color(0xFFB8C0E0),
                border = Color(0xFFB8C0E0),
                legendDot = Color(0xFFB8C0E0),
            )
        } else {
            DerivedShiftStyle(
                background = Color(0xFFE3E6F3),
                foreground = Color(0xFF2F3B66),
                border = Color(0xFF2F3B66),
                legendDot = Color(0xFF2F3B66),
            )
        }

        val defaultRest = if (dark) {
            DerivedShiftStyle(
                background = Color(0xFF0F1C15),
                foreground = Color(0xFF8CC4A2),
                border = Color(0xFF3F7A57),
                legendDot = Color(0xFF3F7A57),
            )
        } else {
            DerivedShiftStyle(
                background = Color(0xFFE9F4ED),
                foreground = Color(0xFF2F6B49),
                border = Color(0xFF6EA583),
                legendDot = Color(0xFF6EA583),
            )
        }

        val defaultExtra = if (dark) {
            DerivedShiftStyle(
                background = Color(0xFF0E1D1D),
                foreground = Color(0xFF86C3C1),
                border = Color(0xFF3D7978),
                hasBorder = true,
                borderWidthDp = 1.5f,
                legendDot = Color(0xFF3D7978),
            )
        } else {
            DerivedShiftStyle(
                background = Color(0xFFE4F2F1),
                foreground = Color(0xFF2B6766),
                border = Color(0xFF5C9B9A),
                hasBorder = true,
                borderWidthDp = 1.5f,
                legendDot = Color(0xFF5C9B9A),
            )
        }

        val defaultOt = if (dark) {
            DerivedShiftStyle(
                background = Color(0xFF251210),
                foreground = Color(0xFFE8968D),
                border = Color(0xFFE8968D),
                legendDot = Color(0xFFE8968D),
            )
        } else {
            DerivedShiftStyle(
                background = Color(0xFFFBEAE8),
                foreground = Color(0xFFA8443B),
                border = Color(0xFFA8443B),
                legendDot = Color(0xFFA8443B),
            )
        }

        fun resolveOne(key: ColorKey, fallback: DerivedShiftStyle, extraBorder: Boolean = false): DerivedShiftStyle {
            val ch = custom?.get(key) ?: return fallback
            return derive(ch.c, ch.s, dark, isExtraDefaultBorder = extraBorder)
        }

        return ResolvedShiftPalette(
            work = resolveOne(ColorKey.WORK, defaultWork),
            night = resolveOne(ColorKey.NIGHT, defaultNight),
            rest = resolveOne(ColorKey.REST, defaultRest),
            extra = resolveOne(ColorKey.EXTRA, defaultExtra, extraBorder = true),
            ot = resolveOne(ColorKey.OT, defaultOt),
        )
    }
}
