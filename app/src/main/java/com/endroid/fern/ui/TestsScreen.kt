package com.endroid.fern.ui

import androidx.compose.ui.semantics.Role
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.focusable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.endroid.fern.monitor.TestMath
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private class TestSpec(
    val id: String,
    val title: String,
    val hint: String,
    val icon: ImageVector,
    val available: (Context) -> Boolean
)

private fun hasSensor(type: Int): (Context) -> Boolean = { c ->
    (c.getSystemService(Context.SENSOR_SERVICE) as? SensorManager)?.getDefaultSensor(type) != null
}

private val allTests = listOf(
    TestSpec("flashlight", "Flashlight", "Turn the LED on and off", Icons.Filled.FlashOn) {
        it.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
    },
    TestSpec("vibration", "Vibration", "Tap for a buzz, hold for continuous", Icons.Filled.Vibration) { vibratorOf(it)?.hasVibrator() == true },
    TestSpec("buttons", "Buttons", "Volume up and down", Icons.Filled.PhoneAndroid) { true },
    TestSpec("multitouch", "Multitouch", "Put several fingers down", Icons.Filled.TouchApp) { true },
    TestSpec("display", "Display", "Full-screen colours", Icons.Filled.Palette) { true },
    TestSpec("touchgrid", "Touch grid", "Touch every square on the screen", Icons.Filled.GridOn) { true },
    TestSpec("backlight", "Backlight", "Dim and brighten the screen", Icons.Filled.Brightness6) { true },
    TestSpec("light", "Light sensor", "Cover it and uncover it", Icons.Filled.Lightbulb, hasSensor(Sensor.TYPE_LIGHT)),
    TestSpec("proximity", "Proximity", "Cover the top of the phone", Icons.Filled.Sensors, hasSensor(Sensor.TYPE_PROXIMITY)),
    TestSpec("accelerometer", "Accelerometer", "Tilt the phone", Icons.Filled.ScreenRotation, hasSensor(Sensor.TYPE_ACCELEROMETER)),
    TestSpec("gyroscope", "Gyroscope", "Rotate the phone", Icons.Filled.Refresh, hasSensor(Sensor.TYPE_GYROSCOPE)),
    TestSpec("compass", "Compass", "Turn and watch the needle", Icons.Filled.Explore, hasSensor(Sensor.TYPE_ROTATION_VECTOR)),
    TestSpec("barometer", "Barometer", "Air pressure and altitude", Icons.Filled.Compress, hasSensor(Sensor.TYPE_PRESSURE)),
    TestSpec("charging", "Charging", "Plug and unplug a charger", Icons.Filled.BatteryChargingFull) { true },
    TestSpec("speakers", "Speakers", "Left, right and both", Icons.Filled.VolumeUp) { true },
    TestSpec("headset", "Headset", "Plug in headphones", Icons.Filled.Headphones) { true },
)

