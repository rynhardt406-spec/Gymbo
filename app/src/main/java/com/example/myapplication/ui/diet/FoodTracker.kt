package com.example.myapplication.ui.diet

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.CalorieRange
import com.example.myapplication.data.EnergyUnit
import com.example.myapplication.data.FoodEntry
import com.example.myapplication.data.KjPerKcal
import com.example.myapplication.data.GramRange
import com.example.myapplication.data.RecentFood
import com.example.myapplication.ui.records.fieldColors
import com.example.myapplication.ui.records.formatInput
import com.example.myapplication.ui.records.formatNumber
import com.example.myapplication.ui.records.parseNumber
import com.example.myapplication.ui.stats.EditSheet
import com.example.myapplication.ui.stats.NumberField
import com.example.myapplication.ui.stats.NumberSpec
import com.example.myapplication.ui.stats.problem
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import java.util.Date
import kotlin.math.roundToInt

/**
 * Today's food: calories eaten so far against the goal's range, and what was eaten.
 * Shows only [entries] for today, so it starts empty each day.
 */
@Composable
internal fun FoodTracker(
    entries: List<FoodEntry>,
    target: CalorieRange?,
    protein: GramRange?,
    energyUnit: EnergyUnit,
    accent: AccentColors,
    onAdd: () -> Unit,
    onRemove: (FoodEntry) -> Unit,
) {
    val c = RepTheme.colors
    val unit = energyLabel(energyUnit)
    val eaten = entries.sumOf { it.kcal }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Text("TODAY'S FOOD", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(accent.fill)
                    .clickable(role = Role.Button, onClickLabel = "Add food", onClick = onAdd)
                    .padding(start = 10.dp, end = 14.dp),
            ) {
                Icon(RepIcons.Plus, contentDescription = null, tint = accent.on, modifier = Modifier.size(18.dp))
                Text("Add", style = MaterialTheme.typography.labelLarge, color = accent.on)
            }
        }
        val status = calorieStatus(eaten, target, energyUnit)
        Column(Modifier.clearAndSetSemantics { contentDescription = "Eaten today ${formatEnergy(eaten, energyUnit, exact = true)} $unit. $status" }) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(formatEnergy(eaten, energyUnit, exact = true), style = MaterialTheme.typography.displaySmall, color = c.ink, modifier = Modifier.alignByBaseline())
                Spacer(Modifier.width(6.dp))
                Text(
                    "$unit eaten",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            // Own lines, free to wrap: at large font sizes the target no longer gets cut to "11,5…".
            if (target != null) {
                Spacer(Modifier.height(2.dp))
                Text("Target ${rangeText(target, energyUnit)} $unit", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
            }
        }
        if (target != null) {
            Spacer(Modifier.height(12.dp))
            IntakeBar(eaten, target.low.toDouble(), target.high.toDouble(), accent)
        }
        if (protein != null) {
            Spacer(Modifier.height(16.dp))
            ProteinProgress(entries.sumOf { it.proteinG ?: 0.0 }, protein, accent)
        }
        Spacer(Modifier.height(12.dp))
        if (entries.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surface2)
                    .padding(16.dp),
            ) {
                Text("Nothing logged today. Tap Add after a meal or snack.", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
            }
        } else {
            val timeFormat = android.text.format.DateFormat.getTimeFormat(LocalContext.current)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                entries.forEach { e ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(c.surface2)
                            .padding(start = 14.dp, end = 4.dp),
                    ) {
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(e.name.ifBlank { "Food" }, style = MaterialTheme.typography.titleSmall, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(
                                timeFormat.format(Date(e.time)) + (e.proteinG?.let { " · ${it.roundToInt()} g protein" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.inkMuted,
                            )
                        }
                        Text("${formatEnergy(e.kcal, energyUnit, exact = true)} $unit", style = MaterialTheme.typography.titleSmall, color = c.ink)
                        IconButton(onClick = { onRemove(e) }) {
                            Icon(RepIcons.Trash, contentDescription = "Remove ${e.name.ifBlank { "food" }}", tint = c.inkMuted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
        if (entries.size >= 3) {
            // With a few foods the Add button at the top has scrolled away; offer it here too.
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.soft)
                    .clickable(role = Role.Button, onClick = onAdd),
            ) {
                Icon(RepIcons.Plus, contentDescription = null, tint = accent.ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add food", style = MaterialTheme.typography.labelLarge, color = accent.ink)
            }
        }
    }
}

internal fun rangeText(r: CalorieRange, unit: EnergyUnit): String {
    val fmt = java.text.NumberFormat.getIntegerInstance()
    val (lo, hi) = r.shown(unit)
    return if (lo == hi) fmt.format(lo) else "${fmt.format(lo)}–${fmt.format(hi)}"
}

/** Both ends as shown: a custom goal exactly, a recommendation rounded like other estimates. */
private fun CalorieRange.shown(unit: EnergyUnit): Pair<Int, Int> =
    exact?.let { shownValue(it, unit, exact = true) }?.let { it to it }
        ?: (shownValue(low.toDouble(), unit) to shownValue(high.toDouble(), unit))

internal fun gramText(r: GramRange) = if (r.low == r.high) "${r.low}" else "${r.low}–${r.high}"

/** True when the amount shown is above the target shown, matching the wording of [calorieStatus]. */
internal fun isOverTarget(eaten: Double, target: CalorieRange, unit: EnergyUnit): Boolean =
    shownValue(eaten, unit, exact = true) > target.shown(unit).second

/**
 * How today compares with the calorie target. Worked out from the numbers as shown
 * (rounded in the chosen unit), so the arithmetic on screen always adds up. [short] is the
 * wording for the small home tile.
 */
internal fun calorieStatus(eaten: Double, target: CalorieRange?, unit: EnergyUnit, short: Boolean = false): String {
    val u = energyLabel(unit)
    if (target == null) return ""
    val e = shownValue(eaten, unit, exact = true)
    val (lo, hi) = target.shown(unit)
    val fmt = { n: Int -> java.text.NumberFormat.getIntegerInstance().format(n) }
    return when {
        // The tile is narrow: it counts to the bottom of the range.
        e < lo -> if (short) "${fmt(lo - e)} $u to go" else if (lo == hi) "${fmt(lo - e)} $u to go" else "${fmt(lo - e)}–${fmt(hi - e)} $u to go"
        // A single (custom) goal has no range to be "in".
        e <= hi -> if (lo == hi) "On target" else if (short) "In range" else "In your target range"
        else -> if (short) "${fmt(e - hi)} $u over" else "${fmt(e - hi)} $u over your target"
    }
}

/**
 * How today's protein compares with the goal. A single (custom) goal is a minimum: reaching
 * it is the goal, so going past it isn't flagged.
 */
internal fun proteinStatus(grams: Double, p: GramRange, short: Boolean = false): String {
    val g = grams.roundToInt()
    return when {
        g < p.low -> if (short || p.low == p.high) "${p.low - g} g to go" else "${p.low - g}–${p.high - g} g to go"
        p.low == p.high -> "Goal reached"
        g <= p.high -> if (short) "In range" else "In your range"
        else -> if (short) "Above range" else "Above your range"
    }
}

/** Protein eaten today against the protein range, with its own smaller bar. */
@Composable
private fun ProteinProgress(grams: Double, p: GramRange, accent: AccentColors) {
    val c = RepTheme.colors
    val g = grams.roundToInt()
    val status = proteinStatus(grams, p)
    val of = if (p.low == p.high) "${p.low}" else "${p.low} to ${p.high}"
    Column(Modifier.clearAndSetSemantics { contentDescription = "Protein today $g grams of $of. $status" }) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("Protein", style = MaterialTheme.typography.titleSmall, color = c.ink, modifier = Modifier.weight(1f).alignByBaseline())
            Text("$g g", style = MaterialTheme.typography.titleMedium, color = c.ink, modifier = Modifier.alignByBaseline())
            Spacer(Modifier.width(4.dp))
            Text("of ${gramText(p)} g", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted, modifier = Modifier.alignByBaseline())
        }
        Spacer(Modifier.height(6.dp))
        IntakeBar(grams, p.low.toDouble(), p.high.toDouble(), accent, height = 8.dp)
        Spacer(Modifier.height(4.dp))
        Text(status, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
    }
}

/** Amount so far as a filling bar, with the target range marked on it. */
@Composable
private fun IntakeBar(eaten: Double, low: Double, high: Double, accent: AccentColors, height: Dp = 12.dp) {
    val c = RepTheme.colors
    val max = maxOf(high * 1.2, eaten * 1.05)
    BoxWithConstraints(Modifier.fillMaxWidth().height(height)) {
        val w = maxWidth
        fun x(kcal: Double) = w * (kcal / max).toFloat().coerceIn(0f, 1f)
        Box(Modifier.fillMaxSize().clip(CircleShape).background(c.surface2))
        // Target zone
        Box(
            Modifier
                .offset(x = x(low))
                .width((x(high) - x(low)).coerceAtLeast(3.dp))
                .fillMaxSize()
                .background(c.surface3),
        )
        // Eaten
        if (eaten > 0) {
            Box(
                Modifier
                    .width(x(eaten).coerceAtLeast(height))
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(accent.fill),
            )
        }
        // Zone edges
        listOf(low, high).forEach {
            Box(Modifier.offset(x = x(it) - 1.dp).width(2.dp).fillMaxSize().background(c.ink))
        }
    }
}

/** Food entry sheet: name, calories, and recent foods to re-add with one tap. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AddFoodSheet(
    recent: List<RecentFood>,
    energyUnit: EnergyUnit,
    accent: AccentColors,
    onDismiss: () -> Unit,
    onSave: (name: String, kcal: Double, proteinG: Double?) -> Unit,
) {
    val c = RepTheme.colors
    val kj = energyUnit == EnergyUnit.Kj
    val unit = energyLabel(energyUnit)
    val spec = if (kj) {
        NumberSpec("Energy (kJ)", step = 100.0, min = 5.0, max = 21000.0, decimals = false)
    } else {
        NumberSpec("Calories (kcal)", step = 50.0, min = 1.0, max = 5000.0, decimals = false)
    }
    var name by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var proteinText by rememberSaveable { mutableStateOf("") }
    val proteinSpec = NumberSpec("Protein (g) · optional", step = 5.0, min = 0.0, max = 300.0, decimals = false)
    val protein = parseNumber(proteinText)
    // Protein is optional: only checked when something is typed.
    val proteinProblem = if (proteinText.isBlank()) null else proteinSpec.problem(protein, "g")?.let { "Protein: $it" }
    val value = parseNumber(amount)
    val toKcal = { v: Double -> if (kj) v / KjPerKcal else v }
    // Protein has 4 kcal per gram, so a food can't hold more than kcal ÷ 4 grams of it.
    // A little slack for rounding on food labels.
    val maxProtein = value?.let { (toKcal(it) * 1.05 + 5) / 4 }
    val impossibleProtein = if (protein != null && maxProtein != null && proteinProblem == null && protein > maxProtein) {
        "Protein: ${formatNumber(protein)} g is more than ${formatEnergy(toKcal(value), energyUnit, exact = true)} $unit can contain (about ${maxProtein.toInt()} g at most)"
    } else {
        null
    }

    EditSheet(
        title = "Add food",
        subtitle = null,
        accent = accent,
        problem = spec.problem(value, unit) ?: proteinProblem ?: impossibleProtein,
        onDismiss = onDismiss,
        onSave = { onSave(name.trim(), toKcal(value!!), if (proteinText.isBlank()) null else protein) },
    ) {
        // Recent foods first: one tap fills the form, so repeats are quick.
        if (recent.isNotEmpty()) {
            Text("Recent", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                recent.forEach { r ->
                    val shown = shownValue(r.kcal, energyUnit, exact = true)
                    Text(
                        "${r.name} · ${formatEnergy(r.kcal, energyUnit, exact = true)} $unit",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.soft)
                            .clickable(role = Role.Button, onClickLabel = "Use ${r.name}") {
                                name = r.name
                                amount = shown.toString()
                                proteinText = r.proteinG?.let { formatInput(it.roundToInt().toDouble()) } ?: ""
                            }
                            .heightIn(min = 40.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Text("Food", style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
        Spacer(Modifier.height(6.dp))
        TextField(
            value = name,
            onValueChange = { name = it.take(60) },
            placeholder = { Text("e.g. Chicken wrap") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        )
        Spacer(Modifier.height(16.dp))
        NumberField(amount, { amount = it }, spec, "energy")
        Spacer(Modifier.height(16.dp))
        NumberField(proteinText, { proteinText = it }, proteinSpec, "protein")
    }
}
