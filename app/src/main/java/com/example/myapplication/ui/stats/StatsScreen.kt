package com.example.myapplication.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DisplayMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.BmiBand
import com.example.myapplication.data.BmiResult
import com.example.myapplication.data.BodyStats
import com.example.myapplication.data.BodyStatsViewModel
import com.example.myapplication.data.Measurement
import com.example.myapplication.data.Metric
import com.example.myapplication.data.Sex
import com.example.myapplication.data.bmiResult
import com.example.myapplication.data.roundBmi
import com.example.myapplication.data.WeightUnit
import com.example.myapplication.data.estimateVo2Max
import com.example.myapplication.ui.components.ChartPoint
import com.example.myapplication.ui.components.TimeChart
import com.example.myapplication.ui.records.SectionTitle
import com.example.myapplication.ui.records.TopBar
import com.example.myapplication.ui.records.formatInput
import com.example.myapplication.ui.records.formatNumber
import com.example.myapplication.ui.records.formatWeight
import com.example.myapplication.ui.records.fromKg
import com.example.myapplication.ui.records.symbol
import com.example.myapplication.ui.records.toKg
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/** Which editor is open. Saved across rotation by name. */
private enum class Editor { Weight, Height, BirthDate, RestingHr, Vo2Max }

/**
 * Personal stats: weight with its graph, BMI, height, age, resting heart rate and VO2 max.
 * Tap any stat to change it. Weight, heart rate and VO2 max keep their history.
 */