private fun vibratorOf(c: Context): Vibrator? =
    if (Build.VERSION.SDK_INT >= 31) (c.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    else @Suppress("DEPRECATION") c.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Remembers pass / fail per test. Missing means not run yet. */
private class TestResults(context: Context) {
    private val prefs = context.getSharedPreferences("fern_tests", Context.MODE_PRIVATE)
    fun get(id: String): Boolean? = if (prefs.contains(id)) prefs.getBoolean(id, false) else null
    fun set(id: String, ok: Boolean) = prefs.edit().putBoolean(id, ok).apply()
    fun clear() = prefs.edit().clear().apply()
}

@Composable
internal fun TestsContent(selected: String? = null, onSelect: (String?) -> Unit = {}) {
    val context = LocalContext.current
    val results = remember { TestResults(context) }
    var version by remember { mutableIntStateOf(0) }
    val spec = allTests.firstOrNull { it.id == selected }
    if (spec != null) {
        TestHost(
            spec = spec,
            onResult = { ok ->
                results.set(spec.id, ok)
                version++
                onSelect(null)
            }
        )
        return
    }

    val usable = remember { allTests.filter { it.available(context) } }
    @Suppress("UNUSED_EXPRESSION") version
    val passed = usable.count { results.get(it.id) == true }
    val failed = usable.count { results.get(it.id) == false }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(
            TestMath.summary(passed, failed, usable.size) ?: "${usable.size} tests. Tap one to start.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        allTests.forEachIndexed { i, t ->
                            val ok = t.available(context)
                            val r = results.get(t.id)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (ok) Modifier.clickable(role = Role.Button) { onSelect(t.id) } else Modifier.alpha(0.5f))
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Icon(t.icon, null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (ok) t.hint else "Not available on this device",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (ok) when (r) {
                                    true -> Icon(Icons.Filled.CheckCircle, "Passed", tint = MaterialTheme.colorScheme.primary)
                                    false -> Icon(Icons.Filled.Cancel, "Failed", tint = MaterialTheme.colorScheme.error)
                                    null -> Icon(Icons.Filled.HelpOutline, "Not tested", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (i < allTests.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
            item {
                TextButton(
                    onClick = { results.clear(); version++ },
                    modifier = Modifier.padding(top = 6.dp)
                ) { Text("Reset results") }
            }
        }
    }
}

@Composable
private fun TestHost(spec: TestSpec, onResult: (Boolean) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (spec.id) {
                "flashlight" -> FlashlightTest()
                "vibration" -> VibrationTest()
                "buttons" -> ButtonsTest()
                "multitouch" -> MultitouchTest()
                "display" -> DisplayTest()
                "touchgrid" -> TouchGridTest()
                "backlight" -> BacklightTest()
                "light" -> LightTest()
                "proximity" -> ProximityTest()
                "accelerometer" -> AccelerometerTest()
                "gyroscope" -> GyroscopeTest()
                "compass" -> CompassTest()
                "barometer" -> BarometerTest()
                "charging" -> ChargingTest()
                "speakers" -> SpeakersTest()
                "headset" -> HeadsetTest()
            }
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Is it working?", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { onResult(false) }, modifier = Modifier.weight(1f)) { Text("No") }
                    Button(onClick = { onResult(true) }, modifier = Modifier.weight(1f)) { Text("Yes") }
                }
            }
        }
    }
}

// ---------- shared pieces ----------

@Composable
private fun Big(text: String) =
    Text(text, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)

@Composable
private fun Hint(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 24.dp)
    )

@Composable
private fun rememberSensor(type: Int): Pair<Sensor?, FloatArray> {
    val ctx = LocalContext.current
    val sm = remember { ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }
    val sensor = remember { sm?.getDefaultSensor(type) }
    var values by remember { mutableStateOf(FloatArray(0)) }
    DisposableEffect(sensor) {
        val l = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event != null) values = event.values.clone()
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) sm?.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(l) }
    }
    return sensor to values
}

/** A dialog that covers the whole screen, system bars included, and keeps the screen on. Back closes it. */
@Composable
private fun FullScreenDialog(onClose: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val view = LocalView.current
        val window = (view.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            if (window != null) {
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (Build.VERSION.SDK_INT >= 28) {
                    val attrs = window.attributes
                    attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    window.attributes = attrs
                }
                WindowCompat.setDecorFitsSystemWindows(window, false)
                val c = WindowInsetsControllerCompat(window, view)
                c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                c.hide(WindowInsetsCompat.Type.systemBars())
            }
            onDispose {}
        }
        Box(Modifier.fillMaxSize()) { content() }
    }
}

// ---------- tests ----------

@Composable
private fun FlashlightTest() {
    val ctx = LocalContext.current
    val cm = remember { ctx.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }
    val camId = remember {
        runCatching {
            cm?.cameraIdList?.firstOrNull {
                val c = cm.getCameraCharacteristics(it)
                c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
    }
    var on by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun set(v: Boolean) {
        val id = camId ?: return
        runCatching { cm?.setTorchMode(id, v); on = v; error = null }
            .onFailure { error = "Could not switch the flashlight: ${it.message}" }
    }
    DisposableEffect(camId) { onDispose { runCatching { camId?.let { cm?.setTorchMode(it, false) } } } }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(Icons.Filled.FlashOn, null, modifier = Modifier.size(72.dp), tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Switch(checked = on, onCheckedChange = { set(it) }, enabled = camId != null)
        Hint(error ?: if (camId == null) "No flashlight found." else if (on) "The LED should be on." else "Switch on and look at the back of the phone.")
    }
}

@Composable
private fun VibrationTest() {
    val ctx = LocalContext.current
    val vib = remember { vibratorOf(ctx) }
    var pressed by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf("") }
    DisposableEffect(Unit) { onDispose { vib?.cancel() } }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(220.dp)
                .clip(CircleShape)
                .background(if (pressed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer)
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        pressed = true
                        mode = "Short buzz"
                        vib?.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
                        val released = withTimeoutOrNull(350) { tryAwaitRelease() }
                        if (released == null) {
                            mode = "Continuous"
                            vib?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 1000), 0))
                            tryAwaitRelease()
                            vib?.cancel()
                        }
                        pressed = false
                    })
                }
        ) {
            Icon(
                Icons.Filled.Vibration, null,
                modifier = Modifier.size(88.dp),
                tint = if (pressed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Hint(if (pressed) mode else "Tap for a short buzz. Press and hold for continuous vibration.")
    }
}

@Composable
private fun ButtonsTest() {
    var up by remember { mutableStateOf(false) }
    var down by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.VolumeUp -> { up = true; true }
                    Key.VolumeDown -> { down = true; true }
                    else -> false
                }
            }
            .focusable()
            .padding(top = 80.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (up) Icons.Filled.CheckCircle else Icons.Filled.HelpOutline, null, tint = MaterialTheme.colorScheme.primary)
            Text("Volume up", style = MaterialTheme.typography.titleMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (down) Icons.Filled.CheckCircle else Icons.Filled.HelpOutline, null, tint = MaterialTheme.colorScheme.primary)
            Text("Volume down", style = MaterialTheme.typography.titleMedium)
        }
        Hint("Press each volume key. A tick appears when Fern sees it. Power and other keys cannot be tested by apps.")
    }
}

