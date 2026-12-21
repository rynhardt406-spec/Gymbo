package com.example.myapplication.ui.diet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.myapplication.data.FoodLogViewModel
import com.example.myapplication.data.dayKey
import java.util.Calendar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.ActivityLevel
import com.example.myapplication.data.BodyStats
import com.example.myapplication.data.CalorieTargets
import com.example.myapplication.data.DietGoal
import com.example.myapplication.data.EnergyUnit
import com.example.myapplication.data.KjPerKcal
import com.example.myapplication.data.Sex
import com.example.myapplication.data.WeightUnit
import com.example.myapplication.data.dailyTargets
import com.example.myapplication.data.minimumIntake
import com.example.myapplication.data.ProteinTarget
import com.example.myapplication.ui.components.SegmentedControl
import com.example.myapplication.ui.records.TopBar
import com.example.myapplication.ui.stats.formatHeight
import com.example.myapplication.ui.records.formatNumber
import com.example.myapplication.ui.records.fromKg
import com.example.myapplication.ui.records.symbol
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Diet: pick a goal (weight loss, maintenance or bulk) and get a daily calorie range for it,
 * worked out from Personal stats (weight, height, age, sex) and how active you are.
 */
@Composable
fun DietScreen(
    stats: BodyStats,
    goal: DietGoal,
    activity: ActivityLevel,
    weightUnit: WeightUnit,
    energyUnit: EnergyUnit,
    onGoal: (DietGoal) -> Unit,
    onActivity: (ActivityLevel) -> Unit,
    /** The user's own goals (kcal, g); null = use the recommendation. */
    customKcal: Int?,
    customProteinG: Int?,
    onCustomGoal: (kcal: Int?, proteinG: Int?) -> Unit,
    onOpenStats: () -> Unit,
    food: FoodLogViewModel,
    /** Today's date key from the app; refreshed when the app comes back to the foreground. */
    today: String,
    onBack: () -> Unit,
) {
    val c = RepTheme.colors
    val accent = RepTheme.accents.diet
    val age = stats.age
    val sex = stats.sex
    val daily = dailyTargets(stats, goal, activity, customKcal, customProteinG)
    // The recommendation for the chosen goal; the tracker uses [daily], which a custom goal overrides.
    val protein = daily.recommendedProtein
    val targets = daily.recommended

    // The day shown by the food tracker. Also rolls over at midnight while this page is open,
    // since [today] only updates when the app returns to the foreground.
    // Checked at least once a minute, not with one long wait: Android pauses timers while the
    // phone sleeps, and the clock or time zone can change, so a single wait can miss midnight.
    var day by remember(today) { mutableStateOf(today) }
    LaunchedEffect(today) {
        while (true) {
            delay(minOf(millisUntilMidnight() + 500, 60_000L))
            val now = dayKey(Calendar.getInstance())
            if (now != day) day = now
        }
    }
    val todaysFood = food.on(day)

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Quick repeats (e.g. a double-tap on a bin, which lands on the row that slides up) keep
    // every earlier undo: one Undo reverses them all, newest first.
    val pendingUndo = remember { mutableListOf<() -> Unit>() }
    var messageId by remember { mutableIntStateOf(0) }
    fun showUndo(message: String, undo: () -> Unit) {
        val id = ++messageId
        pendingUndo += undo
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
    // Add sheet: survives rotation; after Save it's kept only while it animates away.
    var adding by rememberSaveable { mutableStateOf(false) }
    var closing by remember { mutableStateOf(false) }
    var editingGoal by rememberSaveable { mutableStateOf(false) }
    var closingGoal by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            TopBar("Diet", onBack)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    // Room at the bottom so the Undo bar never covers the last food.
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            ) {
                Card {
                    Column {
                        SegmentedControl(
                            options = DietGoal.entries.map { it to it.label },
                            selected = goal,
                            onSelect = onGoal,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(20.dp))
                        if (targets == null) {
                            MissingStats(stats, accent, onOpenStats)
                        } else {
                            CalorieResult(targets, goal, sex!!, age!!, weightUnit, energyUnit, accent, recommended = daily.customCalories)
                        }
                        if (protein != null) {
                            Spacer(Modifier.height(16.dp))
                            Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                            Spacer(Modifier.height(16.dp))
                            ProteinResult(protein, weightUnit, recommended = daily.customProtein)
                        }
                        Spacer(Modifier.height(16.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(c.line))
                        Spacer(Modifier.height(16.dp))
                        CustomGoal(
                            customKcal = customKcal,
                            customProteinG = customProteinG,
                            energyUnit = energyUnit,
                            accent = accent,
                            onEdit = { editingGoal = true },
                            onReset = {
                                val (k, p) = customKcal to customProteinG
                                onCustomGoal(null, null)
                                showUndo("Back to the recommended goal") { onCustomGoal(k, p) }
                            },
                        )
                    }
                }
                Card {
                    Column {
                        CardLabel("How active are you?")
                        Spacer(Modifier.height(8.dp))
                        ActivityPicker(activity, accent, onActivity)
                    }
                }
                if (targets != null) {
                    Card { Breakdown(targets, activity, stats, weightUnit, energyUnit, accent, onOpenStats) }
                }
                Card {
                    FoodTracker(
                        entries = todaysFood,
                        target = daily.calories,
                        protein = daily.protein,
                        energyUnit = energyUnit,
                        accent = accent,
                        onAdd = { adding = true },
                        onRemove = { e ->
                            food.remove(e.id)?.let { removed ->
                                showUndo("${removed.name.ifBlank { "Food" }} removed") { food.restore(removed) }
                            }
                        },
                    )
                }
            }
        }
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
        ) { data ->
            Snackbar(data, shape = RoundedCornerShape(12.dp), containerColor = c.surface3, contentColor = c.ink, actionColor = accent.ink)
        }
    }

    if (editingGoal || closingGoal) {
        CustomGoalSheet(
            customKcal = customKcal,
            customProteinG = customProteinG,
            // Start from the recommendation's middle, so −/+ step from a sensible number.
            suggestedKcal = targets?.range?.let { (it.low + it.high) / 2 },
            suggestedProteinG = protein?.let { (it.lowG + it.highG) / 2 },
            energyUnit = energyUnit,
            accent = accent,
            onDismiss = {
                editingGoal = false
                closingGoal = false
            },
            onSave = { kcal, g ->
                closingGoal = true
                editingGoal = false
                onCustomGoal(kcal, g)
            },
        )
    }

    if (adding || closing) {
        AddFoodSheet(
            recent = food.recent(),
            energyUnit = energyUnit,
            accent = accent,
            onDismiss = {
                adding = false
                closing = false
            },
            onSave = { name, kcal, proteinG ->
                closing = true
                adding = false
                val e = food.add(name, kcal, proteinG)
                showUndo("${e.name.ifBlank { "Food" }} added: ${formatEnergy(e.kcal, energyUnit, exact = true)} ${energyLabel(energyUnit)}") { food.remove(e.id) }
            },
        )
    }
}

