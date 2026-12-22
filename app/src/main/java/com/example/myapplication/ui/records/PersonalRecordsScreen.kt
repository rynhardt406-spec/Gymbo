package com.example.myapplication.ui.records

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.Exercise
import com.example.myapplication.data.PersonalRecordsViewModel
import com.example.myapplication.data.PrEntry
import com.example.myapplication.data.WeightUnit
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Personal records: add an exercise at the top, a graph of the selected exercise's
 * record over time below it, then the exercise list and the selected exercise's sets.
 */
@Composable
fun PersonalRecordsScreen(
    model: PersonalRecordsViewModel,
    unit: WeightUnit,
    onBack: () -> Unit,
) {
    val c = RepTheme.colors
    val accent = RepTheme.accents.records
    val exercises = model.exercises
    val selected = exercises.firstOrNull { it.id == model.selectedId }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var logForId by rememberSaveable { mutableStateOf<String?>(null) }
    // After Save the sheet is still animating away. It's kept on screen through this
    // (not saved) state, so after a rotation it doesn't come back.
    var closingId by remember { mutableStateOf<String?>(null) }

    // Undo replaces a confirmation dialog: removing is one tap, and a mistake is one tap to fix.
    // A new message replaces the old one, so its undo is kept too: after two quick removals
    // (e.g. a double tap on the bin, which hits the card that slid up), Undo restores both.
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
            // An older message that was replaced leaves its undo for the newer one.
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
            TopBar("Personal records", onBack)
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "add") {
                    AddNameField(
                        placeholder = "Add an exercise",
                        action = "Add exercise",
                        blankError = "Type an exercise name first",
                        takenError = "That exercise is already on your list",
                        accent = accent,
                        onAdd = model::addExercise,
                    )
                }
                item(key = "chart") {
                    ProgressCard(exercise = selected, unit = unit, accent = accent)
                }
                item(key = "exercises-title") { SectionTitle("Exercises") }
                if (exercises.isEmpty()) {
                    item(key = "empty") {
                        EmptyNote("No exercises yet. Add one above to start tracking your records.")
                    }
                }
                items(exercises, key = { it.id }) { ex ->
                    ExerciseCard(
                        exercise = ex,
                        unit = unit,
                        isSelected = ex.id == selected?.id,
                        accent = accent,
                        onSelect = {
                            model.select(ex.id)
                            scope.launch { listState.animateScrollToItem(1) }
                        },
                        onLog = { logForId = ex.id },
                        onRemove = {
                            model.removeExercise(ex.id)?.let { (index, removed) ->
                                showMessage("${removed.name} removed") { model.restoreExercise(index, removed) }
                            }
                        },
                    )
                }
                if (selected != null && selected.entries.isNotEmpty()) {
                    item(key = "sets-title") { SectionTitle("${selected.name} sets") }
                    val prIds = selected.progression.map { it.id }.toSet()
                    items(selected.entries.sortedByDescending { it.time }, key = { "set-${it.id}" }) { entry ->
                        SetRow(
                            entry = entry,
                            unit = unit,
                            isRecord = entry.id in prIds,
                            accent = accent,
                            onRemove = {
                                model.removeEntry(selected.id, entry.id)?.let { removed ->
                                    showMessage("Set removed") { model.restoreEntry(selected.id, removed) }
                                }
                            },
                        )
                    }
                }
            }
        }
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        ) { data ->
            Snackbar(
                data,
                shape = RoundedCornerShape(12.dp),
                containerColor = c.surface3,
                contentColor = c.ink,
                actionColor = accent.ink,
            )
        }
    }

    val logFor = exercises.firstOrNull { it.id == (logForId ?: closingId) }
    if (logFor != null) {
        LogSetSheet(
            exercise = logFor,
            unit = unit,
            accent = accent,
            onDismiss = {
                logForId = null
                closingId = null
            },
            onSave = { kg, reps ->
                closingId = logFor.id
                logForId = null
                model.logSet(logFor.id, kg, reps)?.let { result ->
                    val set = formatSet(result.entry, unit)
                    val message = if (result.isNewBest) "New PR: ${result.exerciseName} $set" else "Set logged: $set"
                    showMessage(message) { model.removeEntry(logFor.id, result.entry.id) }
                }
                scope.launch { listState.animateScrollToItem(1) }
            },
        )
    }
}

@Composable
internal fun TopBar(title: String, onBack: () -> Unit, action: @Composable () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 4.dp),
    ) {
        IconButton(onClick = onBack) {
            Icon(RepIcons.Back, contentDescription = "Back", tint = RepTheme.colors.ink)
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = RepTheme.colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        action()
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = RepTheme.colors.inkMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
internal fun EmptyNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = RepTheme.colors.inkMuted,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RepTheme.colors.surface1)
            .padding(16.dp),
    )
}