@Composable
fun StatsScreen(model: BodyStatsViewModel, unit: WeightUnit, onBack: () -> Unit) {
    val c = RepTheme.colors
    val accent = RepTheme.accents.stats
    val stats = model.stats
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // The open editor survives rotation; after Save it is only kept (unsaved) while the
    // sheet animates away, so a rotation then doesn't reopen it.
    var editorName by rememberSaveable { mutableStateOf<String?>(null) }
    var closing by remember { mutableStateOf<Editor?>(null) }
    val editor = editorName?.let { runCatching { Editor.valueOf(it) }.getOrNull() } ?: closing
    val open = { e: Editor -> editorName = e.name }
    val closeAfterSave = {
        closing = editor
        editorName = null
    }
    val dismiss = {
        editorName = null
        closing = null
    }

    // Undo for logged or removed weights. Quick repeats keep the earlier undos too.
    val pendingUndo = remember { mutableListOf<() -> Unit>() }
    var messageId by remember { mutableIntStateOf(0) }
    fun showMessage(message: String, onUndo: () -> Unit) {
        val id = ++messageId
        pendingUndo += onUndo
        val more = pendingUndo.size - 1
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                if (more > 0) "$message (+$more more)" else message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (id != messageId) return@launch
            if (result == SnackbarResult.ActionPerformed) pendingUndo.asReversed().forEach { it() }
            pendingUndo.clear()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(Modifier.fillMaxSize()) {
            TopBar("Personal stats", onBack)
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "weight") { WeightCard(stats, unit, accent, onLog = { open(Editor.Weight) }) }
                item(key = "bmi") { BmiCard(stats, accent, onSex = model::setSex) }
                item(key = "tiles-1") {
                    TileRow(
                        {
                            StatTile(
                                icon = RepIcons.Ruler,
                                label = "Height",
                                value = stats.heightCm?.let { formatHeight(it, unit) },
                                detail = null,
                                accent = accent,
                                onClick = { open(Editor.Height) },
                            )
                        },
                        {
                            StatTile(
                                icon = RepIcons.Calendar,
                                label = "Age",
                                value = stats.age?.toString(),
                                detail = stats.birthDateUtc?.let { "Born ${formatUtcDate(it)}" },
                                accent = accent,
                                onClick = { open(Editor.BirthDate) },
                            )
                        },
                    )
                }
                item(key = "tiles-2") {
                    TileRow(
                        {
                            StatTile(
                                icon = RepIcons.Heart,
                                label = "Resting heart rate",
                                value = stats.latestRestingHr?.let { "${formatNumber(it.value)} bpm" },
                                detail = stats.latestRestingHr?.let { formatDate(it.time) },
                                accent = accent,
                                onClick = { open(Editor.RestingHr) },
                            )
                        },
                        {
                            StatTile(
                                icon = RepIcons.Bolt,
                                label = "VO2 max",
                                value = stats.latestVo2Max?.let { formatNumber(it.value) },
                                detail = stats.latestVo2Max?.let { "ml/kg/min · ${formatDate(it.time)}" },
                                accent = accent,
                                onClick = { open(Editor.Vo2Max) },
                            )
                        },
                    )
                }
                if (stats.weights.isNotEmpty()) {
                    item(key = "log-title") { SectionTitle("Weight log") }
                    items(stats.weights.sortedByDescending { it.time }, key = { it.id }) { m ->
                        WeightRow(m, unit) {
                            model.remove(Metric.Weight, m.id)?.let { removed ->
                                showMessage("Weight removed") { model.restore(Metric.Weight, removed) }
                            }
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp)) { data ->
            Snackbar(data, shape = RoundedCornerShape(12.dp), containerColor = c.surface3, contentColor = c.ink, actionColor = accent.ink)
        }
    }

    when (editor) {
        Editor.Weight -> ValueSheet(
            title = "Log weight",
            unitLabel = unit.symbol,
            spec = if (unit == WeightUnit.Lb) {
                NumberSpec("Weight (lb)", step = 0.5, min = 40.0, max = 1100.0)
            } else {
                NumberSpec("Weight (kg)", step = 0.1, min = 20.0, max = 500.0)
            },
            initial = stats.latestWeight?.let { unit.fromKg(it.value) },
            accent = accent,
            onDismiss = dismiss,
            onSave = { v ->
                closeAfterSave()
                val m = model.log(Metric.Weight, unit.toKg(v))
                showMessage("Weight logged: ${formatWeight(m.value, unit)}") { model.remove(Metric.Weight, m.id) }
            },
        )
        Editor.Height -> HeightSheet(
            initialCm = stats.heightCm,
            imperial = unit == WeightUnit.Lb,
            accent = accent,
            onDismiss = dismiss,
            onSave = { cm ->
                closeAfterSave()
                model.setHeight(cm)
            },
        )
        Editor.RestingHr -> ValueSheet(
            title = "Resting heart rate",
            subtitle = "Measure it sitting still, ideally first thing in the morning.",
            unitLabel = "bpm",
            spec = NumberSpec("Beats per minute", step = 1.0, min = 25.0, max = 150.0, decimals = false),
            initial = stats.latestRestingHr?.value,
            accent = accent,
            onDismiss = dismiss,
            onSave = { v ->
                closeAfterSave()
                model.log(Metric.RestingHr, v)
            },
        )
        Editor.Vo2Max -> {
            val age = stats.age
            val hr = stats.latestRestingHr?.value
            val estimate = if (age != null && hr != null) estimateVo2Max(age, hr) else null
            ValueSheet(
                title = "VO2 max",
                subtitle = "From a fitness watch or a test, in ml/kg/min.",
                unitLabel = "ml/kg/min",
                spec = NumberSpec("ml/kg/min", step = 0.5, min = 10.0, max = 95.0),
                initial = stats.latestVo2Max?.value,
                accent = accent,
                onDismiss = dismiss,
                onSave = { v ->
                    closeAfterSave()
                    model.log(Metric.Vo2Max, v)
                },
            ) { setText ->
                Spacer(Modifier.height(16.dp))
                if (estimate != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.soft)
                            .clickable(role = Role.Button) { setText(formatInput(estimate)) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(RepIcons.Bolt, contentDescription = null, tint = accent.ink, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Use estimate: ${formatNumber(estimate)} (resting ${formatNumber(hr!!)} bpm, age $age)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent.ink,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "A rough estimate from heart rate and age. A watch or lab test is more accurate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted,
                    )
                } else {
                    Text(
                        "Add your age and resting heart rate to get an estimate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.inkMuted,
                    )
                }
            }
        }
        Editor.BirthDate -> BirthDateDialog(
            initialUtc = stats.birthDateUtc,
            onDismiss = dismiss,
            onSave = { utc ->
                dismiss()
                model.setBirthDate(utc)
            },
        )
        null -> Unit
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RepTheme.colors.surface1)
            .padding(16.dp),
    ) { content() }
}

