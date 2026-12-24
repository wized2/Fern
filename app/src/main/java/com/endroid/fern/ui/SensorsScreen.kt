package com.endroid.fern.ui

import androidx.compose.ui.res.stringResource
import com.endroid.fern.R
import androidx.compose.ui.semantics.Role
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.endroid.fern.monitor.SensorMath
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun SensorsContent(selected: Int?, onSelect: (Int?) -> Unit) {
    val context = LocalContext.current
    val sensors = remember {
        val sm = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        sm?.getSensorList(Sensor.TYPE_ALL)?.sortedBy { sensorTypeLabel(it.type).lowercase() + it.name.lowercase() } ?: emptyList()
    }
    val current = selected?.let { sensors.getOrNull(it) }

    if (current != null) {
        SensorDetail(current)
        return
    }

    var query by rememberSaveable { mutableStateOf("") }
    // Keep each sensor's index in the full list: the selection is stored as that index.
    val shown = remember(sensors, query) {
        sensors.withIndex().filter { (_, s) -> SensorMath.matches(query, sensorTypeLabel(s.type), s.name, s.vendor) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            if (sensors.isEmpty()) stringResource(R.string.sensors_empty)
            else stringResource(R.string.sensors_tap, sensors.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        if (sensors.isEmpty()) {
            Text(
                stringResource(R.string.sensors_none_reported),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.sensors_search)) },
            placeholder = { Text(stringResource(R.string.sensors_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        )
        if (shown.isEmpty()) {
            Text(
                stringResource(R.string.sensors_none_match),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(shown, key = { (i, s) -> "$i|${s.name}|${s.type}|${s.vendor}" }) { (i, sensor) ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClickLabel = "Open live chart") { onSelect(i) }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            sensorTypeLabel(sensor.type),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            sensor.name + " · " + (sensor.vendor.ifBlank { "unknown vendor" }),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private val AxisColors = listOf(Color(0xFF8E9BE0), Color(0xFFE57373), Color(0xFF7CB342))
private const val SampleCapacity = 150

/** One sensor: a live chart of its values and an info card, like a hardware inspector. */
@Composable
internal fun SensorDetail(sensor: Sensor) {
    val context = LocalContext.current
    var samples by remember(sensor) { mutableStateOf(emptyList<FloatArray>()) }
    DisposableEffect(sensor) {
        val sm = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                samples = SensorMath.push(samples, event.values.copyOf(), SampleCapacity)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { runCatching { sm?.unregisterListener(listener) } }
    }
    val unit = SensorMath.unit(sensor.type)
    val last = samples.lastOrNull()
    val count = SensorMath.plottedValues(sensor.type, last?.size ?: 0)
    val names = SensorMath.axisNames(count)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.extraLarge,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    sensorTypeLabel(sensor.type),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (last == null) {
                    Text(
                        "Waiting for readings. Event-style sensors only report when something happens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    names.forEachIndexed { i, n ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .background(AxisColors[i % AxisColors.size], CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "$n: ${SensorMath.signed(last[i])}" + if (unit.isNotEmpty()) " $unit" else "",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    SensorChart(samples, count)
                }
            }
        }
        Detail("Info") {
            Line("Manufacturer", sensor.vendor.ifBlank { "—" })
            Line("Model", sensor.name)
            Line("Type", sensorTypeLabel(sensor.type))
            Line("Resolution", String.format("%.4g", sensor.resolution) + if (unit.isNotEmpty()) " $unit" else "")
            Line("Maximum range", String.format("%.4g", sensor.maximumRange) + if (unit.isNotEmpty()) " $unit" else "")
            Line("Power", String.format("%.3f mA", sensor.power))
            if (sensor.minDelay > 0) Line("Fastest rate", String.format("%.0f Hz", 1_000_000f / sensor.minDelay))
            Line("Reporting", SensorMath.reportingMode(sensor.reportingMode))
            if (sensor.fifoMaxEventCount > 0) Line("Hardware buffer", "${sensor.fifoMaxEventCount} events")
            Line("Wake-up sensor", if (sensor.isWakeUpSensor) "Yes" else "No")
            sensor.stringType?.let { Line("String type", it) }
        }
    }
}

@Composable
private fun SensorChart(samples: List<FloatArray>, count: Int) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val all = (0 until count).flatMap { SensorMath.axis(samples, it) }
    val (lo, hi) = SensorMath.chartRange(all)
    Row(modifier = Modifier.fillMaxWidth().height(150.dp)) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(end = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(String.format("%.3g", hi), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format("%.3g", lo), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
            for (g in 0..4) {
                val y = size.height * g / 4f
                drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            val n = samples.size
            if (n < 2) return@Canvas
            for (a in 0 until count) {
                val path = Path()
                var started = false
                samples.forEachIndexed { i, v ->
                    val value = v.getOrNull(a) ?: return@forEachIndexed
                    val x = size.width * i / (SampleCapacity - 1).toFloat() + size.width * (SampleCapacity - n) / (SampleCapacity - 1).toFloat()
                    val y = size.height * (1f - (value - lo) / (hi - lo))
                    if (!started) { path.moveTo(x, y); started = true } else path.lineTo(x, y)
                }
                drawPath(path, AxisColors[a % AxisColors.size], style = Stroke(width = 3f))
            }
        }
    }
}

internal fun sensorTypeLabel(type: Int): String = when (type) {
    Sensor.TYPE_ACCELEROMETER -> "Accelerometer"
    Sensor.TYPE_MAGNETIC_FIELD -> "Magnetic field"
    Sensor.TYPE_ORIENTATION -> "Orientation"
    Sensor.TYPE_GYROSCOPE -> "Gyroscope"
    Sensor.TYPE_LIGHT -> "Light"
    Sensor.TYPE_PRESSURE -> "Pressure"
    Sensor.TYPE_TEMPERATURE -> "Temperature"
    Sensor.TYPE_PROXIMITY -> "Proximity"
    Sensor.TYPE_GRAVITY -> "Gravity"
    Sensor.TYPE_LINEAR_ACCELERATION -> "Linear acceleration"
    Sensor.TYPE_ROTATION_VECTOR -> "Rotation vector"
    Sensor.TYPE_RELATIVE_HUMIDITY -> "Humidity"
    Sensor.TYPE_AMBIENT_TEMPERATURE -> "Ambient temperature"
    Sensor.TYPE_GAME_ROTATION_VECTOR -> "Game rotation"
    Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "Gyro uncalibrated"
    Sensor.TYPE_SIGNIFICANT_MOTION -> "Significant motion"
    Sensor.TYPE_STEP_DETECTOR -> "Step detector"
    Sensor.TYPE_STEP_COUNTER -> "Step counter"
    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> "Geomagnetic rotation"
    Sensor.TYPE_HEART_RATE -> "Heart rate"
    Sensor.TYPE_POSE_6DOF -> "Pose 6DoF"
    Sensor.TYPE_STATIONARY_DETECT -> "Stationary detect"
    Sensor.TYPE_MOTION_DETECT -> "Motion detect"
    Sensor.TYPE_HEART_BEAT -> "Heart beat"
    Sensor.TYPE_LOW_LATENCY_OFFBODY_DETECT -> "Off-body detect"
    Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "Accel uncalibrated"
    else -> "Type $type"
}
