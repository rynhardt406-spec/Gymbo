package com.example.myapplication.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Rep colour tokens. Dark (and its AMOLED variant) come from the Rep design
 * system; Light is derived from it, keeping the same roles and contrast rules.
 *
 * Accent naming: `train`/`eat` are fills (buttons, badges) with `onTrain`/`onEat`
 * on top. `trainInk`/`eatInk` are for accent-coloured text and icons sitting on
 * a surface; in dark they equal the fill, in light they are darker so they stay
 * readable on white.
 */
@Immutable
data class RepColors(
    val isDark: Boolean,
    val bg: Color,
    val surface1: Color,
    val surface2: Color,
    val surface3: Color,
    val line: Color,
    val lineStrong: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkDisabled: Color,
    val train: Color,
    val trainSoft: Color,
    val onTrain: Color,
    val trainInk: Color,
    val eat: Color,
    val eatSoft: Color,
    val onEat: Color,
    val eatInk: Color,
    val heat: Color,
    val danger: Color,
    val dangerSoft: Color,
    val scrim: Color,
)

val DarkRepColors = RepColors(
    isDark = true,
    bg = Color(0xFF0A0A0B),
    surface1 = Color(0xFF141416),
    surface2 = Color(0xFF1C1C1F),
    surface3 = Color(0xFF26262B),
    line = Color(0xFF2A2A2F),
    lineStrong = Color(0xFF6E6E78),
    ink = Color(0xFFF4F4F5),
    inkMuted = Color(0xFFA1A1AA),
    inkDisabled = Color(0xFF5C5C64),
    train = Color(0xFFD4F56A),
    trainSoft = Color(0xFF262E10),
    onTrain = Color(0xFF0A0A0B),
    trainInk = Color(0xFFD4F56A),
    eat = Color(0xFFFF9F5A),
    eatSoft = Color(0xFF3A2414),
    onEat = Color(0xFF0A0A0B),
    eatInk = Color(0xFFFF9F5A),
    heat = Color(0xFFD4F56A),
    danger = Color(0xFFFF6464),
    dangerSoft = Color(0xFF3A1616),
    scrim = Color(0x99000000),
)

/** Dark with a pure black background for OLED screens; everything else shared. */
val AmoledRepColors = DarkRepColors.copy(
    bg = Color(0xFF000000),
    surface1 = Color(0xFF0D0D0E),
    surface2 = Color(0xFF161618),
    surface3 = Color(0xFF202024),
    line = Color(0xFF222226),
)

val LightRepColors = RepColors(
    isDark = false,
    bg = Color(0xFFF4F4F5),
    surface1 = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF0F0F2),
    surface3 = Color(0xFFE4E4E7),
    line = Color(0xFFE4E4E7),
    lineStrong = Color(0xFF8B8B95),
    ink = Color(0xFF0A0A0B),
    inkMuted = Color(0xFF5B5B65),
    inkDisabled = Color(0xFFA1A1AA),
    train = Color(0xFFD4F56A),
    trainSoft = Color(0xFFEAF6C4),
    onTrain = Color(0xFF0A0A0B),
    trainInk = Color(0xFF4B6A00),
    eat = Color(0xFFFF9F5A),
    eatSoft = Color(0xFFFFE6D2),
    onEat = Color(0xFF0A0A0B),
    eatInk = Color(0xFFA84A00),
    heat = Color(0xFF86BC12),
    danger = Color(0xFFC62828),
    dangerSoft = Color(0xFFFDE2E2),
    scrim = Color(0x66000000),
)

val LocalRepColors = staticCompositionLocalOf { DarkRepColors }

object RepTheme {
    val colors: RepColors
        @Composable @ReadOnlyComposable get() = LocalRepColors.current
}
