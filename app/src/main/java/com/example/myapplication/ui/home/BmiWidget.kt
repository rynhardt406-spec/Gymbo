package com.example.myapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.BmiBand
import com.example.myapplication.data.BmiResult
import com.example.myapplication.data.roundBmi
import com.example.myapplication.ui.records.formatNumber
import com.example.myapplication.ui.stats.BmiMax
import com.example.myapplication.ui.stats.BmiMin
import com.example.myapplication.ui.stats.ScaleBounds
import com.example.myapplication.ui.stats.bmiScalePosition
import com.example.myapplication.ui.stats.percentileText
import com.example.myapplication.ui.theme.RepIcons
import com.example.myapplication.ui.theme.RepTheme
import com.example.myapplication.ui.theme.accents

/**
 * BMI at a glance, beside the streak: the value, a small band scale with a marker, and the
 * band. Tap to open Personal stats, where it's set up and explained.
 */
@Composable
fun BmiWidget(result: BmiResult?, onClick: () -> Unit, compact: Boolean, modifier: Modifier = Modifier) {
    val c = RepTheme.colors
    val accent = RepTheme.accents.stats
    val band = when (result) {
        is BmiResult.Adult -> result.band
        is BmiResult.Child -> result.band
        else -> null
    }
    val value = result?.let { formatNumber(roundBmi(it.bmi)) }
    val footer = when (result) {
        null -> "Add height & weight"
        is BmiResult.Adult -> band!!.label
        is BmiResult.Child -> "${band!!.label} · ${percentileText(result.percentile).replace(" percentile", " pct")}"
        is BmiResult.NeedsSex -> "Choose sex in stats"
        is BmiResult.TooYoung -> "Not used under 2"
    }
    val spoken = if (value == null) "BMI not set. $footer." else "BMI $value. $footer."

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = c.surface1,
        contentColor = c.ink,
        modifier = modifier.clearAndSetSemantics {
            contentDescription = spoken
            role = Role.Button
            onClick(label = "Open personal stats") { onClick(); true }
        },
    ) {
        HomeTileContent(
            icon = RepIcons.Pulse,
            badgeFill = accent.fill,
            badgeOn = accent.on,
            label = "BMI",
            value = value ?: "–",
            valueColor = if (value == null) c.inkMuted else c.ink,
            unit = null,
            footer = footer,
            compact = compact,
        ) {
            // Four bands sized like the full scale in Personal stats; the current one filled.
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                BmiBand.entries.forEachIndexed { i, b ->
                    Box(
                        Modifier
                            .weight((ScaleBounds[i + 1] - ScaleBounds[i]).toFloat())
                            .fillMaxHeight()
                            .background(if (b == band) accent.fill else c.surface3, RoundedCornerShape(3.dp)),
                    )
                }
            }
            if (result != null && band != null) {
                val fraction = ((bmiScalePosition(result).coerceIn(BmiMin, BmiMax) - BmiMin) / (BmiMax - BmiMin)).toFloat()
                val dot = 12.dp
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (maxWidth - dot) * fraction)
                        .requiredSize(dot)
                        .background(c.surface1, CircleShape)
                        .padding(2.dp)
                        .background(c.ink, CircleShape),
                )
            }
        }
    }
}
