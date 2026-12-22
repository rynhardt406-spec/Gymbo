package com.example.myapplication.ui.settings

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.ColorTheme
import com.example.myapplication.data.EnergyUnit
import com.example.myapplication.data.Settings
import com.example.myapplication.data.ThemeMode
import com.example.myapplication.data.WeightUnit
import com.example.myapplication.ui.components.Avatar
import com.example.myapplication.ui.components.SegmentedControl
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import com.example.myapplication.ui.theme.swatch
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Arrangement

@Composable
fun SettingsScreen(
    settings: Settings,
    photo: ImageBitmap?,
    onChange: (Settings) -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onClearHistory: () -> Unit,
    onShuffleColors: () -> Unit,
    onBack: () -> Unit,
) {
    val c = RepTheme.colors
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Small top app bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(RepIcons.Back, contentDescription = "Back", tint = c.ink)
            }
            Text("Settings", style = MaterialTheme.typography.titleLarge, color = c.ink)
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Profile
            Group {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                    Box(
                        Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = "Choose profile photo", onClick = onPickPhoto),
                    ) {
                        Avatar(photo = photo, name = settings.name, size = 64.dp)
                    }
                    Spacer(Modifier.width(16.dp))
                    NameField(
                        name = settings.name,
                        onNameChange = { onChange(settings.copy(name = it.take(40))) },
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider(color = c.line)
                ActionRow(RepIcons.Camera, if (photo == null) "Add photo" else "Change photo", onClick = onPickPhoto)
                if (photo != null) {
                    HorizontalDivider(color = c.line)
                    ActionRow(RepIcons.Trash, "Remove photo", tint = c.danger, onClick = onRemovePhoto)
                }
            }

            Section("Appearance")
            Group {
                Column(Modifier.padding(16.dp)) {
                    RowLabel(RepIcons.Sun, "Mode")
                    Spacer(Modifier.height(12.dp))
                    SegmentedControl(
                        options = listOf(ThemeMode.System to "System", ThemeMode.Light to "Light", ThemeMode.Dark to "Dark"),
                        selected = settings.themeMode,
                        onSelect = { onChange(settings.copy(themeMode = it)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider(color = c.line)
                SwitchRow(
                    icon = RepIcons.Moon,
                    label = "AMOLED black",
                    sub = if (settings.themeMode == ThemeMode.Light) "Only applies in dark mode" else "Pure black background for OLED screens",
                    checked = settings.amoled,
                    enabled = settings.themeMode != ThemeMode.Light,
                    onCheckedChange = { onChange(settings.copy(amoled = it)) },
                )
            }

            Section("Colour theme")
            Group {
                ColorThemePicker(
                    selected = settings.colorTheme,
                    onSelect = { onChange(settings.copy(colorTheme = it)) },
                )
                if (settings.colorTheme == ColorTheme.Random) {
                    HorizontalDivider(color = c.line)
                    ActionRow(RepIcons.Shuffle, "Shuffle colours", onClick = onShuffleColors)
                }
            }

            Section("Units")
            Group {
                ChoiceRow(RepIcons.Scale, "Weight") {
                    SegmentedControl(
                        options = listOf(WeightUnit.Kg to "kg", WeightUnit.Lb to "lb"),
                        selected = settings.weightUnit,
                        onSelect = { onChange(settings.copy(weightUnit = it)) },
                        modifier = Modifier.width(136.dp),
                    )
                }
                HorizontalDivider(color = c.line)
                ChoiceRow(RepIcons.Bolt, "Energy") {
                    SegmentedControl(
                        options = listOf(EnergyUnit.Kcal to "kcal", EnergyUnit.Kj to "kJ"),
                        selected = settings.energyUnit,
                        onSelect = { onChange(settings.copy(energyUnit = it)) },
                        modifier = Modifier.width(136.dp),
                    )
                }
            }

            Section("Calendar")
            Group {
                ChoiceRow(RepIcons.Calendar, "Week starts on") {
                    SegmentedControl(
                        options = listOf(false to "Mon", true to "Sun"),
                        selected = settings.weekStartsSunday,
                        onSelect = { onChange(settings.copy(weekStartsSunday = it)) },
                        modifier = Modifier.width(136.dp),
                    )
                }
            }

            Section("Data")
            Group {
                ActionRow(RepIcons.Trash, "Clear streak history", tint = c.danger) { confirmClear = true }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                listOf("Version $version".takeIf { version.isNotEmpty() }, "Your data stays on this phone")
                    .filterNotNull().joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = c.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = c.surface2,
            title = { Text("Clear streak history?", color = c.ink) },
            text = { Text("Your heatmap and streaks start again from zero. This can't be undone.", color = c.inkMuted) },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; onClearHistory() }) {
                    Text("Clear", color = c.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = c.ink) }
            },
        )
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        color = RepTheme.colors.ink,
        modifier = Modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp),
    )
}

