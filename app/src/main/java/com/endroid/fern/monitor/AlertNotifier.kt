package com.endroid.fern.monitor

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.endroid.fern.MainActivity
import com.endroid.fern.R
import com.endroid.fern.data.Prefs

/** Turns a decided [AlertEvent] into a log entry and, when allowed, a real notification. */
object AlertNotifier {
    private const val CHANNEL = "fern_alerts"

    enum class Outcome { SUPPRESSED, LOGGED, NOTIFIED }

    fun limits(prefs: Prefs) = AlertLimits(
        cpu = prefs.alertCpuPercent,
        ram = prefs.alertRamPercent,
        tempC = prefs.alertTempC,
        batteryLow = prefs.alertBatteryLow,
    )

    fun fire(ctx: Context, prefs: Prefs, ev: AlertEvent, now: Long = System.currentTimeMillis()): Outcome {
        val last = AlertKind.values().firstOrNull { it.name == prefs.lastAlertKind }
        if (!AlertRules.allowed(ev.kind, last, prefs.lastAlertAt, now)) return Outcome.SUPPRESSED
        prefs.lastAlertKind = ev.kind.name
        prefs.lastAlertAt = now
        TrendStore.appendAlert(ctx, AlertLogEntry(now, ev.kind, ev.message))
        if (!prefs.notifyAlerts || !canNotify(ctx)) return Outcome.LOGGED
        return try {
            ensureChannel(ctx)
            val open = PendingIntent.getActivity(
                ctx, ev.kind.id, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_tile_overlay)
                .setContentTitle(ev.kind.title)
                .setContentText(ev.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(ev.message))
                .setContentIntent(open)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(ctx).notify(ev.kind.id, n)
            Outcome.NOTIFIED
        } catch (_: SecurityException) {
            Outcome.LOGGED
        } catch (_: Exception) {
            Outcome.LOGGED
        }
    }

    fun canNotify(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    private fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "CPU, memory, temperature and battery alerts"
            }
        )
    }
}