/** Daily protein range, what it's per kg (or lb), and the weight it's based on. */
@Composable
private fun ProteinResult(p: ProteinTarget, weightUnit: WeightUnit, recommended: Boolean) {
    val c = RepTheme.colors
    val lb = weightUnit == WeightUnit.Lb
    // g per lb = g per kg ÷ 2.2046
    val perLo = if (lb) p.perKgLow / 2.20462 else p.perKgLow
    val perHi = if (lb) p.perKgHigh / 2.20462 else p.perKgHigh
    val per = "${formatNumber(perLo)}–${formatNumber(perHi)} g per ${weightUnit.symbol} of body weight"
    Column(Modifier.clearAndSetSemantics { contentDescription = "Daily protein ${p.lowG} to ${p.highG} grams. $per." }) {
        CardLabel(if (recommended) "Recommended protein" else "Daily protein")
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${p.lowG}–${p.highG}", style = MaterialTheme.typography.headlineMedium, color = c.ink, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(6.dp))
            Text("g", style = MaterialTheme.typography.titleMedium, color = c.inkMuted, modifier = Modifier.alignByBaseline())
        }
        Spacer(Modifier.height(2.dp))
        Text(per, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
        if (p.capped) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Worked out from ${formatNumber(weightUnit.fromKg(p.basisKg))} ${weightUnit.symbol}, the weight for a BMI of 27 at your height. " +
                    "Per-${weightUnit.symbol} targets overshoot when much of your weight isn't muscle.",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkMuted,
            )
        }
    }
}

