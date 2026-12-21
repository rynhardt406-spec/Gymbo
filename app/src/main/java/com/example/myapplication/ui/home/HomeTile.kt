package com.example.myapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.myapplication.ui.components.measuredLineHeight
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.RepTheme

private val TilePadding = 16.dp
private val CompactPadding = 12.dp
private val BadgeSize = 28.dp
private val BarHeight = 6.dp

/**
 * Height of the half-width tiles at the bottom of the home screen, from measured text
 * line heights so the tiles grow with the font scale instead of clipping. [compact] is
 * the short-screen layout: tighter padding, a smaller number and no footer row.
 */
@Composable
fun homeTileHeight(compact: Boolean): Dp {
    val type = MaterialTheme.typography
    val label = type.labelMedium.measuredLineHeight()
    val number = maxOf(valueStyle(compact).measuredLineHeight(), type.titleMedium.measuredLineHeight())
    val top = maxOf(BadgeSize, label)
    return if (compact) {
        CompactPadding * 2 + top + 6.dp + number + 8.dp + BarHeight
    } else {
        TilePadding * 2 + top + 8.dp + number + 10.dp + BarHeight + 8.dp + label
    }
}

@Composable
private fun valueStyle(compact: Boolean) =
    if (compact) MaterialTheme.typography.displaySmall else MaterialTheme.typography.displayMedium

/**
 * The shared layout of a bottom tile, top to bottom: a badge with a label, a big number
 * with a unit, a thin bar, and a footer line. In [compact] mode the footer replaces the
 * label beside the badge (the badge's icon already says what the tile is).
 */
@Composable
fun HomeTileContent(
    icon: ImageVector,
    badgeFill: Color,
    badgeOn: Color,
    label: String,
    value: String,
    valueColor: Color,
    unit: String?,
    footer: String,
    compact: Boolean,
    /** Drawn in a full-width box [BarHeight] tall; a marker may overhang it. */
    bar: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    val c = RepTheme.colors
    Column(Modifier.fillMaxSize().padding(if (compact) CompactPadding else TilePadding)) {
        TileBadgeRow(icon, badgeFill, badgeOn, if (compact) footer else label.uppercase())
        Spacer(Modifier.height(if (compact) 6.dp else 8.dp))
        ValueWithUnit(value, valueStyle(compact), valueColor, unit)
        Spacer(Modifier.height(if (compact) 8.dp else 10.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().height(BarHeight), content = bar)
        if (compact) return@Column
        Spacer(Modifier.height(8.dp))
        // Two lines at most: at very large font sizes the tile grows rather than cutting it off.
        Text(
            footer,
            style = MaterialTheme.typography.labelMedium,
            color = c.inkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The top row of a bottom tile: a round icon badge and a one-line label. */
@Composable
internal fun TileBadgeRow(icon: ImageVector, badgeFill: Color, badgeOn: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(BadgeSize).background(badgeFill, CircleShape),
        ) {
            Icon(icon, contentDescription = null, tint = badgeOn, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = RepTheme.colors.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Padding inside a bottom tile. */
internal fun tilePadding(compact: Boolean) = if (compact) CompactPadding else TilePadding

/**
 * A big number with a smaller unit after it, sharing a baseline. If both don't fit the
 * width, the unit is left out rather than cut to "d…". A custom layout (not
 * BoxWithConstraints) so the equal-height row around the tiles can measure it.
 */
@Composable
private fun ValueWithUnit(value: String, style: TextStyle, color: Color, unit: String?) {
    val gap = 6.dp
    Layout(
        content = {
            Text(value, style = style, color = color, maxLines = 1, softWrap = false)
            if (unit != null) {
                Text(unit, style = MaterialTheme.typography.titleMedium, color = RepTheme.colors.inkMuted, maxLines = 1, softWrap = false)
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val v = measurables[0].measure(loose)
        val u = measurables.getOrNull(1)?.measure(loose.copy(maxWidth = Constraints.Infinity))
        val gapPx = gap.roundToPx()
        val showUnit = u != null && v.width + gapPx + u.width <= constraints.maxWidth
        val vBase = v[FirstBaseline]
        val uBase = if (showUnit) u!![FirstBaseline] else 0
        val top = maxOf(vBase, uBase)
        val height = if (showUnit) maxOf(top - vBase + v.height, top - uBase + u!!.height) else v.height
        val width = if (showUnit) v.width + gapPx + u!!.width else v.width
        layout(width.coerceAtMost(constraints.maxWidth), height) {
            v.placeRelative(0, top - vBase)
            if (showUnit) u!!.placeRelative(v.width + gapPx, top - uBase)
        }
    }
}
