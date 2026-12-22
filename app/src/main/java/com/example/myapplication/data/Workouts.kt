package com.example.myapplication.data

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject

/** One planned exercise. Weight is always stored in kilograms; 0 means bodyweight. */
data class WorkoutExercise(val id: String, val name: String, val kg: Double, val sets: Int, val reps: Int)

data class Workout(val id: String, val name: String, val exercises: List<WorkoutExercise>)

/** Trims a typed name and collapses repeated spaces. */
fun cleanName(name: String): String = name.trim().replace(Regex("\\s+"), " ")

/** True if [name] is free, ignoring case. [exceptId] is the workout being renamed. */
fun List<Workout>.isNameFree(name: String, exceptId: String? = null): Boolean =
    none { it.id != exceptId && it.name.equals(cleanName(name), ignoreCase = true) }

/** [name] if it's free, otherwise the first free one of "name (2)", "name (3)"… */
fun List<Workout>.freeName(name: String): String =
    if (isNameFree(name)) name else generateSequence(2) { it + 1 }.map { "$name ($it)" }.first { isNameFree(it) }

/** Replaces the exercise with the same id, or adds it at the end. */
fun Workout.withExercise(e: WorkoutExercise): Workout =
    if (exercises.any { it.id == e.id }) {
        copy(exercises = exercises.map { if (it.id == e.id) e else it })
    } else {
        copy(exercises = exercises + e)
    }

/** Saves workouts as JSON in SharedPreferences, on this device. */
class WorkoutStore(context: Context) {
    private val prefs = context.getSharedPreferences("workouts", Context.MODE_PRIVATE)

    fun load(): List<Workout> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        // Read each workout and exercise on its own, so one bad value loses only that item.
        var damaged = false
        val arr = runCatching { JSONArray(raw) }.onFailure { damaged = true }.getOrNull() ?: JSONArray()
        val loaded = (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val list = o.optJSONArray("exercises") ?: JSONArray()
                Workout(
                    id = o.optString("id").ifEmpty { newId() },
                    name = o.getString("name"),
                    exercises = (0 until list.length()).mapNotNull { j ->
                        runCatching {
                            val e = list.getJSONObject(j)
                            WorkoutExercise(
                                id = e.optString("id").ifEmpty { newId() },
                                name = e.getString("name"),
                                kg = e.getDouble("kg").also { require(it >= 0 && it.isFinite()) },
                                sets = e.getInt("sets").also { require(it > 0) },
                                reps = e.getInt("reps").also { require(it > 0) },
                            )
                        }.onFailure { damaged = true }.getOrNull()
                    },
                )
            }.onFailure { damaged = true }.getOrNull()
        }
        // Keep an untouched copy of anything unreadable, so the next save can't destroy it.
        if (damaged && !prefs.contains(BACKUP_KEY)) prefs.edit().putString(BACKUP_KEY, raw).apply()
        return loaded
    }

    fun save(workouts: List<Workout>) {
        val arr = JSONArray()
        workouts.forEach { w ->
            val list = JSONArray()
            w.exercises.forEach { e ->
                list.put(
                    JSONObject().put("id", e.id).put("name", e.name).put("kg", e.kg).put("sets", e.sets).put("reps", e.reps),
                )
            }
            arr.put(JSONObject().put("id", w.id).put("name", w.name).put("exercises", list))
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private companion object {
        const val KEY = "workouts"
        const val BACKUP_KEY = "workouts_unreadable_backup"
    }
}

/** Workouts state. A ViewModel so edits survive rotation; every change is saved at once. */
class WorkoutsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = WorkoutStore(app)

    var workouts by mutableStateOf(store.load())
        private set

    private fun update(new: List<Workout>) {
        workouts = new
        store.save(new)
    }

    private fun edit(id: String, change: (Workout) -> Workout) =
        update(workouts.map { if (it.id == id) change(it) else it })

    /** Adds an empty workout. Returns null if the name is blank or already used. */
    fun addWorkout(name: String): Workout? {
        val clean = cleanName(name)
        if (clean.isEmpty() || !workouts.isNameFree(clean)) return null
        return Workout(newId(), clean, emptyList()).also { update(workouts + it) }
    }

    fun renameWorkout(id: String, name: String) {
        val clean = cleanName(name)
        if (clean.isNotEmpty() && workouts.isNameFree(clean, exceptId = id)) edit(id) { it.copy(name = clean) }
    }

    /** Removes a workout; returns what's needed to undo it. */
    fun removeWorkout(id: String): Pair<Int, Workout>? {
        val index = workouts.indexOfFirst { it.id == id }
        if (index < 0) return null
        val removed = workouts[index]
        update(workouts - removed)
        return index to removed
    }

    fun restoreWorkout(index: Int, workout: Workout) {
        if (workouts.any { it.id == workout.id }) return
        // The name may have been used again since it was removed.
        val restored = workout.copy(name = workouts.freeName(workout.name))
        update(workouts.toMutableList().apply { add(index.coerceIn(0, size), restored) })
    }

    /** Adds the exercise, or replaces the one with the same id. */
    fun saveExercise(workoutId: String, exercise: WorkoutExercise) = edit(workoutId) { it.withExercise(exercise) }

    fun removeExercise(workoutId: String, exerciseId: String): Pair<Int, WorkoutExercise>? {
        val list = workouts.firstOrNull { it.id == workoutId }?.exercises ?: return null
        val index = list.indexOfFirst { it.id == exerciseId }
        if (index < 0) return null
        edit(workoutId) { it.copy(exercises = list - list[index]) }
        return index to list[index]
    }

    fun restoreExercise(workoutId: String, index: Int, exercise: WorkoutExercise) = edit(workoutId) { w ->
        if (w.exercises.any { it.id == exercise.id }) {
            w
        } else {
            w.copy(exercises = w.exercises.toMutableList().apply { add(index.coerceIn(0, size), exercise) })
        }
    }
}
