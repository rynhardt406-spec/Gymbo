package com.example.myapplication

import com.example.myapplication.data.WeightUnit
import com.example.myapplication.data.Workout
import com.example.myapplication.data.WorkoutExercise
import com.example.myapplication.data.cleanName
import com.example.myapplication.data.freeName
import com.example.myapplication.data.isNameFree
import com.example.myapplication.data.withExercise
import com.example.myapplication.ui.workouts.formatPlan
import com.example.myapplication.ui.workouts.suggestions
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WorkoutsTest {
    @Before fun englishNumbers() = Locale.setDefault(Locale.US)

    private val bench = WorkoutExercise("b", "Bench press", 62.5, 3, 10)
    private val pullUp = WorkoutExercise("p", "Pull-up", 0.0, 4, 8)
    private val push = Workout("1", "Push day", listOf(bench))
    private val pull = Workout("2", "Pull day", listOf(pullUp))

    @Test fun planShowsWeightSetsAndReps() {
        assertEquals("62.5 kg · 3 × 10", formatPlan(bench, WeightUnit.Kg))
        assertEquals("137.8 lb · 3 × 10", formatPlan(bench, WeightUnit.Lb))
        assertEquals("Bodyweight · 4 × 8", formatPlan(pullUp, WeightUnit.Kg))
    }

    @Test fun namesAreCleanedAndUnique() {
        assertEquals("Leg day", cleanName("  Leg   day "))
        val all = listOf(push, pull)
        assertFalse(all.isNameFree(" push  DAY"))
        assertTrue(all.isNameFree("Push day", exceptId = "1"))
        assertFalse(all.isNameFree("Pull day", exceptId = "1"))
    }

    @Test fun restoredNameNeverClashes() {
        assertEquals("Leg day", listOf(push, pull).freeName("Leg day"))
        assertEquals("Push day (2)", listOf(push.copy(name = "push DAY")).freeName("Push day"))
        assertEquals("Push day (3)", listOf(push, pull.copy(name = "Push day (2)")).freeName("Push day"))
    }

    @Test fun savingAnExerciseAddsOrReplaces() {
        assertEquals(listOf(bench, pullUp), push.withExercise(pullUp).exercises)
        val heavier = bench.copy(kg = 65.0)
        assertEquals(listOf(heavier), push.withExercise(heavier).exercises)
    }

    @Test fun suggestionsSkipWhatTheWorkoutHas() {
        assertEquals(listOf("Pull-up", "Squat"), suggestions(push, listOf(push, pull), listOf("bench PRESS", "Squat", "pull-up")))
    }
}