/** Text field with an Add button. Blank or duplicate names are refused with a short note. */
@Composable
internal fun AddNameField(
    placeholder: String,
    action: String,
    blankError: String,
    takenError: String,
    accent: AccentColors,
    onAdd: (String) -> Boolean,
) {
    val c = RepTheme.colors
    val focus = LocalFocusManager.current
    var text by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val submit = {
        when {
            text.isBlank() -> error = blankError
            onAdd(text) -> {
                text = ""
                error = null
                focus.clearFocus()
            }
            else -> error = takenError
        }
    }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = text,
                onValueChange = {
                    text = it.take(40)
                    error = null
                },
                placeholder = { Text(placeholder) },
                singleLine = true,
                isError = error != null,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                colors = fieldColors(),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.fill)
                    .clickable(role = Role.Button, onClickLabel = action) { submit() },
            ) {
                Icon(RepIcons.Plus, contentDescription = action, tint = accent.on)
            }
        }
        if (error != null) {
            Text(
                error!!,
                style = MaterialTheme.typography.bodySmall,
                color = c.danger,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
            )
        }
    }
}

@Composable
internal fun fieldColors() = RepTheme.colors.let { c ->
    TextFieldDefaults.colors(
        focusedContainerColor = c.surface2,
        unfocusedContainerColor = c.surface2,
        errorContainerColor = c.surface2,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        focusedTextColor = c.ink,
        unfocusedTextColor = c.ink,
        errorTextColor = c.ink,
        focusedPlaceholderColor = c.inkMuted,
        unfocusedPlaceholderColor = c.inkMuted,
        errorPlaceholderColor = c.inkMuted,
        cursorColor = c.ink,
        errorCursorColor = c.ink,
    )
}

/** The selected exercise's best set, plus the graph of how its record has grown. */
@Composable
private fun ProgressCard(exercise: Exercise?, unit: WeightUnit, accent: AccentColors) {
    val c = RepTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface1)
            .padding(16.dp),
    ) {
        if (exercise == null) {
            Text("Add an exercise to see your progress", style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
            return@Column
        }
        val best = exercise.best
        Text(
            exercise.name.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = c.inkMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        if (best == null) {
            Text("No record yet", style = MaterialTheme.typography.headlineSmall, color = c.ink)
        } else {
            Text(formatSet(best, unit), style = MaterialTheme.typography.headlineMedium, color = c.ink)
            Text(
                "≈ ${formatWeight(best.e1rm, unit)} estimated 1-rep max",
                style = MaterialTheme.typography.bodyMedium,
                color = c.inkMuted,
            )
        }
        Spacer(Modifier.height(12.dp))
        if (best == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PrChartHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surface2),
            ) {
                Text(
                    "Log a set to start your graph",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.inkMuted,
                )
            }
        } else {
            PrChart(exercise = exercise, unit = unit, accent = accent)
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: Exercise,
    unit: WeightUnit,
    isSelected: Boolean,
    accent: AccentColors,
    onSelect: () -> Unit,
    onLog: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = RepTheme.colors
    val shape = RoundedCornerShape(16.dp)
    val best = exercise.best
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(c.surface1)
            .then(if (isSelected) Modifier.border(2.dp, accent.fill, shape) else Modifier)
            .clickable(role = Role.Button, onClickLabel = "Show ${exercise.name} on the graph", onClick = onSelect)
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.soft),
        ) {
            Icon(RepIcons.Trophy, contentDescription = null, tint = accent.ink, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                exercise.name,
                style = MaterialTheme.typography.titleMedium,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (best == null) "No sets yet" else "Best ${formatSet(best, unit)}",
                style = MaterialTheme.typography.bodySmall,
                color = c.inkMuted,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .height(40.dp)
                .clip(CircleShape)
                .background(accent.fill)
                .clickable(role = Role.Button, onClickLabel = "Log a set of ${exercise.name}", onClick = onLog)
                .padding(start = 10.dp, end = 14.dp),
        ) {
            Icon(RepIcons.Plus, contentDescription = null, tint = accent.on, modifier = Modifier.size(18.dp))
            Text("Log", style = MaterialTheme.typography.labelLarge, color = accent.on)
        }
        IconButton(onClick = onRemove) {
            Icon(RepIcons.Trash, contentDescription = "Remove ${exercise.name}", tint = c.inkMuted)
        }
    }
}

@Composable
private fun SetRow(entry: PrEntry, unit: WeightUnit, isRecord: Boolean, accent: AccentColors, onRemove: () -> Unit) {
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
            Text(formatSet(entry, unit), style = MaterialTheme.typography.titleSmall, color = c.ink)
            Text(
                SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(entry.time)),
                style = MaterialTheme.typography.bodySmall,
                color = c.inkMuted,
            )
        }
        if (isRecord) {
            // A record is marked with an icon and a word, not colour alone.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accent.soft)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(RepIcons.Trophy, contentDescription = null, tint = accent.ink, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("PR", style = MaterialTheme.typography.labelSmall, color = accent.ink)
            }
        }
        IconButton(onClick = onRemove) {
            Icon(RepIcons.Trash, contentDescription = "Remove set", tint = c.inkMuted, modifier = Modifier.size(20.dp))
        }
    }
}
