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
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** One dated measurement: body weight (kg), resting heart rate (bpm) or VO2 max (ml/kg/min). */
data class Measurement(val id: String, val time: Long, val value: Double)

/** Sex at birth, used where reference data differs by sex (child BMI, body fat estimate). */
enum class Sex(val label: String) { Male("Male"), Female("Female") }

data class BodyStats(
    val sex: Sex? = null,
    /** Height in centimetres. */
    val heightCm: Double? = null,
    /** Date of birth as UTC midnight millis (what the date picker returns). */
    val birthDateUtc: Long? = null,
    val weights: List<Measurement> = emptyList(),
    val restingHr: List<Measurement> = emptyList(),
    val vo2Max: List<Measurement> = emptyList(),
) {
    val latestWeight: Measurement? get() = weights.maxByOrNull { it.time }
    val latestRestingHr: Measurement? get() = restingHr.maxByOrNull { it.time }
    val latestVo2Max: Measurement? get() = vo2Max.maxByOrNull { it.time }

    /** Age in whole years today, or null without a birth date. */
    val age: Int? get() = ageMonths?.let { (it / 12).toInt() }

    /**
     * Age today in months, with the part-month as a fraction (days into the current month
     * over that month's length). Child BMI percentiles change month by month, so this is
     * more precise than whole years.
     */
    val ageMonths: Double?
        get() {
            val birth = birthDateUtc ?: return null
            val b = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = birth }
            val now = Calendar.getInstance()
            var months = (now.get(Calendar.YEAR) - b.get(Calendar.YEAR)) * 12 +
                (now.get(Calendar.MONTH) - b.get(Calendar.MONTH))
            var days = now.get(Calendar.DAY_OF_MONTH) - b.get(Calendar.DAY_OF_MONTH)
            if (days < 0) {
                months--
                val prev = (now.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                days += prev.getActualMaximum(Calendar.DAY_OF_MONTH)
            }
            if (months < 0) return null
            return months + days / now.getActualMaximum(Calendar.DAY_OF_MONTH).toDouble()
        }

    /** Body mass index from the latest weight and height: kg / m². */
    val bmi: Double?
        get() {
            val kg = latestWeight?.value ?: return null
            val m = (heightCm ?: return null) / 100
            return if (m > 0) kg / (m * m) else null
        }
}

/**
 * BMI weight bands. For adults the edges are WHO BMI values (18.5, 25, 30); for ages 2 to 19
 * they're CDC BMI-for-age percentiles (5th, 85th, 95th), which differ by sex.
 */
enum class BmiBand(val label: String, val adultUpTo: Double, val childUpTo: Double) {
    Underweight("Underweight", 18.5, 5.0),
    Healthy("Healthy", 25.0, 85.0),
    Overweight("Overweight", 30.0, 95.0),
    Obese("Obese", Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

    companion object {
        /**
         * Band for an adult BMI. It's judged on the value rounded to one decimal, the way it's
         * shown, so a BMI shown as 25.0 never reads "Healthy".
         */
        fun ofAdult(bmi: Double): BmiBand = roundBmi(bmi).let { r -> entries.first { r < it.adultUpTo } }

        fun ofPercentile(percentile: Double): BmiBand = entries.first { percentile < it.childUpTo }
    }
}

/** BMI rounded to one decimal, as shown and as clinical cut-offs are applied. */
fun roundBmi(bmi: Double): Double = (bmi * 10).roundToInt() / 10.0

/** What a BMI means for this person, given their age and sex. */
sealed interface BmiResult {
    val bmi: Double

    /** 20 and over: WHO adult bands, the same for men and women. */
    data class Adult(override val bmi: Double, val band: BmiBand, val bodyFat: Double?) : BmiResult

    /** 2 to 19: CDC BMI-for-age percentile for their sex and age in months. */
    data class Child(override val bmi: Double, val percentile: Double, val band: BmiBand) : BmiResult

    /** Under 20 without a sex chosen: the percentile can't be worked out. */
    data class NeedsSex(override val bmi: Double) : BmiResult

