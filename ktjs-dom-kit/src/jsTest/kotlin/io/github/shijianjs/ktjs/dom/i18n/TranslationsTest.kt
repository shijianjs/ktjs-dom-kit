package io.github.shijianjs.ktjs.dom.i18n

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The translation model: a language is its tag, and a table resolves per language with a first-entry
 * fallback. These are the guarantees a site relies on when it registers a language of its own.
 */
class TranslationsTest {
    private class Copy(override val i18nLang: Lang, val title: String) : Localized

    @Test
    fun `a language is its tag`() {
        val japanese: Lang = Lang("ja")
        assertEquals("ja", japanese.code)
        assertEquals(Lang("en"), Langs.EN)
    }

    @Test
    fun `a registered language resolves its own copy`() {
        val texts: Translations<Copy> = Translations(
            Copy(Langs.EN, "Overview"),
            Copy(Lang("ja"), "概要"),
        )
        assertEquals("概要", texts[Lang("ja")].title)
    }

    @Test
    fun `an unregistered language falls back to the first declaration`() {
        val texts: Translations<Copy> = Translations(
            Copy(Langs.EN, "Overview"),
            Copy(Langs.ZH_HANS, "概览"),
        )
        assertEquals("Overview", texts[Lang("de")].title)
        assertEquals(listOf(Langs.EN, Langs.ZH_HANS), texts.languages)
    }

    /** The language is declared by the copy, so one language twice is a construction error. */
    @Test
    fun `a table refuses two copies of one language`() {
        val error = assertFailsWith<IllegalArgumentException> {
            Translations(Copy(Langs.EN, "Overview"), Copy(Langs.EN, "Overview again"))
        }
        assertEquals("Translations(...) holds two copies of the same language", error.message)
    }
}