@Composable
private fun CardLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = RepTheme.colors.inkMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Latest weight, change since the first entry, and the weight graph. */
@Composable
private fun WeightCard(stats: BodyStats, unit: WeightUnit, accent: AccentColors, onLog: () -> Unit) {
    val c = RepTheme.colors
    val sorted = stats.weights.sortedBy { it.time }
    val latest = sorted.lastOrNull()
    Card {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    CardLabel("Weight")
                    Text(
                        latest?.let { formatWeight(it.value, unit) } ?: "Not logged yet",
                        style = if (latest != null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineSmall,
                        color = c.ink,
                    )
                    if (sorted.size > 1) {
                        val first = sorted.first()
                        val diff = unit.fromKg(latest!!.value) - unit.fromKg(first.value)
                        val sign = if (diff > 0.05) "+" else if (diff < -0.05) "−" else "±"
                        Text(
                            "$sign${formatNumber(abs(diff))} ${unit.symbol} since ${formatDate(first.time)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.inkMuted,
                        )
                    }
                }
                LogButton(accent, "Log weight", onLog)
            }
            Spacer(Modifier.height(12.dp))
            if (sorted.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surface2),
                ) {
                    Text("Log your weight to start the graph", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
                }
            } else {
                TimeChart(
                    points = sorted.map { ChartPoint(it.time, unit.fromKg(it.value)) },
                    color = accent.ink,
                    description = "Weight graph, ${sorted.size} entries, latest ${formatWeight(latest!!.value, unit)}.",
                    formatValue = ::formatNumber,
                    tooltip = { i -> formatWeight(sorted[i].value, unit) },
                )
            }
        }
    }
}

@Composable
private fun LogButton(accent: AccentColors, label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(accent.fill)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(start = 10.dp, end = 14.dp),
    ) {
        Icon(RepIcons.Plus, contentDescription = null, tint = accent.on, modifier = Modifier.size(18.dp))
        Text("Log", style = MaterialTheme.typography.labelLarge, color = accent.on)
    }
}

internal const val BmiMin = 15.0
internal const val BmiMax = 35.0
/** Where the band edges sit on the scale, so adult and child scales look the same. */
internal val ScaleBounds = listOf(BmiMin, 18.5, 25.0, 30.0, BmiMax)
private val PercentileBounds = listOf(0.0, 5.0, 85.0, 95.0, 100.0)
private val BmiShortLabels = mapOf(
    BmiBand.Underweight to "Under",
    BmiBand.Healthy to "Healthy",
    BmiBand.Overweight to "Over",
    BmiBand.Obese to "Obese",
)

/**
 * BMI from the latest weight and height. Adults get the WHO band (the same for men and
 * women) and a body fat estimate that does depend on sex. Ages 2 to 19 get the CDC
 * percentile for their sex and age, because a healthy BMI changes as children grow.
 */