    /** Under 2: BMI isn't used; doctors use weight-for-length instead. */
    data class TooYoung(override val bmi: Double) : BmiResult
}

/** Months at which adult BMI bands take over from the child percentiles (age 20, as CDC uses). */
const val AdultFromMonths = 240.0

fun BodyStats.bmiResult(): BmiResult? {
    val bmi = bmi ?: return null
    val months = ageMonths
    if (months == null || months >= AdultFromMonths) {
        val fat = if (sex != null && age != null) estimateBodyFat(bmi, age!!, sex) else null
        return BmiResult.Adult(bmi, BmiBand.ofAdult(bmi), fat)
    }
    if (months < 24) return BmiResult.TooYoung(bmi)
    val s = sex ?: return BmiResult.NeedsSex(bmi)
    val p = bmiPercentile(bmi, months, s) ?: return BmiResult.NeedsSex(bmi)
    return BmiResult.Child(bmi, p, BmiBand.ofPercentile(p))
}

/**
 * CDC BMI-for-age percentile (0 to 100) using the LMS method: z = ((BMI/M)^L − 1) / (L·S),
 * with L, M and S interpolated to the exact age in months. Null outside 24 to 240.5 months.
 */
fun bmiPercentile(bmi: Double, ageMonths: Double, sex: Sex): Double? {
    val table = if (sex == Sex.Male) BoysBmiLms else GirlsBmiLms
    val rows = table.size / 4
    if (bmi <= 0 || ageMonths < table[0] || ageMonths > table[(rows - 1) * 4]) return null
    var i = 0
    while (i < rows - 2 && table[(i + 1) * 4] <= ageMonths) i++
    val a0 = table[i * 4]
    val a1 = table[(i + 1) * 4]
    val t = ((ageMonths - a0) / (a1 - a0)).coerceIn(0.0, 1.0)
    fun col(c: Int) = table[i * 4 + c] + (table[(i + 1) * 4 + c] - table[i * 4 + c]) * t
    val l = col(1)
    val m = col(2)
    val s = col(3)
    val z = if (abs(l) < 1e-9) ln(bmi / m) / s else ((bmi / m).pow(l) - 1) / (l * s)
    return normalCdf(z) * 100
}

/** Standard normal CDF (Abramowitz & Stegun 7.1.26 erf, error below 1.5e-7). */
private fun normalCdf(z: Double): Double {
    val x = abs(z) / sqrt(2.0)
    val t = 1 / (1 + 0.3275911 * x)
    val erf = 1 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * exp(-x * x)
    return if (z >= 0) (1 + erf) / 2 else (1 - erf) / 2
}

/**
 * Adult body fat % from BMI, age and sex (Deurenberg et al. 1991):
 * 1.20 × BMI + 0.23 × age − 10.8 × (1 for men, 0 for women) − 5.4. About ±4% for most
 * people, and it reads high for muscular people, as BMI does.
 */
fun estimateBodyFat(bmi: Double, age: Int, sex: Sex): Double {
    val male = if (sex == Sex.Male) 1 else 0
    return (1.20 * bmi + 0.23 * age - 10.8 * male - 5.4).coerceAtLeast(2.0)
}

/**
 * VO2 max estimate from resting heart rate (Uth et al. 2004): 15.3 × HRmax / HRrest,
 * with HRmax = 208 − 0.7 × age (Tanaka). A rough estimate, not a lab test.
 */
fun estimateVo2Max(age: Int, restingBpm: Double): Double? {
    if (restingBpm <= 0) return null
    val maxHr = 208 - 0.7 * age
    return (15.3 * maxHr / restingBpm * 10).roundToInt() / 10.0
}

/** Saves body stats as JSON in SharedPreferences, on this device. */
class BodyStatsStore(context: Context) {
    private val prefs = context.getSharedPreferences("body_stats", Context.MODE_PRIVATE)

