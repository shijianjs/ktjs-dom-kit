package io.github.shijianjs.ktjs.dom.css

import io.github.shijianjs.ktjs.dom.element.inlineStyle
import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.webcomponent.attachShadowRoot
import io.github.shijianjs.ktjs.dom.webcomponent.attachStyledShadow
import js.array.toList
import js.reflect.unsafeCast
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.js.Promise
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import web.components.ShadowRoot
import web.cssom.ClassName
import web.cssom.Color
import web.cssom.CSSStyleSheet
import web.cssom.CustomPropertyName
import web.cssom.getComputedStyle
import web.dom.document
import web.events.Event
import web.events.EventHandler
import web.events.LOAD
import web.events.addEventListener
import web.html.HTMLElement
import web.html.HTMLLinkElement
import web.html.HtmlTagName
import web.cssom.`var`

/**
 * Linking and adopting sheets into a shadow tree, against a real browser.
 *
 * The cases pin down the two facts this module's design rests on: a token defined on `:root` still
 * resolves inside a shadow tree (custom properties inherit across the boundary, so nothing has to be
 * copied or re-pointed at `:host`), and a `<link>` inside a shadow root styles that tree on its own
 * — the browser resolves the file's `url(…)` against the link, which is why copying rule text
 * (and rewriting its URLs by hand) is not the default path.
 *
 * Every case cleans up after itself: the page is shared by the whole suite, so a leaked `<style>` on
 * `:root` would quietly change what other tests compute.
 */
class ShadowSheetsTest {

    private val created = mutableListOf<HTMLElement>()

    @AfterTest
    fun removeWhatThisCaseCreated() {
        created.forEach { it.remove() }
        created.clear()
    }

    /* ---- tokens: the document defines, the shadow tree reads ---- */

    @Test
    fun aTokenOnTheDocumentRootReachesTheShadowTree() {
        document.head.appendChild(
            HtmlTagName.style { textContent = ":root{--ktjs-shadow-token:rgb(1,2,3)}" }.also(created::add),
        )
        val shadow = newHost().attachShadowRoot()

        val probe = HtmlTagName.div { inlineStyle.color = `var`(CustomPropertyName<Color>("--ktjs-shadow-token")) }
        shadow.append(probe)

        assertEquals("rgb(1, 2, 3)", getComputedStyle(probe).color.toString())
    }

    @Test
    fun anAdoptedSheetCanDefineItsOwnTokensOnTheHost() {
        val shadow = newHost().attachStyledShadow(constructed(":host{--ktjs-host-token:rgb(4,5,6)}"))

        val probe = HtmlTagName.div { inlineStyle.color = `var`(CustomPropertyName<Color>("--ktjs-host-token")) }
        shadow.append(probe)

        assertEquals("rgb(4, 5, 6)", getComputedStyle(probe).color.toString())
    }

    /* ---- links: a file keeps its own base URL ---- */

    @Test
    fun aLinkedSheetStylesTheShadowTreeWithoutBeingCopied(): Promise<Unit> = running {
        val shadow = newHost().attachShadowRoot()
        val probe = HtmlTagName.div { classList.add(ClassName(PROBE_CLASS)) }
        shadow.append(probe)

        shadow.linkSheets(PROBE_SHEET).single().awaitLoad()

        assertEquals("rgb(0, 128, 0)", getComputedStyle(probe).color.toString())
        assertEquals(1, shadow.styleSheets.length, "the shadow tree did not keep the linked sheet")
    }

    @Test
    fun aLinkedSheetIsScopedToItsOwnTree(): Promise<Unit> = running {
        val first = newHost().attachShadowRoot()
        val second = newHost().attachShadowRoot()
        val left = HtmlTagName.div { classList.add(ClassName(PROBE_CLASS)) }
        // The second tree's probe keeps a colour of its own, so "not styled" is distinguishable from
        // "the default colour happens to match".
        val right = HtmlTagName.div {
            classList.add(ClassName(PROBE_CLASS))
            inlineStyle.color = Color("rgb(9, 9, 9)")
        }
        first.append(left)
        second.append(right)

        first.linkSheets(PROBE_SHEET).single().awaitLoad()

        assertEquals("rgb(0, 128, 0)", getComputedStyle(left).color.toString())
        assertEquals("rgb(9, 9, 9)", getComputedStyle(right).color.toString(), "the sheet leaked")
    }