@Composable
private fun BmiCard(stats: BodyStats, accent: AccentColors, onSex: (Sex) -> Unit) {
    val c = RepTheme.colors
    val result = stats.bmiResult()
    Card {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { CardLabel("BMI") }
                SexToggle(stats.sex, accent, onSex)
            }
            if (result == null) {
                Text(
                    when {
                        stats.heightCm == null && stats.latestWeight == null -> "Add your height and weight to see your BMI"
                        stats.heightCm == null -> "Add your height to see your BMI"
                        else -> "Log your weight to see your BMI"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.inkMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
                return@Column
            }
            val band = when (result) {
                is BmiResult.Adult -> result.band
                is BmiResult.Child -> result.band
                else -> null
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(formatNumber(roundBmi(result.bmi)), style = MaterialTheme.typography.headlineMedium, color = c.ink)
                if (band != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(band.label, style = MaterialTheme.typography.titleMedium, color = c.ink, modifier = Modifier.padding(bottom = 4.dp))
                }
            }
            if (result is BmiResult.Child) {
                Text(
                    "${percentileText(result.percentile)} for ${if (stats.sex == Sex.Male) "boys" else "girls"} aged ${stats.age}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.inkMuted,
                )
            }
            if (band != null) {
                Spacer(Modifier.height(12.dp))
                BmiScale(bmiScalePosition(result), band, accent)
            }
            if (result is BmiResult.Adult && result.bodyFat != null) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Est. body fat", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted, modifier = Modifier.weight(1f))
                    Text("${result.bodyFat.let { kotlin.math.round(it).toInt() }}%", style = MaterialTheme.typography.titleMedium, color = c.ink)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                when (result) {
                    is BmiResult.Adult -> when {
                        stats.birthDateUtc == null ->
                            "Add your date of birth: under 20, BMI is judged against age and sex charts instead."
                        stats.sex == null ->
                            "Adult BMI ranges are the same for men and women. Choose your sex to also estimate body fat."
                        else ->
                            "Body fat is estimated from BMI, age and sex (±4%). Both read high for people who lift, since they can't tell muscle from fat."
                    }
                    is BmiResult.Child ->
                        "Under 20, BMI is compared with others of the same age and sex (CDC growth charts), because a healthy BMI changes while growing."
                    is BmiResult.NeedsSex ->
                        "Under 20, a healthy BMI depends on age and sex. Choose male or female above to see where you fall."
                    is BmiResult.TooYoung ->
                        "BMI isn't used under age 2. A doctor checks weight against length instead."
                },
                style = MaterialTheme.typography.bodySmall,
                color = c.inkMuted,
            )
        }
    }
}

/** Male / female choice. Tapping the chosen one again keeps it; there's no "unset" here. */
@Composable
private fun SexToggle(sex: Sex?, accent: AccentColors, onSex: (Sex) -> Unit) {
    val c = RepTheme.colors
    Row(
        Modifier
            .clip(CircleShape)
            .background(c.surface2)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Sex.entries.forEach { s ->
            val selected = s == sex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .background(if (selected) accent.fill else Color.Transparent)
                    .selectable(selected = selected, role = Role.RadioButton) { onSex(s) }
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    s.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) accent.on else c.inkMuted,
                )
            }
        }
    }
}

/** "62nd percentile". The LMS method is least reliable at the extremes, so those are capped. */
internal fun percentileText(p: Double): String {
    if (p >= 99.0) return "Above the 99th percentile"
    if (p < 1.0) return "Below the 1st percentile"
    val n = p.toInt()
    val suffix = if (n % 100 in 11..13) "th" else when (n % 10) { 1 -> "st"; 2 -> "nd"; 3 -> "rd"; else -> "th" }
    return "$n$suffix percentile"
}

/**
 * Where a result sits on the BMI scale (BmiMin to BmiMax). Child percentiles are mapped
 * band by band, so 85th percentile lands where BMI 25 would.
 */
internal fun bmiScalePosition(result: BmiResult): Double = when (result) {
    is BmiResult.Child -> mapOnto(result.percentile, PercentileBounds, ScaleBounds)
    else -> roundBmi(result.bmi)
}

/** Piecewise-linear map of [value] from one set of band edges onto another. */
private fun mapOnto(value: Double, from: List<Double>, to: List<Double>): Double {
    val v = value.coerceIn(from.first(), from.last())
    val i = (0 until from.size - 1).first { v <= from[it + 1] || it == from.size - 2 }
    val t = (v - from[i]) / (from[i + 1] - from[i])
    return to[i] + (to[i + 1] - to[i]) * t
}

