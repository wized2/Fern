package com.endroid.fern.monitor

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.CamcorderProfile

/** What one camera reports about itself. Reading this needs no camera permission and never opens the camera. */
data class CameraInfo(
    val id: String,
    val facing: String,
    val megapixels: Int?,
    val resolution: String?,
    val aperture: String?,
    val focalMm: Float?,
    val focal35mm: Float?,
    val sensorSize: String?,
    val pixelSizeUm: Float?,
    val shutter: String?,
    val iso: String?,
    val flash: Boolean,
    val opticalStabilization: Boolean,
    val videoStabilization: Boolean,
    val hardwareLevel: String?,
    val videoProfiles: List<String>,
    val maxVideoFps: Int?
)

object CameraInfoReader {

    /** One entry per lens: the first rear and first front camera, then any others (wide, macro). */
    fun read(context: Context): List<CameraInfo> = try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return emptyList()
        cm.cameraIdList.mapNotNull { id ->
            try { readOne(id, cm.getCameraCharacteristics(id)) } catch (_: Exception) { null }
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun readOne(id: String, c: CameraCharacteristics): CameraInfo {
        val px = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
        val size = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        val focal = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull()
        val aperture = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.firstOrNull()
        val exposure = c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val iso = c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val ois = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
        val eis = c.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES)
        val (profiles, fps) = videoProfiles(id)
        return CameraInfo(
            id = id,
            facing = CameraMath.facingName(c.get(CameraCharacteristics.LENS_FACING) ?: -1),
            megapixels = px?.let { CameraMath.megapixels(it.width, it.height) },
            resolution = px?.let { "${it.width}x${it.height}" },
            aperture = aperture?.let { CameraMath.aperture(it) },
            focalMm = focal,
            focal35mm = if (focal != null && size != null) CameraMath.focal35mm(focal, size.width, size.height) else null,
            sensorSize = size?.let { CameraMath.sensorFormat(it.width, it.height) },
            pixelSizeUm = if (size != null && px != null) CameraMath.pixelSizeUm(size.width, px.width) else null,
            shutter = exposure?.let { CameraMath.shutterRange(it.lower, it.upper) },
            iso = iso?.let { "${it.lower} - ${it.upper}" },
            flash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true,
            opticalStabilization = ois?.any { it != 0 } == true,
            videoStabilization = eis?.any { it != 0 } == true,
            hardwareLevel = c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)?.let { CameraMath.hardwareLevel(it) },
            videoProfiles = profiles,
            maxVideoFps = fps
        )
    }

    /** Video qualities the camera records, like "1080p @ 30 fps", via the recorder profiles. */
    private fun videoProfiles(id: String): Pair<List<String>, Int?> {
        val cam = id.toIntOrNull() ?: return emptyList<String>() to null
        val qualities = listOf(
            CamcorderProfile.QUALITY_2160P to "2160p",
            CamcorderProfile.QUALITY_1080P to "1080p",
            CamcorderProfile.QUALITY_720P to "720p",
            CamcorderProfile.QUALITY_480P to "480p"
        )
        val lines = ArrayList<String>()
        var best: Int? = null
        for ((q, label) in qualities) {
            try {
                if (!CamcorderProfile.hasProfile(cam, q)) continue
                val p = CamcorderProfile.get(cam, q) ?: continue
                lines.add("$label @ ${p.videoFrameRate} fps")
                best = maxOf(best ?: 0, p.videoFrameRate)
            } catch (_: Exception) {
            }
        }
        return lines to best
    }
}
