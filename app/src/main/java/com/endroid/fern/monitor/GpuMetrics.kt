package com.endroid.fern.monitor

import java.io.File

object GpuMetrics {
    private val KNOWN_PATHS = listOf(
        "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
        "/sys/class/kgsl/kgsl-3d0/devfreq/gpu_load",
        "/sys/devices/platform/kgsl-2d0.0/kgsl/kgsl-2d0/gpu_busy_percentage",
        "/sys/class/devfreq/gpufreq/load",
        "/sys/kernel/gpu/gpu_busy"
    )

    /** Path that last produced a reading; the filesystem walk below runs at most once. */
    @Volatile private var workingPath: String? = null
    @Volatile private var scanned = false

    private fun readPercent(path: String): Float? = try {
        val f = File(path)
        if (f.canRead()) MetricsParse.parseGpuPercent(f.readText()) else null
    } catch (_: Exception) {
        null
    }

    /**
     * Best-effort GPU load 0..100. Many devices block sysfs without elevated access.
     * Returns null when unavailable. Blocking file IO: call off the main thread.
     */
    fun readGpuPercent(): Float? {
        workingPath?.let { p -> readPercent(p)?.let { return it } }
        for (path in KNOWN_PATHS) {
            val n = readPercent(path) ?: continue
            workingPath = path
            return n
        }
        // Mali and others: look for utilization files once, not on every poll.
        if (scanned) return null
        scanned = true
        try {
            File("/sys/devices").walkTopDown().maxDepth(4).forEach { f ->
                if (f.isFile && (f.name == "utilization" || f.name == "gpu_load")) {
                    val n = readPercent(f.path)
                    if (n != null) {
                        workingPath = f.path
                        return n
                    }
                }
            }
        } catch (_: Exception) { }
        return null
    }

    fun readGpuLabel(): String {
        val candidates = listOf(
            "/sys/class/kgsl/kgsl-3d0/gpu_model",
            "/sys/kernel/gpu/gpu_model"
        )
        for (p in candidates) {
            try {
                val f = File(p)
                if (f.canRead()) {
                    val s = f.readText().trim()
                    if (s.isNotEmpty()) return s
                }
            } catch (_: Exception) { }
        }
        return "GPU"
    }
}
