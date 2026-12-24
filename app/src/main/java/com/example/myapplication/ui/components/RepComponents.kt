package com.example.myapplication.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents

/** Round profile picture: the photo if set, else initials, else a person icon. */
@Composable
fun Avatar(
    photo: ImageBitmap?,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val c = RepTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(c.surface3),
    ) {
        val initials = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            // A whole character, not half of one: an emoji is two Chars.
            .take(2).joinToString("") { it.substring(0, it.offsetByCodePoints(0, 1)).uppercase() }
        when {
            photo != null -> Image(
                bitmap = photo,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            initials.isNotEmpty() -> Text(
                initials,
                color = c.ink,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = (size.value * 0.36f).sp),
            )
            else -> Icon(RepIcons.User, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(size * 0.5f))
        }
    }
}

/** Small accent dot used as a gentle "look here" marker. */
@Composable
fun AttentionDot(modifier: Modifier = Modifier) {
    val c = RepTheme.colors
    Box(
        modifier
            .size(12.dp)
            .border(2.dp, c.bg, CircleShape)
            .padding(2.dp)
            .background(RepTheme.accents.brand.fill, CircleShape),
    )
}

/**
 * Rep segmented control: a pill track; the selected segment is a raised pill with ink text.
 * Each option is a radio button for accessibility.
 */
@Composable
fun <T> SegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    icons: Map<T, ImageVector> = emptyMap(),
) {
    val c = RepTheme.colors
    // Dark: surface-3 pill on a surface-2 track (design system). Light: white pill on a grey track.
    val track = if (c.isDark) c.surface2 else c.surface3
    val pill = if (c.isDark) c.surface3 else c.surface1
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(track)
            .padding(4.dp)
            .selectableGroup(),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) pill else track)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(value) },
            ) {
                icons[value]?.let {
                    Icon(it, contentDescription = null, tint = if (isSelected) c.ink else c.inkMuted, modifier = Modifier.size(18.dp))
                    Box(Modifier.size(6.dp))
                }
                // Shrinks to fit rather than clipping, e.g. "Maintenance" at large font sizes.
                val style = MaterialTheme.typography.labelLarge
                BasicText(
                    label,
                    style = style.copy(color = if (isSelected) c.ink else c.inkMuted),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}
