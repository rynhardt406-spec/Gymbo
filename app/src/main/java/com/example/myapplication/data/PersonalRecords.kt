package com.example.myapplication.data

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** One logged set. Weight is always stored in kilograms. */
data class PrEntry(val id: String, val time: Long, val kg: Double, val reps: Int) {
    /** Estimated one-rep max (Epley), so sets with different reps can be compared. */
    val e1rm: Double get() = if (reps <= 1) kg else kg * (1 + reps / 30.0)
}

data class Exercise(val id: String, val name: String, val entries: List<PrEntry>) {
    /** The current record: the last step of [progression], so it always matches the graph. */
    val best: PrEntry? get() = progression.lastOrNull()

    /**
     * Sets that raised the best at the time they were logged, oldest first:
     * the personal-record line, which only goes up.
     */
    val progression: List<PrEntry>
        get() {
            var best = Double.NEGATIVE_INFINITY
            return entries.sortedBy { it.time }.filter { e -> (e.e1rm > best).also { if (it) best = e.e1rm } }
        }
}

val DefaultExercises = listOf("Bench press", "Squat", "Deadlift")

/** Saves exercises and their sets as JSON in SharedPreferences, on this device. */
class PrStore(context: Context) {
    private val prefs = context.getSharedPreferences("personal_records", Context.MODE_PRIVATE)

    fun load(): List<Exercise> {
        val raw = prefs.getString(KEY, null)
            ?: return DefaultExercises.map { Exercise(newId(), it, emptyList()) }
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val entries = o.getJSONArray("entries")
                Exercise(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    entries = List(entries.length()) { j ->
                        val e = entries.getJSONObject(j)
                        PrEntry(e.getString("id"), e.getLong("time"), e.getDouble("kg"), e.getInt("reps"))
                    },
                )
            }
        }.getOrElse { DefaultExercises.map { Exercise(newId(), it, emptyList()) } }
    }

    fun save(exercises: List<Exercise>) {
        val arr = JSONArray()
        exercises.forEach { ex ->
            val entries = JSONArray()
            ex.entries.forEach { e ->
                entries.put(JSONObject().put("id", e.id).put("time", e.time).put("kg", e.kg).put("reps", e.reps))
            }
            arr.put(JSONObject().put("id", ex.id).put("name", ex.name).put("entries", entries))
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private companion object {
        const val KEY = "exercises"
    }
}

fun newId(): String = UUID.randomUUID().toString()

/** Result of logging a set, so the screen can say whether it was a new record. */
data class LogResult(val exerciseName: String, val entry: PrEntry, val isNewBest: Boolean)

/** Personal records state. A ViewModel so edits survive rotation; every change is saved at once. */
class PersonalRecordsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = PrStore(app)

    var exercises by mutableStateOf(store.load())
        private set

    var selectedId by mutableStateOf(exercises.firstOrNull()?.id)
        private set

    private fun update(new: List<Exercise>) {
        exercises = new
        store.save(new)
        if (new.none { it.id == selectedId }) selectedId = new.firstOrNull()?.id
    }

    fun select(id: String) {
        selectedId = id
    }

    /** Adds an exercise and selects it. Returns false if the name is blank or already used. */
    fun addExercise(name: String): Boolean {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty() || exercises.any { it.name.equals(clean, ignoreCase = true) }) return false
        val ex = Exercise(newId(), clean, emptyList())
        update(exercises + ex)
        selectedId = ex.id
        return true
    }

    /** Removes an exercise; returns what's needed to undo it. */
    fun removeExercise(id: String): Pair<Int, Exercise>? {
        val index = exercises.indexOfFirst { it.id == id }
        if (index < 0) return null
        val removed = exercises[index]
        update(exercises.filterNot { it.id == id })
        return index to removed
    }

    fun restoreExercise(index: Int, exercise: Exercise) {
        if (exercises.any { it.id == exercise.id }) return
        val sameName = exercises.firstOrNull { it.name.equals(exercise.name, ignoreCase = true) }
        if (sameName != null) {
            // Re-added under the same name since it was removed: bring the old sets back into it.
            val known = sameName.entries.map { it.id }.toSet()
            update(exercises.map { if (it.id == sameName.id) it.copy(entries = it.entries + exercise.entries.filter { e -> e.id !in known }) else it })
            selectedId = sameName.id
            return
        }
        update(exercises.toMutableList().apply { add(index.coerceIn(0, size), exercise) })
        selectedId = exercise.id
    }

    fun logSet(exerciseId: String, kg: Double, reps: Int): LogResult? {
        val ex = exercises.firstOrNull { it.id == exerciseId } ?: return null
        val entry = PrEntry(newId(), System.currentTimeMillis(), kg, reps)
        val isNewBest = ex.best.let { it == null || entry.e1rm > it.e1rm }
        update(exercises.map { if (it.id == exerciseId) it.copy(entries = it.entries + entry) else it })
        selectedId = exerciseId
        return LogResult(ex.name, entry, isNewBest)
    }

    fun removeEntry(exerciseId: String, entryId: String): PrEntry? {
        val entry = exercises.firstOrNull { it.id == exerciseId }?.entries?.firstOrNull { it.id == entryId } ?: return null
        update(exercises.map { ex -> if (ex.id == exerciseId) ex.copy(entries = ex.entries.filterNot { it.id == entryId }) else ex })
        return entry
    }

    fun restoreEntry(exerciseId: String, entry: PrEntry) {
        update(
            exercises.map { ex ->
                if (ex.id == exerciseId && ex.entries.none { it.id == entry.id }) ex.copy(entries = ex.entries + entry) else ex
            },
        )
    }
}
