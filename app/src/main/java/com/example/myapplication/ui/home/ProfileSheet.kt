package com.example.myapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.components.Avatar
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import kotlinx.coroutines.launch

/**
 * Opened from the avatar: change or remove the photo, and get to Settings.
 * Until Settings has been opened once, a card invites the user to set things up.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    photo: ImageBitmap?,
    name: String,
    showSetupHint: Boolean,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = RepTheme.colors
    val brand = RepTheme.accents.brand
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Animate the sheet away, then run the action. Taps after the first are ignored,
    // so a quick double tap can't launch the picker or open Settings twice.
    var closing by remember { mutableStateOf(false) }
    val closeThen = { action: () -> Unit ->
        if (!closing) {
            closing = true
            scope.launch { state.hide() }.invokeOnCompletion { onDismiss(); action() }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = c.surface2,
        contentColor = c.ink,
        scrimColor = c.scrim,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        ) {
            // Big avatar with a camera badge; tapping it picks a photo.
            Box(Modifier.size(96.dp)) {
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = "Choose profile photo") { closeThen(onPickPhoto) },
                ) {
                    Avatar(photo = photo, name = name, size = 96.dp)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(32.dp)
                        .background(c.surface2, CircleShape)
                        .padding(3.dp)
                        .background(brand.fill, CircleShape),
                ) {
                    Icon(RepIcons.Camera, contentDescription = null, tint = brand.on, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                name.ifBlank { "Your profile" },
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(20.dp))

            if (showSetupHint) {
                Surface(
                    onClick = { closeThen(onOpenSettings) },
                    shape = MaterialTheme.shapes.large,
                    color = brand.soft,
                    contentColor = c.ink,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Set up your profile", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Add your name, pick light or dark mode and choose your units.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.inkMuted,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .background(brand.fill, CircleShape),
                        ) {
                            Icon(RepIcons.ArrowRight, contentDescription = null, tint = brand.on, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = c.surface1,
                contentColor = c.ink,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    SheetRow(RepIcons.Camera, if (photo == null) "Add photo" else "Change photo") { closeThen(onPickPhoto) }
                    if (photo != null) {
                        HorizontalDivider(color = c.line)
                        SheetRow(RepIcons.Trash, "Remove photo", tint = c.danger) { closeThen(onRemovePhoto) }
                    }
                    HorizontalDivider(color = c.line)
                    SheetRow(RepIcons.Settings, "Settings") { closeThen(onOpenSettings) }
                }
            }
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, tint: Color = Color.Unspecified, onClick: () -> Unit) {
    val c = RepTheme.colors
    val color = if (tint == Color.Unspecified) c.ink else tint
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = color, modifier = Modifier.weight(1f))
        Icon(RepIcons.Chevron, contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(20.dp))
    }
}
