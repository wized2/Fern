package com.endroid.fern.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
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
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun SensorsContent() {
    val context = LocalContext.current
    val sensors = remember {
        val sm = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        sm?.getSensorList(Sensor.TYPE_ALL)?.sortedBy { it.name.lowercase() } ?: emptyList()
    }
    var expanded by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            if (sensors.isEmpty()) "No sensors reported"
            else "${sensors.size} sensors",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        if (sensors.isEmpty()) {
            Text(
                "This device did not report any sensors.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(sensors, key = { i, it -> "$i|${it.name}|${it.type}|${it.vendor}" }) { i, sensor ->
                val key = "$i|${sensor.name}|${sensor.type}|${sensor.vendor}"
                val open = expanded == key
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.large,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = if (open) null else key }
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            sensor.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            sensorTypeLabel(sensor.type) + " · " + (sensor.vendor.ifBlank { "unknown vendor" }),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (open) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Line("Type", sensorTypeLabel(sensor.type))
                            Line("Vendor", sensor.vendor.ifBlank { "—" })
                            Line("Max range", String.format("%.4g", sensor.maximumRange))
                            Line("Resolution", String.format("%.4g", sensor.resolution))
                            Line("Power", String.format("%.2f mA", sensor.power))
                            if (sensor.stringType != null) {
                                Line("String type", sensor.stringType)
                            }
                            SensorLiveBlock(sensor)
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
internal fun SensorLiveBlock(sensor: Sensor) {
    val context = LocalContext.current
    var values by remember(sensor.name, sensor.type) { mutableStateOf("Listening…") }
    DisposableEffect(sensor.name, sensor.type) {
        val sm = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                values = event.values.take(4).joinToString("  ") { String.format("%.3f", it) }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { runCatching { sm?.unregisterListener(listener) } }
    }
    Text(
        "Live: $values",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp)
    )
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
