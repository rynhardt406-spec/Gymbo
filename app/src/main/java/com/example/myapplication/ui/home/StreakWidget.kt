package com.example.myapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.bestStreak
import com.example.myapplication.data.currentStreak
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents

val StreakWidgetHeight = 88.dp

/**
 * Current streak as the hero number: a flame badge, the count in the accent colour,
 * and the best streak on the right.
 */
@Composable
fun StreakWidget(checkIns: Map<String, Int>, modifier: Modifier = Modifier) {
    val current = remember(checkIns) { currentStreak(checkIns) }
    val best = remember(checkIns) { maxOf(bestStreak(checkIns), current) }
    val days = { n: Int -> if (n == 1) "day" else "days" }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = RepTheme.colors.surface1,
        contentColor = RepTheme.colors.ink,
        modifier = modifier
            .fillMaxWidth()
            .height(StreakWidgetHeight)
            .clearAndSetSemantics {
                contentDescription = "$current ${days(current)} streak. Best $best ${days(best)}."
            },
    ) {
        Box(Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
            ) {
                // Flame badge
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(60.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .background(RepTheme.accents.brand.fill, CircleShape),
                    ) {
                        Icon(RepIcons.Flame, contentDescription = null, tint = RepTheme.accents.brand.on, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))

                // Current streak
                Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f)) {
                    Text(
                        "$current",
                        style = MaterialTheme.typography.displayMedium,
                        color = RepTheme.accents.brand.ink,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.alignByBaseline()) {
                        Text("${days(current)} streak", style = MaterialTheme.typography.titleMedium)
                    }
                }

                // Divider + best streak
                Box(
                    Modifier
                        .width(1.dp)
                        .fillMaxHeight(0.5f)
                        .background(RepTheme.colors.line),
                )
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(start = 16.dp),
                ) {
                    Text("BEST", style = MaterialTheme.typography.labelSmall, color = RepTheme.colors.inkMuted)
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "$best",
                            style = MaterialTheme.typography.labelMedium,
                            color = RepTheme.colors.inkMuted,
                            modifier = Modifier.alignByBaseline(),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            days(best),
                            style = MaterialTheme.typography.labelMedium,
                            color = RepTheme.colors.inkMuted,
                            modifier = Modifier.alignByBaseline(),
                        )
                    }
                }
            }
        }
    }
}
