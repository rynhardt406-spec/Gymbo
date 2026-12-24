package com.example.myapplication.ui.stats

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.records.Label
import com.example.myapplication.ui.records.StepButton
import com.example.myapplication.ui.records.fieldColors
import com.example.myapplication.ui.records.formatInput
import com.example.myapplication.ui.records.formatNumber
import com.example.myapplication.ui.records.parseNumber
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

/** What a number field accepts, in the unit shown to the user. */
data class NumberSpec(
    val label: String,
    val step: Double,
    val min: Double,
    val max: Double,
    val decimals: Boolean = true,
)

/**
 * Number field with −/+ buttons. The text is kept as typed; [spec] says what's valid.
 * [start] is where −/+ count from while the field is empty (the minimum if not given).
 */
@Composable
fun NumberField(text: String, onText: (String) -> Unit, spec: NumberSpec, description: String, start: Double? = null) {
    val value = parseNumber(text)
    fun step(by: Double) {
        val next = ((value ?: start ?: spec.min) + by).coerceIn(spec.min, spec.max)
        // Snap to the step, so 72.3 + 0.5 becomes 73, not 72.8.
        onText(formatInput((next / spec.step).roundToLong() * spec.step))
    }
    Label(spec.label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton(RepIcons.Minus, "Less $description") { step(-spec.step) }
        Spacer(Modifier.width(12.dp))
        TextField(
            value = text,
            onValueChange = { t ->
                onText(t.filter { it in '0'..'9' || (spec.decimals && (it == '.' || it == ',')) }.take(6))
            },
            placeholder = { Text("0", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = if (spec.decimals) KeyboardType.Decimal else KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors(),
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        )
        Spacer(Modifier.width(12.dp))
        StepButton(RepIcons.Plus, "More $description") { step(spec.step) }
    }
}

/** Message for a value outside [spec], or null when it's fine. */
fun NumberSpec.problem(value: Double?, unit: String): String? = when {
    value == null -> "Enter a number"
    value < min -> "Enter at least ${formatNumber(min)} $unit"
    value > max -> "Enter at most ${formatNumber(max)} $unit"
    else -> null
}

/**
 * Bottom sheet frame shared by the stats editors: title, content, a status line and Save.
 * Save runs at once (not after the closing animation), so rotating can't lose or repeat it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSheet(
    title: String,
    subtitle: String?,
    accent: AccentColors,
    problem: String?,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = RepTheme.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    val valid = problem == null

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state, containerColor = c.surface1, contentColor = c.ink) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp)) {
            // The fields scroll and Save stays pinned below them, so with the keyboard open
            // (or a tall sheet on a small screen) Save is never pushed out of reach.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = c.ink)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
                Spacer(Modifier.height(20.dp))
                content()
            }
            // Outside the scrolling part, next to Save, so the reason Save is greyed out is
            // always visible, even when the field it's about has scrolled away.
            if (problem != null) {
                Spacer(Modifier.height(8.dp))
                Text(problem, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            }
            Spacer(Modifier.height(20.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (valid) accent.fill else c.surface3)
                    .clickable(enabled = valid && !saving, role = Role.Button) {
                        saving = true
                        onSave()
                        scope.launch { state.hide() }.invokeOnCompletion { onDismiss() }
                    },
            ) {
                Text("Save", style = MaterialTheme.typography.labelLarge, color = if (valid) accent.on else c.inkDisabled)
            }
        }
    }
}

/** One-number editor: weight, resting heart rate or VO2 max. */
@Composable
fun ValueSheet(
    title: String,
    unitLabel: String,
    spec: NumberSpec,
    initial: Double?,
    accent: AccentColors,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
    subtitle: String? = null,
    extra: @Composable ColumnScope.(setText: (String) -> Unit) -> Unit = {},
) {
    var text by rememberSaveable { mutableStateOf(initial?.let(::formatInput) ?: "") }
    val value = parseNumber(text)
    EditSheet(
        title = title,
        subtitle = subtitle,
        accent = accent,
        problem = spec.problem(value, unitLabel),
        onDismiss = onDismiss,
        onSave = { onSave(value!!) },
    ) {
        NumberField(text, { text = it }, spec, title.lowercase())
        extra { text = it }
    }
}

/** Height in cm, or in feet and inches when Settings uses lb. Saves centimetres. */
@Composable
fun HeightSheet(
    initialCm: Double?,
    imperial: Boolean,
    accent: AccentColors,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    if (!imperial) {
        ValueSheet(
            title = "Height",
            unitLabel = "cm",
            spec = NumberSpec("Height (cm)", step = 1.0, min = 50.0, max = 260.0),
            initial = initialCm,
            accent = accent,
            onDismiss = onDismiss,
            onSave = onSave,
        )
        return
    }
    val (ft0, in0) = initialCm?.let(::toFeetInches) ?: (null to null)
    var feet by rememberSaveable { mutableStateOf(ft0?.toString() ?: "") }
    var inches by rememberSaveable { mutableStateOf(in0?.let(::formatInput) ?: "") }
    val ftSpec = NumberSpec("Feet", step = 1.0, min = 1.0, max = 8.0, decimals = false)
    val inSpec = NumberSpec("Inches", step = 1.0, min = 0.0, max = 11.9)
    val ft = parseNumber(feet)
    val inch = if (inches.isBlank()) 0.0 else parseNumber(inches)
    val cm = if (ft != null && inch != null) (ft * 12 + inch) * 2.54 else null
    EditSheet(
        title = "Height",
        subtitle = null,
        accent = accent,
        problem = ftSpec.problem(ft, "ft") ?: inSpec.problem(inch, "in")
            ?: if (cm != null && cm in 50.0..260.0) null else "Enter a height between 1′8″ and 8′6″",
        onDismiss = onDismiss,
        onSave = { onSave(cm!!) },
    ) {
        NumberField(feet, { feet = it }, ftSpec, "feet")
        Spacer(Modifier.height(16.dp))
        NumberField(inches, { inches = it }, inSpec, "inches")
    }
}

/** Centimetres to whole feet and inches (to 0.1), never showing 12 inches. */
fun toFeetInches(cm: Double): Pair<Int, Double> {
    val totalIn = (cm / 2.54 * 10).roundToLong() / 10.0
    var ft = (totalIn / 12).toInt()
    var inch = ((totalIn - ft * 12) * 10).roundToLong() / 10.0
    if (inch >= 12) {
        ft++
        inch -= 12
    }
    return ft to inch
}
