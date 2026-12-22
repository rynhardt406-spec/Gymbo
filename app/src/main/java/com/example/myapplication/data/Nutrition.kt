package com.example.myapplication.data

import kotlin.math.roundToInt

/** What the user wants their weight to do. */
enum class DietGoal(val label: String) { Lose("Weight loss"), Maintain("Maintenance"), Bulk("Bulk") }

/** Physical activity level (PAL) multipliers used with Mifflin–St Jeor. */
enum class ActivityLevel(val label: String, val detail: String, val factor: Double) {
    Sedentary("Sedentary", "Desk job, little or no exercise", 1.2),
    Light("Lightly active", "Exercise 1–3 days a week", 1.375),
    Moderate("Moderately active", "Exercise 3–5 days a week", 1.55),
    Very("Very active", "Hard exercise 6–7 days a week", 1.725),
    Extreme("Extremely active", "Training twice a day, or a physical job", 1.9),
}

/**
 * A range of daily calories (kcal), low to high. A custom goal is a single number; [exact]
 * then holds it unrounded, so a goal typed in kJ is shown back as it was typed.
 */
data class CalorieRange(val low: Int, val high: Int, val exact: Double? = null) {
    companion object {
        fun single(kcal: Double) = CalorieRange(kcal.roundToInt(), kcal.roundToInt(), kcal)
    }
}

data class CalorieTargets(
    /** Basal metabolic rate: energy used at complete rest (kcal/day). */
    val bmr: Double,
    /** Total daily energy expenditure: BMR × activity, the calories that keep weight steady. */
    val maintenance: Double,
    val range: CalorieRange,
    /** Expected change in kg per week at each end of the range (negative = loss). */
    val weeklyKgLow: Double,
    val weeklyKgHigh: Double,
    /** True if the low end was raised to the safe minimum intake. */
    val hitFloor: Boolean,
)

/** Energy in 1 kg of body weight change, roughly (Hall 2008 uses ~7,700 kcal/kg). */
private const val KcalPerKg = 7700.0

/** Mifflin–St Jeor (1990) BMR in kcal/day. The most accurate common equation for adults. */
fun mifflinStJeor(kg: Double, cm: Double, age: Int, sex: Sex): Double =
    10 * kg + 6.25 * cm - 5 * age + if (sex == Sex.Male) 5 else -161

/** Lowest daily intake recommended without medical supervision. */
fun minimumIntake(sex: Sex): Int = if (sex == Sex.Male) 1500 else 1200

/**
 * Daily calorie range for a goal:
 * - Weight loss: 10–20% below maintenance (about 0.25–0.75 kg a week for most people),
 *   never below [minimumIntake].
 * - Maintenance: within 5% of maintenance.
 * - Bulk: 5–15% above maintenance, a lean bulk that limits fat gain.
 * Rounded to the nearest 50 kcal: the estimate isn't more precise than that.
 */
fun calorieTargets(kg: Double, cm: Double, age: Int, sex: Sex, activity: ActivityLevel, goal: DietGoal): CalorieTargets {
    val bmr = mifflinStJeor(kg, cm, age, sex)
    val tdee = bmr * activity.factor
    val (lowF, highF) = when (goal) {
        DietGoal.Lose -> 0.80 to 0.90
        DietGoal.Maintain -> 0.95 to 1.05
        DietGoal.Bulk -> 1.05 to 1.15
    }
    var low = round50(tdee * lowF)
    var high = round50(tdee * highF)
    var hitFloor = false
    if (goal == DietGoal.Lose) {
        val floor = minimumIntake(sex)
        if (low < floor) {
            low = floor
            hitFloor = true
        }
        if (high < floor) high = floor
    }
    // Weekly change at each end; the lower intake gives the bigger loss (or smaller gain).
    val weekly = { kcal: Int -> (kcal - tdee) * 7 / KcalPerKg }
    return CalorieTargets(bmr, tdee, CalorieRange(low, high), weekly(low), weekly(high), hitFloor)
}

private fun round50(x: Double): Int = (x / 50).roundToInt() * 50

const val KjPerKcal = 4.184

/** A daily protein range in grams, and the body weight it was worked out from. */
data class ProteinTarget(
    val lowG: Int,
    val highG: Int,
    /** g per kg of [basisKg], low and high. */
    val perKgLow: Double,
    val perKgHigh: Double,
    /** The weight the range is based on: body weight, capped as below. */
    val basisKg: Double,
    /** True if [basisKg] is the BMI-27 reference weight rather than actual body weight. */
    val capped: Boolean,
)

/** BMI above which protein is worked out from a reference weight instead of actual weight. */
private const val ProteinBasisBmi = 27.0

/**
 * Daily protein for someone who trains, in g per kg of body weight:
 * - Weight loss: 1.8–2.4 g/kg. Higher protein while eating less helps keep muscle.
 * - Maintenance and bulk: 1.6–2.2 g/kg. Gains level off around 1.6 g/kg (Morton et al. 2018
 *   meta-analysis), with 2.2 g/kg covering people who respond more.
 * Per-kg targets overshoot for people carrying a lot of fat, so above BMI 27 the weight
 * used is capped at the weight that would give BMI 27 at their height. 27 rather than 25
 * so muscular lifters, whose BMI reads high, aren't under-counted.
 * Rounded to the nearest 5 g.
 */
fun proteinTarget(kg: Double, cm: Double, goal: DietGoal): ProteinTarget {
    val m = cm / 100
    val cap = ProteinBasisBmi * m * m
    val basis = minOf(kg, cap)
    val (lo, hi) = if (goal == DietGoal.Lose) 1.8 to 2.4 else 1.6 to 2.2
    return ProteinTarget(round5(basis * lo), round5(basis * hi), lo, hi, basis, kg > cap)
}

private fun round5(x: Double): Int = (x / 5).roundToInt() * 5

/** A daily protein range in grams, low to high (equal for a single custom goal). */
data class GramRange(val low: Int, val high: Int)

/**
 * The goals the food tracker and home rings measure against: the user's own custom goal
 * where they set one, otherwise the recommendation. Either may be null when there's no
 * custom goal and Personal stats doesn't have what the recommendation needs.
 */
data class DailyTargets(
    val calories: CalorieRange?,
    val protein: GramRange?,
    /** The recommendation, for showing alongside a custom goal. */
    val recommended: CalorieTargets?,
    val recommendedProtein: ProteinTarget?,
    /** True when [calories] / [protein] are the user's own goal rather than the recommendation. */
    val customCalories: Boolean,
    val customProtein: Boolean,
)

fun dailyTargets(
    stats: BodyStats,
    goal: DietGoal,
    activity: ActivityLevel,
    customKcal: Double?,
    customProteinG: Int?,
): DailyTargets {
    val kg = stats.latestWeight?.value
    val cm = stats.heightCm
    val age = stats.age
    val sex = stats.sex
    // Protein only needs weight and height, so it can show before age and sex are set.
    val protein = if (kg != null && cm != null) proteinTarget(kg, cm, goal) else null
    val calories = if (kg != null && cm != null && age != null && sex != null) {
        calorieTargets(kg, cm, age, sex, activity, goal)
    } else {
        null
    }
    return DailyTargets(
        calories = customKcal?.let(CalorieRange::single) ?: calories?.range,
        protein = customProteinG?.let { GramRange(it, it) } ?: protein?.let { GramRange(it.lowG, it.highG) },
        recommended = calories,
        recommendedProtein = protein,
        customCalories = customKcal != null,
        customProtein = customProteinG != null,
    )
}
