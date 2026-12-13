package com.endroid.fern.monitor

import kotlin.math.PI
import kotlin.math.sin

/** Pure helpers behind the hardware tests. No Android types, so they run in JVM tests. */
object TestMath {

    /** Index of the grid cell at ([x], [y]) in a [width] by [height] area split into [cols] by [rows]; null when outside. */
    fun gridCell(x: Float, y: Float, width: Float, height: Float, cols: Int, rows: Int): Int? {
        if (width <= 0f || height <= 0f || cols <= 0 || rows <= 0) return null
        if (x < 0f || y < 0f || x >= width || y >= height) return null
        val c = (x / width * cols).toInt().coerceIn(0, cols - 1)
        val r = (y / height * rows).toInt().coerceIn(0, rows - 1)
        return r * cols + c
    }

    /** Rows of roughly square cells that fit the area when it has [cols] columns. */
    fun gridRows(width: Float, height: Float, cols: Int): Int {
        if (width <= 0f || height <= 0f || cols <= 0) return 1
        val cell = width / cols
        return (height / cell).toInt().coerceAtLeast(1)
    }

    /** Interleaved 16-bit stereo samples of a sine tone, with a short fade in and out so it does not click. */
    fun tonePcm(freqHz: Int, ms: Int, left: Boolean, right: Boolean, sampleRate: Int = 44_100): ShortArray {
        val frames = sampleRate * ms / 1000
        val out = ShortArray(frames * 2)
        val fade = (sampleRate / 100).coerceAtLeast(1)
        for (i in 0 until frames) {
            val envelope = when {
                i < fade -> i / fade.toFloat()
                i > frames - fade -> (frames - i) / fade.toFloat()
                else -> 1f
            }
            val v = (sin(2.0 * PI * freqHz * i / sampleRate) * envelope * 0.6 * Short.MAX_VALUE).toInt().toShort()
            out[i * 2] = if (left) v else 0
            out[i * 2 + 1] = if (right) v else 0
        }
        return out
    }

    /** Compass bearing in degrees, 0 to 360, from an azimuth in radians (which may be negative). */
    fun bearingDegrees(azimuthRad: Float): Float {
        val deg = Math.toDegrees(azimuthRad.toDouble()).toFloat() % 360f
        return if (deg < 0f) deg + 360f else deg
    }

    fun compassLabel(deg: Float): String {
        val names = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val i = ((deg % 360f + 360f) % 360f / 45f + 0.5f).toInt() % 8
        return names[i]
    }

    /** True when the proximity reading says something is close. Many sensors only report 0 and their max range. */
    fun isNear(value: Float, maxRange: Float): Boolean = value < minOf(5f, maxRange)

    /** "5 of 14 passed" style summary; null when nothing has been tried. */
    fun summary(passed: Int, failed: Int, total: Int): String? =
        if (passed + failed == 0) null
        else if (failed == 0) "$passed of $total passed"
        else "$passed passed, $failed failed"
}
