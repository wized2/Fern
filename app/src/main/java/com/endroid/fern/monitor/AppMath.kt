package com.endroid.fern.monitor

/** One installed app, reduced to plain values so the list logic runs in JVM tests. */
data class AppEntry(
    val label: String,
    val pkg: String,
    val system: Boolean,
    val enabled: Boolean,
    val versionName: String,
    val installTime: Long,
    val updateTime: Long,
    val sizeBytes: Long,
)

enum class AppFilter(val title: String) { User("User"), System("System"), All("All"), Disabled("Disabled") }
enum class AppSort(val title: String) { Name("Name"), Size("Size"), Installed("Installed"), Updated("Updated") }

object AppMath {

    fun filterSort(apps: List<AppEntry>, filter: AppFilter, sort: AppSort, query: String): List<AppEntry> {
        val q = query.trim().lowercase()
        val kept = apps.filter {
            when (filter) {
                AppFilter.User -> !it.system
                AppFilter.System -> it.system
                AppFilter.All -> true
                AppFilter.Disabled -> !it.enabled
            } && (q.isEmpty() || it.label.lowercase().contains(q) || it.pkg.lowercase().contains(q))
        }
        return when (sort) {
            AppSort.Name -> kept.sortedBy { it.label.lowercase() }
            AppSort.Size -> kept.sortedByDescending { it.sizeBytes }
            AppSort.Installed -> kept.sortedByDescending { it.installTime }
            AppSort.Updated -> kept.sortedByDescending { it.updateTime }
        }
    }

    fun installerLabel(pkg: String?): String = when (pkg) {
        null, "" -> "Unknown"
        "com.android.vending" -> "Google Play"
        "org.fdroid.fdroid" -> "F-Droid"
        "com.looker.droidify", "com.machiav3lli.fdroid" -> "Droid-ify / Neo Store"
        "com.sec.android.app.samsungapps" -> "Galaxy Store"
        "com.amazon.venezia" -> "Amazon Appstore"
        "com.android.packageinstaller", "com.google.android.packageinstaller" -> "Package installer (sideloaded)"
        else -> pkg
    }

    fun permissionShort(p: String): String =
        p.removePrefix("android.permission.").removePrefix("com.android.").removePrefix("com.google.android.")

    /** Decimal units, like the rest of Fern. */
    fun formatSize(bytes: Long): String = when {
        bytes < 1_000L -> "$bytes B"
        bytes < 1_000_000L -> "%.0f KB".format(java.util.Locale.US, bytes / 1_000.0)
        bytes < 1_000_000_000L -> "%.1f MB".format(java.util.Locale.US, bytes / 1_000_000.0)
        else -> "%.2f GB".format(java.util.Locale.US, bytes / 1_000_000_000.0)
    }

    fun summary(apps: List<AppEntry>): String {
        val user = apps.count { !it.system }
        return "${apps.size} apps, $user user and ${apps.size - user} system"
    }
}