    /* ---- adopting: append, never replace ---- */

    @Test
    fun adoptingAppendsToTheSheetsTheRootAlreadyHas() {
        val own = constructed(":host{color:rgb(7,8,9)}")
        val later = constructed(":host{background-color:rgb(10,11,12)}")
        val shadow = newHost().attachStyledShadow(own)

        shadow.adoptSheets(later)

        assertEquals(listOf(own, later), shadow.adoptedStyleSheets.toList())
    }

    @Test
    fun adoptingNothingChangesNothing() {
        val own = constructed(":host{color:rgb(7,8,9)}")
        val shadow = newHost().attachStyledShadow(own)

        shadow.adoptSheets()

        assertEquals(listOf(own), shadow.adoptedStyleSheets.toList())
    }

    /* ---- the document layer: install, find, re-host ---- */

    @Test
    fun installingTheSameHrefTwiceLinksItOnce(): Promise<Unit> = running {
        val first = document.installSheets(PROBE_SHEET)
        val second = document.installSheets(PROBE_SHEET)

        assertEquals(1, first.size)
        assertTrue(second.isEmpty(), "a second install re-linked what the page already had")
        first.single().also(created::add).awaitLoad()
    }

    @Test
    fun theHrefOfALinkedSheetIsFoundByFragment(): Promise<Unit> = running {
        val link = document.installSheets(PROBE_SHEET).single().also(created::add)
        link.awaitLoad()

        assertEquals(link.href, document.stylesheetHref(PROBE_FRAGMENT))
        assertNull(document.stylesheetHref("ktjs-no-such-stylesheet"))
    }

    @Test
    fun rehostingLinksTheDocumentSheetIntoTheShadowTree(): Promise<Unit> = running {
        val link = document.installSheets(PROBE_SHEET).single().also(created::add)
        link.awaitLoad()
        val shadow = newHost().attachShadowRoot()
        val probe = HtmlTagName.div { classList.add(ClassName(PROBE_CLASS)) }
        shadow.append(probe)

        val rehosted = shadow.rehostLinkedSheet(PROBE_FRAGMENT)

        assertEquals(link.href, rehosted?.href)
        assertEquals("rgb(0, 128, 0)", getComputedStyle(probe).color.toString())
        assertEquals(1L, shadow.styleSheets.length.toLong(), "the sheet was linked twice")

        // Second call: same element, no second link.
        assertEquals(rehosted, shadow.rehostLinkedSheet(PROBE_FRAGMENT))
        assertEquals(1L, shadow.styleSheets.length.toLong())
    }

    @Test
    fun rehostingNothingReportsNothing() {
        val shadow = newHost().attachShadowRoot()

        assertNull(shadow.rehostLinkedSheet("ktjs-no-such-stylesheet"))
        assertEquals(0, shadow.styleSheets.length)
    }

    /* ---- helpers ---- */

    private fun newHost(): HTMLElement = HtmlTagName.div().also {
        document.body.appendChild(it)
        created += it
    }

    private fun constructed(text: String): CSSStyleSheet = CSSStyleSheet().apply { replaceSync(text) }

    /** Resolves once the browser reports the link settled; a sheet already parsed returns at once. */
    private suspend fun HTMLLinkElement.awaitLoad() {
        if (sheet != null) return
        suspendCoroutine { continuation ->
            addEventListener(Event.LOAD, EventHandler { continuation.resume(Unit) })
        }
    }

    /** A `runTest` body handed to the test DSL as the promise it awaits, as `LoadjsTest` does. */
    private fun running(block: suspend TestScope.() -> Unit): Promise<Unit> =
        runTest(testBody = block).unsafeCast<Promise<Unit>>()

    private companion object {
        const val PROBE_CLASS = "ktjs-shadow-probe"

        /** A stylesheet with no base URL of its own: everything in it is already absolute. */
        const val PROBE_FRAGMENT = "ktjs-shadow-probe-sheet"

        const val PROBE_SHEET = "data:text/css,.$PROBE_CLASS{color:rgb(0,128,0)}/*$PROBE_FRAGMENT*/"
    }
}
