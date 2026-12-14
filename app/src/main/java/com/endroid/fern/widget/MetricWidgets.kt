package com.endroid.fern.widget

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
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

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle?) {
        pushUpdate(context, appWidgetManager, intArrayOf(appWidgetId), kind, refreshing = false)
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
    val app = context.applicationContext
    val data = readMetric(app, kind)
    ids.forEach { id ->
        try {
            val o = manager.getAppWidgetOptions(id)
            val wDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180).coerceIn(80, 400)
            val hDp = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 56).coerceIn(40, 100)
            manager.updateAppWidget(id, buildViews(app, kind, data, refreshing, wDp, hDp))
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

private class MetricData(val icon: Int, val value: String, val subtitle: String, val percent: Int)

private fun readMetric(context: Context, kind: MetricKind): MetricData {
    var value = "Open Fern"
    var subtitle = ""
    var percent = 0
    val icon: Int
    when (kind) {
        MetricKind.BATTERY -> {
            icon = R.drawable.ic_widget_battery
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
            icon = R.drawable.ic_widget_memory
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
            icon = R.drawable.ic_widget_storage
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
    return MetricData(icon, value, subtitle, percent)
}

/** Wide and short widgets get the pill, anything taller gets the tile. */
private fun isTile(wDp: Int, hDp: Int) = hDp >= 96 || wDp < 1.8f * hDp

/** The usage fill with rounded ends, drawn at the widget's real size so the corners are never stretched. */
private fun fillBitmap(context: Context, percent: Int, wDp: Int, hDp: Int, tile: Boolean): Bitmap {
    val d = context.resources.displayMetrics.density
    val w = (wDp * d).toInt().coerceAtLeast(2)
    val h = (hDp * d).toInt().coerceAtLeast(2)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    if (percent <= 0) return bmp
    val pad = 6 * d
    val innerW = w - 2 * pad
    val innerH = h - 2 * pad
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.fern_widget_fill) }
    val rect: RectF
    val radius: Float
    if (tile) {
        // Rises from the bottom like a level.
        val fh = (innerH * percent / 100f).coerceAtLeast(minOf(innerW, innerH, 44 * d)).coerceAtMost(innerH)
        rect = RectF(pad, pad + innerH - fh, pad + innerW, pad + innerH)
        radius = minOf(22 * d, rect.width() / 2, rect.height() / 2)
    } else {
        val fw = (innerW * percent / 100f).coerceAtLeast(innerH).coerceAtMost(innerW)
        rect = RectF(pad, pad, pad + fw, pad + innerH)
        radius = innerH / 2
    }
    Canvas(bmp).drawRoundRect(rect, radius, radius, paint)
    return bmp
}

private fun buildViews(context: Context, kind: MetricKind, data: MetricData, refreshing: Boolean, wDp: Int, hDp: Int): RemoteViews {
    val tile = isTile(wDp, hDp)
    val views = RemoteViews(context.packageName, if (tile) R.layout.widget_tile else R.layout.widget_pill)
    views.setImageViewResource(R.id.widget_icon, data.icon)
    views.setTextViewText(R.id.widget_value, if (refreshing) "Refreshing" else data.value)
    views.setTextViewText(R.id.widget_subtitle, if (refreshing) "" else data.subtitle)
    views.setImageViewBitmap(R.id.widget_bar, fillBitmap(context, if (refreshing) 0 else data.percent, wDp, hDp, tile))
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
