package com.example.myapplication.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.CalorieRange
import com.example.myapplication.data.EnergyUnit
import com.example.myapplication.data.GramRange
import com.example.myapplication.ui.diet.calorieStatus
import com.example.myapplication.ui.diet.energyLabel
import com.example.myapplication.ui.diet.formatEnergy
import com.example.myapplication.ui.diet.isOverTarget
import com.example.myapplication.ui.diet.gramText
import com.example.myapplication.ui.diet.proteinStatus
import com.example.myapplication.ui.diet.rangeText
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import kotlin.math.roundToInt

/** What the home rings show: today's food against the day's goals (custom or recommended). */
data class DietToday(
    val eatenKcal: Double,
    val proteinG: Double,
    val calories: CalorieRange?,
    val protein: GramRange?,
    val energyUnit: EnergyUnit,
)

/** Calories eaten today as a ring that fills toward the target. Tap to open Diet. */
@Composable
fun CaloriesRing(diet: DietToday, onClick: () -> Unit, compact: Boolean, modifier: Modifier = Modifier) {
    val u = diet.energyUnit
    val unit = energyLabel(u)
    val eaten = formatEnergy(diet.eatenKcal, u, exact = true)
    val target = diet.calories
    val status = if (target == null) "Set a goal in Diet" else calorieStatus(diet.eatenKcal, target, u, short = true)
    // Not shown on the tile (kept small), but read out with it.
    val of = if (target == null) "no target yet" else "of ${rangeText(target, u)} $unit"
    RingTile(
        icon = RepIcons.Bolt,
        accent = RepTheme.accents.diet,
        label = "Calories",
        value = eaten,
        amount = diet.eatenKcal,
        low = target?.let { it.exact ?: it.low.toDouble() },
        high = target?.let { it.exact ?: it.high.toDouble() },
        status = status,
        spoken = "Calories today $eaten $unit, $of. $status.",
        // Judged on the rounded numbers, like the status, so the two never disagree.
        showOver = target != null && isOverTarget(diet.eatenKcal, target, u),
        onClick = onClick,
        compact = compact,
        modifier = modifier,
    )
}

/** Protein eaten today as a ring that fills toward the target. Tap to open Diet. */
@Composable
fun ProteinRing(diet: DietToday, onClick: () -> Unit, compact: Boolean, modifier: Modifier = Modifier) {
    val g = diet.proteinG.roundToInt()
    val target = diet.protein
    val status = if (target == null) "Set a goal in Diet" else proteinStatus(diet.proteinG, target, short = true)
    // Not shown on the tile (kept small), but read out with it.
    val of = if (target == null) "no target yet" else "of ${gramText(target)} g"
    RingTile(
        icon = RepIcons.Dumbbell,
        accent = RepTheme.accents.gym,
        label = "Protein",
        value = "$g",
        amount = diet.proteinG,
        low = target?.low?.toDouble(),
        high = target?.high?.toDouble(),
        status = status,
        spoken = "Protein today $g grams, $of. $status.",
        // A single (custom) protein goal is a minimum: going past it isn't "over".
        showOver = target != null && target.low < target.high && g > target.high,
        onClick = onClick,
        compact = compact,
        modifier = modifier,
    )
}

/**
 * A half-width tile the same size as Streak and BMI: badge and label on top, then a ring
 * with today's amount in it, and how that compares with the goal beside it.
 */
@Composable
private fun RingTile(
    icon: ImageVector,
    accent: AccentColors,
    label: String,
    value: String,
    amount: Double,
    low: Double?,
    high: Double?,
    status: String,
    spoken: String,
    /** Draw a second lap for amounts past the top of the target. */
    showOver: Boolean,
    onClick: () -> Unit,
    compact: Boolean,
    modifier: Modifier,
) {
    val c = RepTheme.colors
    val type = MaterialTheme.typography
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = c.surface1,
        contentColor = c.ink,
        modifier = modifier.clearAndSetSemantics {
            contentDescription = spoken
            role = Role.Button
            onClick(label = "Open diet") { onClick(); true }
        },
    ) {
        Column(Modifier.fillMaxSize().padding(tilePadding(compact))) {
            TileBadgeRow(icon, accent.fill, accent.on, if (compact) label else label.uppercase())
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            // The ring fills the height, but never more than 45% of the width: when large text
            // makes the tiles tall, the status beside it would otherwise be squeezed out.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                val ringSize = minOf(maxHeight, maxWidth * 0.45f)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(ringSize)) {
                        Ring(amount, low, high, accent, showOver, Modifier.fillMaxSize())
                        // Shrinks to fit inside the ring, at any font size.
                        FitText(
                            value,
                            type.titleMedium.copy(color = c.ink, textAlign = TextAlign.Center),
                            maxLines = 1,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    // Just the status: the target is on the Diet page, one tap away.
                    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                        if (status.first().isDigit()) {
                            // "2,900 kcal to go": the number big, the rest small under it, like the
                            // tiles above. On one line it wrapped and left "go" on its own.
                            Column {
                                FitText(status.substringBefore(' '), type.titleLarge.copy(color = c.ink), maxLines = 1)
                                FitText(status.substringAfter(' '), type.labelMedium.copy(color = c.inkMuted), maxLines = 1)
                            }
                        } else {
                            FitText(status, type.titleSmall.copy(color = c.ink), maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FitText(text: String, style: TextStyle, maxLines: Int, modifier: Modifier = Modifier) {
    // The smallest size is set in dp, not sp: an sp minimum doubles at 200% font size and
    // then can't shrink far enough to fit, cutting "12,970" to "12,9".
    val min = with(LocalDensity.current) { 7.dp.toSp() }
    BasicText(
        text,
        // Line height relative to the font size, so it shrinks along with the text; a fixed
        // one (as in the theme styles) stays tall and the text drops to the smallest size.
        style = style.copy(lineHeight = 1.25.em),
        maxLines = maxLines,
        autoSize = TextAutoSize.StepBased(minFontSize = min, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        modifier = modifier,
    )
}

/**
 * One lap of the ring is the top of the target. The end of the lap, from the bottom of the
 * target range to the top, is tinted, so "in range" is when the fill reaches the tint.
 * Past the target, a second lap shows how far over.
 */
@Composable
private fun Ring(amount: Double, low: Double?, high: Double?, accent: AccentColors, showOver: Boolean, modifier: Modifier) {
    val c = RepTheme.colors
    Canvas(modifier) {
        val stroke = (size.minDimension * 0.12f).coerceAtLeast(4.dp.toPx())
        val inset = stroke / 2
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        drawArc(c.surface3, 0f, 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        if (high == null || high <= 0) return@Canvas
        if (low != null && low < high) {
            // The target range: the stretch of the lap from the bottom of the range to the top.
            val start = (360.0 * low / high).toFloat()
            drawArc(accent.soft, -90f + start, 360f - start, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
        }
        val fraction = (amount / high).toFloat()
        if (fraction > 0f) {
            drawArc(
                accent.fill, -90f, 360f * fraction.coerceAtMost(1f), useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        if (fraction > 1f && showOver) {
            // The second lap in the text colour (the accent's own shades can match the fill),
            // with a thin gap in the tile's colour where it starts, so it reads as a new lap.
            val sweep = 360f * (fraction - 1f).coerceAtMost(1f)
            val gap = 2.dp.toPx()
            drawArc(
                c.surface1, -90f, sweep, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke + gap * 2, cap = StrokeCap.Round),
            )
            drawArc(
                c.ink, -90f, sweep, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }
}
