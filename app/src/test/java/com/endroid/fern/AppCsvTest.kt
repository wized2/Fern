package com.endroid.fern

import com.endroid.fern.monitor.AppEntry
import com.endroid.fern.monitor.AppMath
import org.junit.Assert.assertEquals
import org.junit.Test

/** The installed-app export must stay one row per app whatever the app calls itself. */
class AppCsvTest {
    @Test
    fun plainFieldsAreNotQuoted() {
        assertEquals("Fern", AppMath.csvField("Fern"))
        assertEquals("", AppMath.csvField(""))
    }

    @Test
    fun commasQuotesAndNewlinesAreQuoted() {
        assertEquals("\"a,b\"", AppMath.csvField("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", AppMath.csvField("say \"hi\""))
        assertEquals("\"two\nlines\"", AppMath.csvField("two\nlines"))
        assertEquals("\"cr\rhere\"", AppMath.csvField("cr\rhere"))
    }

    @Test
    fun formulaLikeNamesAreDefused() {
        assertEquals("'=1+1", AppMath.csvField("=1+1"))
        assertEquals("'@cmd", AppMath.csvField("@cmd"))
    }

    @Test
    fun emptyListIsHeaderOnly() {
        assertEquals(
            "name,package,type,enabled,version,installed_ms,updated_ms,apk_bytes\n",
            AppMath.csv(emptyList())
        )
    }

    @Test
    fun oneRowPerApp() {
        val app = AppEntry("Maps, Offline", "org.example.maps", false, true, "1.0", 1L, 2L, 3L)
        assertEquals("\"Maps, Offline\",org.example.maps,user,true,1.0,1,2,3", AppMath.csv(listOf(app)).lines()[1])
    }
}
