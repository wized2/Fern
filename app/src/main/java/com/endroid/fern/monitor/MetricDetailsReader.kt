package com.endroid.fern.monitor

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import java.io.File
import java.net.Inet4Address

/** Extra battery facts that are not part of the live snapshot. */
data class BatteryExtras(
    val status: String,
    /** Charger type (AC, USB, Wireless), null when unplugged. */
    val source: String?,
    /** Charge currently stored, in mAh, when the device reports it. */
    val chargeNowMah: Int?,
    /** Average current in mA (negative while discharging), when the device reports it. */
    val avgCurrentMa: Int?
)

data class StorageExtras(
    val blockSizeBytes: Long,
    val fsType: String?,
    val systemTotalBytes: Long?,
    val systemFreeBytes: Long?
)

data class MemoryExtras(
    val cachedKb: Long?,
    val buffersKb: Long?,
    val swapTotalKb: Long?,
    val swapFreeKb: Long?,
    val lowMemoryThresholdMb: Long
)

/** What Fern can tell about the active connection. Names are null when Android does not expose them. */
data class NetworkDetails(
    /** "Wi‑Fi", "Mobile", "Ethernet", "Connected" or "Offline". */
    val transport: String,
    val validated: Boolean = false,
    val metered: Boolean = false,
    val vpn: Boolean = false,
    val ipv4: String? = null,
    val interfaceName: String? = null,
    val downKbps: Int? = null,
    val upKbps: Int? = null,
    // Wi-Fi
    val ssid: String? = null,
    /** On Wi-Fi but the name is hidden because location permission has not been granted. */
    val ssidNeedsPermission: Boolean = false,
    /** Permission granted but Android still hides the name, usually because Location is switched off. */
    val ssidNeedsLocationOn: Boolean = false,
    val rssiDbm: Int? = null,
    val linkMbps: Int? = null,
    val frequencyMhz: Int? = null,
    val wifiStandard: String? = null,
    // Mobile
    val carrier: String? = null,
    val simName: String? = null,
    val cellGeneration: String? = null,
    val roaming: Boolean? = null,
    val countryIso: String? = null,
    val mccMnc: String? = null
) {
    /** The name worth showing on Home: Wi-Fi name or mobile carrier. */
    val displayName: String? get() = ssid ?: carrier ?: simName
}

object MetricDetailsReader {

    fun battery(context: Context): BatteryExtras {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val status = DetailMath.batteryStatus(intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1)
        val source = DetailMath.pluggedSource(intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0)
        var chargeNowMah: Int? = null
        var avgMa: Int? = null
        try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            if (bm != null) {
                val uah = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                if (uah != Int.MIN_VALUE && uah > 0) chargeNowMah = uah / 1000
                val ua = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
                if (ua != Int.MIN_VALUE && ua != 0) avgMa = ua / 1000
            }
        } catch (_: Exception) { }
        return BatteryExtras(status, source, chargeNowMah, avgMa)
    }

    fun storage(): StorageExtras {
        val data = StatFs(android.os.Environment.getDataDirectory().path)
        val fs = readText("/proc/mounts")?.let { DetailMath.fsTypeFor(it, "/data") }
        var sysTotal: Long? = null
        var sysFree: Long? = null
        try {
            val sys = StatFs(android.os.Environment.getRootDirectory().path)
            sysTotal = sys.totalBytes
            sysFree = sys.availableBytes
        } catch (_: Exception) { }
        return StorageExtras(data.blockSizeLong, fs, sysTotal, sysFree)
    }

    fun memory(context: Context): MemoryExtras {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mem = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mem)
        val info = readText("/proc/meminfo")?.let { DetailMath.parseMeminfo(it) }.orEmpty()
        return MemoryExtras(
            cachedKb = info["Cached"],
            buffersKb = info["Buffers"],
            swapTotalKb = info["SwapTotal"],
            swapFreeKb = info["SwapFree"],
            lowMemoryThresholdMb = mem.threshold / (1024 * 1024)
        )
    }

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun network(context: Context): NetworkDetails {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkDetails("Unknown")
        val net = cm.activeNetwork ?: return NetworkDetails("Offline")
        val caps = cm.getNetworkCapabilities(net) ?: return NetworkDetails("Offline")
        val lp = cm.getLinkProperties(net)

        val transport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi‑Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
        var d = NetworkDetails(
            transport = transport,
            validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
            vpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN),
            ipv4 = lp?.linkAddresses?.firstOrNull { it.address is Inet4Address }?.address?.hostAddress,
            interfaceName = lp?.interfaceName,
            downKbps = caps.linkDownstreamBandwidthKbps.takeIf { it > 0 },
            upKbps = caps.linkUpstreamBandwidthKbps.takeIf { it > 0 }
        )

        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            d = readWifi(context, d)
        }
        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            d = readCellular(context, d)
        }
        return d
    }

    @Suppress("DEPRECATION")
    private fun readWifi(context: Context, base: NetworkDetails): NetworkDetails {
        return try {
            val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val info = wm?.connectionInfo ?: return base
            val ssid = DetailMath.cleanSsid(info.ssid)
            val allowed = hasLocationPermission(context)
            val freq = info.frequency.takeIf { it > 0 }
            base.copy(
                ssid = ssid,
                ssidNeedsPermission = ssid == null && !allowed,
                ssidNeedsLocationOn = ssid == null && allowed,
                rssiDbm = info.rssi.takeIf { it in -126..-1 },
                linkMbps = info.linkSpeed.takeIf { it > 0 },
                frequencyMhz = freq,
                wifiStandard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    DetailMath.wifiStandard(info.wifiStandard, freq)
                } else null
            )
        } catch (_: Exception) {
            base
        }
    }

    @SuppressLint("MissingPermission")
    private fun readCellular(context: Context, base: NetworkDetails): NetworkDetails {
        return try {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: return base
            // Reading the network type needs READ_PHONE_STATE on newer Android; Fern does not ask for it.
            val generation = try {
                DetailMath.cellGeneration(tm.dataNetworkType)
            } catch (_: SecurityException) {
                null
            }
            base.copy(
                carrier = tm.networkOperatorName?.takeIf { it.isNotBlank() },
                simName = tm.simOperatorName?.takeIf { it.isNotBlank() },
                cellGeneration = generation,
                roaming = tm.isNetworkRoaming,
                countryIso = tm.networkCountryIso?.takeIf { it.isNotBlank() }?.uppercase(),
                mccMnc = tm.networkOperator?.takeIf { it.isNotBlank() }
            )
        } catch (_: Exception) {
            base
        }
    }

    @Volatile private var nameAt = Long.MIN_VALUE
    @Volatile private var nameCache: String? = null

    /** Wi-Fi name or carrier for the Home card. Cached for a few seconds so the 1.5 s sampler stays cheap. */
    fun networkName(context: Context): String? {
        val now = SystemClock.elapsedRealtime()
        if (nameAt != Long.MIN_VALUE && now - nameAt < 4_000L) return nameCache
        val name = try { network(context).displayName } catch (_: Exception) { null }
        nameCache = name
        nameAt = now
        return name
    }

    private fun readText(path: String): String? = try {
        File(path).readText()
    } catch (_: Exception) {
        null
    }
}
