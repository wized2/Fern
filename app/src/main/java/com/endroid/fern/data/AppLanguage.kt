package com.endroid.fern.data

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** One language Fern ships. [tag] is a BCP 47 tag, [nativeName] is how that language writes its own name. */
data class AppLanguage(val tag: String, val nativeName: String)

/**
 * The app language: follow the system, or one of the languages Fern ships.
 *
 * Android 13 and later keep the choice in the system (so Settings > Apps > Fern > Language and this
 * setting always agree). Android 8 to 12 keep it in Fern's own preferences and apply it to the
 * activity's resources.
 */
object AppLanguages {
    /** The empty tag means "follow the system language". */
    const val SYSTEM = ""

    /** Keep in step with `values-*` folders, `resourceConfigurations` and `res/xml/locales_config.xml`. */
    val supported = listOf(
        AppLanguage("en", "English"),
        AppLanguage("es", "Español"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("fr", "Français"),
        AppLanguage("pt-BR", "Português (Brasil)"),
        AppLanguage("ar", "العربية"),
        AppLanguage("tr", "Türkçe"),
        AppLanguage("id", "Bahasa Indonesia"),
    )

    /** Maps any tag Android reports to one of ours, or [SYSTEM] when Fern has no such translation. */
    fun normalize(tag: String?): String {
        if (tag.isNullOrBlank()) return SYSTEM
        val wanted = Locale.forLanguageTag(tag)
        val wantedLang = canonicalLanguage(wanted)
        return supported.firstOrNull { s ->
            val have = Locale.forLanguageTag(s.tag)
            canonicalLanguage(have) == wantedLang &&
                (have.country.isEmpty() || wanted.country.isEmpty() || have.country == wanted.country)
        }?.tag ?: SYSTEM
    }

    /** Android 8–14 reports Indonesian as `"in"`, while Android 15+ reports `"id"`. */
    private fun canonicalLanguage(locale: Locale): String =
        if (locale.language == "in") "id" else locale.language

    /** The language the user picked, or [SYSTEM]. */
    fun current(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) {
            val list = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (list.isEmpty) SYSTEM else normalize(list[0].toLanguageTag())
        } else {
            normalize(stored(context))
        }

    /** Applies [tag]. Android 13+ recreates the activity itself; older versions need [Activity.recreate]. */
    fun apply(activity: Activity, tag: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag == SYSTEM) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            activity.getSharedPreferences(Prefs.FILE, Context.MODE_PRIVATE)
                .edit().putString(Prefs.KEY_LANGUAGE, tag).apply()
            activity.recreate()
        }
    }

    /** Android 12 and older: wrap an activity's base context so its resources use the chosen language. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = normalize(stored(base))
        if (tag == SYSTEM) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }

    private fun stored(context: Context): String? =
        context.getSharedPreferences(Prefs.FILE, Context.MODE_PRIVATE).getString(Prefs.KEY_LANGUAGE, SYSTEM)
}
