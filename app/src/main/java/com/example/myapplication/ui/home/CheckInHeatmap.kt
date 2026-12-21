package com.example.myapplication.ui.home

import com.example.myapplication.ui.components.measuredLineHeight
import com.example.myapplication.ui.components.measuredWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.dayKey
import com.example.myapplication.ui.theme.RepColors
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Layout numbers shared with HomeScreen so it can size the cards to fit. */
object HeatmapMetrics {
    val Gap = 4.dp
    val Padding = 16.dp

    val MinCell = 13.dp
    val CompactMinCell = 11.dp
    val MaxCell = 22.dp

    /**
     * Number of weeks (columns) and the cell size that fill [cardWidth], with
     * cells at least [minCell]. Cells are whole dp so pixel rounding can't
     * push the last column past the card edge.
     */
    fun grid(cardWidth: Dp, dayLabelWidth: Dp, minCell: Dp = MinCell): Pair<Int, Dp> {
        val avail = (cardWidth - Padding * 2 - dayLabelWidth - Gap - 2.dp).coerceAtLeast(0.dp)
        // At least one week; in very narrow windows (split screen) cells shrink but never go below 1dp.
        val weeks = ((avail + Gap) / (minCell + Gap)).toInt().coerceIn(1, 53)
        val cell = ((avail - Gap * (weeks - 1)) / weeks).value.toInt().coerceAtLeast(1).dp
        return weeks to cell
    }

    /**
     * Total card height for a given cell size. [labelLine] is the height of one
     * line of label text (month names, legend), which grows with the font scale.
     */
    fun cardHeight(cell: Dp, labelLine: Dp, showLegend: Boolean = true): Dp =
        Padding * 2 + labelLine /* months */ + Gap + cell * 7 + Gap * 6 +
            (if (showLegend) 12.dp + labelLine else 0.dp)
}

/** Height of one line of labelMedium text at the current font scale (at least 16dp). */
@Composable
fun labelLineHeight(): Dp = MaterialTheme.typography.labelMedium.measuredLineHeight().coerceAtLeast(16.dp)

/** Width of the weekday letter column: fits the widest letter at the current font scale. */
@Composable
fun dayLabelWidth(): Dp = MaterialTheme.typography.labelSmall.measuredWidth("M", "W", "T", "F", "S").coerceAtLeast(16.dp)

private fun level(count: Int): Int = when {
    count <= 0 -> 0
    count == 1 -> 1
    count <= 3 -> 2
    else -> 3
}

private fun RepColors.levelColor(level: Int, heat: Color): Color = when (level) {
    0 -> surface3
    1 -> lerp(surface3, heat, 0.35f)
    2 -> lerp(surface3, heat, 0.65f)
    else -> heat
}

private class Day(val key: String, val month: Int, val dayOfMonth: Int, val future: Boolean)

/**
 * GitHub-style habit grid: one column per week, one cell per day,
 * shaded by how many times the app was opened that day.
 */
