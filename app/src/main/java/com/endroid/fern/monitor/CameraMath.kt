package com.endroid.fern.monitor

import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Pure maths and formatting for camera specs. No Android types, so it runs in JVM tests. */
object CameraMath {

    /** Diagonal of a full-frame 35 mm sensor in millimetres. */
    private const val FULL_FRAME_DIAGONAL_MM = 43.27f

    fun megapixels(width: Int, height: Int): Int = ((width.toLong() * height) / 1_000_000.0).roundToInt()

    /** Pixel pitch in micrometres from the sensor width in mm and its width in pixels. */
    fun pixelSizeUm(sensorWidthMm: Float, widthPx: Int): Float? =
        if (sensorWidthMm > 0f && widthPx > 0) sensorWidthMm / widthPx * 1000f else null

    /** The focal length a full-frame camera would need for the same field of view. */
    fun focal35mm(focalMm: Float, sensorWidthMm: Float, sensorHeightMm: Float): Float? {
        val diagonal = hypot(sensorWidthMm, sensorHeightMm)
        return if (focalMm > 0f && diagonal > 0f) focalMm * FULL_FRAME_DIAGONAL_MM / diagonal else null
    }

    /** Optical format such as 1/2.7" (a "1 inch" sensor type has a 16 mm diagonal). */
    fun sensorFormat(sensorWidthMm: Float, sensorHeightMm: Float): String? {
        val diagonal = hypot(sensorWidthMm, sensorHeightMm)
        if (diagonal <= 0f) return null
        val ratio = 16f / diagonal
        return if (ratio >= 1f) String.format(Locale.US, "1/%.1f\"", ratio) else String.format(Locale.US, "%.1f\"", 1f / ratio)
    }

    /** An exposure time in nanoseconds as a camera would print it: 1/10000 s, 1/2.9 s, 30 s. */
    fun shutter(ns: Long): String {
        val seconds = ns / 1e9
        return when {
            seconds <= 0.0 -> "–"
            seconds >= 1.0 -> if (seconds == seconds.toLong().toDouble()) "${seconds.toLong()} s" else String.format(Locale.US, "%.1f s", seconds)
            else -> {
                val d = 1.0 / seconds
                if (d >= 10) "1/${d.roundToInt()} s" else String.format(Locale.US, "1/%.1f s", d)
            }
        }
    }

    fun shutterRange(minNs: Long, maxNs: Long): String = "${shutter(minNs).removeSuffix(" s")} - ${shutter(maxNs)}"

    fun aperture(f: Float): String = String.format(Locale.US, "ƒ/%.1f", f)

    fun facingName(facing: Int): String = when (facing) {
        0 -> "Front"
        1 -> "Rear"
        2 -> "External"
        else -> "Camera"
    }

    fun hardwareLevel(level: Int): String = when (level) {
        0 -> "Limited"
        1 -> "Full"
        2 -> "Legacy"
        3 -> "Level 3"
        4 -> "External"
        else -> "Unknown"
    }
}
