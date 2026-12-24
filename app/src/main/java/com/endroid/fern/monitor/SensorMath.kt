package com.endroid.fern.monitor

import android.hardware.Sensor

/** Pure helpers behind the sensor detail screen. No Android services, so they run in JVM tests. */
object SensorMath {

    /** Case-insensitive search over a sensor's type label, model name and maker. */
    fun matches(query: String, vararg fields: String?): Boolean {
        val q = query.trim()
        return q.isEmpty() || fields.any { it?.contains(q, ignoreCase = true) == true }
    }

    /** Unit that the values of this sensor type are reported in; empty when the type has no plain unit. */
    fun unit(type: Int): String = when (type) {
        Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_LINEAR_ACCELERATION, Sensor.TYPE_GRAVITY,
        Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "m/s²"
        Sensor.TYPE_GYROSCOPE, Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "rad/s"
        Sensor.TYPE_MAGNETIC_FIELD -> "µT"
        Sensor.TYPE_LIGHT -> "lx"
        Sensor.TYPE_PROXIMITY -> "cm"
        Sensor.TYPE_PRESSURE -> "hPa"
        Sensor.TYPE_AMBIENT_TEMPERATURE, Sensor.TYPE_TEMPERATURE -> "°C"
        Sensor.TYPE_RELATIVE_HUMIDITY -> "%"
        Sensor.TYPE_STEP_COUNTER -> "steps"
        Sensor.TYPE_HEART_RATE -> "bpm"
        else -> ""
    }

    /** Names for the value axes: x, y, z for three or more values, a single "value" otherwise. */
    fun axisNames(valueCount: Int): List<String> = when {
        valueCount <= 0 -> emptyList()
        valueCount == 1 -> listOf("value")
        valueCount == 2 -> listOf("x", "y")
        else -> List(minOf(valueCount, 3)) { listOf("x", "y", "z")[it] }
    }

    /** How many values worth plotting a sensor of this type reports. */
    fun plottedValues(type: Int, reported: Int): Int = when (type) {
        Sensor.TYPE_ROTATION_VECTOR, Sensor.TYPE_GAME_ROTATION_VECTOR,
        Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> minOf(reported, 3)
        else -> minOf(reported, 3).coerceAtLeast(if (reported > 0) 1 else 0)
    }

    /** A chart range that holds every value with a little room, never flat, rounded to tidy numbers. */
    fun chartRange(values: List<Float>): Pair<Float, Float> {
        if (values.isEmpty()) return -1f to 1f
        var lo = values.min()
        var hi = values.max()
        if (hi - lo < 1e-6f) {
            lo -= 1f
            hi += 1f
        }
        val pad = (hi - lo) * 0.1f
        return lo - pad to hi + pad
    }

    /** Formats a reading with a sign and three decimals, for the legend ("+2.305"). */
    fun signed(v: Float): String = String.format(java.util.Locale.US, "%+.3f", v)

    /** Appends [sample] and keeps only the newest [capacity] samples. */
    fun push(samples: List<FloatArray>, sample: FloatArray, capacity: Int): List<FloatArray> {
        val next = ArrayList<FloatArray>(minOf(samples.size + 1, capacity))
        val skip = (samples.size + 1 - capacity).coerceAtLeast(0)
        for (i in skip until samples.size) next.add(samples[i])
        next.add(sample)
        return next
    }

    /** One axis of the samples as a plain list; samples that lack that axis are skipped. */
    fun axis(samples: List<FloatArray>, index: Int): List<Float> =
        samples.mapNotNull { it.getOrNull(index) }

    /** Reporting mode names from `Sensor.getReportingMode()`. */
    fun reportingMode(mode: Int): String = when (mode) {
        0 -> "Continuous"
        1 -> "On change"
        2 -> "One shot"
        3 -> "Special trigger"
        else -> "Unknown"
    }
}