@Composable
fun CheckInHeatmap(
    checkIns: Map<String, Int>,
    weeks: Int,
    cell: Dp,
    modifier: Modifier = Modifier,
    showLegend: Boolean = true,
    weekStartsSunday: Boolean = false,
) {
    val c = RepTheme.colors
    val heat = RepTheme.accents.brand.heat
    val labelLine = labelLineHeight()
    val labelWidth = dayLabelWidth()
    val todayKey = dayKey(Calendar.getInstance())
    val columns = remember(weeks, todayKey, weekStartsSunday) { buildWeeks(weeks, weekStartsSunday) }
    val monthFormat = remember { SimpleDateFormat("MMM", Locale.getDefault()) }
    val dayLabels = if (weekStartsSunday) listOf("S", "", "T", "", "T", "", "S") else listOf("M", "", "W", "", "F", "", "S")

    Surface(
        shape = MaterialTheme.shapes.large,
        color = c.surface1,
        contentColor = c.ink,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(HeatmapMetrics.Padding)) {
            // Month labels, placed over the first column that starts a new month.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(labelLine)
                    .padding(start = labelWidth + HeatmapMetrics.Gap),
            ) {
                monthLabels(columns).forEach { (i, month) ->
                    val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); set(Calendar.MONTH, month) }
                    Text(
                        monthFormat.format(cal.time),
                        style = MaterialTheme.typography.labelMedium,
                        color = c.inkMuted,
                        modifier = Modifier.offset(x = (cell + HeatmapMetrics.Gap) * i),
                    )
                }
            }
            Spacer(Modifier.height(HeatmapMetrics.Gap))

            // The grid
            Row(horizontalArrangement = Arrangement.spacedBy(HeatmapMetrics.Gap)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(HeatmapMetrics.Gap),
                    modifier = Modifier.width(labelWidth),
                ) {
                    dayLabels.forEach { label ->
                        Box(Modifier.height(cell), contentAlignment = Alignment.CenterStart) {
                            // Unbounded so the letter isn't clipped when cells are smaller than
                            // the text line; labels sit on every other row, so they never overlap.
                            Text(
                                label,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.inkMuted,
                                softWrap = false,
                                modifier = Modifier.wrapContentHeight(unbounded = true),
                            )
                        }
                    }
                }
                columns.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(HeatmapMetrics.Gap)) {
                        week.forEach { day ->
                            val count = checkIns[day.key] ?: 0
                            val shape = RoundedCornerShape(4.dp)
                            Box(
                                Modifier
                                    .size(cell)
                                    .background(
                                        if (day.future) Color.Transparent else c.levelColor(level(count), heat),
                                        shape,
                                    )
                                    .then(
                                        if (day.key == todayKey) Modifier.border(2.dp, c.ink, shape) else Modifier,
                                    )
                                    .semantics {
                                        contentDescription = "${day.key}: opened $count times"
                                    },
                            )
                        }
                    }
                }
            }

            if (showLegend) {
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HeatmapMetrics.Gap),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(labelLine),
                ) {
                    Spacer(Modifier.weight(1f))
                    Text("Less", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
                    Spacer(Modifier.width(2.dp))
                    (0..3).forEach {
                        Box(Modifier.size(12.dp).background(c.levelColor(it, heat), RoundedCornerShape(3.dp)))
                    }
                    Spacer(Modifier.width(2.dp))
                    Text("More", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
                }
            }
        }
    }
}

/**
 * (column, month) for each column where a month starts. The first column gets
 * the month it shows only if the next label is far enough away not to collide.
 */
private fun monthLabels(columns: List<List<Day>>): List<Pair<Int, Int>> {
    val starts = columns.mapIndexedNotNull { i, week ->
        week.firstOrNull { it.dayOfMonth == 1 && !it.future }?.let { i to it.month }
    }
    val lead = columns.first().first()
    return if (starts.isEmpty() || starts.first().first >= 3) listOf(0 to lead.month) + starts else starts
}

/** [weeks] columns of 7 days, ending with the current week. */
private fun buildWeeks(weeks: Int, weekStartsSunday: Boolean): List<List<Day>> {
    val today = Calendar.getInstance()
    val todayKey = dayKey(today)
    val start = (today.clone() as Calendar).apply {
        val dow = get(Calendar.DAY_OF_WEEK) // Sunday = 1 … Saturday = 7
        val sinceStart = if (weekStartsSunday) dow - 1 else (dow + 5) % 7
        add(Calendar.DAY_OF_MONTH, -sinceStart - (weeks - 1) * 7)
    }
    var pastToday = false
    return List(weeks) {
        List(7) {
            val key = dayKey(start)
            val day = Day(key, start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH), pastToday)
            if (key == todayKey) pastToday = true
            start.add(Calendar.DAY_OF_MONTH, 1)
            day
        }
    }
}
