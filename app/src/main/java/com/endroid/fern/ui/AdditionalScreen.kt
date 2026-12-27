package com.endroid.fern.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.endroid.fern.R
import androidx.compose.material3.FilterChip
import com.endroid.fern.monitor.IslandMath
import com.endroid.fern.monitor.IslandMetric
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.endroid.fern.overlay.OverlayService

@Composable
internal fun AdditionalContent() {
    val context = LocalContext.current
    val prefs = remember { com.endroid.fern.data.Prefs(context) }
    var overlayOn by remember { mutableStateOf(prefs.overlayEnabled) }
    var canDraw by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var widthDp by remember { mutableFloatStateOf(prefs.overlayWidthDp.toFloat()) }
    var heightDp by remember { mutableFloatStateOf(prefs.overlayHeightDp.toFloat()) }
    var opacity by remember { mutableFloatStateOf(prefs.overlayOpacity) }
    var xPercent by remember { mutableFloatStateOf(prefs.overlayXPercent.toFloat()) }
    var yDp by remember { mutableFloatStateOf(prefs.overlayYDp.toFloat()) }
    var gapDp by remember { mutableFloatStateOf(prefs.overlayGapDp.toFloat()) }
    var autoPosition by remember { mutableStateOf(prefs.overlayAutoPosition) }
    var showLabels by remember { mutableStateOf(prefs.overlayShowLabels) }
    var left by remember { mutableStateOf(IslandMath.metric(prefs.overlayLeft, IslandMetric.TEMP)) }
    var right by remember { mutableStateOf(IslandMath.metric(prefs.overlayRight, IslandMetric.RAM)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                canDraw = Settings.canDrawOverlays(context)
                // The island can be hidden by long-press or the tile while this screen is away.
                overlayOn = prefs.overlayEnabled
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    fun applyLayout() {
        prefs.overlayWidthDp = widthDp.toInt()
        prefs.overlayHeightDp = heightDp.toInt()
        prefs.overlayOpacity = opacity
        prefs.overlayXPercent = xPercent.toInt()
        prefs.overlayYDp = yDp.toInt()
        prefs.overlayGapDp = gapDp.toInt()
        prefs.overlayShowLabels = showLabels
        prefs.overlayAutoPosition = autoPosition
        prefs.overlayLeft = left.name
        prefs.overlayRight = right.name
        if (overlayOn && canDraw) OverlayService.reload(context)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Notch island",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            stringResource(R.string.island_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            stringResource(R.string.island_gestures) + " " + stringResource(R.string.island_heat, TempUnit.fmt(40f, 0), TempUnit.fmt(45f, 0)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(true, false).forEach { forLeft ->
                    Text(
                        stringResource(if (forLeft) R.string.island_left else R.string.island_right),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IslandMetric.values().forEach { metric ->
                            FilterChip(
                                selected = metric == if (forLeft) left else right,
                                onClick = {
                                    val next = IslandMath.choose(left, right, forLeft, metric)
                                    left = next.first
                                    right = next.second
                                    applyLayout()
                                },
                                label = {
                                    Text(
                                        stringResource(
                                            when (metric) {
                                                IslandMetric.CPU -> R.string.island_cpu
                                                IslandMetric.RAM -> R.string.island_ram
                                                IslandMetric.TEMP -> R.string.island_temp
                                                IslandMetric.BATTERY -> R.string.island_battery
                                            }
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show island", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (canDraw) "Permission granted" else "Needs overlay permission",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = overlayOn && canDraw,
                        onCheckedChange = { on ->
                            if (on && !canDraw) {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:" + context.packageName)
                                    )
                                )
                                return@Switch
                            }
                            overlayOn = on
                            prefs.overlayEnabled = on
                            if (on) {
                                applyLayout()
                                OverlayService.start(context)
                            } else {
                                OverlayService.stop(context)
                            }
                        }
                    )
                }
                if (!canDraw) {
                    FilledTonalButton(
                        onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" + context.packageName)
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant display over apps")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show labels", style = MaterialTheme.typography.titleSmall)
                        Text(
                            listOf(left, right).joinToString(" · ") {
                                val example = when (it) {
                                    IslandMetric.CPU -> 24f
                                    IslandMetric.RAM -> 81f
                                    IslandMetric.TEMP -> 37f
                                    IslandMetric.BATTERY -> 64f
                                }
                                IslandMath.text(it, example, TempUnit.fahrenheit, showLabels)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showLabels,
                        onCheckedChange = {
                            showLabels = it
                            applyLayout()
                        }
                    )
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Size", style = MaterialTheme.typography.titleSmall)
                Text("Width  " + widthDp.toInt() + " dp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = widthDp,
                    onValueChange = { widthDp = it },
                    valueRange = 120f..320f,
                    onValueChangeFinished = { applyLayout() }
                )
                Text("Height  " + heightDp.toInt() + " dp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = heightDp,
                    onValueChange = { heightDp = it },
                    valueRange = 28f..56f,
                    onValueChangeFinished = { applyLayout() }
                )
                Text(
                    stringResource(R.string.island_gap) + "  " + gapDp.toInt() + " dp",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = gapDp,
                    onValueChange = { gapDp = it },
                    valueRange = 0f..48f,
                    onValueChangeFinished = { applyLayout() }
                )
                Text("Opacity  " + (opacity * 100).toInt() + "%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = opacity,
                    onValueChange = { opacity = it },
                    valueRange = 0.35f..1f,
                    onValueChangeFinished = { applyLayout() }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Position", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.island_auto), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(R.string.island_auto_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoPosition,
                        onCheckedChange = {
                            autoPosition = it
                            applyLayout()
                        }
                    )
                }
                Text(
                    "Horizontal  " + xPercent.toInt() + "%  (0 left · 50 center · 100 right)",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = xPercent,
                    onValueChange = { xPercent = it },
                    valueRange = 0f..100f,
                    onValueChangeFinished = { applyLayout() }
                )
                Text(
                    "Vertical  " + yDp.toInt() + " dp from top",
                    style = MaterialTheme.typography.labelMedium
                )
                Slider(
                    value = yDp,
                    onValueChange = { yDp = it },
                    valueRange = 0f..120f,
                    onValueChangeFinished = { applyLayout() }
                )
                Text(
                    "Tip: wider gap + labels works best when Width is ~200–280 dp.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
