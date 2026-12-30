package com.endroid.fern.monitor

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.File
import java.io.RandomAccessFile

data class SystemSnapshot(
    val ramUsedMb: Long,
    val ramTotalMb: Long,
    val ramPercent: Float,
    val storageUsedGb: Float,
    val storageTotalGb: Float,
    val storagePercent: Float,
    val batteryPercent: Int,
    val batteryCharging: Boolean,
    val batteryTempC: Float?,
    val batteryHealth: String,
    val cpuPercent: Float,
    val cpuAvailable: Boolean,
    val loadAvg1: Float?,
    val loadAvg5: Float?,
    val loadAvg15: Float?,
    val cpuCores: Int,
    val cpuMaxMhz: Int?,
    val cpuHardware: String,
    val cpuBoard: String,
    val cpuAbi: String,
    val networkLabel: String,
    /** Instantaneous total interface throughput in KB/s (rx+tx). */
    val networkKBps: Float,
    val deviceModel: String,
    val androidVersion: String,
    val sdkInt: Int,
    val uptimeHours: Float,
    val appHeapUsedMb: Long,
    val appHeapMaxMb: Long,
    val thermalLabel: String,
    // DevInfo-inspired extras (offline, no extra dangerous permissions)
    val batteryVoltageMv: Int?,
    val batteryCurrentUa: Int?,
    val batteryTechnology: String,
    val securityPatch: String,
    val kernelVersion: String,
    val buildFingerprint: String,
    val displayWidthPx: Int,
    val displayHeightPx: Int,
    val displayDensityDpi: Int,
    val displayRefreshHz: Float,
    val cpuCurMhz: Int?,
    /** Per-core current MHz (sysfs scaling_cur_freq), empty if unavailable. */
    val cpuCoreMhz: List<Int> = emptyList(),
    val cpuGovernor: String,
    val freeRamMb: Long,
    val localeTag: String,
    val timeZoneId: String,
    val sensorCount: Int,
    val externalStorageFreeGb: Float?,
    val externalStorageTotalGb: Float?,
    /** ActivityManager reports system under memory pressure. */
    val lowMemory: Boolean = false,
    /** Approx battery power in mW (voltage × current); null if unknown. */
    val batteryPowerMw: Float? = null,
    /** Minutes to empty (discharging) or to full (charging); null when it cannot be trusted. */
    val batteryTimeEstimateMin: Int? = null,
    /** Charge cycles the battery has been through (Android 14+ on supported devices); null when not reported. */
    val batteryCycleCount: Int? = null,
    /** Space used on the system partition, shown next to the data partition so the totals add up. */
    val systemUsedGb: Float? = null,
    /** Mobile carrier of the active connection; null on Wi-Fi, offline or when Android does not report it. */
    val networkName: String? = null,
    /** Where the CPU figure came from, for the CPU details ("Idle residency", "Clock speed"...). */
    val cpuSource: String? = null
)

/** Re-reads a slow-changing value at most once per [ttlMs]. */
private class Ttl<T>(private val ttlMs: Long) {
    private var at = Long.MIN_VALUE
    private var value: T? = null

    @Synchronized
    fun get(load: () -> T): T {
        val now = SystemClock.elapsedRealtime()
        if (at == Long.MIN_VALUE || now - at >= ttlMs) {
            value = load()
            at = now
        }
        @Suppress("UNCHECKED_CAST")
        return value as T
    }
}

object SystemMetrics {

    private val governorCache = Ttl<String>(5_000L)
    private val displayCache = Ttl<DisplayInfo>(2_000L)
    private val externalCache = Ttl<Pair<Float, Float>?>(30_000L)
    @Volatile private var lastNetKBps = 0f

    @Volatile private var prevIdle: Long = -1
    @Volatile private var prevTotal: Long = -1
    @Volatile private var prevNetBytes: Long = -1
    @Volatile private var prevNetAt: Long = 0

    private val CPU_DIR = Regex("cpu\\d+")

