package com.endroid.fern.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.endroid.fern.monitor.CameraInfo
import com.endroid.fern.monitor.CameraInfoReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Specs of each camera, read from the camera characteristics. Needs no permission and never turns a camera on. */
@Composable
internal fun CameraSection(index: Int) {
    val ctx = LocalContext.current
    val cameras by produceState<List<CameraInfo>?>(null) {
        value = withContext(Dispatchers.IO) { CameraInfoReader.read(ctx) }
    }
    val list = cameras ?: return
    if (list.isEmpty()) return
    val summary = list.joinToString(", ") { cam ->
        (cam.megapixels?.takeIf { it > 0 }?.let { "$it MP " } ?: "") + cam.facing.lowercase()
    }
    DetailSection(icon = Icons.Default.PhotoCamera, title = "Camera", index = index, summary = summary, startOpen = false) {
        list.forEachIndexed { i, cam ->
            if (i > 0) Spacer(Modifier.height(10.dp))
            val sameFacingBefore = list.take(i).count { it.facing == cam.facing }
            val sameFacingTotal = list.count { it.facing == cam.facing }
            val title = if (sameFacingTotal > 1) "${cam.facing} camera ${sameFacingBefore + 1}" else "${cam.facing} camera"
            CameraBlock(cam, title)
        }
    }
}

@Composable
private fun CameraBlock(c: CameraInfo, title: String) {
    var more by rememberSaveable(c.id) { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        val headline = listOfNotNull(
            c.megapixels?.takeIf { it > 0 }?.let { "$it MP" },
            c.aperture,
            c.focal35mm?.let { String.format(Locale.US, "%.0f mm", it) }
        ).joinToString(", ")
        if (headline.isNotEmpty()) {
            Text(headline, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        c.resolution?.let { SpecRow("Resolution", it) }
        c.sensorSize?.let { SpecRow("Sensor size", it) }
        c.pixelSizeUm?.let { SpecRow("Pixel size", String.format(Locale.US, "%.2f µm", it)) }
        c.shutter?.let { SpecRow("Shutter speed", it) }
        c.iso?.let { SpecRow("ISO range", it) }
        SpecRow("Flash", if (c.flash) "Yes" else "No")
        if (more) {
            c.focalMm?.let { SpecRow("Focal length", String.format(Locale.US, "%.1f mm", it)) }
            c.focal35mm?.let { SpecRow("35 mm equivalent", String.format(Locale.US, "%.0f mm", it)) }
            c.hardwareLevel?.let { SpecRow("Camera2 level", it) }
            SpecRow("Optical stabilization", if (c.opticalStabilization) "Yes" else "No")
            SpecRow("Video stabilization", if (c.videoStabilization) "Yes" else "No")
            c.maxVideoFps?.let { SpecRow("Max video frame rate", "$it fps") }
            if (c.videoProfiles.isNotEmpty()) SpecRow("Video", c.videoProfiles.joinToString("\n"))
        }
        TextButton(onClick = { more = !more }) { Text(if (more) "Less" else "More") }
    }
}
