package com.endroid.fern.widget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.view.View
import android.widget.RemoteViews
import com.endroid.fern.MainActivity
import com.endroid.fern.R
import com.endroid.fern.data.Prefs
import com.endroid.fern.monitor.TempFormat
import com.endroid.fern.ui.formatMb
import java.util.Locale

private const val ACTION_REFRESH = "com.endroid.fern.widget.REFRESH"

internal enum class MetricKind { BATTERY, RAM, STORAGE, OVERVIEW }

/** Base class: tap the widget to refresh it (the icon turns briefly), tap the icon to open Fern. */
abstract class PillWidgetProvider internal constructor(private val kind: MetricKind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        pushUpdate(context, appWidgetManager, appWidgetIds, kind, null)
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?) {
        pushUpdate(context, appWidgetManager, intArrayOf(appWidgetId), kind, null)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REFRESH) {
            super.onReceive(context, intent)
            return
        }
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val ids = mgr.getAppWidgetIds(ComponentName(app, this::class.java))
        val pending = goAsync()
        val handler = Handler(Looper.getMainLooper())
        fun step(frame: Int) {
            if (frame >= 4) {
                try {
                    pushUpdate(app, mgr, ids, kind, null)
                } finally {
                    pending.finish()
                }
                return
            }
            pushUpdate(app, mgr, ids, kind, frame)
            handler.postDelayed({ step(frame + 1) }, 160L)
        }
        step(0)
    }
}

class BatteryWidgetProvider : PillWidgetProvider(MetricKind.BATTERY)
class RamWidgetProvider : PillWidgetProvider(MetricKind.RAM)
class StorageWidgetProvider : PillWidgetProvider(MetricKind.STORAGE)
class OverviewWidgetProvider : PillWidgetProvider(MetricKind.OVERVIEW)

private fun providerClass(kind: MetricKind): Class<*> = when (kind) {
    MetricKind.BATTERY -> BatteryWidgetProvider::class.java
    MetricKind.RAM -> RamWidgetProvider::class.java
    MetricKind.STORAGE -> StorageWidgetProvider::class.java
    MetricKind.OVERVIEW -> OverviewWidgetProvider::class.java
}

/** Pushes fresh values to every placed widget (the system only refreshes them about every 30 minutes). */
fun refreshWidgets(context: Context) {
    try {
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        MetricKind.values().forEach { k ->
            pushUpdate(app, mgr, mgr.getAppWidgetIds(ComponentName(app, providerClass(k))), k, null)
        }
    } catch (_: Exception) {
    }
}

private fun widgetSizeDp(context: Context, o: Bundle, kind: MetricKind): Pair<Int, Int> {
    val land = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val defW = if (kind == MetricKind.OVERVIEW) 250 else 180
    val defH = if (kind == MetricKind.OVERVIEW) 130 else 56
    val w = if (land) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, defW) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defW)
    val h = if (land) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defH) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, defH)
    return w.coerceIn(80, 700) to h.coerceIn(40, 700)
}

private fun pushUpdate(context: Context, manager: AppWidgetManager, ids: IntArray, kind: MetricKind, frame: Int?) {
    if (ids.isEmpty()) return
    val app = context.applicationContext
    val data = if (kind == MetricKind.OVERVIEW) {
        listOf(readMetric(app, MetricKind.BATTERY), readMetric(app, MetricKind.RAM), readMetric(app, MetricKind.STORAGE))
    } else listOf(readMetric(app, kind))
    ids.forEach { id ->
        try {
            val (wDp, hDp) = widgetSizeDp(app, manager.getAppWidgetOptions(id), kind)
            manager.updateAppWidget(id, buildViews(app, kind, data, wDp, hDp, frame))
        } catch (_: Exception) {
        }
    }
}

private class BatteryReading(val percent: Int, val charging: Boolean, val tempC: Float?)

