package com.endroid.fern.monitor

import android.content.Context
import com.endroid.fern.data.Prefs
import java.io.File

/**
 * On-disk history (one CSV line per minute at most) and alert log. Plain files in the app's private
 * storage; everything is best-effort and never throws into callers.
 */
object TrendStore {
    private const val TRENDS = "trends.csv"
    private const val ALERTS = "alerts.log"
    private const val COMPACT_BYTES = 500_000L
    private val lock = Any()

    private fun trendsFile(ctx: Context) = File(ctx.filesDir, TRENDS)
    private fun alertsFile(ctx: Context) = File(ctx.filesDir, ALERTS)

    fun load(ctx: Context, now: Long = System.currentTimeMillis()): List<TrendPoint> = synchronized(lock) {
        try {
            val f = trendsFile(ctx)
            if (f.exists()) Trends.parse(f.readText(), now) else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Appends [p] unless one was already stored within [Trends.MIN_GAP_MS]. Returns true when written. */
    fun recordIfDue(ctx: Context, prefs: Prefs, p: TrendPoint): Boolean = synchronized(lock) {
        if (!Trends.shouldRecord(prefs.lastTrendAt, p.t)) return false
        try {
            val f = trendsFile(ctx)
            f.appendText(Trends.encode(p) + "\n")
            prefs.lastTrendAt = p.t
            if (f.length() > COMPACT_BYTES) {
                val kept = Trends.parse(f.readText(), p.t)
                f.writeText(kept.joinToString("\n", postfix = "\n") { Trends.encode(it) })
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun clearTrends(ctx: Context, prefs: Prefs) = synchronized(lock) {
        runCatching { trendsFile(ctx).delete() }
        prefs.lastTrendAt = 0L
    }

    fun loadAlerts(ctx: Context): List<AlertLogEntry> = synchronized(lock) {
        try {
            val f = alertsFile(ctx)
            if (f.exists()) AlertLogCodec.parse(f.readText()) else emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun appendAlert(ctx: Context, e: AlertLogEntry) = synchronized(lock) {
        try {
            val f = alertsFile(ctx)
            f.appendText(AlertLogCodec.encode(e) + "\n")
            val all = AlertLogCodec.parse(f.readText())
            if (all.size >= AlertLogCodec.MAX_ENTRIES) {
                f.writeText(all.joinToString("\n", postfix = "\n") { AlertLogCodec.encode(it) })
            }
        } catch (_: Exception) {
        }
    }

    fun clearAlerts(ctx: Context) = synchronized(lock) {
        runCatching { alertsFile(ctx).delete() }
    }
}
