package com.example.myapplication.ui.workouts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.WeightUnit
import com.example.myapplication.data.Workout
import com.example.myapplication.data.WorkoutExercise
import com.example.myapplication.data.WorkoutsViewModel
import com.example.myapplication.data.isNameFree
import com.example.myapplication.ui.records.AddNameField
import com.example.myapplication.ui.records.EmptyNote
import com.example.myapplication.ui.records.TopBar
import com.example.myapplication.ui.records.formatWeight
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import kotlinx.coroutines.launch

/** Stands for "a new exercise" where an exercise id is expected. */
private const val NewExercise = "new"

/**
 * Workouts: the list of workouts, and inside each one its exercises with weight, sets and
 * reps. Both levels live here, so Undo still works after going back to the list.
 * [knownExercises] are names used elsewhere in the app, offered when adding an exercise.
 */
@Composable
fun WorkoutsScreen(model: WorkoutsViewModel, knownExercises: List<String>, unit: WeightUnit, onBack: () -> Unit) {
    val c = RepTheme.colors
    val accent = RepTheme.accents.gym
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val open = model.workouts.firstOrNull { it.id == openId }
    // Which editor is open survives rotation; after Save it's only kept (unsaved) while the
    // sheet animates away, so a rotation then doesn't reopen it.
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var closingId by remember { mutableStateOf<String?>(null) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var closingRename by remember { mutableStateOf(false) }

    BackHandler(enabled = open != null) { openId = null }

    // Quick repeats (e.g. a double tap on a bin) keep every earlier undo: one Undo reverses all.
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

    Box(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        if (open == null) {
            Page("Workouts", onBack) {
                item(key = "add") {
                    AddNameField(
                        placeholder = "New workout",
                        action = "Create workout",
                        blankError = "Type a workout name first",
                        takenError = "You already have a workout with that name",
                        accent = accent,
                        onAdd = { name ->
                            val added = model.addWorkout(name)
                            if (added != null) openId = added.id
                            added != null
                        },
                    )
                }
                if (model.workouts.isEmpty()) {
                    item(key = "empty") { EmptyNote("No workouts yet. Name your first one above, like Push day.") }
                }
                items(model.workouts, key = { it.id }) { w ->
                    ItemCard(
                        title = w.name,
                        detail = exerciseCount(w.exercises.size),
                        accent = accent,
                        clickLabel = "Open ${w.name}",
                        onClick = { openId = w.id },
                        onRemove = {
                            model.removeWorkout(w.id)?.let { (index, removed) ->
                                showUndo("${removed.name} removed") { model.restoreWorkout(index, removed) }
                            }
                        },
                    )
                }
            }
        } else {
            Page(
                title = open.name,
                onBack = { openId = null },
                action = {
                    IconButton(onClick = { renaming = true }) {
                        Icon(RepIcons.Pencil, contentDescription = "Rename workout", tint = c.ink)
                    }
                },
            ) {
                if (open.exercises.isEmpty()) {
                    item(key = "empty") { EmptyNote("No exercises yet.") }
                }
                items(open.exercises, key = { it.id }) { e ->
                    ItemCard(
                        title = e.name,
                        detail = formatPlan(e, unit),
                        accent = accent,
                        clickLabel = "Edit ${e.name}",
                        onClick = { editingId = e.id },
                        onRemove = {
                            model.removeExercise(open.id, e.id)?.let { (index, removed) ->
                                showUndo("${removed.name} removed") { model.restoreExercise(open.id, index, removed) }
                            }
                        },
                    )
                }
                item(key = "add") { AddExerciseButton(accent) { editingId = NewExercise } }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp)) { data ->
            Snackbar(data, shape = RoundedCornerShape(12.dp), containerColor = c.surface3, contentColor = c.ink, actionColor = accent.ink)
        }
    }

    if (open == null) return

    val sheetId = editingId ?: closingId
    val editing = open.exercises.firstOrNull { it.id == sheetId }
    if (editing != null || sheetId == NewExercise) {
        ExerciseSheet(
            initial = editing,
            suggestions = suggestions(open, model.workouts, knownExercises),
            unit = unit,
            accent = accent,
            onDismiss = {
                editingId = null
                closingId = null
            },
            onSave = { e ->
                closingId = sheetId
                editingId = null
                model.saveExercise(open.id, e)
            },
        )
    }
    if (renaming || closingRename) {
        RenameSheet(
            initial = open.name,
            isFree = { model.workouts.isNameFree(it, exceptId = open.id) },
            accent = accent,
            onDismiss = {
                renaming = false
                closingRename = false
            },
            onSave = {
                closingRename = true
                renaming = false
                model.renameWorkout(open.id, it)
            },
        )
    }
}

/** "60 kg · 3 × 10" (sets × reps), or "Bodyweight · 3 × 10". */
internal fun formatPlan(e: WorkoutExercise, unit: WeightUnit): String =
    "${if (e.kg > 0) formatWeight(e.kg, unit) else "Bodyweight"} · ${e.sets} × ${e.reps}"

internal fun exerciseCount(n: Int) = when (n) {
    0 -> "No exercises yet"
    1 -> "1 exercise"
    else -> "$n exercises"
}

/** Names from other workouts and [known], without repeats or what [workout] already has. */
internal fun suggestions(workout: Workout, all: List<Workout>, known: List<String>): List<String> {
    val used = workout.exercises.map { it.name.lowercase() }.toSet()
    return (all.flatMap { w -> w.exercises.map { it.name } } + known)
        .distinctBy { it.lowercase() }
        .filter { it.lowercase() !in used }
        .take(8)
}

@Composable
private fun Page(
    title: String,
    onBack: () -> Unit,
    action: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        TopBar(title, onBack, action)
        LazyColumn(
            // Room at the bottom so the Undo bar never covers the last item.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
            content = content,
        )
    }
}

/** A workout or an exercise: tap to open or edit it, bin to remove it. */
@Composable
private fun ItemCard(
    title: String,
    detail: String,
    accent: AccentColors,
    clickLabel: String,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val c = RepTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.surface1)
            .clickable(role = Role.Button, onClickLabel = clickLabel, onClick = onClick)
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(accent.soft),
        ) {
            Icon(RepIcons.Dumbbell, contentDescription = null, tint = accent.ink, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = c.inkMuted)
        }
        IconButton(onClick = onRemove) {
            Icon(RepIcons.Trash, contentDescription = "Remove $title", tint = c.inkMuted)
        }
    }
}

@Composable
private fun AddExerciseButton(accent: AccentColors, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accent.fill)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Icon(RepIcons.Plus, contentDescription = null, tint = accent.on, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Add exercise", style = MaterialTheme.typography.labelLarge, color = accent.on)
    }
}