/**
 * The user's own calorie and protein goal, for when a coach or dietitian gave them one.
 * When set, the food tracker and home screen use it instead of the recommendation.
 */
@Composable
private fun CustomGoal(
    customKcal: Int?,
    customProteinG: Int?,
    energyUnit: EnergyUnit,
    accent: AccentColors,
    onEdit: () -> Unit,
    onReset: () -> Unit,
) {
    val c = RepTheme.colors
    if (customKcal == null && customProteinG == null) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.soft)
                .clickable(role = Role.Button, onClick = onEdit)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Icon(RepIcons.Plus, contentDescription = null, tint = accent.ink, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Set a custom goal", style = MaterialTheme.typography.titleSmall, color = accent.ink)
                Text("Your own calorie or protein target", style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            }
        }
        return
    }
    val parts = buildList {
        customKcal?.let { add("${formatEnergy(it.toDouble(), energyUnit)} ${energyLabel(energyUnit)}") }
        customProteinG?.let { add("$it g protein") }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(accent.soft)
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp),
    ) {
        Text("YOUR CUSTOM GOAL", style = MaterialTheme.typography.labelMedium, color = accent.ink)
        Spacer(Modifier.height(2.dp))
        Text(parts.joinToString(" · "), style = MaterialTheme.typography.titleLarge, color = c.ink)
        Spacer(Modifier.height(2.dp))
        Text(
            "Your tracker and home screen use this instead of the recommendation.",
            style = MaterialTheme.typography.bodySmall,
            color = c.inkMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.offset(x = (-12).dp)) {
            TextAction("Edit", accent, onEdit)
            TextAction("Use recommended", accent, onReset)
        }
    }
}

@Composable
private fun TextAction(label: String, accent: AccentColors, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = accent.ink,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    )
}

/** Milliseconds from now until the next local midnight. */
private fun millisUntilMidnight(): Long {
    val now = Calendar.getInstance()
    val next = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return (next.timeInMillis - now.timeInMillis).coerceAtLeast(0)
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RepTheme.colors.surface1)
            .padding(16.dp),
    ) { content() }
}

@Composable
private fun CardLabel(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = RepTheme.colors.inkMuted)
}

