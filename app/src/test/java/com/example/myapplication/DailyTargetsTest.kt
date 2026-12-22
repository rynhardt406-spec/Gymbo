package com.example.myapplication

import com.example.myapplication.data.ActivityLevel
import com.example.myapplication.data.BodyStats
import com.example.myapplication.data.CalorieRange
import com.example.myapplication.data.DietGoal
import com.example.myapplication.data.EnergyUnit
import com.example.myapplication.data.GramRange
import com.example.myapplication.data.KjPerKcal
import com.example.myapplication.data.Measurement
import com.example.myapplication.data.Sex
import com.example.myapplication.data.dailyTargets
import com.example.myapplication.ui.diet.calorieStatus
import com.example.myapplication.ui.diet.isOverTarget
import com.example.myapplication.ui.diet.proteinStatus
import com.example.myapplication.ui.diet.rangeText
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DailyTargetsTest {
    @Before fun englishNumbers() = Locale.setDefault(Locale.US)

    private val full = BodyStats(
        sex = Sex.Male,
        heightCm = 193.0,
        birthDateUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            add(Calendar.YEAR, -20)
            add(Calendar.DAY_OF_MONTH, -10)
        }.timeInMillis,
        weights = listOf(Measurement("w", 1L, 85.0)),
    )

    @Test fun recommendationWhenNoCustomGoal() {
        val t = dailyTargets(full, DietGoal.Maintain, ActivityLevel.Moderate, null, null)
        assertEquals(t.recommended!!.range, t.calories)
        assertEquals(GramRange(t.recommendedProtein!!.lowG, t.recommendedProtein!!.highG), t.protein)
        assertFalse(t.customCalories)
        assertFalse(t.customProtein)
    }

    @Test fun customGoalsOverrideEachOnTheirOwn() {
        val t = dailyTargets(full, DietGoal.Bulk, ActivityLevel.Moderate, 2600.0, null)
        assertEquals(CalorieRange.single(2600.0), t.calories)
        assertTrue(t.customCalories)
        // Protein still follows the recommendation.
        assertFalse(t.customProtein)
        assertEquals(t.recommendedProtein!!.lowG, t.protein!!.low)
    }

    @Test fun customGoalWorksWithoutPersonalStats() {
        val none = dailyTargets(BodyStats(), DietGoal.Maintain, ActivityLevel.Moderate, null, null)
        assertNull(none.calories)
        assertNull(none.protein)
        val custom = dailyTargets(BodyStats(), DietGoal.Maintain, ActivityLevel.Moderate, 2000.0, 150)
        assertEquals(CalorieRange.single(2000.0), custom.calories)
        assertEquals(GramRange(150, 150), custom.protein)
        assertNull(custom.recommended)
    }

    @Test fun calorieStatusForRangeAndSingleGoal() {
        val range = CalorieRange(2900, 3200)
        assertEquals("1,650–1,950 kcal to go", calorieStatus(1250.0, range, EnergyUnit.Kcal))
        assertEquals("1,650 kcal to go", calorieStatus(1250.0, range, EnergyUnit.Kcal, short = true))
        assertEquals("In range", calorieStatus(3000.0, range, EnergyUnit.Kcal, short = true))
        assertEquals("100 kcal over", calorieStatus(3300.0, range, EnergyUnit.Kcal, short = true))
        val single = CalorieRange.single(2600.0)
        assertEquals("100 kcal to go", calorieStatus(2500.0, single, EnergyUnit.Kcal))
        assertEquals("On target", calorieStatus(2600.0, single, EnergyUnit.Kcal))
        assertEquals("1 kcal over your target", calorieStatus(2601.0, single, EnergyUnit.Kcal))
    }

    @Test fun goalTypedInKjIsShownAsTyped() {
        // Stored as a Float in settings, so check it survives that too.
        val goal = CalorieRange.single((8375 / KjPerKcal).toFloat().toDouble())
        assertEquals("8,375", rangeText(goal, EnergyUnit.Kj))
        assertEquals("On target", calorieStatus(8375 / KjPerKcal, goal, EnergyUnit.Kj))
        assertEquals("5 kJ to go", calorieStatus(8370 / KjPerKcal, goal, EnergyUnit.Kj))
    }

    @Test fun ringIsOnlyOverWhenTheStatusSaysSo() {
        val goal = CalorieRange.single(8370 / KjPerKcal)
        assertFalse(isOverTarget(8370 / KjPerKcal, goal, EnergyUnit.Kj))
        assertTrue(isOverTarget(8371 / KjPerKcal, goal, EnergyUnit.Kj))
        val range = CalorieRange(2900, 3200)
        assertFalse(isOverTarget(3200.4, range, EnergyUnit.Kcal))
        assertTrue(isOverTarget(3201.0, range, EnergyUnit.Kcal))
    }

    @Test fun singleProteinGoalIsAMinimum() {
        assertEquals("115 g to go", proteinStatus(65.0, GramRange(180, 180)))
        assertEquals("Goal reached", proteinStatus(180.0, GramRange(180, 180)))
        assertEquals("Goal reached", proteinStatus(240.0, GramRange(180, 180)))
        assertEquals("Above range", proteinStatus(195.0, GramRange(135, 185), short = true))
        assertEquals("70 g to go", proteinStatus(65.0, GramRange(135, 185), short = true))
        assertEquals("70–120 g to go", proteinStatus(65.0, GramRange(135, 185)))
    }
}
