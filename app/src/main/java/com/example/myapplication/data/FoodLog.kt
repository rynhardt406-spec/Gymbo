package com.example.myapplication.data

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * One food eaten. [day] is the local date it was logged (dayKey), which is what resets daily.
 * [proteinG] is optional: null when the user didn't enter it.
 */
data class FoodEntry(
    val id: String,
    val day: String,
    val time: Long,
    val name: String,
    val kcal: Double,
    val proteinG: Double? = null,
)

/** Entries older than this are dropped when saving; only today is shown. */
private const val KeepDays = 30

/** Saves the food log as JSON in SharedPreferences, on this device. */
class FoodLogStore(context: Context) {
    private val prefs = context.getSharedPreferences("food_log", Context.MODE_PRIVATE)

    fun load(): List<FoodEntry> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull()
        if (arr == null) {
            backup(raw)
            return emptyList()
        }
        var damaged = false
        val list = (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                FoodEntry(
                    id = o.optString("id").ifEmpty { newId() },
                    day = o.getString("day"),
                    time = o.getLong("time"),
                    name = o.optString("name"),
                    kcal = o.getDouble("kcal").also { require(it >= 0 && it.isFinite()) },
                    proteinG = if (o.has("protein")) o.getDouble("protein").also { require(it >= 0 && it.isFinite()) } else null,
                )
            }.onFailure { damaged = true }.getOrNull()
        }
        // Keep an untouched copy of anything unreadable, so the next save can't destroy it.
        if (damaged) backup(raw)
        return list
    }

    fun save(entries: List<FoodEntry>) {
        val cutoff = dayKey(Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -KeepDays) })
        val arr = JSONArray()
        // Day keys are yyyy-MM-dd, so string order is date order.
        entries.filter { it.day >= cutoff }.forEach {
            val o = JSONObject().put("id", it.id).put("day", it.day).put("time", it.time).put("name", it.name).put("kcal", it.kcal)
            it.proteinG?.let { p -> o.put("protein", p) }
            arr.put(o)
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private fun backup(raw: String) {
        if (!prefs.contains(BACKUP_KEY)) prefs.edit().putString(BACKUP_KEY, raw).apply()
    }

    private companion object {
        const val KEY = "entries"
        const val BACKUP_KEY = "entries_unreadable_backup"
    }
}

/** A food the user has logged before, offered for one-tap re-adding. */
data class RecentFood(val name: String, val kcal: Double, val proteinG: Double?)

/** Food log state. A ViewModel so it survives rotation; every change is saved at once. */
class FoodLogViewModel(app: Application) : AndroidViewModel(app) {
    private val store = FoodLogStore(app)

    var entries by mutableStateOf(store.load())
        private set

    private fun update(new: List<FoodEntry>) {
        entries = new
        store.save(new)
    }

    /** Today's entries, oldest first. */
    fun on(day: String): List<FoodEntry> = entries.filter { it.day == day }.sortedBy { it.time }

    fun add(name: String, kcal: Double, proteinG: Double?): FoodEntry {
        val now = Calendar.getInstance()
        val e = FoodEntry(newId(), dayKey(now), now.timeInMillis, name.trim(), kcal, proteinG)
        update(entries + e)
        return e
    }

    fun remove(id: String): FoodEntry? {
        val e = entries.firstOrNull { it.id == id } ?: return null
        update(entries.filterNot { it.id == id })
        return e
    }

    fun restore(e: FoodEntry) {
        if (entries.any { it.id == e.id }) return
        update(entries + e)
    }

    /** Distinct named foods, most recent first, with the calories last used for each. */
    fun recent(limit: Int = 6): List<RecentFood> =
        entries.asSequence()
            .filter { it.name.isNotBlank() }
            .sortedByDescending { it.time }
            .distinctBy { it.name.lowercase() }
            .take(limit)
            .map { RecentFood(it.name, it.kcal, it.proteinG) }
            .toList()
}
