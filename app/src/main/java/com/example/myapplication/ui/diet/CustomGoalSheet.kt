package com.example.myapplication.ui.diet

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.EnergyUnit
import com.example.myapplication.data.KjPerKcal
import com.example.myapplication.ui.records.parseNumber
import com.example.myapplication.ui.stats.EditSheet
import com.example.myapplication.ui.stats.NumberField
import com.example.myapplication.ui.stats.NumberSpec
import com.example.myapplication.ui.stats.problem
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepTheme
import kotlin.math.roundToInt

/**
 * Sets the user's own daily calorie and protein goals. Either box can be left empty to keep
 * the recommendation for that one. Goals are saved in kcal (unrounded) and grams.
 */
@Composable
internal fun CustomGoalSheet(
    customKcal: Double?,
    customProteinG: Int?,
    /** The middle of the recommendation, offered as a starting point; null if there isn't one. */
    suggestedKcal: Int?,
    suggestedProteinG: Int?,
    energyUnit: EnergyUnit,
    accent: AccentColors,
    onDismiss: () -> Unit,
    onSave: (kcal: Double?, proteinG: Int?) -> Unit,
) {
    val c = RepTheme.colors
    val kj = energyUnit == EnergyUnit.Kj
    val unit = energyLabel(energyUnit)
    val shown = { kcal: Int -> shownValue(kcal.toDouble(), energyUnit) }
    val suggestedEnergy = suggestedKcal?.let { shown(it).toDouble() }
    // The limit always leaves room for the app's own recommendation.
    val energySpec = if (kj) {
        NumberSpec("Energy (kJ) a day", step = 100.0, min = 3350.0, max = maxOf(25100.0, suggestedEnergy ?: 0.0), decimals = false)
    } else {
        NumberSpec("Calories (kcal) a day", step = 50.0, min = 800.0, max = maxOf(6000.0, suggestedEnergy ?: 0.0), decimals = false)
    }
    val proteinSpec = NumberSpec("Protein (g) a day", step = 5.0, min = 20.0, max = 400.0, decimals = false)

    // The box shows a rounded number. Left as is, the exact stored goal is kept, and it isn't
    // checked again: rounding could put a goal at the limit just outside it in the other unit.
    val savedKcal = remember { customKcal }
    val prefill = rememberSaveable { customKcal?.let { shownValue(it, energyUnit, exact = true).toString() } ?: "" }
    var energyText by rememberSaveable { mutableStateOf(prefill) }
    val energyUnchanged = energyText == prefill
    var proteinText by rememberSaveable { mutableStateOf(customProteinG?.toString() ?: "") }
    val energy = parseNumber(energyText)
    val protein = parseNumber(proteinText)
    // Both optional: only checked when something is typed.
    val problem = (if (energyText.isBlank() || energyUnchanged) null else energySpec.problem(energy, unit)?.let { "Calories: $it" })
        ?: (if (proteinText.isBlank()) null else proteinSpec.problem(protein, "g")?.let { "Protein: $it" })

    EditSheet(
        title = "Custom goal",
        subtitle = "Leave a box empty to use the recommendation for it.",
        accent = accent,
        problem = problem,
        onDismiss = onDismiss,
        onSave = {
            val kcal = if (energyUnchanged) savedKcal else energy?.let { if (kj) it / KjPerKcal else it }
            val g = protein?.takeIf { proteinText.isNotBlank() }?.roundToInt()
            onSave(kcal, g)
        },
    ) {
        NumberField(energyText, { energyText = it }, energySpec, "calories", start = suggestedEnergy)
        if (suggestedKcal != null) {
            Suggestion("Use the recommended ${formatEnergy(suggestedKcal.toDouble(), energyUnit)} $unit", accent) {
                energyText = shown(suggestedKcal).toString()
            }
        }
        Spacer(Modifier.height(16.dp))
        NumberField(proteinText, { proteinText = it }, proteinSpec, "protein", start = suggestedProteinG?.toDouble())
        if (suggestedProteinG != null) {
            Suggestion("Use the recommended $suggestedProteinG g", accent) { proteinText = suggestedProteinG.toString() }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Set by a coach or dietitian? Enter it here. Your tracker and home screen will measure against it.",
            style = MaterialTheme.typography.bodySmall,
            color = c.inkMuted,
        )
    }
}

/** A tappable hint under a field that fills in the recommended number. */
@Composable
private fun Suggestion(label: String, accent: AccentColors, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = accent.ink,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 40.dp)
            .padding(vertical = 10.dp),
    )
}
