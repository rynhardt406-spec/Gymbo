package com.example.myapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.BmiBand
import com.example.myapplication.data.BmiResult
import com.example.myapplication.data.CalorieRange
import com.example.myapplication.data.EnergyUnit
import com.example.myapplication.data.GramRange
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import com.example.myapplication.data.dayKey
import com.example.myapplication.ui.components.Avatar
import com.example.myapplication.ui.components.measuredLineHeight
import com.example.myapplication.ui.components.AttentionDot
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.AccentColors
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val AvatarSize = 48.dp
private const val CardCount = 4
private val CardGap = 12.dp
private val BottomPad = 16.dp

@Composable
fun HomeScreen(
    checkIns: Map<String, Int>,
    /** Today's date key; changing it (e.g. at midnight) refreshes the header. */
    today: String,
    photo: ImageBitmap?,
    name: String,
    showSetupHint: Boolean,
    weekStartsSunday: Boolean,
    /** BMI for the tile beside the streak; null until height and weight are set. */
    bmi: BmiResult?,
    /** Today's calories and protein against the goals, for the two rings. */
    diet: DietToday,
    onProfile: () -> Unit,
    onGym: () -> Unit,
    onRecords: () -> Unit,
    onDiet: () -> Unit,
    onStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = RepTheme.colors
    val accents = RepTheme.accents
    val (weekday, date) = remember(today) {
        val now = Date()
        SimpleDateFormat("EEEE", Locale.getDefault()).format(now) to
            SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(now)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Fit everything on one screen: cards shrink first (down to 56dp), and on
        // tall screens spare height goes into bigger heatmap squares.
        // Scroll is only a fallback for very small screens.
        // Header and label heights come from the text styles, so they grow with the font scale.
        val type = MaterialTheme.typography
        val headerText = (type.headlineMedium.measuredLineHeight() + 2.dp + type.labelMedium.measuredLineHeight())
            .coerceAtLeast(AvatarSize)
        val headerPadding = 4.dp + 12.dp
        val headerHeightNormal = headerText + headerPadding + 16.dp
        val headerHeightCompact = headerText + headerPadding
        val labelLine = labelLineHeight()

        val heatWidth = maxWidth - 32.dp
        val normalTile = homeTileHeight(compact = false)
        val compactTile = homeTileHeight(compact = true)
        // Gaps between the 4 cards, the heatmap and the two rows of tiles.
        val gaps = CardGap * (CardCount + 2) + BottomPad
        val dayLabels = dayLabelWidth()
        val (_, normalMinCell) = HeatmapMetrics.grid(heatWidth, dayLabels)
        // Compact mode for short screens: smaller header, 48dp cards, smaller squares, no legend,
        // compact streak and BMI tiles.
        val compact = maxHeight - headerHeightNormal - normalTile * 2 - gaps - HeatmapMetrics.cardHeight(normalMinCell, labelLine) < 56.dp * CardCount
        val tileHeight = if (compact) compactTile else normalTile
        val others = tileHeight * 2 + gaps
        val headerHeight = if (compact) headerHeightCompact else headerHeightNormal
        val minCell = if (compact) HeatmapMetrics.grid(heatWidth, dayLabels, HeatmapMetrics.CompactMinCell).second else normalMinCell
        val heatMin = HeatmapMetrics.cardHeight(minCell, labelLine, showLegend = !compact)
        val fixed = maxHeight - headerHeight - others
        val cardHeight = ((fixed - heatMin) / CardCount).coerceIn(if (compact) 48.dp else 56.dp, 88.dp)
        val spare = fixed - cardHeight * CardCount - heatMin
        // Cells may land slightly above the target after fitting the width, hence 0.8.
        val target = (minCell + spare / 7 * 0.8f).coerceIn(minCell, HeatmapMetrics.MaxCell)
        val (weeks, cell) = HeatmapMetrics.grid(heatWidth, dayLabels, target)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            // Header: centred weekday and date; profile picture on the left, its left edge
            // lined up with the card icons below (16dp card padding).
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
                    .padding(top = 4.dp, bottom = 12.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp + AvatarSize + 8.dp),
                ) {
                    Text(weekday, style = MaterialTheme.typography.headlineMedium, color = c.ink)
                    Spacer(Modifier.height(2.dp))
                    Text(date, style = MaterialTheme.typography.labelMedium, color = c.inkMuted)
                }
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onProfile)
                        .semantics { contentDescription = "Profile and settings" },
                    contentAlignment = Alignment.Center,
                ) {
                    Avatar(photo = photo, name = name, size = AvatarSize)
                    if (showSetupHint) {
                        AttentionDot(Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 2.dp))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(CardGap)) {
                HomeCard(
                    title = "Workouts",
                    icon = RepIcons.Dumbbell,
                    accent = accents.gym,
                    height = cardHeight,
                    onClick = onGym,
                )
                HomeCard(
                    title = "Personal records",
                    icon = RepIcons.Trophy,
                    accent = accents.records,
                    height = cardHeight,
                    onClick = onRecords,
                )
                HomeCard(
                    title = "Diet",
                    icon = RepIcons.Apple,
                    accent = accents.diet,
                    height = cardHeight,
                    onClick = onDiet,
                )
                HomeCard(
                    title = "Personal stats",
                    icon = RepIcons.Pulse,
                    accent = accents.stats,
                    height = cardHeight,
                    onClick = onStats,
                )
                MatchedRows(CardGap) {
                    // Streak and BMI side by side, half the width each.
                    // Equal heights: at least the planned height, taller if text ever needs it.
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                        val tile = Modifier.weight(1f).fillMaxHeight().heightIn(min = tileHeight)
                        StreakWidget(checkIns = checkIns, today = today, compact = compact, modifier = tile)
                        BmiWidget(result = bmi, onClick = onStats, compact = compact, modifier = tile)
                    }
                    // Today's calories and protein, the same size as the tiles above.
                    Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                        val tile = Modifier.weight(1f).fillMaxHeight()
                        CaloriesRing(diet = diet, onClick = onDiet, compact = compact, modifier = tile)
                        ProteinRing(diet = diet, onClick = onDiet, compact = compact, modifier = tile)
                    }
                }
                // Check-in history last: the tiles above are what changes day to day.
                CheckInHeatmap(
                    checkIns = checkIns,
                    weeks = weeks,
                    cell = cell,
                    showLegend = !compact,
                    weekStartsSunday = weekStartsSunday,
                )
            }
            Spacer(Modifier.height(BottomPad))
        }
    }
}

