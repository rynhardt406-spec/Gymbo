package com.example.myapplication.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.dayKey
import com.example.myapplication.ui.theme.RepTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow


val ChartHeight: Dp = 180.dp

/** One point on a [TimeChart]: a value at a moment in time. */
data class ChartPoint(val time: Long, val value: Double)

/**
 * One series over time, drawn in the Rep style: recessive grid, a 2dp line, ringed
 * markers, and a tap/drag tooltip. One series, so no legend: the card around it names it.
 *
 * @param points sorted oldest first, values already in the display unit.
 * @param stepped draw a step line (a record holds until the next one) that runs on to today;
 *   otherwise a straight line that stops at the last point.
 * @param formatValue formats axis values.
 * @param tooltip second tooltip line for a point (the first is its date).
 * @param fill tint under a stepped line; leave null for a line chart whose axis doesn't start at 0.
 */
@Composable
fun TimeChart(
    points: List<ChartPoint>,
    color: Color,
    description: String,
    formatValue: (Double) -> String,
    tooltip: (Int) -> String,
    modifier: Modifier = Modifier,
    stepped: Boolean = false,
    fill: Color? = null,
    lastTime: Long = points.lastOrNull()?.time ?: 0L,
) {
    val c = RepTheme.colors
    if (points.isEmpty()) return

    val measurer = rememberTextMeasurer()
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = c.inkMuted)
    val tipDateStyle = MaterialTheme.typography.labelSmall.copy(color = c.inkMuted)
    val tipStyle = MaterialTheme.typography.labelMedium.copy(color = c.ink)
    var active by remember(points) { mutableStateOf<Int?>(null) }

    val values = points.map { it.value }
    val ticks = niceTicks(values.min(), values.max())
    val yMin = ticks.first()
    val yMax = ticks.last()
    val now = System.currentTimeMillis()
    val xMin = points.first().time
    val xMax = max(now, lastTime)
    val dateFormat = SimpleDateFormat("d MMM", Locale.getDefault())
    val yearFormat = SimpleDateFormat("d MMM yyyy", Locale.getDefault())
    val thisYear = Calendar.getInstance().get(Calendar.YEAR)
    val todayKey = dayKey(Calendar.getInstance())
    fun dateLabel(t: Long) =
        when {
            dayOf(t) == todayKey -> "Today"
            // Dates from another year carry the year, so the axis is never ambiguous.
            Calendar.getInstance().apply { timeInMillis = t }.get(Calendar.YEAR) != thisYear -> yearFormat.format(Date(t))
            else -> dateFormat.format(Date(t))
        }
    val leftLabel = dateLabel(xMin)
    val rightLabel = dateLabel(xMax)

    // Geometry shared by drawing and touch handling.
    val tickLabels = ticks.map(formatValue)
    val tickWidth = tickLabels.maxOf { measurer.measure(it, axisStyle).size.width }
    val xLabelHeight = measurer.measure("0", axisStyle).size.height

    fun plotLeft(density: Float) = tickWidth + 8 * density
    fun plotRight(width: Float, density: Float) = width - 8 * density
    // When every point is from the same day there's no timeline to draw: space the
    // points evenly instead (one point sits in the middle) and don't run a line to today.
    val sameDay = dayOf(xMin) == dayOf(xMax)
    fun xOf(i: Int, width: Float, density: Float): Float {
        val left = plotLeft(density) + 8 * density
        val right = plotRight(width, density)
        if (sameDay) return left + (right - left) * (i + 1) / (points.size + 1)
        return left + (points[i].time - xMin).toFloat() / (xMax - xMin) * (right - left)
    }
    fun nearest(x: Float, width: Float, density: Float): Int =
        points.indices.minBy { abs(xOf(it, width, density) - x) }

    // Every point gets a marker while they're few; with many, only the latest one does.
    val markAll = points.size <= 30

    // Taller with larger system fonts, so the axis labels and tooltip still have room.
    val chartHeight = ChartHeight * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(chartHeight)
            .semantics { contentDescription = description }
            .pointerInput(points) {
                detectTapGestures { pos ->
                    val i = nearest(pos.x, size.width.toFloat(), density)
                    active = if (active == i) null else i
                }
            }
            .pointerInput(points) {
                detectHorizontalDragGestures(
                    onDragStart = { pos -> active = nearest(pos.x, size.width.toFloat(), density) },
                ) { change, _ ->
                    change.consume()
                    active = nearest(change.position.x, size.width.toFloat(), density)
                }
            },
    ) {
        val d = density
        val left = plotLeft(d)
        val right = plotRight(size.width, d)
        val top = 8 * d
        val bottom = size.height - xLabelHeight - 8 * d
        fun yOf(v: Double) = bottom - ((v - yMin) / (yMax - yMin)).toFloat() * (bottom - top)

        // Recessive grid and y labels.
        ticks.forEachIndexed { i, t ->
            val y = yOf(t)
            drawLine(c.line, Offset(left, y), Offset(size.width, y), strokeWidth = 1 * d)
            val layout = measurer.measure(tickLabels[i], axisStyle)
            drawText(layout, topLeft = Offset(tickWidth - layout.size.width.toFloat(), y - layout.size.height / 2f))
        }

        // X labels: first point on the left, today (or the last point) on the right.
        val labelY = size.height - xLabelHeight.toFloat()
        val leftLayout = measurer.measure(leftLabel, axisStyle)
        if (sameDay) {
            drawText(leftLayout, topLeft = Offset((left + right - leftLayout.size.width) / 2, labelY))
        } else {
            val rightLayout = measurer.measure(rightLabel, axisStyle)
            // Only draw the start date if it fits beside the end date (big fonts, narrow screens).
            if (leftLayout.size.width + rightLayout.size.width + 12 * d <= right - left) {
                drawText(leftLayout, topLeft = Offset(left, labelY))
            }
            drawText(rightLayout, topLeft = Offset(right - rightLayout.size.width, labelY))
        }

        val xs = points.indices.map { xOf(it, size.width, d) }
        val ys = values.map { yOf(it) }
        val line = Path().apply {
            moveTo(xs[0], ys[0])
            for (i in 1 until points.size) {
                if (stepped) lineTo(xs[i], ys[i - 1])
                lineTo(xs[i], ys[i])
            }
            if (stepped && !sameDay) lineTo(right, ys.last())
        }
        if (fill != null) {
            val area = Path().apply {
                addPath(line)
                lineTo(if (stepped && !sameDay) right else xs.last(), bottom)
                lineTo(xs[0], bottom)
                close()
            }
            drawPath(area, fill)
        }
        drawPath(line, color, style = Stroke(width = 2 * d, cap = StrokeCap.Round, join = StrokeJoin.Round))

        // Crosshair for the touched point.
        val a = active
        if (a != null) {
            drawLine(c.lineStrong, Offset(xs[a], top), Offset(xs[a], bottom), strokeWidth = 1 * d)
        }

        // Markers with a surface ring so they separate from the line.
        points.indices.forEach { i ->
            if (!markAll && i != a && i != points.lastIndex) return@forEach
            val r = if (i == a) 6f else 4f
            drawCircle(c.surface1, radius = (r + 2) * d, center = Offset(xs[i], ys[i]))
            drawCircle(color, radius = r * d, center = Offset(xs[i], ys[i]))
        }

        // Tooltip: date, then the value line. Kept inside the chart.
        if (a != null) {
            val p = points[a]
            val pad = 8 * d
            // Wraps instead of running off the chart on narrow screens or with big fonts.
            val maxText = Constraints(maxWidth = max(1, (size.width - pad * 2).toInt()))
            val dateLayout = measurer.measure(
                SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(p.time)),
                tipDateStyle,
                constraints = maxText,
            )
            val valueLayout = measurer.measure(tooltip(a), tipStyle, constraints = maxText)
            val w = max(dateLayout.size.width, valueLayout.size.width) + pad * 2
            val h = dateLayout.size.height + valueLayout.size.height + pad * 2
            // max(0, …): at large font sizes the tooltip can be wider than the chart.
            val x = (xs[a] - w / 2).coerceIn(0f, max(0f, size.width - w))
            val aboveY = ys[a] - h - 12 * d
            val y = if (aboveY >= 0f) aboveY else (ys[a] + 12 * d).coerceAtMost(size.height - h)
            drawRoundRect(c.surface3, Offset(x, y), Size(w, h), CornerRadius(8 * d))
            drawText(dateLayout, topLeft = Offset(x + pad, y + pad))
            drawText(valueLayout, topLeft = Offset(x + pad, y + pad + dateLayout.size.height))
        }
    }
}
private fun dayOf(t: Long): String = dayKey(Calendar.getInstance().apply { timeInMillis = t })

/** 3–5 round tick values covering [lo, hi] with some headroom. */
private fun niceTicks(lo: Double, hi: Double): List<Double> {
    var a = lo
    var b = hi
    if (b - a < 1e-6) {
        val pad = max(5.0, a * 0.1)
        a -= pad
        b += pad
    } else {
        val pad = (b - a) * 0.15
        a -= pad
        b += pad
    }
    a = max(0.0, a)
    val raw = (b - a) / 3
    val magnitude = 10.0.pow(floor(log10(raw)))
    val step = listOf(1.0, 2.0, 2.5, 5.0, 10.0).map { it * magnitude }.first { it >= raw }
    val start = floor(a / step) * step
    val end = ceil(b / step) * step
    return generateSequence(start) { it + step }.takeWhile { it <= end + step / 2 }.toList()
}
