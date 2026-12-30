package com.endroid.fern.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.ActivityManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.os.BatteryManager
import android.content.res.Configuration
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import com.endroid.fern.ui.theme.DefaultSeedColor
import com.endroid.fern.ui.theme.colorSchemeFromSeed
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.service.quicksettings.TileService
import android.content.ComponentName
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.endroid.fern.data.AppLanguages
import androidx.core.app.NotificationCompat
import com.endroid.fern.MainActivity
import com.endroid.fern.R
import com.endroid.fern.data.Prefs
import com.endroid.fern.monitor.IslandCutout
import com.endroid.fern.monitor.IslandHeat
import com.endroid.fern.monitor.IslandMath
import com.endroid.fern.monitor.IslandMetric
import com.endroid.fern.monitor.IslandPlace
import com.endroid.fern.monitor.SystemMetrics
import kotlin.math.roundToInt

/**
 * Notch-style Dynamic Island: two chosen metrics with adjustable gap and optional labels.
 */
class OverlayService : Service() {

    private lateinit var prefs: Prefs
    private lateinit var windowManager: WindowManager
    private var island: LinearLayout? = null
    private var tempTv: TextView? = null
    private var gapView: View? = null
    private var gap2View: View? = null
    private var ramTv: TextView? = null
    private var dotTv: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var workerThread: HandlerThread? = null
    private var worker: Handler? = null
    private var params: WindowManager.LayoutParams? = null

    private var ticking = false
    private var screenReceiver: BroadcastReceiver? = null
    private val memInfo = ActivityManager.MemoryInfo()

    private val tick = object : Runnable {
        override fun run() {
            refreshStats()
            val ms = prefs.refreshMs.toLong().coerceIn(500L, 10_000L)
            handler.postDelayed(this, ms)
        }
    }

    private fun startTicking() {
        if (ticking) return
        ticking = true
        handler.post(tick)
    }

    private fun stopTicking() {
        ticking = false
        handler.removeCallbacks(tick)
    }

