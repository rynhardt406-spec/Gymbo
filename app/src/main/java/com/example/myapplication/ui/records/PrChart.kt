package com.example.myapplication.ui.records

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.myapplication.data.Exercise
import com.example.myapplication.data.WeightUnit
import com.example.myapplication.ui.components.ChartHeight
import com.example.myapplication.ui.components.ChartPoint
import com.example.myapplication.ui.components.TimeChart
import com.example.myapplication.ui.theme.AccentColors

val PrChartHeight = ChartHeight

/**
 * Step line of the personal record (estimated 1-rep max) over time. It only steps up
 * on the day a record was set, then runs flat to today. Tap or drag to see a record's set.
 */
@Composable
fun PrChart(exercise: Exercise, unit: WeightUnit, accent: AccentColors, modifier: Modifier = Modifier) {
    val records = exercise.progression
    if (records.isEmpty()) return
    val best = records.last()
    val description = buildString {
        append("${exercise.name} record graph. ")
        if (records.size == 1) {
            append("One record: ${formatSet(best, unit)}.")
        } else {
            append("${records.size} records, from ${formatSet(records.first(), unit)} to ${formatSet(best, unit)}, ")
            append("estimated 1-rep max up from ${formatWeight(records.first().e1rm, unit)} to ${formatWeight(best.e1rm, unit)}.")
        }
    }
    TimeChart(
        points = records.map { ChartPoint(it.time, unit.fromKg(it.e1rm)) },
        color = accent.ink,
        fill = accent.fill.copy(alpha = 0.12f),
        stepped = true,
        lastTime = exercise.entries.maxOf { it.time },
        description = description,
        formatValue = ::formatNumber,
        tooltip = { i -> "${formatSet(records[i], unit)}  ·  ≈ ${formatWeight(records[i].e1rm, unit)}" },
        modifier = modifier,
    )
}
