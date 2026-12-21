package com.example.myapplication.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.Exercise
import com.example.myapplication.data.PrEntry
import com.example.myapplication.data.WeightUnit
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import kotlinx.coroutines.launch

private const val MaxReps = 100
private val QuickReps = listOf(1, 3, 5, 8, 10, 12)

/** Bottom sheet to log one set: weight (in the Settings unit) and reps. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogSetSheet(
    exercise: Exercise,
    unit: WeightUnit,
    accent: AccentColors,
    onDismiss: () -> Unit,
    onSave: (kg: Double, reps: Int) -> Unit,
) {
    val c = RepTheme.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val last = exercise.entries.maxByOrNull { it.time }

    // Start from the last set, so logging a heavier one is a tap on "+".
    // The field shows the last weight rounded to 0.1; if it's left as is, save the exact
    // stored weight, so an unchanged set can't come out heavier and look like a record.
    val prefillText = last?.let { formatInput(unit.fromKg(it.kg)) } ?: ""
    var weightText by rememberSaveable(exercise.id) { mutableStateOf(prefillText) }
    var reps by rememberSaveable(exercise.id) { mutableIntStateOf(last?.reps ?: 5) }
    var saving by remember { mutableStateOf(false) }

    val weight = parseNumber(weightText)
    val kg = if (last != null && weightText == prefillText) last.kg else weight?.let { unit.toKg(it) }
    val valid = kg != null && kg > 0 && kg <= 1000 && reps in 1..MaxReps
    val preview = if (valid) PrEntry("", 0, kg!!, reps) else null
    val beatsBest = preview != null && preview.beats(exercise.best)

    fun step(by: Double) {
        val next = ((weight ?: 0.0) + by).coerceAtLeast(0.0)
        // Snap to the step so 61 + 2.5 becomes 62.5, not 63.5.
        val snapped = Math.round(next / unit.step) * unit.step
        weightText = formatInput(snapped)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = c.surface1,
        contentColor = c.ink,
    ) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            Text("Log a set", style = MaterialTheme.typography.titleLarge, color = c.ink)
            Text(exercise.name, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)

            Spacer(Modifier.height(20.dp))
            Label("Weight (${unit.symbol})")
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepButton(RepIcons.Minus, "Less weight") { step(-unit.step) }
                Spacer(Modifier.width(12.dp))
                TextField(
                    value = weightText,
                    onValueChange = { text -> weightText = text.filter { it in '0'..'9' || it == '.' || it == ',' }.take(6) },
                    placeholder = { Text("0", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors(),
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                )
                Spacer(Modifier.width(12.dp))
                StepButton(RepIcons.Plus, "More weight") { step(unit.step) }
            }

            Spacer(Modifier.height(20.dp))
            Label("Reps")
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepButton(RepIcons.Minus, "Fewer reps", enabled = reps > 1) { reps = (reps - 1).coerceAtLeast(1) }
                Text(
                    reps.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = c.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                StepButton(RepIcons.Plus, "More reps", enabled = reps < MaxReps) { reps = (reps + 1).coerceAtMost(MaxReps) }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                QuickReps.forEach { n ->
                    val on = n == reps
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (on) accent.fill else c.surface2)
                            .clickable(role = Role.RadioButton, onClickLabel = "$n reps") { reps = n },
                    ) {
                        Text(n.toString(), style = MaterialTheme.typography.labelLarge, color = if (on) accent.on else c.ink)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            // What this set would mean, before saving it.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (beatsBest) accent.soft else c.surface2)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                if (beatsBest) {
                    Icon(RepIcons.Trophy, contentDescription = null, tint = accent.ink, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    when {
                        kg != null && kg > 1000 -> "That's more than ${formatWeight(1000.0, unit)}"
                        preview == null -> "Enter a weight above 0"
                        beatsBest -> "New personal record · ≈ ${formatWeight(preview.e1rm, unit)} 1RM"
                        else -> "≈ ${formatWeight(preview.e1rm, unit)} 1RM · best is ${formatWeight(exercise.best!!.e1rm, unit)}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (beatsBest) accent.ink else c.inkMuted,
                )
            }

            Spacer(Modifier.height(16.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (valid) accent.fill else c.surface3)
                    .clickable(enabled = valid && !saving, role = Role.Button) {
                        // One save per sheet, even on a double tap.
                        saving = true
                        // Save straight away (not after the closing animation), so rotating
                        // mid-animation can't lose the set or reopen the sheet to save it twice.
                        onSave(kg!!, reps)
                        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
                    },
            ) {
                Text(
                    "Save set",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (valid) accent.on else c.inkDisabled,
                )
            }
        }
    }
}

@Composable
internal fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = RepTheme.colors.inkMuted,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
internal fun StepButton(icon: ImageVector, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    val c = RepTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface2)
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = description, onClick = onClick),
    ) {
        Icon(icon, contentDescription = description, tint = if (enabled) c.ink else c.inkDisabled)
    }
}