    fun load(): BodyStats {
        val raw = prefs.getString(KEY, null) ?: return BodyStats()
        val o = runCatching { JSONObject(raw) }.getOrNull()
        if (o == null) {
            backup(raw)
            return BodyStats()
        }
        var damaged = false
        fun list(name: String): List<Measurement> {
            val arr = o.optJSONArray(name) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i ->
                runCatching {
                    val e = arr.getJSONObject(i)
                    Measurement(
                        id = e.optString("id").ifEmpty { newId() },
                        time = e.getLong("time"),
                        value = e.getDouble("value").also { require(it > 0 && it.isFinite()) },
                    )
                }.onFailure { damaged = true }.getOrNull()
            }
        }
        val stats = BodyStats(
            sex = o.optString("sex").let { name -> Sex.entries.firstOrNull { it.name == name } },
            heightCm = o.optDouble("heightCm").takeIf { it.isFinite() && it > 0 },
            birthDateUtc = if (o.has("birthDateUtc")) o.optLong("birthDateUtc") else null,
            weights = list("weights"),
            restingHr = list("restingHr"),
            vo2Max = list("vo2Max"),
        )
        // Keep an untouched copy of anything unreadable, so the next save can't destroy it.
        if (damaged) backup(raw)
        return stats
    }

    fun save(stats: BodyStats) {
        fun arr(list: List<Measurement>) = JSONArray().apply {
            list.forEach { put(JSONObject().put("id", it.id).put("time", it.time).put("value", it.value)) }
        }
        val o = JSONObject()
            .put("weights", arr(stats.weights))
            .put("restingHr", arr(stats.restingHr))
            .put("vo2Max", arr(stats.vo2Max))
        stats.sex?.let { o.put("sex", it.name) }
        stats.heightCm?.let { o.put("heightCm", it) }
        stats.birthDateUtc?.let { o.put("birthDateUtc", it) }
        prefs.edit().putString(KEY, o.toString()).apply()
    }

    private fun backup(raw: String) {
        if (!prefs.contains(BACKUP_KEY)) prefs.edit().putString(BACKUP_KEY, raw).apply()
    }

    private companion object {
        const val KEY = "stats"
        const val BACKUP_KEY = "stats_unreadable_backup"
    }
}

/** Which dated series a measurement belongs to. */
enum class Metric { Weight, RestingHr, Vo2Max }

/** Body stats state. A ViewModel so edits survive rotation; every change is saved at once. */
class BodyStatsViewModel(app: Application) : AndroidViewModel(app) {
    private val store = BodyStatsStore(app)

    var stats by mutableStateOf(store.load())
        private set

    private fun update(new: BodyStats) {
        stats = new
        store.save(new)
    }

    fun setSex(sex: Sex?) = update(stats.copy(sex = sex))

    fun setHeight(cm: Double?) = update(stats.copy(heightCm = cm))

    fun setBirthDate(utcMillis: Long?) = update(stats.copy(birthDateUtc = utcMillis))

    private fun BodyStats.series(metric: Metric) = when (metric) {
        Metric.Weight -> weights
        Metric.RestingHr -> restingHr
        Metric.Vo2Max -> vo2Max
    }

    private fun BodyStats.with(metric: Metric, list: List<Measurement>) = when (metric) {
        Metric.Weight -> copy(weights = list)
        Metric.RestingHr -> copy(restingHr = list)
        Metric.Vo2Max -> copy(vo2Max = list)
    }

    fun log(metric: Metric, value: Double): Measurement {
        val m = Measurement(newId(), System.currentTimeMillis(), value)
        update(stats.with(metric, stats.series(metric) + m))
        return m
    }

    fun remove(metric: Metric, id: String): Measurement? {
        val m = stats.series(metric).firstOrNull { it.id == id } ?: return null
        update(stats.with(metric, stats.series(metric).filterNot { it.id == id }))
        return m
    }

    fun restore(metric: Metric, m: Measurement) {
        if (stats.series(metric).any { it.id == m.id }) return
        update(stats.with(metric, stats.series(metric) + m))
    }
}
