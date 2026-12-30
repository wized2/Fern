package com.endroid.fern.data

import android.content.Context

enum class ThemeMode { AUTO, LIGHT, DARK }

class Prefs(context: Context) {
    companion object {
        const val FILE = "fern"
        const val KEY_LANGUAGE = "language"
    }

    private val p = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(p.getString("theme", ThemeMode.AUTO.name)!!)
        }.getOrDefault(ThemeMode.AUTO)
        set(v) {
            p.edit().putString("theme", v.name).apply()
        }

    /** ARGB seed for Material palette generation (default Fern green). */
    var seedColorArgb: Int
        get() = p.getInt("seed_color", 0xFF1B7A3D.toInt())
        set(v) {
            p.edit().putInt("seed_color", v).apply()
        }

    var refreshMs: Int
        get() = p.getInt("refresh_ms", 1500).coerceIn(500, 10_000)
        set(v) {
            p.edit().putInt("refresh_ms", v.coerceIn(500, 10_000)).apply()
        }

    var keepScreenOn: Boolean
        get() = p.getBoolean("keep_screen_on", false)
        set(v) {
            p.edit().putBoolean("keep_screen_on", v).apply()
        }

    var haptics: Boolean
        get() = p.getBoolean("haptics", true)
        set(v) {
            p.edit().putBoolean("haptics", v).apply()
        }

    var pauseInBackground: Boolean
        get() = p.getBoolean("pause_bg", true)
        set(v) {
            p.edit().putBoolean("pause_bg", v).apply()
        }

    var advancedMode: Boolean
        get() = p.getBoolean("advanced_mode", false)
        set(v) {
            p.edit().putBoolean("advanced_mode", v).apply()
        }

    /** 0=Lite 1=Balanced 2=Full — elevated shell work intensity. */
    var elevatedProfile: Int
        get() = p.getInt("elevated_profile", 1).coerceIn(0, 2)
        set(v) {
            p.edit().putInt("elevated_profile", v.coerceIn(0, 2)).apply()
        }

    var alertRamPercent: Int
        get() = p.getInt("alert_ram", 0).coerceIn(0, 100)
        set(v) {
            p.edit().putInt("alert_ram", v.coerceIn(0, 100)).apply()
        }

    var elevatedIntervalSec: Int
        get() = p.getInt("elevated_iv_sec", 5).coerceIn(3, 20)
        set(v) {
            p.edit().putInt("elevated_iv_sec", v.coerceIn(3, 20)).apply()
        }

    var overlayEnabled: Boolean
        get() = p.getBoolean("overlay_enabled", false)
        set(v) {
            p.edit().putBoolean("overlay_enabled", v).apply()
        }

    var overlayWidthDp: Int
        get() = p.getInt("overlay_w_dp", 168).coerceIn(120, 320)
        set(v) {
            p.edit().putInt("overlay_w_dp", v.coerceIn(120, 320)).apply()
        }

    var overlayHeightDp: Int
        get() = p.getInt("overlay_h_dp", 34).coerceIn(28, 56)
        set(v) {
            p.edit().putInt("overlay_h_dp", v.coerceIn(28, 56)).apply()
        }

    var overlayOpacity: Float
        get() = p.getFloat("overlay_opacity", 0.92f).coerceIn(0.35f, 1f)
        set(v) {
            p.edit().putFloat("overlay_opacity", v.coerceIn(0.35f, 1f)).apply()
        }

    /** Horizontal position 0–100 (% of screen width; 50 = center). */
    var overlayXPercent: Int
        get() = p.getInt("overlay_x_pct", 50).coerceIn(0, 100)
        set(v) {
            p.edit().putInt("overlay_x_pct", v.coerceIn(0, 100)).apply()
        }

    /** Vertical offset from top of screen in dp (0–120). */
    var overlayYDp: Int
        get() = p.getInt("overlay_y_dp", 6).coerceIn(0, 120)
        set(v) {
            p.edit().putInt("overlay_y_dp", v.coerceIn(0, 120)).apply()
        }

    /** Follow the camera cutout. On by default unless the user had already moved the island. */
    var overlayAutoPosition: Boolean
        get() = p.getBoolean("overlay_auto_position", overlayXPercent == 50 && overlayYDp == 6)
        set(v) {
            p.edit().putBoolean("overlay_auto_position", v).apply()
        }

    /** Extra space between temp and RAM (dp), 0–48. */
    var overlayGapDp: Int
        get() = p.getInt("overlay_gap_dp", 12).coerceIn(0, 48)
        set(v) {
            p.edit().putInt("overlay_gap_dp", v.coerceIn(0, 48)).apply()
        }

    /** Names of [com.endroid.fern.monitor.IslandMetric] shown on each side of the island. */
    var overlayLeft: String
        get() = p.getString("overlay_left", "TEMP")!!
        set(v) {
            p.edit().putString("overlay_left", v).apply()
        }

    var overlayRight: String
        get() = p.getString("overlay_right", "RAM")!!
        set(v) {
            p.edit().putString("overlay_right", v).apply()
        }

    /** When true: "Temp 37° · RAM 81%" instead of "37° · 81%". */
    var overlayShowLabels: Boolean
        get() = p.getBoolean("overlay_labels", false)
        set(v) {
            p.edit().putBoolean("overlay_labels", v).apply()
        }

    var overlayShowGpu: Boolean
        get() = p.getBoolean("overlay_show_gpu", true)
        set(v) {
            p.edit().putBoolean("overlay_show_gpu", v).apply()
        }

    var overlayShowRam: Boolean
        get() = p.getBoolean("overlay_show_ram", true)
        set(v) {
            p.edit().putBoolean("overlay_show_ram", v).apply()
        }

    var overlayShowCpu: Boolean
        get() = p.getBoolean("overlay_show_cpu", true)
        set(v) {
            p.edit().putBoolean("overlay_show_cpu", v).apply()
        }

    /** 0 = off. Alert when CPU is at/above this %. */
    var alertCpuPercent: Int
        get() = p.getInt("alert_cpu", 0).coerceIn(0, 100)
        set(v) {
            p.edit().putInt("alert_cpu", v.coerceIn(0, 100)).apply()
        }

    /** Pure black surfaces in dark theme (OLED). */
    var amoledDark: Boolean
        get() = p.getBoolean("amoled_dark", false)
        set(v) {
            p.edit().putBoolean("amoled_dark", v).apply()
        }

    /** Tighter spacing on Home metric cards. */
    var compactUi: Boolean
        get() = p.getBoolean("compact_ui", false)
        set(v) {
            p.edit().putBoolean("compact_ui", v).apply()
        }

    /** Accent chart glow on timeline. */
    var chartGlow: Boolean
        get() = p.getBoolean("chart_glow", true)
        set(v) {
            p.edit().putBoolean("chart_glow", v).apply()
        }


    /** 0 = off. Alert when battery temp ≥ this °C. */
    var alertTempC: Int
        get() = p.getInt("alert_temp", 0).coerceIn(0, 60)
        set(v) {
            p.edit().putInt("alert_temp", v.coerceIn(0, 60)).apply()
        }

    var showTrends: Boolean
        get() = p.getBoolean("show_trends", true)
        set(v) {
            p.edit().putBoolean("show_trends", v).apply()
        }

    var compactHome: Boolean
        get() = p.getBoolean("compact_home", false)
        set(v) {
            p.edit().putBoolean("compact_home", v).apply()
        }

    /** Show session peaks/averages strip on Home. */
    var showSessionStats: Boolean
        get() = p.getBoolean("show_session_stats", true)
        set(v) {
            p.edit().putBoolean("show_session_stats", v).apply()
        }

    /** Smoother chart animation / denser samples retained. */
    var richCharts: Boolean
        get() = p.getBoolean("rich_charts", true)
        set(v) {
            p.edit().putBoolean("rich_charts", v).apply()
        }

    /** Show temperatures in Fahrenheit instead of Celsius. Alert thresholds stay in Celsius. */
    var tempFahrenheit: Boolean
        get() = p.getBoolean("temp_fahrenheit", false)
        set(v) {
            p.edit().putBoolean("temp_fahrenheit", v).apply()
        }

    /** 0 = off. Alert when the unplugged battery is at/below this %. */
    var alertBatteryLow: Int
        get() = p.getInt("alert_battery_low", 0).coerceIn(0, 50)
        set(v) {
            p.edit().putInt("alert_battery_low", v.coerceIn(0, 50)).apply()
        }

    /** 0 = off. While charging, remind me to unplug at/above this %. */
    var alertChargeLimit: Int
        get() = p.getInt("alert_charge_limit", 0).coerceIn(0, 100)
        set(v) {
            p.edit().putInt("alert_charge_limit", v.coerceIn(0, 100)).apply()
        }

    /** Post real notifications for alerts (otherwise they are only logged and toasted). */
    var notifyAlerts: Boolean
        get() = p.getBoolean("notify_alerts", true)
        set(v) {
            p.edit().putBoolean("notify_alerts", v).apply()
        }

    /** Record battery/RAM/temperature every ~15 min in the background for the Trends screen. */
    var backgroundHistory: Boolean
        get() = p.getBoolean("background_history", true)
        set(v) {
            p.edit().putBoolean("background_history", v).apply()
        }

    var lastTrendAt: Long
        get() = p.getLong("last_trend_at", 0L)
        set(v) {
            p.edit().putLong("last_trend_at", v).apply()
        }

    fun lastAlertAt(kind: String): Long = p.getLong("alert_at_$kind", 0L)

    fun setLastAlertAt(kind: String, t: Long) {
        p.edit().putLong("alert_at_$kind", t).apply()
    }
}