/** The range for the chosen goal, what it should do to your weight, and where it sits. */
@Composable
private fun CalorieResult(
    t: CalorieTargets,
    goal: DietGoal,
    sex: Sex,
    age: Int,
    weightUnit: WeightUnit,
    energyUnit: EnergyUnit,
    accent: AccentColors,
    /** True when a custom goal is in use, so this is shown as the recommendation only. */
    recommended: Boolean,
) {
    val c = RepTheme.colors
    val unit = energyLabel(energyUnit)
    val low = formatEnergy(t.range.low.toDouble(), energyUnit)
    val high = formatEnergy(t.range.high.toDouble(), energyUnit)
    val rangeText = if (low == high) low else "$low – $high"
    Column(Modifier.clearAndSetSemantics { contentDescription = "Daily target $rangeText $unit. ${weeklyText(t, goal, weightUnit)}" }) {
        CardLabel(if (recommended) "Recommended" else "Daily target")
        Row(verticalAlignment = Alignment.Bottom) {
            Text(rangeText, style = MaterialTheme.typography.displaySmall, color = c.ink, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(6.dp))
            Text(unit, style = MaterialTheme.typography.titleMedium, color = c.inkMuted, modifier = Modifier.alignByBaseline())
        }
        Spacer(Modifier.height(4.dp))
        Text(weeklyText(t, goal, weightUnit), style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
    }
    Spacer(Modifier.height(16.dp))
    GoalScale(t, goal, accent)
    val notes = buildList {
        if (age < 18) add("These equations are for adults. Teenagers are still growing and need extra energy, so talk to a doctor before cutting calories.")
        if (t.hitFloor) add("Raised to ${formatEnergy(minimumIntake(sex).toDouble(), energyUnit)} $unit, the lowest intake advised without a doctor's supervision.")
    }
    notes.forEach {
        Spacer(Modifier.height(12.dp))
        Text(it, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
    }
}

private fun weeklyText(t: CalorieTargets, goal: DietGoal, unit: WeightUnit): String {
    fun w(kg: Double) = formatNumber(unit.fromKg(abs(kg)))
    fun span(a: Double, b: Double) = if (w(a) == w(b)) w(a) else "${w(a)}–${w(b)}"
    // Lower intake = more loss / less gain, so order the ends so the text reads small to big.
    return when (goal) {
        DietGoal.Lose ->
            if (t.range.low >= t.maintenance) {
                "The safe minimum is at or above your maintenance, so add activity rather than eating less"
            } else {
                "About ${span(t.weeklyKgHigh, t.weeklyKgLow)} ${unit.symbol} loss a week"
            }
        DietGoal.Maintain -> "Keeps your weight steady"
        DietGoal.Bulk -> "About ${span(t.weeklyKgLow, t.weeklyKgHigh)} ${unit.symbol} gain a week"
    }
}

/**
 * The three goals on one axis around maintenance (the tick). The chosen goal's range is
 * filled; the others are shown faintly so the choice reads in context.
 */
@Composable
private fun GoalScale(t: CalorieTargets, goal: DietGoal, accent: AccentColors) {
    val c = RepTheme.colors
    // Symmetric around maintenance so its tick sits under the centred label.
    val min = 0.75
    val max = 1.25
    val spans = mapOf(DietGoal.Lose to (0.80 to 0.90), DietGoal.Maintain to (0.95 to 1.05), DietGoal.Bulk to (1.05 to 1.15))
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp)) {
            val w = maxWidth
            fun x(f: Double) = w * ((f - min) / (max - min)).toFloat()
            Box(Modifier.fillMaxWidth().height(6.dp).align(Alignment.CenterStart).clip(CircleShape).background(c.surface2))
            // The chosen goal is drawn last so it's never hidden under a neighbour.
            spans.entries.sortedBy { it.key == goal }.forEach { (g, span) ->
                // Selected range uses the real (rounded, floored) numbers.
                val (a, b) = if (g == goal) t.range.low / t.maintenance to t.range.high / t.maintenance else span
                val start = x(a.coerceIn(min, max))
                val end = x(b.coerceIn(min, max))
                Box(
                    Modifier
                        .offset(x = start)
                        .width((end - start).coerceAtLeast(6.dp))
                        .height(6.dp)
                        .align(Alignment.CenterStart)
                        .clip(CircleShape)
                        .background(if (g == goal) accent.fill else c.surface3),
                )
            }
            // Maintenance tick
            Box(
                Modifier
                    .offset(x = x(1.0) - 1.dp)
                    .width(2.dp)
                    .fillMaxSize()
                    .background(c.ink),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = c.inkMuted, modifier = Modifier.weight(1f))
            Text("Maintenance", style = MaterialTheme.typography.labelSmall, color = c.inkMuted)
            Text("More", style = MaterialTheme.typography.labelSmall, color = c.inkMuted, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
        }
    }
}

