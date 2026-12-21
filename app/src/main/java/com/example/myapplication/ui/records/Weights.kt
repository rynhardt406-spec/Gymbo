package com.example.myapplication.ui.records

import com.example.myapplication.data.PrEntry
import com.example.myapplication.data.WeightUnit
import java.util.Locale
import kotlin.math.roundToLong

private const val LB_PER_KG = 2.2046226218

/** Weights are stored in kg; these convert to and from the unit chosen in Settings. */
fun WeightUnit.fromKg(kg: Double): Double = if (this == WeightUnit.Lb) kg * LB_PER_KG else kg
fun WeightUnit.toKg(value: Double): Double = if (this == WeightUnit.Lb) value / LB_PER_KG else value
val WeightUnit.symbol: String get() = if (this == WeightUnit.Lb) "lb" else "kg"

/** Step for the +/- weight buttons: the smallest common plate jump. */
val WeightUnit.step: Double get() = if (this == WeightUnit.Lb) 5.0 else 2.5

/** At most one decimal, no trailing ".0". */
fun formatNumber(value: Double): String {
    val rounded = (value * 10).roundToLong() / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else String.format(Locale.getDefault(), "%.1f", rounded)
}

fun formatWeight(kg: Double, unit: WeightUnit): String = "${formatNumber(unit.fromKg(kg))} ${unit.symbol}"

fun formatSet(entry: PrEntry, unit: WeightUnit): String = "${formatWeight(entry.kg, unit)} × ${entry.reps}"

/**
 * Number for an editable field: always plain ASCII digits with '.', whatever the locale,
 * so it can be parsed back (some locales format with non-Latin digits).
 */
fun formatInput(value: Double): String {
    val rounded = (value * 10).roundToLong() / 10.0
    return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else String.format(Locale.ROOT, "%.1f", rounded)
}

/** Parses what the user typed, accepting a comma as the decimal mark. */
fun parseNumber(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()