@Composable
private fun MultitouchTest() {
    var points by remember { mutableStateOf(listOf<Offset>()) }
    var most by remember { mutableIntStateOf(0) }
    val color = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent()
                            points = e.changes.filter { it.pressed }.map { it.position }
                            most = max(most, points.size)
                        }
                    }
                }
        ) {
            points.forEach { drawCircle(color, radius = 56.dp.toPx(), center = it) }
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Big("${points.size}")
            Hint("fingers down. Most at once: $most")
        }
    }
}

@Composable
private fun DisplayTest() {
    val colors = listOf(Color.White, Color.Black, Color.Red, Color(0xFF00FF00), Color.Blue)
    var open by remember { mutableStateOf(false) }
    var index by remember { mutableIntStateOf(0) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(Icons.Filled.Palette, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Button(onClick = { index = 0; open = true }) { Text("Start full-screen test") }
        Hint("Shows white, black, red, green and blue edge to edge. Tap to change colour. Look for dead pixels, burn-in and uneven areas, then answer below.")
    }
    if (open) {
        FullScreenDialog(onClose = { open = false }) {
            val bg = colors[index]
            Box(
                Modifier
                    .fillMaxSize()
                    .background(bg)
                    .clickable { if (index < colors.lastIndex) index++ else open = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                if (index == 0) {
                    Text(
                        "Tap to change colour. Back to stop.",
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 48.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TouchGridTest() {
    var open by remember { mutableStateOf(false) }
    var touched by remember { mutableStateOf(setOf<Int>()) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Icon(Icons.Filled.GridOn, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Button(onClick = { touched = emptySet(); open = true }) { Text("Start full-screen test") }
        Hint("Drag a finger over every square, edges and corners included. Squares you miss show a dead touch area.")
    }
    if (open) {
        FullScreenDialog(onClose = { open = false }) {
            val cols = 6
            val on = MaterialTheme.colorScheme.primary
            val off = MaterialTheme.colorScheme.surfaceContainerHighest
            var size by remember { mutableStateOf(Size.Zero) }
            val rows = TestMath.gridRows(size.width, size.height, cols)
            val done = size.width > 0f && touched.size >= cols * rows
            Canvas(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val e = awaitPointerEvent()
                                val s = this.size
                                val r = TestMath.gridRows(s.width.toFloat(), s.height.toFloat(), cols)
                                var next = touched
                                e.changes.filter { it.pressed }.forEach {
                                    TestMath.gridCell(it.position.x, it.position.y, s.width.toFloat(), s.height.toFloat(), cols, r)
                                        ?.let { cell -> next = next + cell }
                                }
                                if (next !== touched) touched = next
                            }
                        }
                    }
            ) {
                size = this.size
                val cw = this.size.width / cols
                val ch = this.size.height / rows
                for (r in 0 until rows) for (c in 0 until cols) {
                    drawRect(
                        if ((r * cols + c) in touched) on else off,
                        topLeft = Offset(c * cw + 1f, r * ch + 1f),
                        size = Size(cw - 2f, ch - 2f)
                    )
                }
            }
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (done) "Every square touched" else "${touched.size} of ${cols * rows}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(onClick = { open = false }) { Text(if (done) "Done" else "Close") }
            }
        }
    }
}

@Composable
private fun BacklightTest() {
    val ctx = LocalContext.current
    val activity = remember { ctx.findActivity() }
    var level by remember { mutableStateOf(0.5f) }
    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.let {
                val a = it.attributes
                a.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                it.attributes = a
            }
        }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(horizontal = 28.dp)
    ) {
        Icon(Icons.Filled.Brightness6, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Big("${(level * 100).toInt()}%")
        Slider(
            value = level,
            onValueChange = {
                level = it
                activity?.window?.let { w ->
                    val a = w.attributes
                    a.screenBrightness = it.coerceIn(0.01f, 1f)
                    w.attributes = a
                }
            }
        )
        Hint("Slide to dim and brighten the screen. This only changes Fern's window and is undone when you leave.")
    }
}

@Composable
private fun LightTest() {
    val (_, v) = rememberSensor(Sensor.TYPE_LIGHT)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Filled.Lightbulb, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Big(if (v.isEmpty()) "…" else "${v[0].toInt()} lx")
        Hint("Cover the sensor with a finger and the number should drop. Point it at a lamp and it should rise.")
    }
}

@Composable
private fun ProximityTest() {
    val (s, v) = rememberSensor(Sensor.TYPE_PROXIMITY)
    val near = v.isNotEmpty() && TestMath.isNear(v[0], s?.maximumRange ?: 5f)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Filled.Sensors, null, modifier = Modifier.size(72.dp), tint = if (near) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Big(if (v.isEmpty()) "…" else if (near) "Near" else "Far")
        Hint("Cover the top of the phone, near the earpiece, with your hand. It should say Near.")
    }
}

@Composable
private fun AccelerometerTest() {
    val (_, v) = rememberSensor(Sensor.TYPE_ACCELEROMETER)
    val x = v.getOrElse(0) { 0f }
    val y = v.getOrElse(1) { 0f }
    val z = v.getOrElse(2) { 0f }
    val ring = MaterialTheme.colorScheme.outline
    val dot = MaterialTheme.colorScheme.primary
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.size(220.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2
            drawCircle(ring, radius = r, center = c, style = Stroke(3.dp.toPx()))
            drawCircle(ring, radius = r / 2, center = c, style = Stroke(1.dp.toPx()))
            val bx = (-x / 9.81f).coerceIn(-1f, 1f) * (r - 18.dp.toPx())
            val by = (y / 9.81f).coerceIn(-1f, 1f) * (r - 18.dp.toPx())
            drawCircle(dot, radius = 18.dp.toPx(), center = Offset(c.x + bx, c.y + by))
        }
        Text("x %.1f   y %.1f   z %.1f m/s²".format(x, y, z), style = MaterialTheme.typography.titleMedium)
        Hint("The ball rolls to the low side. Lay the phone flat and it should sit in the middle.")
    }
}

@Composable
private fun GyroscopeTest() {
    val (_, v) = rememberSensor(Sensor.TYPE_GYROSCOPE)
    val x = v.getOrElse(0) { 0f }
    val y = v.getOrElse(1) { 0f }
    val z = v.getOrElse(2) { 0f }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(horizontal = 28.dp)) {
        Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        listOf("x" to x, "y" to y, "z" to z).forEach { (n, value) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(n, modifier = Modifier.padding(end = 10.dp), style = MaterialTheme.typography.titleMedium)
                Box(
                    Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    Box(
                        Modifier
                            .fillMaxSize(((abs(value) / 6f).coerceIn(0.02f, 1f)))
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
                Text("%.2f".format(value), modifier = Modifier.padding(start = 10.dp))
            }
        }
        Hint("Rotation speed in rad/s on each axis. Twist the phone around each axis and the bar for it should move.")
    }
}

@Composable
private fun CompassTest() {
    val (_, v) = rememberSensor(Sensor.TYPE_ROTATION_VECTOR)
    val deg = remember(v) {
        if (v.size < 3) null
        else {
            val m = FloatArray(9)
            val o = FloatArray(3)
            SensorManager.getRotationMatrixFromVector(m, v)
            SensorManager.getOrientation(m, o)
            TestMath.bearingDegrees(o[0])
        }
    }
    val needle = MaterialTheme.colorScheme.primary
    val ring = MaterialTheme.colorScheme.outline
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.size(220.dp)) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2
            drawCircle(ring, radius = r, center = c, style = Stroke(3.dp.toPx()))
            val a = Math.toRadians((deg ?: 0f).toDouble())
            // North is the direction the needle points, rotating against the phone's heading.
            val nx = (-sin(a)).toFloat()
            val ny = (-cos(a)).toFloat()
            drawLine(needle, c, Offset(c.x + nx * (r - 12.dp.toPx()), c.y + ny * (r - 12.dp.toPx())), strokeWidth = 8.dp.toPx())
            drawCircle(needle, radius = 8.dp.toPx(), center = c)
        }
        Big(if (deg == null) "…" else "${deg.toInt()}° ${TestMath.compassLabel(deg)}")
        Hint("The needle points to north. Turn around and the heading should follow. Keep away from magnets.")
    }
}

