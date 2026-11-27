package io.github.shijianjs.ktjs.dom.i18n

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import web.dom.document
import web.html.HtmlTagName
import web.storage.localStorage

/**
 * [LanguageState] is the site's one switch: it owns the active language, and setting it is enough —
 * the nodes that carry copy are rewritten by the walk it triggers, before any listener runs.
 *
 * The point is the shape, not the plumbing: no component is visited by name, and the frame's own
 * listeners still see the new language last, so a listener that reads a bound node reads new copy.
 */
class LanguageStateTest {

    private class Copy(val greeting: String)

    private val copy: Translations<Copy> = texts(
        Langs.EN to Copy("Hello"),
        Langs.ZH_HANS to Copy("你好"),
    )

    /** The language is page-wide, so it outlives this class: hand the next test a known one. */
    @AfterTest
    fun backToEnglish() {
        I18nBinder.applyTranslation(Langs.EN)
    }

    @Test
    fun `set rewrites every bound node, then tells the listeners`() {
        val state = LanguageState(listOf(Langs.EN, Langs.ZH_HANS), storageKey = "ktjs-test-lang-switch", initial = Langs.EN)
        state.init()

        val i18nBinder: I18nBinder<Copy> = I18nBinder(copy)
        val paragraph = HtmlTagName.p { i18nBinder { textContent = it.greeting } }
        assertEquals("Hello", paragraph.textContent, "the stored language was applied before the node was built")

        var seenByListener: String? = null
        state.onChange { seenByListener = paragraph.textContent }

        state.set(Langs.ZH_HANS)

        assertEquals("你好", paragraph.textContent, "the walk is the registry's, not a per-component call")
        assertEquals("你好", seenByListener, "the listener runs after the copy is in place, not before")
        assertEquals("zh-Hans", document.documentElement.lang, "`<html lang>` follows the state")
        assertEquals("zh-Hans", localStorage.getItem("ktjs-test-lang-switch"), "the choice survives a reload")
        localStorage.removeItem("ktjs-test-lang-switch")
    }

    @Test
    fun `init applies the language a previous visit stored`() {
        localStorage.setItem("ktjs-test-lang-stored", "zh-Hans")
        val state = LanguageState(listOf(Langs.EN, Langs.ZH_HANS), storageKey = "ktjs-test-lang-stored", initial = Langs.EN)
        state.init()
        val i18nBinder: I18nBinder<Copy> = I18nBinder(copy)

        val paragraph = HtmlTagName.p { i18nBinder { textContent = it.greeting } }

        assertEquals(Langs.ZH_HANS, state.current)
        assertEquals("你好", paragraph.textContent, "a page built on a Chinese visit never flashes English copy")
        localStorage.removeItem("ktjs-test-lang-stored")
    }
}