    /** After this many consecutive failed reads a /proc file is treated as blocked. */
    private const val BLOCK_AFTER_FAILS = 3
    /** How long a blocked /proc file is skipped before it is probed again. */
    private const val BLOCK_RETRY_MS = 60_000L

    @Volatile private var statFails = 0
    @Volatile private var statBlockedUntil = 0L
    @Volatile private var loadFails = 0
    @Volatile private var loadBlockedUntil = 0L

    // Values that cannot change while the process lives are read once.
    @Volatile private var cpuDirsCache: List<File>? = null
    private val cpuMaxKhz = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val securityPatchCache: String by lazy { readSecurityPatch() }
    private val kernelVersionCache: String by lazy { readKernelVersion() }
    private val maxMhzCache: Int? by lazy { readMaxCpuMhz() }
    @Volatile private var sensorCountCache = -1

    /** CPU load alone, and whether it is measured rather than estimated. May block: call off the main thread. */
    fun cpuPercent(): Pair<Float, Boolean> {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        return readCpuPercentAccurate(cores, readLoadAvg(), readCurFreqsKhz())
    }

    fun capture(context: Context): SystemSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val totalRam = mem.totalMem
        val availRam = mem.availMem
        val usedRam = (totalRam - availRam).coerceAtLeast(0)
        val ramPct = if (totalRam > 0) usedRam.toFloat() / totalRam * 100f else 0f
        val lowMem = mem.lowMemory

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalStore = stat.totalBytes
        val availStore = stat.availableBytes
        val usedStore = (totalStore - availStore).coerceAtLeast(0)
        val storePct = if (totalStore > 0) usedStore.toFloat() / totalStore * 100f else 0f

        val battery = readBattery(context)
        val load = readLoadAvg()
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val freqs = readCurFreqsKhz()
        val (cpuPct, cpuOk) = readCpuPercentAccurate(cores, load, freqs)
        val maxMhz = maxMhzCache
        val net = readNetwork(context)
        val netKBps = readNetworkKBps()
        val uptime = SystemClock.elapsedRealtime() / 3_600_000f
        val runtime = Runtime.getRuntime()
        val heapUsed = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
        val heapMax = runtime.maxMemory() / (1024 * 1024)
        val thermal = readThermal(context)
        val display = displayCache.get { readDisplay(context) }
        val ext = externalCache.get { readExternalStorage() }