    /** No point refreshing a pill nobody can see: pause while the screen is off. */
    private fun registerScreenReceiver() {
        val r = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> stopTicking()
                    Intent.ACTION_SCREEN_ON -> startTicking()
                }
            }
        }
        screenReceiver = r
        registerReceiver(r, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        })
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguages.wrap(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        val thread = HandlerThread("fern-island").apply { start() }
        workerThread = thread
        worker = Handler(thread.looper)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        try {
            startAsForegroundQuiet()
        } catch (_: Exception) {
            // e.g. ForegroundServiceStartNotAllowedException after a background restart
            stopSelf()
            return
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        attachIsland()
        registerScreenReceiver()
        startTicking()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Rotation / fold changes the screen width the X position is computed from.
        applyLayoutFromPrefs()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                prefs.overlayEnabled = false
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RELOAD -> applyLayoutFromPrefs()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        stopTicking()
        handler.removeCallbacksAndMessages(null)
        screenReceiver?.let { runCatching { unregisterReceiver(it) } }
        screenReceiver = null
        worker?.removeCallbacksAndMessages(null)
        workerThread?.quitSafely()
        worker = null
        workerThread = null
        detachIsland()
        super.onDestroy()
    }

    /**
     * Android requires a FGS notification — keep it as invisible as the platform allows
     * (MIN importance, silent, no badge, secret visibility).
     */
    private fun startAsForegroundQuiet() {
        val channelId = "fern_overlay_quiet"
        val nm = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(
            channelId,
            "Background",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Required by Android for overlay"
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_SECRET
        }
        nm.createNotificationChannel(ch)

        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val turnOff = PendingIntent.getService(
            this, 1, Intent(this, OverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle(getString(R.string.island_on))
            .setContentText(getString(R.string.island_notification_text))
            .addAction(0, getString(R.string.island_turn_off), turnOff)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setShowWhen(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun dp(v: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics).roundToInt()

    private fun makeLabel(): TextView = TextView(this).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = 11.5f
        letterSpacing = 0.01f
        gravity = Gravity.CENTER_VERTICAL
        maxLines = 1
        isSingleLine = true
    }

    private fun attachIsland() {
        if (island != null) return

        val gapPx = dp(prefs.overlayGapDp.toFloat())

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = pillBackground()
            setPadding(dp(12f), 0, dp(12f), 0)
            elevation = dp(6f).toFloat()
        }

        root.setOnClickListener { openFern() }
        root.setOnLongClickListener {
            if (prefs.haptics) it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            hideByUser()
            true
        }

        val tTv = makeLabel()
        val gap = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(gapPx, 1)
        }
        val mid = TextView(this).apply {
            text = "·"
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 12f
            gravity = Gravity.CENTER
            setPadding(dp(2f), 0, dp(2f), 0)
        }
        val gap2 = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(gapPx, 1)
        }
        val rTv = makeLabel()

        root.addView(tTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        root.addView(gap)
        root.addView(mid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT))
        root.addView(gap2)
        root.addView(rTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))

        tempTv = tTv
        gapView = gap
        ramTv = rTv
        dotTv = mid
        applyTextColors()

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= 28) {
                layoutInDisplayCutoutMode =
                    if (Build.VERSION.SDK_INT >= 30) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        params = lp
        gap2View = gap2
        place(lp)

        try {
            windowManager.addView(root, lp)
            island = root
            running = true
            // Android 9 only reports the cutout once the window is attached.
            if (Build.VERSION.SDK_INT == 28) root.post { applyLayoutFromPrefs() }
            refreshStats()
        } catch (_: Exception) {
            stopSelf()
        }
    }

    /** Allowed from the background because the app holds "display over other apps". */
    private fun openFern() {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        runCatching { startActivity(intent) }
    }

    private fun hideByUser() {
        prefs.overlayEnabled = false
        Toast.makeText(this, R.string.island_hidden, Toast.LENGTH_SHORT).show()
        TileService.requestListeningState(this, ComponentName(this, OverlayTileService::class.java))
        stopSelf()
    }

    private fun screenWidth(): Int =
        if (Build.VERSION.SDK_INT >= 30) windowManager.currentWindowMetrics.bounds.width()
        else resources.displayMetrics.widthPixels

    /** The cutout at the top of the screen, if the device has one and reports it. */
    @Suppress("DEPRECATION")
    private fun topCutout(): IslandCutout? = runCatching {
        val cutout = when {
            Build.VERSION.SDK_INT >= 30 -> windowManager.currentWindowMetrics.windowInsets.displayCutout
            Build.VERSION.SDK_INT >= 29 -> windowManager.defaultDisplay.cutout
            Build.VERSION.SDK_INT >= 28 -> island?.rootWindowInsets?.displayCutout
            else -> null
        }
        if (Build.VERSION.SDK_INT < 28) null
        else cutout?.boundingRects?.firstOrNull { it.top <= 0 && !it.isEmpty }
            ?.let { IslandCutout(it.left, it.top, it.right, it.bottom) }
    }.getOrNull()

    private fun computePlace(): IslandPlace {
        val sw = screenWidth()
        val w = dp(prefs.overlayWidthDp.toFloat())
        val h = dp(prefs.overlayHeightDp.toFloat())
        val manualX = ((prefs.overlayXPercent / 100f) * (sw - w)).roundToInt().coerceAtLeast(0)
        val manual = IslandPlace(manualX, dp(prefs.overlayYDp.toFloat()).coerceAtLeast(0), w, 0)
        if (!prefs.overlayAutoPosition) return manual
        val cutout = topCutout() ?: return manual
        return IslandMath.aroundCutout(
            screenWidth = sw,
            width = w,
            height = h,
            cutout = cutout,
            sideRoom = dp(68f),
            manualX = manualX,
            nudgeX = ((prefs.overlayXPercent - 50) / 100f * sw).roundToInt(),
            nudgeY = dp((prefs.overlayYDp - 6).toFloat()),
        )
    }

    /** Sizes and places the window, and keeps the text clear of the camera. */
    private fun place(lp: WindowManager.LayoutParams) {
        val spot = computePlace()
        lp.width = spot.width
        lp.height = dp(prefs.overlayHeightDp.toFloat())
        lp.x = spot.x
        lp.y = spot.y
        // Without this, Android 11+ can push the window below the status bar, away from the camera.
        if (Build.VERSION.SDK_INT >= 30) {
            lp.fitInsetsTypes = if (prefs.overlayAutoPosition) 0 else WindowInsets.Type.systemBars()
        }
        val half = maxOf(dp(prefs.overlayGapDp.toFloat()), spot.cameraGap / 2)
        gapView?.layoutParams = LinearLayout.LayoutParams(half, 1)
        gap2View?.layoutParams = LinearLayout.LayoutParams(half, 1)
        dotTv?.visibility = if (spot.cameraGap > 0) View.GONE else View.VISIBLE
    }

    private fun applyLayoutFromPrefs() {
        val root = island
        val lp = params
        if (root == null || lp == null) {
            detachIsland()
            attachIsland()
            return
        }
        root.background = pillBackground()
        applyTextColors()
        place(lp)
        try {
            windowManager.updateViewLayout(root, lp)
        } catch (_: Exception) {
            detachIsland()
            attachIsland()
            return
        }
        refreshStats()
    }

    private fun detachIsland() {
        island?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) { }
        }
        island = null
        tempTv = null
        gapView = null
        gap2View = null
        ramTv = null
        dotTv = null
        params = null
    }

    private class Reading(val left: String, val right: String, val heat: IslandHeat)

    /** Reads on [worker] (CPU sampling can block), then updates the views on the main thread. */
    private fun refreshStats() {
        val w = worker ?: return
        w.removeCallbacks(sample)
        w.post(sample)
    }

    private val sample = Runnable {
        val left = IslandMath.metric(prefs.overlayLeft, IslandMetric.TEMP)
        val right = IslandMath.metric(prefs.overlayRight, IslandMetric.RAM)
        val battery = readBattery()
        val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE }?.let { it / 10f }
        val labels = prefs.overlayShowLabels
        val fahrenheit = prefs.tempFahrenheit

        fun text(metric: IslandMetric): String {
            var estimate = false
            val value = when (metric) {
                IslandMetric.TEMP -> temp
                IslandMetric.RAM -> readRamPercent()
                IslandMetric.BATTERY -> battery?.let {
                    val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                    if (level >= 0 && scale > 0) level * 100f / scale else null
                }
                IslandMetric.CPU -> runCatching { SystemMetrics.cpuPercent() }.getOrNull()?.let {
                    estimate = !it.second
                    it.first
                }
            }
            return IslandMath.text(metric, value, fahrenheit, labels, estimate)
        }

        val reading = Reading(text(left), text(right), IslandMath.heat(temp))
        handler.post { show(reading) }
    }

    private var heat = IslandHeat.NORMAL

    private class Palette(val fill: Int, val edge: Int, val text: Int, val dot: Int)

    /**
     * Wallpaper colours on Android 12+, unless an accent was picked in Settings;
     * otherwise the app's own accent palette. The pill is always dark.
     */
    private fun themeColors(): Palette {
        val seed = prefs.seedColorArgb
        if (Build.VERSION.SDK_INT >= 31 && seed == DefaultSeedColor.toArgb()) {
            return Palette(
                getColor(android.R.color.system_accent1_800),
                getColor(android.R.color.system_accent1_300),
                getColor(android.R.color.system_accent1_50),
                getColor(android.R.color.system_accent1_200),
            )
        }
        val scheme = colorSchemeFromSeed(ComposeColor(seed), dark = true)
        return Palette(
            scheme.primaryContainer.toArgb(),
            scheme.primary.toArgb(),
            scheme.onPrimaryContainer.toArgb(),
            scheme.primary.toArgb(),
        )
    }

    /** White on the heat colours, theme colours otherwise. */
    private fun applyTextColors() {
        val normal = heat == IslandHeat.NORMAL
        val colors = themeColors()
        val text = if (normal) colors.text else Color.WHITE
        tempTv?.setTextColor(text)
        ramTv?.setTextColor(text)
        dotTv?.setTextColor(if (normal) colors.dot else Color.WHITE)
    }

    private fun pillBackground(): GradientDrawable {
        val alpha = (prefs.overlayOpacity * 255).toInt().coerceIn(160, 255)
        val (fill, edge) = when (heat) {
            IslandHeat.NORMAL -> themeColors().let { it.fill to it.edge }
            IslandHeat.WARM -> 0x7A4F00 to 0xFFB300
            IslandHeat.HOT -> 0x8C1D18 to 0xFF6D60
        }
        fun withAlpha(rgb: Int) = (rgb and 0xFFFFFF) or (alpha shl 24)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(prefs.overlayHeightDp.toFloat()) / 2f
            setColor(withAlpha(fill))
            setStroke(dp(1f), withAlpha(edge))
        }
    }

    private fun show(reading: Reading) {
        if (reading.heat != heat) {
            heat = reading.heat
            island?.background = pillBackground()
            applyTextColors()
        }
        tempTv?.text = reading.left
        ramTv?.text = reading.right
        tempTv?.gravity = Gravity.CENTER_VERTICAL or Gravity.END
        ramTv?.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        island?.contentDescription = "${reading.left}, ${reading.right}"
    }

    private fun readBattery(): Intent? = try {
        registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    } catch (_: Exception) {
        null
    }

    private fun readRamPercent(): Float? = try {
        val am = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        am.getMemoryInfo(memInfo)
        if (memInfo.totalMem > 0L) {
            ((memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L).toFloat() / memInfo.totalMem * 100f)
        } else null
    } catch (_: Exception) {
        null
    }

    companion object {
        /** True while the island is on screen. The saved setting can outlive a killed process. */
        @Volatile
        var running = false
            private set

        const val NOTIF_ID = 7701
        const val ACTION_STOP = "com.endroid.fern.overlay.STOP"
        const val ACTION_RELOAD = "com.endroid.fern.overlay.RELOAD"

        fun start(ctx: Context) {
            val i = Intent(ctx, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ctx.startForegroundService(i)
            } else {
                ctx.startService(i)
            }
        }

        fun stop(ctx: Context) {
            // stopService avoids spawning (and foreground-promoting) a service just to stop it
            ctx.stopService(Intent(ctx, OverlayService::class.java))
        }

        fun reload(ctx: Context) {
            if (!Prefs(ctx).overlayEnabled) return
            ctx.startService(Intent(ctx, OverlayService::class.java).setAction(ACTION_RELOAD))
        }
    }
}
