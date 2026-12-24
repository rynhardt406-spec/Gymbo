package com.example.myapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.bestStreak
import com.example.myapplication.data.currentStreak
import com.example.myapplication.data.dayKey
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import java.util.Calendar

/**
 * Current streak as a half-width tile: flame badge, the count in the accent colour,
 * a bar for each of the last 7 days (filled on days you opened the app), and the best streak.
 */
@Composable
fun StreakWidget(checkIns: Map<String, Int>, today: String, compact: Boolean, modifier: Modifier = Modifier) {
    val current = remember(checkIns) { currentStreak(checkIns) }
    val best = remember(checkIns) { maxOf(bestStreak(checkIns), current) }
    // Oldest first, ending today. Keyed on today so it moves on at midnight.
    val week = remember(checkIns, today) {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -6) }
        List(7) {
            val active = (checkIns[dayKey(cal)] ?: 0) > 0
            cal.add(Calendar.DAY_OF_MONTH, 1)
            active
        }
    }
    val days = { n: Int -> if (n == 1) "day" else "days" }
    val brand = RepTheme.accents.brand
    val c = RepTheme.colors

    Surface(
        shape = MaterialTheme.shapes.large,
        color = c.surface1,
        contentColor = c.ink,
        modifier = modifier.clearAndSetSemantics {
            contentDescription = "$current ${days(current)} streak. Best $best ${days(best)}. " +
                "Active ${week.count { it }} of the last 7 days."
        },
    ) {
        HomeTileContent(
            icon = RepIcons.Flame,
            badgeFill = brand.fill,
            badgeOn = brand.on,
            label = "Streak",
            value = "$current",
            valueColor = brand.ink,
            unit = days(current),
            footer = "Best $best ${days(best)}",
            compact = compact,
        ) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                week.forEach { active ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (active) brand.fill else c.surface3, RoundedCornerShape(3.dp)),
                    )
                }
            }
        }
    }
}