/**
 * Two rows stacked [gap] apart, the second made exactly the size of the first, so the ring
 * tiles always match the Streak and BMI tiles, even when large text makes those grow.
 */
@Composable
private fun MatchedRows(gap: Dp, content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val first = measurables[0].measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val second = measurables[1].measure(Constraints.fixed(first.width, first.height))
        val g = gap.roundToPx()
        layout(first.width, first.height * 2 + g) {
            first.placeRelative(0, 0)
            second.placeRelative(0, first.height + g)
        }
    }
}

/**
 * A compact tappable row card on surface-1, tinted with the colour theme's accent.
 */
@Composable
private fun HomeCard(
    title: String,
    icon: ImageVector,
    accent: AccentColors,
    height: Dp,
    onClick: () -> Unit,
) {
    val c = RepTheme.colors
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = c.surface1,
        contentColor = c.ink,
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(accent.soft),
            ) {
                Icon(icon, contentDescription = null, tint = accent.ink, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(16.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.fill),
            ) {
                Icon(RepIcons.ArrowRight, contentDescription = null, tint = accent.on, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A0A0B, widthDp = 400, heightDp = 860)
@Composable
private fun HomeScreenPreview() {
    // Sample check-ins: a scattered past and a current streak.
    val sample = remember {
        val cal = Calendar.getInstance()
        buildMap {
            for (i in 0 until 120) {
                val n = if (i < 6) 1 + i % 3 else (i * 7 + 3) % 5 - 1
                if (n > 0) put(dayKey(cal), n)
                cal.add(Calendar.DAY_OF_MONTH, -1)
            }
        }
    }
    MyApplicationTheme {
        HomeScreen(
            checkIns = sample, today = dayKey(Calendar.getInstance()), photo = null, name = "", showSetupHint = true, weekStartsSunday = false,
            bmi = BmiResult.Adult(22.8, BmiBand.Healthy, 16.0),
            diet = DietToday(1450.0, 62.0, CalorieRange(2900, 3200), GramRange(135, 185), EnergyUnit.Kcal),
            onProfile = {}, onGym = {}, onRecords = {}, onDiet = {}, onStats = {},
        )
    }
}