@Composable
private fun BarometerTest() {
    val (_, v) = rememberSensor(Sensor.TYPE_PRESSURE)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Filled.Compress, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Big(if (v.isEmpty()) "…" else "%.1f hPa".format(v[0]))
        if (v.isNotEmpty()) {
            Text(
                "About %.0f m above sea level".format(SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, v[0])),
                style = MaterialTheme.typography.titleMedium
            )
        }
        Hint("Normal air pressure is about 1013 hPa at sea level. Raise the phone a metre or two and the reading should dip slightly.")
    }
}

@Composable
private fun ChargingTest() {
    val ctx = LocalContext.current
    var intent by remember { mutableStateOf(ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))) }
    DisposableEffect(Unit) {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) { intent = i }
        }
        ContextCompat.registerReceiver(ctx, r, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { runCatching { ctx.unregisterReceiver(r) } }
    }
    val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val source = when {
        plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> "AC charger"
        plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> "USB"
        plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> "Wireless"
        else -> "Not plugged in"
    }
    val statusText = when (status) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
        else -> "Unknown"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Filled.BatteryChargingFull, null, modifier = Modifier.size(72.dp), tint = if (plugged != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Big(source)
        Text(statusText, style = MaterialTheme.typography.titleMedium)
        Hint("Plug in a charger, then unplug it. The line above should follow within a second or two.")
    }
}

