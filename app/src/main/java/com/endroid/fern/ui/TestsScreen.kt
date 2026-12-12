package com.endroid.fern.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun TestsContent(selected: String? = null, onSelect: (String?) -> Unit = {}) {
    val context = LocalContext.current
    var colorTest by remember { mutableStateOf<Color?>(null) }
    var touchHits by remember { mutableStateOf(0) }
    var accel by remember { mutableStateOf("—") }
    var gyro by remember { mutableStateOf("—") }
    var light by remember { mutableStateOf("—") }
    var mag by remember { mutableStateOf("—") }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                val v = event.values
                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (v.size >= 3) {
                            accel = String.format("x %.2f  y %.2f  z %.2f", v[0], v[1], v[2])
                        }
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        if (v.size >= 3) {
                            gyro = String.format("x %.2f  y %.2f  z %.2f", v[0], v[1], v[2])
                        }
                    }
                    Sensor.TYPE_LIGHT -> {
                        if (v.isNotEmpty()) {
                            light = String.format("%.1f lx", v[0])
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (v.size >= 3) {
                            mag = String.format("x %.1f  y %.1f  z %.1f µT", v[0], v[1], v[2])
                        }
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)?.let {
            sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        sm?.getDefaultSensor(Sensor.TYPE_LIGHT)?.let {
            sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)?.let {
            sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            runCatching { sm?.unregisterListener(listener) }
        }
    }

    if (colorTest != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colorTest!!)
                .clickable { colorTest = null },
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Tap to exit",
                color = if (colorTest == Color.Black || colorTest == Color.Blue) Color.White else Color.Black,
                style = MaterialTheme.typography.titleMedium
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Hardware tests", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(
            "Quick checks for display, vibration, sensors and touch. Fully offline.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Detail("Display") {
            Text("Full-screen color — tap the screen to leave", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    "White" to Color.White,
                    "Black" to Color.Black,
                    "Red" to Color.Red,
                    "Green" to Color(0xFF00C853),
                    "Blue" to Color.Blue
                ).forEach { (label, c) ->
                    OutlinedButton(onClick = { colorTest = c }, modifier = Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }

        Detail("Vibration") {
            Button(
                onClick = {
                    runCatching {
                        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val vm = context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                            vm.defaultVibrator
                        } else {
                            @Suppress("DEPRECATION")
                            context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as Vibrator
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vibrator.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
                        } else {
                            @Suppress("DEPRECATION")
                            vibrator.vibrate(80)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Vibrate once")
            }
        }

        Detail("Motion sensors") {
            Line("Accelerometer", accel)
            Line("Gyroscope", gyro)
            Line("Light", light)
            Line("Magnetometer", mag)
        }

        Detail("Touch") {
            Text("Taps: $touchHits", style = MaterialTheme.typography.titleMedium)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                    .pointerInput(Unit) {
                        detectTapGestures { touchHits += 1 }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Tap here", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { touchHits = 0 }, modifier = Modifier.fillMaxWidth()) {
                Text("Reset taps")
            }
        }
    }
}
