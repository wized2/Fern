package com.endroid.fern.widget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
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

/** Base class: tapping the widget refreshes it with a short spinner, the icon opens Fern. */
abstract class PillWidgetProvider internal constructor(private val kind: MetricKind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        pushUpdate(context, appWidgetManager, appWidgetIds, kind, refreshing = false)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REFRESH) {
            super.onReceive(context, intent)
            return
        }
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        val ids = mgr.getAppWidgetIds(ComponentName(app, this::class.java))
        pushUpdate(app, mgr, ids, kind, refreshing = true)
        val pending = goAsync()
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                pushUpdate(app, mgr, ids, kind, refreshing = false)
            } finally {
                pending.finish()
            }
        }, 700L)
    }
}

class BatteryWidgetProvider : PillWidgetProvider(MetricKind.BATTERY)
class RamWidgetProvider : PillWidgetProvider(MetricKind.RAM)
class StorageWidgetProvider : PillWidgetProvider(MetricKind.STORAGE)

internal enum class MetricKind { BATTERY, RAM, STORAGE }

/** Pushes fresh values to every placed widget (the system only refreshes them about every 30 minutes). */
fun refreshWidgets(context: Context) {
    try {
        val app = context.applicationContext
        val mgr = AppWidgetManager.getInstance(app)
        fun ids(c: Class<*>) = mgr.getAppWidgetIds(ComponentName(app, c))
        pushUpdate(app, mgr, ids(BatteryWidgetProvider::class.java), MetricKind.BATTERY, false)
        pushUpdate(app, mgr, ids(RamWidgetProvider::class.java), MetricKind.RAM, false)
        pushUpdate(app, mgr, ids(StorageWidgetProvider::class.java), MetricKind.STORAGE, false)
    } catch (_: Exception) {
    }
}

private fun pushUpdate(context: Context, manager: AppWidgetManager, ids: IntArray, kind: MetricKind, refreshing: Boolean) {
    if (ids.isEmpty()) return
    try {
        manager.updateAppWidget(ids, buildViews(context.applicationContext, kind, refreshing))
    } catch (_: Exception) {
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

private fun buildViews(context: Context, kind: MetricKind, refreshing: Boolean): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_pill)
    var value = "Open Fern"
    var subtitle = ""
    var percent = 0

    when (kind) {
        MetricKind.BATTERY -> {
            views.setImageViewResource(R.id.widget_icon, R.drawable.ic_widget_battery)
            readBattery(context)?.let { b ->
                percent = b.percent
                value = "${b.percent}%"
                val status = if (b.charging) "Charging" else "On battery"
                val temp = b.tempC
                subtitle = if (temp != null && temp > 0f) {
                    status + ", " + TempFormat.format(temp, Prefs(context).tempFahrenheit, decimals = 0)
                } else status
            }
        }
        MetricKind.RAM -> {
            views.setImageViewResource(R.id.widget_icon, R.drawable.ic_widget_memory)
            runCatching {
                val mi = ActivityManager.MemoryInfo()
                (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mi)
                if (mi.totalMem > 0L) {
                    val used = (mi.totalMem - mi.availMem).coerceAtLeast(0L)
                    percent = (used * 100 / mi.totalMem).toInt().coerceIn(0, 100)
                    value = formatMb(used / (1024 * 1024)) + " / " + formatMb(mi.totalMem / (1024 * 1024))
                    subtitle = "RAM, $percent% used"
                }
            }
        }
        MetricKind.STORAGE -> {
            views.setImageViewResource(R.id.widget_icon, R.drawable.ic_widget_storage)
            runCatching {
                val st = StatFs(Environment.getDataDirectory().path)
                val total = st.totalBytes
                val used = (total - st.availableBytes).coerceAtLeast(0L)
                if (total > 0L) {
                    percent = (used * 100 / total).toInt().coerceIn(0, 100)
                    value = gb(used) + " / " + gb(total)
                    subtitle = "Storage, $percent% used"
                }
            }
        }
    }

    views.setTextViewText(R.id.widget_value, if (refreshing) "Refreshing" else value)
    views.setTextViewText(R.id.widget_subtitle, if (refreshing) "" else subtitle)
    views.setProgressBar(R.id.widget_progress, 100, if (refreshing) 0 else percent, false)
    views.setViewVisibility(R.id.widget_icon, if (refreshing) View.GONE else View.VISIBLE)
    views.setViewVisibility(R.id.widget_spinner, if (refreshing) View.VISIBLE else View.GONE)

    val component = when (kind) {
        MetricKind.BATTERY -> BatteryWidgetProvider::class.java
        MetricKind.RAM -> RamWidgetProvider::class.java
        MetricKind.STORAGE -> StorageWidgetProvider::class.java
    }
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    val refresh = PendingIntent.getBroadcast(
        context, kind.ordinal + 10,
        Intent(context, component).setAction(ACTION_REFRESH), flags
    )
    val open = PendingIntent.getActivity(
        context, kind.ordinal + 20,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags
    )
    views.setOnClickPendingIntent(R.id.widget_root, refresh)
    views.setOnClickPendingIntent(R.id.widget_icon, open)
    return views
}