/**
 * Widgets only need battery, RAM and storage. SystemMetrics.capture() is a shared stateful singleton
 * (CPU and network deltas), so calling it from a receiver would corrupt the app's baselines.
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
            charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
            tempC = if (t == Int.MIN_VALUE) null else t / 10f,
        )
    }
} catch (_: Exception) {
    null
}

private fun gb(bytes: Long): String = String.format(Locale.getDefault(), "%.1f GB", bytes / 1e9)

private fun readMetric(context: Context, kind: MetricKind): MetricData = when (kind) {
    MetricKind.BATTERY -> {
        val b = readBattery(context)
        if (b == null) {
            MetricData("Battery", R.drawable.ic_widget_battery, 0, "Open Fern", "Battery", "--")
        } else {
            val status = if (b.charging) "Charging" else "On battery"
            val t = b.tempC
            val sub = if (t != null && t > 0f) status + ", " + TempFormat.format(t, Prefs(context).tempFahrenheit, decimals = 0) else status
            MetricData("Battery", R.drawable.ic_widget_battery, b.percent, "${b.percent}%", sub, "${b.percent}%")
        }
    }
    MetricKind.RAM -> runCatching {
        val mi = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
        val used = (mi.totalMem - mi.availMem).coerceAtLeast(0L)
        val p = if (mi.totalMem > 0L) (used * 100 / mi.totalMem).toInt().coerceIn(0, 100) else 0
        MetricData(
            "RAM", R.drawable.ic_widget_memory, p,
            formatMb(used / (1024 * 1024)) + " / " + formatMb(mi.totalMem / (1024 * 1024)), "RAM, $p% used", "$p%"
        )
    }.getOrElse { MetricData("RAM", R.drawable.ic_widget_memory, 0, "Open Fern", "RAM", "--") }
    MetricKind.STORAGE -> runCatching {
        val st = StatFs(Environment.getDataDirectory().path)
        val total = st.totalBytes
        val used = (total - st.availableBytes).coerceAtLeast(0L)
        val p = if (total > 0L) (used * 100 / total).toInt().coerceIn(0, 100) else 0
        MetricData("Storage", R.drawable.ic_widget_storage, p, gb(used) + " / " + gb(total), "Storage, $p% used", "$p%")
    }.getOrElse { MetricData("Storage", R.drawable.ic_widget_storage, 0, "Open Fern", "Storage", "--") }
    MetricKind.OVERVIEW -> readMetric(context, MetricKind.BATTERY)
}

private fun buildViews(context: Context, kind: MetricKind, data: List<MetricData>, wDp: Int, hDp: Int, frame: Int?): RemoteViews {
    val style = if (kind == MetricKind.OVERVIEW) WidgetStyle.Overview else WidgetMath.styleFor(kind == MetricKind.BATTERY, wDp, hDp)
    val views = RemoteViews(context.packageName, R.layout.widget_card)
    views.setImageViewBitmap(R.id.widget_card, WidgetPainter(context, wDp, hDp).render(data, style, frame))
    views.setCharSequence(
        R.id.widget_card, "setContentDescription",
        data.joinToString(". ") { "${it.label} ${it.big}, ${it.status}" } + ". Tap to refresh."
    )
    views.setViewVisibility(R.id.widget_open_pill, if (style == WidgetStyle.Pill) View.VISIBLE else View.GONE)
    views.setViewVisibility(
        R.id.widget_open_tile,
        if (style == WidgetStyle.Tile || style == WidgetStyle.BatteryTile) View.VISIBLE else View.GONE
    )

    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    val refresh = PendingIntent.getBroadcast(
        context, kind.ordinal + 10, Intent(context, providerClass(kind)).setAction(ACTION_REFRESH), flags
    )
    val open = PendingIntent.getActivity(
        context, kind.ordinal + 20,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags
    )
    views.setOnClickPendingIntent(R.id.widget_card, refresh)
    views.setOnClickPendingIntent(R.id.widget_open_pill, open)
    views.setOnClickPendingIntent(R.id.widget_open_tile, open)
    return views
}
