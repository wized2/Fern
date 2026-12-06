package com.endroid.fern.monitor

import android.app.ActivityManager
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.endroid.fern.data.Prefs

/**
 * Records battery, RAM and temperature about every 15 minutes while the app is closed, so the Trends
 * screen has a real history instead of only the current session. Uses only cheap framework reads
 * (sticky battery intent, ActivityManager) and never touches the foreground sampler's CPU baselines.
 */
class TrendJobService : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        // JobService callbacks run on the main thread; sampling does file IO, so hop off it.
        Thread {
            try {
                sampleOnce(applicationContext)
            } catch (_: Exception) {
            }
            jobFinished(params, false)
        }.start()
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = true

    companion object {
        private const val JOB_ID = 4201

        /** Schedules or cancels the periodic job to match [Prefs.backgroundHistory]. Safe to call often. */
        fun sync(ctx: Context) {
            val app = ctx.applicationContext
            val js = app.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            try {
                if (!Prefs(app).backgroundHistory) {
                    js.cancel(JOB_ID)
                    return
                }
                if (js.getPendingJob(JOB_ID) != null) return
                val info = JobInfo.Builder(JOB_ID, ComponentName(app, TrendJobService::class.java))
                    .setPeriodic(15L * 60_000L)
                    .setPersisted(true)
                    .build()
                js.schedule(info)
            } catch (_: Exception) {
            }
        }

        /** One cheap reading, stored (rate-limited) and checked against the alert limits. */
        fun sampleOnce(ctx: Context, now: Long = System.currentTimeMillis()) {
            val prefs = Prefs(ctx)
            val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val battery = if (i != null && level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else -1
            val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            val rawT = i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
            val tempC = if (rawT == Int.MIN_VALUE) null else rawT / 10f

            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val ram = if (mi.totalMem > 0L) (mi.totalMem - mi.availMem).coerceAtLeast(0L) * 100f / mi.totalMem else -1f

            TrendStore.recordIfDue(ctx, prefs, TrendPoint(now, -1f, ram, battery, tempC ?: -99f, charging))
            val events = AlertRules.evaluateAll(
                cpu = -1f, ram = ram, tempC = tempC, battery = battery, charging = charging,
                lowMemory = mi.lowMemory, limits = AlertNotifier.limits(prefs),
            )
            for (ev in events) AlertNotifier.fire(ctx, prefs, ev, now)
            com.endroid.fern.widget.refreshWidgets(ctx)
        }
    }
}
