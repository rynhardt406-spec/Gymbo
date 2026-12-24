package com.example.myapplication.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.example.myapplication.data.ColorTheme
import kotlin.random.Random

/**
 * One accent: [fill] for buttons and badges with [on] on top, [soft] tint behind
 * icons, [ink] for accent text and icons on a surface, [heat] for the heatmap's
 * strongest squares.
 */
@Immutable
data class AccentColors(
    val fill: Color,
    val on: Color,
    val soft: Color,
    val ink: Color,
    val heat: Color,
)

/** Accent per place on the home screen. Most themes use one colour for all of them. */
@Immutable
data class AppAccents(
    val gym: AccentColors,
    val records: AccentColors,
    val diet: AccentColors,
    val stats: AccentColors,
    /** Heatmap, streak badge, setup prompt, switches. */
    val brand: AccentColors,
)

/** Swatch colour shown in Settings for each preset (the dark-mode fill). */
val ColorTheme.swatch: Color
    get() = when (this) {
        ColorTheme.Purple -> Color(0xFFB794F6)
        ColorTheme.Blue -> Color(0xFF7CB4FF)
        ColorTheme.Pink -> Color(0xFFFF8FC7)
        ColorTheme.Teal -> Color(0xFF5EE0C7)
        ColorTheme.Orange -> Color(0xFFFF9F5A)
        ColorTheme.Lime -> Color(0xFFD4F56A)
        ColorTheme.Classic -> Color(0xFFD4F56A)
        ColorTheme.Random -> Color(0xFFB794F6)
    }

private val NearBlack = Color(0xFF0A0A0B)

private fun hsl(h: Float, s: Float, l: Float) =
    Color(ColorUtils.HSLToColor(floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))))

/**
 * Derives the full accent from a fill colour. Text on the fill is always
 * near-black (fills are kept light enough for that); in light mode the ink
 * and heat are darker so they stay readable on white.
 */
fun accentFrom(fill: Color, dark: Boolean): AccentColors {
    val out = FloatArray(3)
    ColorUtils.colorToHSL(fill.toArgb(), out)
    val (h, s) = out[0] to out[1]
    return AccentColors(
        fill = fill,
        on = NearBlack,
        soft = if (dark) hsl(h, minOf(s, 0.45f), 0.14f) else hsl(h, minOf(s, 0.8f), 0.92f),
        ink = if (dark) fill else hsl(h, minOf(s, 0.7f), 0.33f),
        heat = if (dark) fill else hsl(h, minOf(s, 0.65f), 0.5f),
    )
}

/** Neutral accent (ink on grey) for Classic mode's Personal stats card. */
private fun neutralAccent(c: RepColors) = AccentColors(
    fill = c.ink, on = c.bg, soft = c.surface3, ink = c.ink, heat = c.ink,
)

/**
 * Builds the accents for a theme. [randomSeed] picks the colours in Random mode:
 * hues spread around the wheel (golden angle) so neighbours never look alike.
 */
fun appAccents(theme: ColorTheme, colors: RepColors, randomSeed: Long): AppAccents {
    val dark = colors.isDark
    return when (theme) {
        ColorTheme.Classic -> {
            val lime = accentFrom(ColorTheme.Lime.swatch, dark)
            val orange = accentFrom(ColorTheme.Orange.swatch, dark)
            AppAccents(gym = lime, records = lime, diet = orange, stats = neutralAccent(colors), brand = lime)
        }
        ColorTheme.Random -> {
            val rnd = Random(randomSeed)
            val base = rnd.nextFloat() * 360f
            val picks = List(5) { i ->
                accentFrom(hsl(base + i * 137.5f, 0.65f + rnd.nextFloat() * 0.3f, 0.72f), dark)
            }
            AppAccents(gym = picks[0], records = picks[1], diet = picks[2], stats = picks[3], brand = picks[4])
        }
        else -> {
            val a = accentFrom(theme.swatch, dark)
            AppAccents(a, a, a, a, a)
        }
    }
}

val LocalAppAccents = staticCompositionLocalOf {
    val a = accentFrom(ColorTheme.Purple.swatch, true)
    AppAccents(a, a, a, a, a)
}

val RepTheme.accents: AppAccents
    @Composable @ReadOnlyComposable get() = LocalAppAccents.current
