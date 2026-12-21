package com.example.myapplication.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp

/**
 * Height of one line of text in this style, measured the way it will be drawn.
 * Computing it from `lineHeight.toDp()` is wrong at large font sizes on Android 14+,
 * where big text is scaled less than small text and line heights follow the font size,
 * so layouts sized that way clip their last line.
 */
@Composable
fun TextStyle.measuredLineHeight(): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val px = remember(this, density) { measurer.measure("Ag", this, softWrap = false).size.height }
    return with(density) { px.toDp() }
}

/** Width of the widest of [texts] in this style, measured the way it will be drawn. */
@Composable
fun TextStyle.measuredWidth(vararg texts: String): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val px = remember(this, density, texts.toList()) {
        texts.maxOfOrNull { measurer.measure(it, this, softWrap = false).size.width } ?: 0
    }
    return with(density) { px.toDp() }
}
