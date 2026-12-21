package com.example.myapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme

/** Placeholder for a section that hasn't been built yet: small app bar + empty state. */
@Composable
fun ComingSoonScreen(
    title: String,
    icon: ImageVector,
    accent: Color,
    onBack: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(RepTheme.colors.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 4.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(RepIcons.Back, contentDescription = "Back", tint = RepTheme.colors.ink)
            }
            Text(title, style = MaterialTheme.typography.titleLarge, color = RepTheme.colors.ink)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 48.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(RepTheme.colors.surface2),
            ) {
                Icon(icon, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.height(12.dp))
            Text("Nothing here yet", style = MaterialTheme.typography.titleMedium, color = RepTheme.colors.ink)
            Spacer(Modifier.height(4.dp))
            Text(
                "$title is next on the list.",
                style = MaterialTheme.typography.bodyMedium,
                color = RepTheme.colors.inkMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}
