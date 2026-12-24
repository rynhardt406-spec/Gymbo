package com.example.myapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.example.myapplication.data.ColorTheme
import androidx.compose.ui.unit.dp

// Radius grows with size: xs 8, sm 12, md 16, lg 24, xl 28.
private val RepShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Maps Rep tokens onto Material 3 roles so stock components (sheets, dialogs, fields) match. */
private fun RepColors.toColorScheme(brand: AccentColors): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = brand.ink,
        onPrimary = if (isDark) brand.on else surface1,
        primaryContainer = brand.soft,
        onPrimaryContainer = brand.ink,
        secondary = eatInk,
        onSecondary = if (isDark) onEat else surface1,
        secondaryContainer = eatSoft,
        onSecondaryContainer = eatInk,
        background = bg,
        onBackground = ink,
        surface = surface1,
        onSurface = ink,
        surfaceVariant = surface2,
        onSurfaceVariant = inkMuted,
        surfaceContainerLowest = bg,
        surfaceContainerLow = surface1,
        surfaceContainer = surface1,
        surfaceContainerHigh = surface2,
        surfaceContainerHighest = surface3,
        outline = lineStrong,
        outlineVariant = line,
        error = danger,
        onError = surface1,
        errorContainer = dangerSoft,
        onErrorContainer = danger,
        scrim = scrim,
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    amoled: Boolean = false,
    colorTheme: ColorTheme = ColorTheme.Purple,
    randomSeed: Long = 0L,
    content: @Composable () -> Unit,
) {
    val colors = when {
        !darkTheme -> LightRepColors
        amoled -> AmoledRepColors
        else -> DarkRepColors
    }
    val accents = remember(colors, colorTheme, randomSeed) { appAccents(colorTheme, colors, randomSeed) }
    CompositionLocalProvider(LocalRepColors provides colors, LocalAppAccents provides accents) {
        MaterialTheme(
            colorScheme = colors.toColorScheme(accents.brand),
            typography = Typography,
            shapes = RepShapes,
            content = content,
        )
    }
}
