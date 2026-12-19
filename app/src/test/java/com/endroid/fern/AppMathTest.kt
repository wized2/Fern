package com.endroid.fern

import com.endroid.fern.monitor.AppEntry
import com.endroid.fern.monitor.AppFilter
import com.endroid.fern.monitor.AppMath
import com.endroid.fern.monitor.AppSort
import org.junit.Assert.assertEquals
import org.junit.Test

class AppMathTest {
    private fun app(label: String, pkg: String, system: Boolean = false, enabled: Boolean = true, size: Long = 0, inst: Long = 0, upd: Long = 0) =
        AppEntry(label, pkg, system, enabled, "1.0", inst, upd, size)

    private val apps = listOf(
        app("Zeta", "com.z", size = 5, inst = 3, upd = 9),
        app("alpha", "com.a", size = 50, inst = 1, upd = 2),
        app("Settings", "com.android.settings", system = true, size = 500),
        app("Old", "com.old", enabled = false, size = 1),
    )

    @Test fun filters() {
        assertEquals(listOf("alpha", "Old", "Zeta"), AppMath.filterSort(apps, AppFilter.User, AppSort.Name, "").map { it.label })
        assertEquals(listOf("Settings"), AppMath.filterSort(apps, AppFilter.System, AppSort.Name, "").map { it.label })
        assertEquals(listOf("Old"), AppMath.filterSort(apps, AppFilter.Disabled, AppSort.Name, "").map { it.label })
        assertEquals(4, AppMath.filterSort(apps, AppFilter.All, AppSort.Name, "").size)
    }

    @Test fun searchMatchesNameAndPackage() {
        assertEquals(listOf("Settings"), AppMath.filterSort(apps, AppFilter.All, AppSort.Name, "ANDROID").map { it.label })
        assertEquals(listOf("alpha"), AppMath.filterSort(apps, AppFilter.All, AppSort.Name, " alp ").map { it.label })
    }

    @Test fun sorts() {
        assertEquals("Settings", AppMath.filterSort(apps, AppFilter.All, AppSort.Size, "").first().label)
        assertEquals("Zeta", AppMath.filterSort(apps, AppFilter.All, AppSort.Installed, "").first().label)
        assertEquals("Zeta", AppMath.filterSort(apps, AppFilter.All, AppSort.Updated, "").first().label)
    }

    @Test fun installers() {
        assertEquals("Google Play", AppMath.installerLabel("com.android.vending"))
        assertEquals("Unknown", AppMath.installerLabel(null))
        assertEquals("com.x.store", AppMath.installerLabel("com.x.store"))
    }

    @Test fun permissionsAndSizes() {
        assertEquals("CAMERA", AppMath.permissionShort("android.permission.CAMERA"))
        assertEquals("999 B", AppMath.formatSize(999))
        assertEquals("1.5 MB", AppMath.formatSize(1_500_000))
        assertEquals("2.00 GB", AppMath.formatSize(2_000_000_000))
        assertEquals("4 apps, 3 user and 1 system", AppMath.summary(apps))
    }

    @Test fun emptyInputHasNoApps() {
        assertEquals(emptyList<AppEntry>(), AppMath.filterSort(emptyList(), AppFilter.All, AppSort.Name, ""))
        assertEquals("0 apps, 0 user and 0 system", AppMath.summary(emptyList()))
    }

    @Test fun duplicateLabelsKeepBothPackagesInInputOrder() {
        val first = app("Notes", "com.z.notes")
        val second = app("Notes", "com.a.notes")
        val other = app("Calendar", "com.calendar")
        val result = AppMath.filterSort(listOf(first, other, second), AppFilter.All, AppSort.Name, "")
        assertEquals(listOf(other, first, second), result)
    }

    @Test fun searchTreatsSymbolsLiterallyAndIgnoresCase() {
        val plus = app("Reader+", "com.example.reader_pro")
        val plain = app("Reader", "com.example.readerxpro")
        val readers = listOf(plain, plus)
        assertEquals(listOf(plus), AppMath.filterSort(readers, AppFilter.All, AppSort.Name, " READER+ "))
        assertEquals(listOf(plus), AppMath.filterSort(readers, AppFilter.All, AppSort.Name, ".READER_PRO"))
    }

    @Test fun numericSortsPreserveInputOrderForTies() {
        val first = app("Zeta", "com.z", size = 10, inst = 2, upd = 3)
        val second = app("Alpha", "com.a", size = 10, inst = 2, upd = 3)
        val smaller = app("Beta", "com.b", size = 5, inst = 1, upd = 1)
        for (sort in listOf(AppSort.Size, AppSort.Installed, AppSort.Updated)) {
            val result = AppMath.filterSort(listOf(first, smaller, second), AppFilter.All, sort, "")
            assertEquals(sort.name, listOf(first, second, smaller), result)
        }
    }

    @Test fun sizesSwitchAtDecimalBoundaries() {
        assertEquals("0 B", AppMath.formatSize(0))
        assertEquals("1 KB", AppMath.formatSize(1_000))
        assertEquals("999 KB", AppMath.formatSize(999_000))
        assertEquals("1.0 MB", AppMath.formatSize(1_000_000))
        assertEquals("999.9 MB", AppMath.formatSize(999_900_000))
        assertEquals("1.00 GB", AppMath.formatSize(1_000_000_000))
    }
}