@Composable
private fun SpeakersTest() {
    var track by remember { mutableStateOf<AudioTrack?>(null) }
    var playing by remember { mutableStateOf("") }
    fun play(label: String, left: Boolean, right: Boolean) {
        runCatching {
            track?.release()
            val pcm = TestMath.tonePcm(440, 1000, left, right)
            val t = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(44_100)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            t.write(pcm, 0, pcm.size)
            t.play()
            track = t
            playing = label
        }.onFailure { playing = "Could not play a tone" }
    }
    DisposableEffect(Unit) { onDispose { runCatching { track?.release() } } }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Filled.VolumeUp, null, modifier = Modifier.size(72.dp), tint = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { play("Left", true, false) }) { Text("Left") }
            OutlinedButton(onClick = { play("Both", true, true) }) { Text("Both") }
            OutlinedButton(onClick = { play("Right", false, true) }) { Text("Right") }
        }
        Text(if (playing.isEmpty()) " " else "Playing: $playing", style = MaterialTheme.typography.titleMedium)
        Hint("Plays a one second tone at media volume. Turn the volume up. Phones with one speaker play both sides from it.")
    }
}

@Composable
private fun HeadsetTest() {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var devices by remember { mutableStateOf(am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()) }
    DisposableEffect(Unit) {
        val cb = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>?) {
                devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
            }
            override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>?) {
                devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
            }
        }
        am.registerAudioDeviceCallback(cb, null)
        onDispose { am.unregisterAudioDeviceCallback(cb) }
    }
    val external = devices.filter {
        it.type in listOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 28.dp)) {
        Icon(Icons.Filled.Headphones, null, modifier = Modifier.size(72.dp), tint = if (external.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Big(if (external.isEmpty()) "No headset" else "Headset found")
        external.forEach { Text(audioTypeName(it.type), style = MaterialTheme.typography.titleMedium) }
        Hint("Plug in wired or USB headphones, or connect Bluetooth ones. The line above should change right away.")
    }
}

private fun audioTypeName(type: Int): String = when (type) {
    AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired headset"
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Wired headphones"
    AudioDeviceInfo.TYPE_USB_HEADSET -> "USB headset"
    AudioDeviceInfo.TYPE_USB_DEVICE -> "USB audio device"
    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth headphones"
    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth headset"
    else -> "Audio device"
}
