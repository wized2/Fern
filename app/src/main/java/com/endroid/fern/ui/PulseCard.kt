package com.endroid.fern.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.endroid.fern.monitor.Insight
import com.endroid.fern.monitor.InsightLevel
import com.endroid.fern.monitor.Pulse

/** Theme-aware colour for an insight level: calm primary when fine, warmer as it matters more. */
@Composable
internal fun levelColor(level: InsightLevel): Color = when (level) {
    InsightLevel.Good -> MaterialTheme.colorScheme.primary
    InsightLevel.Info -> MaterialTheme.colorScheme.secondary
    InsightLevel.Warn -> MaterialTheme.colorScheme.tertiary
    InsightLevel.Alert -> MaterialTheme.colorScheme.error
}

private fun levelIcon(level: InsightLevel): ImageVector = when (level) {
    InsightLevel.Good -> Icons.Filled.Favorite
    InsightLevel.Info -> Icons.Filled.Info
    InsightLevel.Warn -> Icons.Filled.Warning
    InsightLevel.Alert -> Icons.Filled.Error
}

/** A softly breathing badge that shows the phone's mood at a glance. */
@Composable
internal fun PulseOrb(level: InsightLevel) {
    val color by animateColorAsState(levelColor(level), tween(600), label = "orbColor")
    val t = rememberInfiniteTransition(label = "orb")
    val breathe by t.animateFloat(
        0.9f, 1.1f,
        infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orbBreathe"
    )
    val onColor = if (color.luminance() > 0.5f) Color.Black else Color.White
    Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(54.dp)
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                }
                .background(color.copy(alpha = 0.2f), CircleShape)
        )
        Box(
            Modifier
                .size(38.dp)
                .background(color, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(levelIcon(level), contentDescription = null, tint = onColor, modifier = Modifier.size(20.dp))
        }
    }
}

/** The few things about the phone worth knowing right now, in plain words. */
@Composable
internal fun InsightsCard(pulse: Pulse) {
    val shown = pulse.insights.take(3)
    val more = pulse.insights.size - shown.size
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            shown.forEach { InsightRow(it) }
            if (more > 0) {
                Text(
                    "+$more more worth a look",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InsightRow(ins: Insight) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .padding(top = 6.dp)
                .size(10.dp)
                .background(levelColor(ins.level), CircleShape)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                ins.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                ins.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
