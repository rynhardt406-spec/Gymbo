package com.example.myapplication

import com.example.myapplication.data.ActivityLevel
import com.example.myapplication.data.DietGoal
import com.example.myapplication.data.Sex
import com.example.myapplication.data.calorieTargets
import com.example.myapplication.data.mifflinStJeor
import com.example.myapplication.data.proteinTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionTest {
    @Test fun mifflinStJeorMatchesPublishedFormula() {
        // Men: 10W + 6.25H − 5A + 5; women: … − 161.
        assertEquals(1951.25, mifflinStJeor(85.0, 193.0, 22, Sex.Male), 1e-9)
        assertEquals(1320.25, mifflinStJeor(60.0, 165.0, 30, Sex.Female), 1e-9)
    }

    @Test fun rangesPerGoal() {
        // TDEE = 1951.25 × 1.55 = 3024.44
        val lose = calorieTargets(85.0, 193.0, 22, Sex.Male, ActivityLevel.Moderate, DietGoal.Lose)
        assertEquals(3024.44, lose.maintenance, 0.01)
        assertEquals(2400, lose.range.low)   // 0.80 × TDEE = 2419.5 → nearest 50
        assertEquals(2700, lose.range.high)  // 0.90 × TDEE = 2722.0
        assertEquals(-0.568, lose.weeklyKgLow, 0.001)
        assertEquals(-0.295, lose.weeklyKgHigh, 0.001)
        assertFalse(lose.hitFloor)

        val keep = calorieTargets(85.0, 193.0, 22, Sex.Male, ActivityLevel.Moderate, DietGoal.Maintain)
        assertEquals(2850, keep.range.low)   // 2873.2
        assertEquals(3200, keep.range.high)  // 3175.7

        val bulk = calorieTargets(85.0, 193.0, 22, Sex.Male, ActivityLevel.Moderate, DietGoal.Bulk)
        assertEquals(3200, bulk.range.low)   // 3175.7
        assertEquals(3500, bulk.range.high)  // 3478.1
        assertTrue(bulk.weeklyKgLow > 0 && bulk.weeklyKgHigh > bulk.weeklyKgLow)
    }

    @Test fun weightLossNeverBelowSafeMinimum() {
        // Small, inactive woman: TDEE ≈ 1292, so 80–90% would be under 1,200.
        val t = calorieTargets(45.0, 150.0, 30, Sex.Female, ActivityLevel.Sedentary, DietGoal.Lose)
        assertTrue(t.hitFloor)
        assertEquals(1200, t.range.low)
        assertEquals(1200, t.range.high)
        val m = calorieTargets(70.0, 175.0, 40, Sex.Male, ActivityLevel.Sedentary, DietGoal.Lose)
        assertTrue(m.range.low >= 1500)
    }

    @Test fun moreActivityMeansMoreCalories() {
        val levels = ActivityLevel.entries.map {
            calorieTargets(70.0, 175.0, 30, Sex.Male, it, DietGoal.Maintain).maintenance
        }
        assertEquals(levels.sorted(), levels)
    }

    @Test fun proteinPerGoal() {
        // 85 kg at 193 cm (BMI 22.8): actual weight is used.
        val bulk = proteinTarget(85.0, 193.0, DietGoal.Bulk)
        assertFalse(bulk.capped)
        assertEquals(135, bulk.lowG)   // 1.6 × 85 = 136 → nearest 5
        assertEquals(185, bulk.highG)  // 2.2 × 85 = 187
        val cut = proteinTarget(85.0, 193.0, DietGoal.Lose)
        assertEquals(155, cut.lowG)    // 1.8 × 85 = 153
        assertEquals(205, cut.highG)   // 2.4 × 85 = 204
        assertEquals(bulk, proteinTarget(85.0, 193.0, DietGoal.Maintain))
    }

    @Test fun proteinUsesReferenceWeightAboveBmi27() {
        // 130 kg at 175 cm (BMI 42): based on 27 × 1.75² = 82.7 kg, not 130 kg.
        val t = proteinTarget(130.0, 175.0, DietGoal.Lose)
        assertTrue(t.capped)
        assertEquals(82.69, t.basisKg, 0.01)
        assertEquals(150, t.lowG)   // 1.8 × 82.7 = 148.8
        assertEquals(200, t.highG)  // 2.4 × 82.7 = 198.5
        // No jump at the cap: just under and just over give nearly the same answer.
        val under = proteinTarget(82.6, 175.0, DietGoal.Lose)
        val over = proteinTarget(82.8, 175.0, DietGoal.Lose)
        assertTrue(kotlin.math.abs(under.highG - over.highG) <= 5)
    }
}