/** A list group: surface-1 card, radius 24, rows separated by hairlines. */
@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) {
    val c = RepTheme.colors
    Surface(
        shape = MaterialTheme.shapes.large,
        color = c.surface1,
        contentColor = c.ink,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(content = content)
    }
}

@Composable
private fun Thumb(icon: ImageVector, tint: Color = RepTheme.colors.ink, background: Color = RepTheme.colors.surface3) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(MaterialTheme.shapes.small)
            .background(background),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun RowLabel(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Thumb(icon)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = RepTheme.colors.ink)
    }
}

@Composable
private fun ChoiceRow(icon: ImageVector, label: String, control: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Thumb(icon)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = RepTheme.colors.ink, modifier = Modifier.weight(1f))
        control()
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    label: String,
    sub: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val c = RepTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Thumb(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, color = if (enabled) c.ink else c.inkMuted)
            Text(sub, style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null, // the whole row toggles
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = RepTheme.accents.brand.on,
                checkedTrackColor = RepTheme.accents.brand.fill,
                checkedBorderColor = RepTheme.accents.brand.fill,
                uncheckedThumbColor = c.inkMuted,
                uncheckedTrackColor = c.surface3,
                uncheckedBorderColor = c.lineStrong,
            ),
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: String, tint: Color = Color.Unspecified, onClick: () -> Unit) {
    val c = RepTheme.colors
    val isDanger = tint != Color.Unspecified
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (isDanger) Thumb(icon, tint = tint, background = c.dangerSoft) else Thumb(icon)
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (isDanger) tint else c.ink,
            modifier = Modifier.weight(1f),
        )
        Icon(RepIcons.Chevron, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(20.dp))
    }
}

/** Filled text field, no indicator line (Rep TextField). */
@Composable
private fun NameField(name: String, onNameChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val c = RepTheme.colors
    val focus = LocalFocusManager.current
    TextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text("Your name") },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.surface2,
            unfocusedContainerColor = c.surface2,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = c.ink,
            unfocusedTextColor = c.ink,
            focusedLabelColor = c.inkMuted,
            unfocusedLabelColor = c.inkMuted,
            cursorColor = c.ink,
        ),
        modifier = modifier,
    )
}

private fun ColorTheme.label() = when (this) {
    ColorTheme.Purple -> "Purple"
    ColorTheme.Blue -> "Blue"
    ColorTheme.Pink -> "Pink"
    ColorTheme.Teal -> "Teal"
    ColorTheme.Orange -> "Orange"
    ColorTheme.Lime -> "Lime"
    ColorTheme.Classic -> "Classic"
    ColorTheme.Random -> "Random"
}

/** Grid of round swatches, four per row; the selected one gets a ring. */
@Composable
private fun ColorThemePicker(selected: ColorTheme, onSelect: (ColorTheme) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .selectableGroup(),
    ) {
        ColorTheme.entries.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { theme ->
                    Swatch(
                        theme = theme,
                        isSelected = theme == selected,
                        onClick = { onSelect(theme) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun Swatch(theme: ColorTheme, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = RepTheme.colors
    val fill: Brush = when (theme) {
        // Half lime, half orange: the design system's two spaces.
        ColorTheme.Classic -> Brush.horizontalGradient(
            0.5f to ColorTheme.Lime.swatch, 0.5f to ColorTheme.Orange.swatch,
        )
        ColorTheme.Random -> Brush.sweepGradient(
            listOf(
                ColorTheme.Pink.swatch, ColorTheme.Orange.swatch, ColorTheme.Lime.swatch,
                ColorTheme.Teal.swatch, ColorTheme.Blue.swatch, ColorTheme.Purple.swatch, ColorTheme.Pink.swatch,
            ),
        )
        else -> Brush.linearGradient(listOf(theme.swatch, theme.swatch))
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .then(if (isSelected) Modifier.border(2.dp, c.ink, CircleShape) else Modifier)
                .padding(5.dp)
                .background(fill, CircleShape),
        ) {
            if (theme == ColorTheme.Random) {
                Icon(RepIcons.Shuffle, contentDescription = null, tint = Color(0xFF0A0A0B), modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        // One line, shrinking to fit: "Random" wrapped to "Rando / m" at large font sizes.
        val style = MaterialTheme.typography.labelMedium
        BasicText(
            theme.label(),
            style = style.copy(color = if (isSelected) c.ink else c.inkMuted),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
        )
    }
}
