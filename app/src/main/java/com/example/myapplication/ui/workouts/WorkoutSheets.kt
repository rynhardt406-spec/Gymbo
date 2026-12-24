package com.example.myapplication.ui.workouts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.WeightUnit
import com.example.myapplication.data.WorkoutExercise
import com.example.myapplication.data.cleanName
import com.example.myapplication.data.newId
import com.example.myapplication.ui.records.Label
import com.example.myapplication.ui.records.fieldColors
import com.example.myapplication.ui.records.formatInput
import com.example.myapplication.ui.records.fromKg
import com.example.myapplication.ui.records.parseNumber
import com.example.myapplication.ui.records.step
import com.example.myapplication.ui.records.symbol
import com.example.myapplication.ui.records.toKg
import com.example.myapplication.ui.stats.EditSheet
import com.example.myapplication.ui.stats.NumberField
import com.example.myapplication.ui.stats.NumberSpec
import com.example.myapplication.ui.stats.problem
import com.example.myapplication.ui.theme.AccentColors

private const val MaxName = 40

/** Adds an exercise ([initial] null) or edits one: name, weight, sets and reps. */
@Composable
internal fun ExerciseSheet(
    initial: WorkoutExercise?,
    suggestions: List<String>,
    unit: WeightUnit,
    accent: AccentColors,
    onDismiss: () -> Unit,
    onSave: (WorkoutExercise) -> Unit,
) {
    // Decided once: after Save the sheet is still closing while [initial] already has the new values.
    val isNew = rememberSaveable { initial == null }
    val prefillWeight = rememberSaveable { initial?.takeIf { it.kg > 0 }?.let { formatInput(unit.fromKg(it.kg)) } ?: "" }
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var weightText by rememberSaveable { mutableStateOf(prefillWeight) }
    var setsText by rememberSaveable { mutableStateOf("${initial?.sets ?: 3}") }
    var repsText by rememberSaveable { mutableStateOf("${initial?.reps ?: 10}") }

    val weightSpec = NumberSpec(
        "Weight (${unit.symbol}) · empty for bodyweight",
        step = unit.step, min = 0.0, max = if (unit == WeightUnit.Lb) 2200.0 else 1000.0,
    )
    val setsSpec = NumberSpec("Sets", step = 1.0, min = 1.0, max = 20.0, decimals = false)
    val repsSpec = NumberSpec("Reps", step = 1.0, min = 1.0, max = 100.0, decimals = false)
    val weight = if (weightText.isBlank()) 0.0 else parseNumber(weightText)
    val sets = parseNumber(setsText)
    val reps = parseNumber(repsText)

    EditSheet(
        title = if (isNew) "Add exercise" else "Edit exercise",
        subtitle = null,
        accent = accent,
        problem = (if (name.isBlank()) "Enter an exercise name" else null)
            ?: weightSpec.problem(weight, unit.symbol)?.let { "Weight: $it" }
            ?: setsSpec.problem(sets, "set")?.let { "Sets: $it" }
            ?: repsSpec.problem(reps, "reps")?.let { "Reps: $it" },
        onDismiss = onDismiss,
        onSave = {
            onSave(
                WorkoutExercise(
                    id = initial?.id ?: newId(),
                    name = cleanName(name),
                    // The field shows a rounded weight; left as is, keep the exact stored one.
                    kg = if (initial != null && weightText == prefillWeight) initial.kg else unit.toKg(weight!!),
                    sets = sets!!.toInt(),
                    reps = reps!!.toInt(),
                ),
            )
        },
    ) {
        Label("Exercise")
        NameField(name, "e.g. Bench press") { name = it }
        if (isNew && name.isBlank() && suggestions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                suggestions.forEach { s ->
                    Text(
                        s,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent.ink,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.soft)
                            .clickable(role = Role.Button, onClickLabel = "Use $s") { name = s }
                            .heightIn(min = 40.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        NumberField(weightText, { weightText = it }, weightSpec, "weight")
        Spacer(Modifier.height(16.dp))
        NumberField(setsText, { setsText = it }, setsSpec, "sets")
        Spacer(Modifier.height(16.dp))
        NumberField(repsText, { repsText = it }, repsSpec, "reps")
    }
}

@Composable
internal fun RenameSheet(
    initial: String,
    isFree: (String) -> Boolean,
    accent: AccentColors,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    EditSheet(
        title = "Rename workout",
        subtitle = null,
        accent = accent,
        problem = when {
            name.isBlank() -> "Enter a workout name"
            !isFree(name) -> "You already have a workout with that name"
            else -> null
        },
        onDismiss = onDismiss,
        onSave = { onSave(name) },
    ) {
        NameField(name, "Workout name") { name = it }
    }
}

@Composable
private fun NameField(value: String, placeholder: String, onChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = { onChange(it.take(MaxName)) },
        placeholder = { Text(placeholder) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        shape = RoundedCornerShape(12.dp),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    )
}