@Composable
private fun MissingStats(stats: BodyStats, accent: AccentColors, onOpenStats: () -> Unit) {
    val c = RepTheme.colors
    val missing = buildList {
        if (stats.latestWeight == null) add("weight")
        if (stats.heightCm == null) add("height")
        if (stats.age == null) add("date of birth")
        if (stats.sex == null) add("sex")
    }
    val list = when (missing.size) {
        1 -> missing[0]
        else -> missing.dropLast(1).joinToString(", ") + " and " + missing.last()
    }
    CardLabel("Daily target")
    Spacer(Modifier.height(4.dp))
    Text(
        "To work out your calories, add your $list in Personal stats.",
        style = MaterialTheme.typography.bodyLarge,
        color = c.ink,
    )
    Spacer(Modifier.height(12.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(accent.fill)
            .clickable(role = Role.Button, onClick = onOpenStats)
            .padding(horizontal = 16.dp),
    ) {
        Icon(RepIcons.Pulse, contentDescription = null, tint = accent.on, modifier = Modifier.size(18.dp))
        Text("Open Personal stats", style = MaterialTheme.typography.labelLarge, color = accent.on)
    }
}

@Composable
private fun ActivityPicker(selected: ActivityLevel, accent: AccentColors, onSelect: (ActivityLevel) -> Unit) {
    val c = RepTheme.colors
    Column(Modifier.selectableGroup()) {
        ActivityLevel.entries.forEach { level ->
            val isSelected = level == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSelected) accent.soft else c.surface1)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(level) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(level.label, style = MaterialTheme.typography.titleSmall, color = if (isSelected) accent.ink else c.ink)
                    Text(level.detail, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                }
                Spacer(Modifier.width(12.dp))
                // Radio dot
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) accent.fill else c.surface3),
                ) {
                    if (isSelected) Box(Modifier.size(8.dp).clip(CircleShape).background(accent.on))
                }
            }
        }
    }
}

/** How the number is worked out, and what it's based on. */
@Composable
private fun Breakdown(
    t: CalorieTargets,
    activity: ActivityLevel,
    stats: BodyStats,
    weightUnit: WeightUnit,
    energyUnit: EnergyUnit,
    accent: AccentColors,
    onOpenStats: () -> Unit,
) {
    val c = RepTheme.colors
    val unit = energyLabel(energyUnit)
    Column {
        CardLabel("How it's worked out")
        Spacer(Modifier.height(8.dp))
        BreakdownRow("Resting burn (BMR)", "${formatEnergy(t.bmr, energyUnit)} $unit")
        BreakdownRow("× Activity (${activity.label.lowercase()})", formatNumber2(activity.factor))
        BreakdownRow("= Maintenance", "${formatEnergy(t.maintenance, energyUnit)} $unit", strong = true)
        Spacer(Modifier.height(12.dp))
        val kg = stats.latestWeight!!.value
        val height = formatHeight(stats.heightCm!!, weightUnit)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Based on ${formatNumber(weightUnit.fromKg(kg))} ${weightUnit.symbol} · $height · ${stats.age} · ${stats.sex!!.label}",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkMuted,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Edit",
                style = MaterialTheme.typography.labelLarge,
                color = accent.ink,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Edit personal stats", onClick = onOpenStats)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp, vertical = 14.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Mifflin–St Jeor equation. It's usually within about 10% for most people. " +
                "Weigh yourself for 2–3 weeks; if your weight isn't moving as planned, adjust by 100–200 kcal a day.",
            style = MaterialTheme.typography.bodySmall,
            color = c.inkMuted,
        )
    }
}

@Composable
private fun BreakdownRow(label: String, value: String, strong: Boolean = false) {
    val c = RepTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (strong) c.ink else c.inkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(value, style = if (strong) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium, color = c.ink)
    }
}

internal fun energyLabel(unit: EnergyUnit) = if (unit == EnergyUnit.Kj) "kJ" else "kcal"

/**
 * The number shown for [kcal]: whole kcal, or kJ. Estimates (targets, BMR) round kJ to the
 * nearest 10; amounts the user logged are [exact] to 1 kJ, so 104 kJ shows as 104, not 100.
 */
internal fun shownValue(kcal: Double, unit: EnergyUnit, exact: Boolean = false): Int = when {
    unit != EnergyUnit.Kj -> kcal.roundToInt()
    exact -> (kcal * KjPerKcal).roundToInt()
    else -> (kcal * KjPerKcal / 10).roundToInt() * 10
}

/** [shownValue] with grouped digits. */
internal fun formatEnergy(kcal: Double, unit: EnergyUnit, exact: Boolean = false): String =
    NumberFormat.getIntegerInstance().format(shownValue(kcal, unit, exact))

private fun formatNumber2(x: Double) = String.format(java.util.Locale.getDefault(), "%.3f", x).trimEnd('0').trimEnd('.', ',')
