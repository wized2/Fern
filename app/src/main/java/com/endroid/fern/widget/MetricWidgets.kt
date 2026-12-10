package com.endroid.fern.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.app.ActivityManager
import android.widget.RemoteViews
import com.endroid.fern.MainActivity
import com.endroid.fern.R

class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        pushUpdate(context, appWidgetManager, appWidgetIds, MetricKind.BATTERY)
    }
}

class RamWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        pushUpdate(context, appWidgetManager, appWidgetIds, MetricKind.RAM)
    }
}

private enum class MetricKind { BATTERY, RAM }

/** Pushes fresh values to every placed Battery and RAM widget (the system only refreshes them ~every 30 min). */
fun refreshWidgets(context: Context) {
    try {
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val bat = mgr.getAppWidgetIds(android.content.ComponentName(app, BatteryWidgetProvider::class.java))
        val ram = mgr.getAppWidgetIds(android.content.ComponentName(app, RamWidgetProvider::class.java))
        pushUpdate(app, mgr, bat, MetricKind.BATTERY)
        pushUpdate(app, mgr, ram, MetricKind.RAM)
    } catch (_: Exception) {
    }
}

/** Build once and push to every id (identical content), never throwing out of the receiver. */
private fun pushUpdate(
    context: Context,
    manager: AppWidgetManager,
    ids: IntArray,
    kind: MetricKind,
) {
    if (ids.isEmpty()) return
    try {
        manager.updateAppWidget(ids, buildViews(context.applicationContext, kind))
    } catch (_: Exception) {
    }
}

private class BatteryReading(val percent: Int, val charging: Boolean, val tempC: Float?)

/**
 * Widgets only need battery/RAM. SystemMetrics.capture() is a shared stateful singleton
 * (CPU/net deltas), so calling it from the receiver would corrupt the app's baselines
 * and do ~50 file reads on the main thread.
 */
private fun readBattery(context: Context): BatteryReading? = try {
    val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    if (i == null || level < 0 || scale <= 0) {
        null
    } else {
        val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val t = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        BatteryReading(
            percent = (level * 100 / scale).coerceIn(0, 100),
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            tempC = if (t == Int.MIN_VALUE) null else t / 10f,
        )
    }
} catch (_: Exception) {
    null
}

private class RamReading(val percent: Int, val usedMb: Long, val totalMb: Long)

private fun readRam(context: Context): RamReading? = try {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    if (mi.totalMem > 0L) {
        val used = (mi.totalMem - mi.availMem).coerceAtLeast(0L)
        RamReading(
            percent = (used * 100 / mi.totalMem).toInt().coerceIn(0, 100),
            usedMb = used / (1024 * 1024),
            totalMb = mi.totalMem / (1024 * 1024),
        )
    } else null
} catch (_: Exception) {
    null
}

private fun buildViews(context: Context, kind: MetricKind): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_metric)

    when (kind) {
        MetricKind.BATTERY -> {
            views.setTextViewText(R.id.widget_title, "Battery")
            val b = readBattery(context)
            if (b != null) {
                views.setTextViewText(R.id.widget_value, "${b.percent}%")
                views.setProgressBar(R.id.widget_progress, 100, b.percent, false)
                val temp = b.tempC
                val status = if (b.charging) "Charging" else "On battery"
                views.setTextViewText(
                    R.id.widget_subtitle,
                    if (temp != null && temp > 0f) {
                        String.format(java.util.Locale.getDefault(), "%s · %.0f°C", status, temp)
                    } else {
                        status
                    }
                )
            } else {
                views.setTextViewText(R.id.widget_value, "—")
                views.setProgressBar(R.id.widget_progress, 100, 0, false)
                views.setTextViewText(R.id.widget_subtitle, "Open Fern")
            }
        }
        MetricKind.RAM -> {
            views.setTextViewText(R.id.widget_title, "Memory")
            val r = readRam(context)
            if (r != null) {
                views.setTextViewText(R.id.widget_value, "${r.percent}%")
                views.setProgressBar(R.id.widget_progress, 100, r.percent, false)
                views.setTextViewText(R.id.widget_subtitle, "${r.usedMb} / ${r.totalMb} MB")
            } else {
                views.setTextViewText(R.id.widget_value, "—")
                views.setProgressBar(R.id.widget_progress, 100, 0, false)
                views.setTextViewText(R.id.widget_subtitle, "Open Fern")
            }
        }
    }

    val open = PendingIntent.getActivity(
        context,
        if (kind == MetricKind.BATTERY) 1 else 2,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    views.setOnClickPendingIntent(R.id.widget_root, open)
    return views
}
