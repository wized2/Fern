package com.endroid.fern.ui.theme

/** Parses and prints colours like #1B7A3D. Pure Kotlin, so it runs in JVM tests. */
object HexColor {

    /** ARGB int (opaque) from "#RRGGBB", "RRGGBB", "#RGB" or "#AARRGGBB" (alpha is ignored); null when it is not a colour. */
    fun parse(text: String): Int? {
        var t = text.trim().removePrefix("#")
        if (t.isEmpty() || t.any { it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F' }) return null
        t = when (t.length) {
            3 -> t.map { "$it$it" }.joinToString("")
            6 -> t
            8 -> t.substring(2)
            else -> return null
        }
        val rgb = t.toIntOrNull(16) ?: return null
        return (0xFF shl 24) or rgb
    }

    /** "#1B7A3D" for an ARGB int; alpha is dropped. */
    fun format(argb: Int): String = "#%06X".format(argb and 0xFFFFFF)
}
