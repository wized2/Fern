package com.endroid.fern.monitor

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.TimeUnit

/** Operating system facts that need a read beyond the quick snapshot. Offline and permission-free. */
data class OsInfo(
    val versionName: String,
    val initialRelease: String?,
    val build: String,
    val buildDate: String,
    val architecture: String,
    val instructionSets: List<String>,
    val treble: Boolean?,
    val mainline: Boolean,
    val dynamicPartitions: Boolean?,
    val seamlessUpdates: Boolean?,
    val avbVersion: String?,
    val verifiedBoot: String?,
    val verity: String?,
    val bootloaderLocked: Boolean?,
    val suFound: Boolean,
    val playServices: String?,
    val javaVm: String,
    val usbDebugging: Boolean?,
    val developerOptions: Boolean?,
    val uptime: String,
    val deepSleep: String
)

object OsInfoReader {

    fun read(context: Context): OsInfo {
        val props = readProps()
        val firstApi = props["ro.product.first_api_level"]?.toIntOrNull()?.takeIf { it > 0 }
        val elapsed = SystemClock.elapsedRealtime()
        val awake = SystemClock.uptimeMillis()
        return OsInfo(
            versionName = OsMath.versionName(Build.VERSION.SDK_INT),
            initialRelease = firstApi?.let { OsMath.versionName(it) },
            build = Build.DISPLAY,
            buildDate = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM).format(Date(Build.TIME)),
            architecture = OsMath.architecture(Build.SUPPORTED_ABIS.toList()),
            instructionSets = Build.SUPPORTED_ABIS.toList(),
            treble = OsMath.isTrue(props["ro.treble.enabled"]),
            mainline = hasPackage(context, "com.google.android.modulemetadata"),
            dynamicPartitions = OsMath.isTrue(props["ro.boot.dynamic_partitions"]),
            seamlessUpdates = OsMath.isTrue(props["ro.build.ab_update"]),
            avbVersion = props["ro.boot.avb_version"]?.takeIf { it.isNotBlank() },
            verifiedBoot = OsMath.verifiedBootState(props["ro.boot.verifiedbootstate"]),
            verity = props["ro.boot.veritymode"]?.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
            bootloaderLocked = OsMath.bootloaderLocked(props),
            suFound = SU_PATHS.any { File(it).exists() },
            playServices = playServicesVersion(context),
            javaVm = "${System.getProperty("java.vm.name") ?: "Java VM"} ${System.getProperty("java.vm.version") ?: ""}".trim(),
            usbDebugging = globalFlag(context, Settings.Global.ADB_ENABLED),
            developerOptions = globalFlag(context, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED),
            uptime = OsMath.duration(elapsed),
            deepSleep = "${OsMath.duration((elapsed - awake).coerceAtLeast(0L))} (${OsMath.deepSleepPercent(elapsed, awake)}%)"
        )
    }

    private val SU_PATHS = listOf(
        "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/system/sbin/su", "/vendor/bin/su"
    )

    private fun readProps(): Map<String, String> = try {
        val p = ProcessBuilder("getprop").redirectErrorStream(true).start()
        val text = p.inputStream.bufferedReader().use { it.readText() }
        p.waitFor(2, TimeUnit.SECONDS)
        OsMath.parseGetprop(text)
    } catch (_: Exception) {
        emptyMap()
    }

    private fun hasPackage(context: Context, name: String): Boolean = try {
        context.packageManager.getPackageInfo(name, 0)
        true
    } catch (_: Exception) {
        false
    }

    private fun playServicesVersion(context: Context): String? = try {
        context.packageManager.getPackageInfo("com.google.android.gms", 0).versionName
    } catch (_: Exception) {
        null
    }

    private fun globalFlag(context: Context, key: String): Boolean? = try {
        Settings.Global.getInt(context.contentResolver, key, -1).let { if (it < 0) null else it == 1 }
    } catch (_: Exception) {
        null
    }
}
