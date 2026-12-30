package com.endroid.fern

import com.endroid.fern.data.AppLanguages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguagesTest {
    @Test fun emptyOrMissingMeansSystem() {
        assertEquals(AppLanguages.SYSTEM, AppLanguages.normalize(null))
        assertEquals(AppLanguages.SYSTEM, AppLanguages.normalize(""))
        assertEquals(AppLanguages.SYSTEM, AppLanguages.normalize("   "))
    }

    @Test fun shippedLanguagesMapToThemselves() {
        for (language in AppLanguages.supported) {
            assertEquals(language.tag, AppLanguages.normalize(language.tag))
        }
    }

    @Test fun regionsAndCaseAreIgnoredWhenWeShipOnlyTheLanguage() {
        assertEquals("tr", AppLanguages.normalize("tr-TR"))
        assertEquals("ar", AppLanguages.normalize("ar-EG"))
        assertEquals("en", AppLanguages.normalize("EN-us"))
        assertEquals("es", AppLanguages.normalize("es-MX"))
        assertEquals("id", AppLanguages.normalize("id-ID"))
        assertEquals("id", AppLanguages.normalize("in"))
        assertEquals("id", AppLanguages.normalize("in-ID"))
        assertEquals("id", AppLanguages.normalize("IN-id"))
    }

    @Test fun portugueseOnlyMatchesTheBrazilianTranslation() {
        assertEquals("pt-BR", AppLanguages.normalize("pt"))
        assertEquals("pt-BR", AppLanguages.normalize("pt-BR"))
        assertEquals(AppLanguages.SYSTEM, AppLanguages.normalize("pt-PT"))
    }

    @Test fun languagesWeDoNotShipFallBackToSystem() {
        assertEquals(AppLanguages.SYSTEM, AppLanguages.normalize("ja"))
        assertEquals(AppLanguages.SYSTEM, AppLanguages.normalize("zh-Hans-CN"))
    }

    @Test fun everyLanguageHasAUniqueTagAndAName() {
        val tags = AppLanguages.supported.map { it.tag }
        assertEquals(tags.size, tags.toSet().size)
        assertTrue(AppLanguages.supported.all { it.nativeName.isNotBlank() })
    }
}