/** Four bands, the current one filled, with a marker at the exact position. Labels name each band. */
@Composable
private fun BmiScale(position: Double, band: BmiBand, accent: AccentColors) {
    val c = RepTheme.colors
    val bounds = ScaleBounds
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().height(20.dp)) {
            Row(Modifier.fillMaxWidth().height(8.dp).align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                BmiBand.entries.forEachIndexed { i, b ->
                    Box(
                        Modifier
                            .weight((bounds[i + 1] - bounds[i]).toFloat())
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (b == band) accent.fill else c.surface3),
                    )
                }
            }
            val fraction = ((position.coerceIn(BmiMin, BmiMax) - BmiMin) / (BmiMax - BmiMin)).toFloat()
            val dot = 16.dp
            Box(
                Modifier
                    .offset(x = (maxWidth - dot) * fraction)
                    .size(dot)
                    .clip(CircleShape)
                    .background(c.surface1)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(c.ink),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            BmiBand.entries.forEachIndexed { i, b ->
                Text(
                    BmiShortLabels.getValue(b),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (b == band) c.ink else c.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight((bounds[i + 1] - bounds[i]).toFloat()),
                )
            }
        }
    }
}

@Composable
private fun TileRow(left: @Composable () -> Unit, right: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.weight(1f).fillMaxHeight()) { left() }
        Box(Modifier.weight(1f).fillMaxHeight()) { right() }
    }
}

/** A small stat: tap to set or update it. Shows "Add" until it has a value. */
@Composable
private fun StatTile(
    icon: ImageVector,
    label: String,
    value: String?,
    detail: String?,
    accent: AccentColors,
    onClick: () -> Unit,
) {
    val c = RepTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .heightIn(min = 112.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface1)
            .clickable(role = Role.Button, onClickLabel = if (value == null) "Add $label" else "Update $label", onClick = onClick)
            .padding(16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.soft),
        ) {
            Icon(icon, contentDescription = null, tint = accent.ink, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = c.inkMuted, maxLines = 2)
        if (value != null) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = c.ink)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Icon(RepIcons.Plus, contentDescription = null, tint = accent.ink, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add", style = MaterialTheme.typography.titleMedium, color = accent.ink)
            }
        }
    }
}

@Composable
private fun WeightRow(m: Measurement, unit: WeightUnit, onRemove: () -> Unit) {
    val c = RepTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface1)
            .padding(start = 16.dp, end = 4.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(formatWeight(m.value, unit), style = MaterialTheme.typography.titleSmall, color = c.ink)
            Text(formatDate(m.time), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        }
        IconButton(onClick = onRemove) {
            Icon(RepIcons.Trash, contentDescription = "Remove weight", tint = c.inkMuted, modifier = Modifier.size(20.dp))
        }
    }
}

/** Date of birth picker. Only past dates can be chosen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BirthDateDialog(initialUtc: Long?, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    val now = System.currentTimeMillis()
    val thisYear = Calendar.getInstance().get(Calendar.YEAR)
    // Opens as a text field: typing a birthday beats paging back decades of calendar.
    // The calendar is one tap away (pencil/calendar icon).
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialUtc,
        initialDisplayMode = DisplayMode.Input,
        yearRange = 1900..thisYear,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= now
            override fun isSelectableYear(year: Int) = year <= thisYear
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(enabled = state.selectedDateMillis != null, onClick = { state.selectedDateMillis?.let(onSave) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    ) {
        DatePicker(state = state, title = { Text("Date of birth", modifier = Modifier.padding(start = 24.dp, top = 16.dp)) })
    }
}

internal fun formatHeight(cm: Double, unit: WeightUnit): String =
    if (unit == WeightUnit.Lb) {
        val (ft, inch) = toFeetInches(cm)
        "$ft′ ${formatNumber(inch)}″"
    } else {
        "${formatNumber(cm)} cm"
    }

private fun formatDate(time: Long): String = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(time))

/** Birth dates are stored as UTC midnight, so they're formatted in UTC to keep the day. */
private fun formatUtcDate(utc: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(utc))
