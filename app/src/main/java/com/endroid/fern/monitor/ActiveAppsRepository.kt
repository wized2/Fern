package com.endroid.fern.monitor

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

enum class AppState { FOREGROUND, RECENT }

data class ActiveApp(
    val packageName: String,
    val label: String,
    val lastUsedMs: Long,
    val foregroundTimeMs: Long,
    val state: AppState,
    val isSystem: Boolean
)

enum class ActiveWindow(val label: String, val durationMs: Long) {
    MIN_15("15 min", 15 * 60_000L),
    HOUR_1("1 hour", 60 * 60_000L),
    HOUR_24("24 hours", 24 * 60 * 60_000L)
}

/**
 * Foreground time per package inside [windowStart, windowEnd] from resume/pause events.
 * Pure (no Android types) so it can be unit tested. Daily UsageStats buckets cannot be used
 * for this: they report whole-day totals, ignoring the selected window.
 */
internal class ForegroundTally(private val windowStart: Long, private val windowEnd: Long) {
    private val openAt = HashMap<String, Long>()
    private val totals = HashMap<String, Long>()

    fun onResume(pkg: String, ts: Long) {
        if (pkg !in openAt) openAt[pkg] = ts
    }

    /** A pause with no resume in the window means the app was already foreground at its start. */
    fun onPause(pkg: String, ts: Long) {
        val from = openAt.remove(pkg) ?: windowStart
        add(pkg, ts - from)
    }

    fun finish(): Map<String, Long> {
        for ((pkg, from) in openAt) add(pkg, windowEnd - from)
        openAt.clear()
        return totals
    }

    private fun add(pkg: String, ms: Long) {
        if (ms > 0L) totals[pkg] = (totals[pkg] ?: 0L) + ms
    }
}

class ActiveAppsRepository(private val context: Context) {

    private val labelCache = ConcurrentHashMap<String, String>()
    private val systemCache = ConcurrentHashMap<String, Boolean>()

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun load(
        window: ActiveWindow,
        showSystem: Boolean
    ): List<ActiveApp> = withContext(Dispatchers.IO) {
        if (!hasUsageAccess()) return@withContext emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext emptyList()
        val end = System.currentTimeMillis()
        val start = end - window.durationMs
        val self = context.packageName

        val lastUsed = HashMap<String, Long>()
        try {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            for (s in stats) {
                val pkg = s.packageName ?: continue
                if (pkg == self) continue
                val lu = s.lastTimeUsed
                if (lu > (lastUsed[pkg] ?: 0L)) lastUsed[pkg] = lu
            }
        } catch (_: Exception) {
            // Permission revoked mid-session or OEM restriction
            return@withContext emptyList()
        }

        var foregroundPkg: String? = null
        var fgTimes: Map<String, Long> = emptyMap()
        try {
            val events = usm.queryEvents(start, end)
            val event = UsageEvents.Event()
            val tally = ForegroundTally(start, end)
            val lastEventResumed = HashMap<String, Boolean>()
            val lastEventTs = HashMap<String, Long>()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg == self) continue
                val type = event.eventType
                val resumed = type == UsageEvents.Event.ACTIVITY_RESUMED ||
                    type == UsageEvents.Event.MOVE_TO_FOREGROUND
                val paused = type == UsageEvents.Event.ACTIVITY_PAUSED ||
                    type == UsageEvents.Event.MOVE_TO_BACKGROUND
                if (!resumed && !paused) continue
                val ts = event.timeStamp
                if (resumed) tally.onResume(pkg, ts) else tally.onPause(pkg, ts)
                lastEventResumed[pkg] = resumed
                lastEventTs[pkg] = ts
                lastUsed[pkg] = maxOf(lastUsed[pkg] ?: 0L, ts)
            }
            fgTimes = tally.finish()
            // Current foreground = package whose last event is a resume, most recent first.
            var bestTs = 0L
            for ((pkg, resumed) in lastEventResumed) {
                val ts = lastEventTs[pkg] ?: 0L
                if (resumed && ts >= bestTs) {
                    bestTs = ts
                    foregroundPkg = pkg
                }
            }
        } catch (_: Exception) {
            // Event walk failed: keep lastUsed from stats, foreground times stay 0.
        }

        val pm = context.packageManager
        val out = ArrayList<ActiveApp>(lastUsed.size)
        for ((pkg, lu) in lastUsed) {
            if (lu < start) continue
            val isSys = isSystemApp(pm, pkg)
            if (!showSystem && isSys) continue
            val fg = fgTimes[pkg] ?: 0L
            val state = if (pkg == foregroundPkg) AppState.FOREGROUND else AppState.RECENT
            out.add(
                ActiveApp(
                    packageName = pkg,
                    label = resolveLabel(pm, pkg),
                    lastUsedMs = lu,
                    foregroundTimeMs = fg,
                    state = state,
                    isSystem = isSys
                )
            )
        }
        out.sortByDescending { it.lastUsedMs }
        out
    }

    private fun resolveLabel(pm: PackageManager, pkg: String): String {
        labelCache[pkg]?.let { return it }
        val label = try {
            val ai = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(ai).toString()
        } catch (_: Exception) {
            pkg
        }
        labelCache[pkg] = label
        return label
    }

    private fun isSystemApp(pm: PackageManager, pkg: String): Boolean {
        systemCache[pkg]?.let { return it }
        val sys = try {
            val ai = pm.getApplicationInfo(pkg, 0)
            val flags = ai.flags
            (flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
        } catch (_: Exception) {
            false
        }
        systemCache[pkg] = sys
        return sys
    }
}