        return SystemSnapshot(
            ramUsedMb = usedRam / (1024 * 1024),
            ramTotalMb = totalRam / (1024 * 1024),
            ramPercent = ramPct,
            storageUsedGb = usedStore / 1e9f,
            storageTotalGb = totalStore / 1e9f,
            storagePercent = storePct,
            batteryPercent = battery.pct,
            batteryCharging = battery.charging,
            batteryTempC = battery.tempC,
            batteryHealth = battery.health,
            cpuPercent = cpuPct,
            cpuAvailable = cpuOk,
            cpuSource = cpuSourceLabel,
            loadAvg1 = load?.getOrNull(0),
            loadAvg5 = load?.getOrNull(1),
            loadAvg15 = load?.getOrNull(2),
            cpuCores = cores,
            cpuMaxMhz = maxMhz,
            cpuHardware = Build.HARDWARE ?: "?",
            cpuBoard = Build.BOARD ?: "?",
            cpuAbi = (Build.SUPPORTED_ABIS.firstOrNull() ?: "?"),
            networkLabel = net,
            networkKBps = netKBps,
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".trim(),
            androidVersion = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            uptimeHours = uptime,
            appHeapUsedMb = heapUsed,
            appHeapMaxMb = heapMax,
            thermalLabel = thermal,
            batteryVoltageMv = battery.voltageMv,
            batteryCurrentUa = battery.currentUa,
            batteryTechnology = battery.technology,
            securityPatch = securityPatchCache,
            kernelVersion = kernelVersionCache,
            buildFingerprint = Build.FINGERPRINT ?: "?",
            displayWidthPx = display.widthPx,
            displayHeightPx = display.heightPx,
            displayDensityDpi = display.densityDpi,
            displayRefreshHz = display.refreshHz,
            cpuCurMhz = if (freqs.isEmpty()) null
                else (freqs.sumOf { it.second } / freqs.size / 1000L).toInt().coerceAtLeast(0),
            cpuCoreMhz = freqs.map { (it.second / 1000L).toInt() },
            cpuGovernor = governorCache.get { readCpuGovernor() },
            freeRamMb = availRam / (1024 * 1024),
            localeTag = java.util.Locale.getDefault().toLanguageTag(),
            timeZoneId = java.util.TimeZone.getDefault().id,
            sensorCount = readSensorCount(context),
            externalStorageFreeGb = ext?.first,
            externalStorageTotalGb = ext?.second,
            lowMemory = lowMem,
            batteryPowerMw = battery.powerMw,
            batteryCycleCount = battery.cycleCount,
            systemUsedGb = readSystemUsedGb(),
            networkName = MetricDetailsReader.networkName(context),
            batteryTimeEstimateMin = MetricsParse.batteryTimeEstimateMinutes(
                battery.chargeUah?.toLong(), battery.pct, smoothDrawUa(battery.currentUa), battery.charging
            )
        )
    }

    private data class BatteryInfo(
        val pct: Int,
        val charging: Boolean,
        val tempC: Float?,
        val health: String,
        val voltageMv: Int?,
        val currentUa: Int?,
        val technology: String,
        val powerMw: Float? = null,
        val chargeUah: Int? = null,
        val cycleCount: Int? = null
    )

    private fun readBattery(context: Context): BatteryInfo {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return BatteryInfo(-1, false, null, "Unknown", null, null, "?", null)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = MetricsParse.batteryPercent(level, scale)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val temp = if (tempTenths == Int.MIN_VALUE) null else tempTenths / 10f
        val health = when (intent.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failed"
            else -> "Unknown"
        }
        val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1).takeIf { it > 0 }
        val tech = intent.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.takeIf { it.isNotBlank() } ?: "?"
        var currentUa: Int? = null
        var chargeUah: Int? = null
        try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            if (bm != null) {
                val ua = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                if (ua != Int.MIN_VALUE && ua != 0) currentUa = ua
                val cc = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                if (cc != Int.MIN_VALUE && cc > 0) chargeUah = cc
            }
        } catch (_: Exception) { }
        val powerMw = if (voltage != null && currentUa != null) {
            // µA × mV = 1e-9 W, so mW = µA × mV / 1e6
            (currentUa.toLong() * voltage.toLong()) / 1_000_000f
        } else null
        // BatteryManager.EXTRA_CYCLE_COUNT (Android 14+); read by key so older systems simply return -1.
        val cycles = intent.getIntExtra("android.os.extra.CYCLE_COUNT", -1).takeIf { it > 0 }
        return BatteryInfo(pct, charging, temp, health, voltage, currentUa, tech, powerMw, chargeUah, cycles)
    }

    /** First line of [path], or null. Tries two read paths; both fail the same way when SELinux blocks us. */
    private fun readFirstLine(path: String): String? {
        try {
            File(path).bufferedReader().use { it.readLine() }?.let { return it }
        } catch (_: Exception) { }
        try {
            RandomAccessFile(path, "r").use { it.readLine() }?.let { return it }
        } catch (_: Exception) { }
        return null
    }

    private fun readProcStat(): Pair<Long, Long>? {
        val now = SystemClock.elapsedRealtime()
        if (now < statBlockedUntil) return null
        val parsed = MetricsParse.parseProcStatLine(readFirstLine("/proc/stat"))
        if (parsed != null) {
            statFails = 0
        } else if (++statFails >= BLOCK_AFTER_FAILS) {
            // Blocked on this device/OS: stop hitting the filesystem every refresh.
            statBlockedUntil = now + BLOCK_RETRY_MS
            statFails = 0
        }
        return parsed
    }

    private fun cpuFromLoad(cores: Int, load: FloatArray?): Pair<Float, Boolean> {
        val load1 = load?.getOrNull(0) ?: return 0f to false
        val c = cores.coerceAtLeast(1)
        // loadavg is runnable tasks; scale to percent of cores
        val pct = (load1 / c * 100f).coerceIn(0f, 100f)
        return pct to false
    }

    @Volatile private var cpuSourceLabel: String? = null

    @Synchronized
    private fun readCpuPercentAccurate(
        cores: Int,
        load: FloatArray?,
        freqs: List<Pair<File, Long>>
    ): Pair<Float, Boolean> {
        // Prefer cross-tick /proc/stat delta (ViewModel samples every refresh interval).
        val nowStat = readProcStat()
        if (nowStat != null) {
            val (idle2, total2) = nowStat
            val pIdle = prevIdle
            val pTotal = prevTotal
            if (pIdle >= 0L && pTotal > 0L) {
                val pct = MetricsParse.cpuPercentFromDelta(pIdle, pTotal, idle2, total2)
                if (pct != null) {
                    prevIdle = idle2
                    prevTotal = total2
                    cpuSourceLabel = "System counters"
                    return pct to true
                }
            }
            // No usable prior tick (first run, counter reset, or no jiffies elapsed):
            // seed the baseline and take one short dual sample.
            prevIdle = idle2
            prevTotal = total2
            try {
                Thread.sleep(180)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }
            val second = readProcStat()
            if (second != null) {
                val (idle3, total3) = second
                prevIdle = idle3
                prevTotal = total3
                MetricsParse.cpuPercentFromDelta(idle2, total2, idle3, total3)?.let {
                    cpuSourceLabel = "System counters"
                    return it to true
                }
            }
        }
        // dumpsys cpuinfo (may need DUMP permission; still try)
        readCpuFromDumpsys()?.let { cpuSourceLabel = "dumpsys"; return it to true }
        // Per-core idle residency from sysfs: real load where the kernel exposes it to apps
        readCpuFromIdle()?.let { cpuSourceLabel = "Idle time per core"; return it to true }
        // Clock scaling as activity proxy when tick counters are blocked (CPU-Z style fallback)
        readCpuFromFreq(freqs)?.let { cpuSourceLabel = "Clock speed (estimate)"; return it to false }
        cpuSourceLabel = "Load average (estimate)"
        return cpuFromLoad(cores, load)
    }

    @Volatile private var idlePrevUs = LongArray(0)
    @Volatile private var idlePrevAt = -1L

    /**
     * Load from cpuidle residency: busy = 1 - (idle time delta / wall time delta), averaged over
     * online cores. Returns null on the first tick, when cpuidle is unreadable, or when counters
     * do not move (no cpuidle support), so callers can fall back.
     */
    private fun readCpuFromIdle(): Float? {
        val dirs = cpuDirs()
        val now = SystemClock.elapsedRealtime()
        val cur = LongArray(dirs.size) { -1L }
        for ((i, d) in dirs.withIndex()) {
            if (readLongFile(File(d, "online")) == 0L) continue
            val states = try {
                File(d, "cpuidle").listFiles { f -> f.name.startsWith("state") }
            } catch (_: Exception) { null } ?: continue
            var total = 0L
            var ok = false
            for (st in states) {
                readLongFile(File(st, "time"))?.let { total += it; ok = true }
            }
            if (ok) cur[i] = total
        }
        val prev = idlePrevUs
        val prevAt = idlePrevAt
        if (cur.all { it < 0L }) return null
        val wallMs = now - prevAt
        if (prevAt < 0L || prev.size != cur.size || wallMs < 200L) {
            if (prevAt < 0L || prev.size != cur.size || wallMs >= 200L) {
                idlePrevUs = cur
                idlePrevAt = now
            }
            return null
        }
        var sum = 0f
        var n = 0
        var moved = false
        for (i in cur.indices) {
            if (cur[i] < 0L || prev[i] < 0L || cur[i] < prev[i]) continue
            val idleUs = cur[i] - prev[i]
            if (idleUs > 0L) moved = true
            val idleFrac = (idleUs / (wallMs * 1000f)).coerceIn(0f, 1f)
            sum += (1f - idleFrac) * 100f
            n++
        }
        idlePrevUs = cur
        idlePrevAt = now
        return if (n == 0 || !moved) null else (sum / n).coerceIn(0f, 100f)
    }

    /** Rough activity from avg(cur/max) across cores: not true utilization but better than a stuck 0. */
    private fun readCpuFromFreq(freqs: List<Pair<File, Long>>): Float? {
        var sum = 0f
        var n = 0
        for ((dir, cur) in freqs) {
            val max = maxKhzFor(dir)
            if (max <= 0L) continue
            sum += (cur.toFloat() / max * 100f).coerceIn(0f, 100f)
            n++
        }
        return if (n == 0) null else (sum / n).coerceIn(0f, 100f)
    }

    private fun readSystemUsedGb(): Float? = try {
        val st = StatFs(Environment.getRootDirectory().path)
        ((st.totalBytes - st.availableBytes).coerceAtLeast(0L) / 1e9f).takeIf { it > 0f }
    } catch (_: Exception) {
        null
    }

    private var emaDrawUa = -1.0
    private var emaAtMs = 0L

    /** Exponential average of |current| so one busy instant doesn't swing the time-left estimate. */
    private fun smoothDrawUa(currentUa: Int?): Int? {
        if (currentUa == null) return null
        val now = SystemClock.elapsedRealtime()
        val x = kotlin.math.abs(currentUa.toLong()).toDouble()
        emaDrawUa = if (emaDrawUa < 0 || now - emaAtMs > 60_000L) x else emaDrawUa * 0.85 + x * 0.15
        emaAtMs = now
        return emaDrawUa.toLong().coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    private fun readLongFile(f: File): Long? = try {
        f.readText().trim().toLongOrNull()
    } catch (_: Exception) {
        null
    }

    /** cpuN directories, sorted by core index. The topology is static, so it is listed once. */
    private fun cpuDirs(): List<File> {
        cpuDirsCache?.let { return it }
        val dirs = try {
            File("/sys/devices/system/cpu").listFiles()
                ?.filter { CPU_DIR.matches(it.name) }
                ?.sortedBy { it.name.removePrefix("cpu").toIntOrNull() ?: 0 }
                .orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        if (dirs.isNotEmpty()) {
            cpuDirsCache = dirs
            return dirs
        }
        return listOf(File("/sys/devices/system/cpu/cpu0"))
    }

    private fun maxKhzFor(dir: File): Long =
        cpuMaxKhz[dir.name] ?: (readLongFile(File(dir, "cpufreq/cpuinfo_max_freq")) ?: 0L).also {
            if (it > 0L) cpuMaxKhz[dir.name] = it
        }

    /** Current frequency (kHz) of every readable core, in core order. One sysfs pass per capture. */
    private fun readCurFreqsKhz(): List<Pair<File, Long>> {
        val out = ArrayList<Pair<File, Long>>(8)
        for (dir in cpuDirs()) {
            val khz = readLongFile(File(dir, "cpufreq/scaling_cur_freq")) ?: continue
            if (khz > 0L) out.add(dir to khz)
        }
        return out
    }

    fun readCpuFromDumpsys(): Float? {
        // Intentionally skipped: dumpsys can block for seconds without DUMP permission
        // and freezes the refresh interval. Elevated path uses /proc/stat via Shizuku.
        return null
    }

    private fun readLoadAvg(): FloatArray? {
        val now = SystemClock.elapsedRealtime()
        if (now < loadBlockedUntil) return null
        val parsed = MetricsParse.parseLoadavg(readFirstLine("/proc/loadavg"))
        if (parsed != null) {
            loadFails = 0
        } else if (++loadFails >= BLOCK_AFTER_FAILS) {
            loadBlockedUntil = now + BLOCK_RETRY_MS
            loadFails = 0
        }
        return parsed
    }

    private fun readMaxCpuMhz(): Int? {
        val max = cpuDirs().maxOfOrNull { maxKhzFor(it) } ?: 0L
        return if (max > 0L) (max / 1000L).toInt() else null
    }

    private fun readCpuGovernor(): String {
        return try {
            File("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor").readText().trim()
                .ifBlank { "—" }
        } catch (_: Exception) {
            "—"
        }
    }

    private fun readSecurityPatch(): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH ?: "—"
            } else "—"
        } catch (_: Exception) {
            "—"
        }
    }

    private fun readKernelVersion(): String {
        return try {
            File("/proc/version").bufferedReader().use { it.readLine() }
                ?.substringBefore(" (")
                ?.take(80)
                ?: System.getProperty("os.version") ?: "—"
        } catch (_: Exception) {
            System.getProperty("os.version") ?: "—"
        }
    }

    private data class DisplayInfo(
        val widthPx: Int,
        val heightPx: Int,
        val densityDpi: Int,
        val refreshHz: Float
    )

    private fun readDisplay(context: Context): DisplayInfo {
        return try {
            val dm = context.resources.displayMetrics
            var refresh = 60f
            try {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    refresh = wm.defaultDisplay?.mode?.refreshRate ?: 60f
                } else {
                    @Suppress("DEPRECATION")
                    refresh = wm.defaultDisplay?.refreshRate ?: 60f
                }
            } catch (_: Exception) { }
            DisplayInfo(dm.widthPixels, dm.heightPixels, dm.densityDpi, refresh)
        } catch (_: Exception) {
            DisplayInfo(0, 0, DisplayMetrics.DENSITY_DEFAULT, 60f)
        }
    }

    private fun readNetwork(context: Context): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "Unknown"
        val network = cm.activeNetwork ?: return "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi‑Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
    }

    private fun readNetworkKBps(): Float {
        val bytes = try {
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            if (rx < 0 || tx < 0) return 0f
            rx + tx
        } catch (_: Exception) {
            return 0f
        }
        val now = SystemClock.elapsedRealtime()
        val prevB = prevNetBytes
        val prevT = prevNetAt
        if (prevB < 0 || prevT <= 0L || now <= prevT) {
            prevNetBytes = bytes
            prevNetAt = now
            return 0f
        }
        val dtSec = (now - prevT) / 1000f
        // A too-short window (e.g. manual refresh right after a tick) is noisy: keep the baseline and last value.
        if (dtSec < 0.3f) return lastNetKBps
        prevNetBytes = bytes
        prevNetAt = now
        val dBytes = (bytes - prevB).coerceAtLeast(0L)
        return ((dBytes / 1024f) / dtSec).also { lastNetKBps = it }
    }


    private fun readSensorCount(context: Context): Int {
        if (sensorCountCache >= 0) return sensorCountCache
        return try {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? android.hardware.SensorManager
            (sm?.getSensorList(android.hardware.Sensor.TYPE_ALL)?.size ?: 0).also { sensorCountCache = it }
        } catch (_: Exception) {
            0
        }
    }

    private fun readExternalStorage(): Pair<Float, Float>? {
        return try {
            val state = Environment.getExternalStorageState()
            if (state != Environment.MEDIA_MOUNTED && state != Environment.MEDIA_MOUNTED_READ_ONLY) {
                return null
            }
            val path = Environment.getExternalStorageDirectory() ?: return null
            val st = StatFs(path.path)
            val total = st.totalBytes
            val free = st.availableBytes
            if (total <= 0L) return null
            // Skip if same as internal data partition (common on modern phones)
            val internal = StatFs(Environment.getDataDirectory().path).totalBytes
            if (kotlin.math.abs(total - internal) < 50L * 1024 * 1024) return null
            (free / 1e9f) to (total / 1e9f)
        } catch (_: Exception) {
            null
        }
    }

    private fun readThermal(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return "—"
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            when (pm.currentThermalStatus) {
                PowerManager.THERMAL_STATUS_NONE -> "None"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "—"
            }
        } catch (_: Exception) {
            "—"
        }
    }
}
