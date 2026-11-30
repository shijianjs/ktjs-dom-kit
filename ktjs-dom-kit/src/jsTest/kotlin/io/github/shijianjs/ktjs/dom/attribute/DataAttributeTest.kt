package io.github.shijianjs.ktjs.dom.attribute

import io.github.shijianjs.ktjs.dom.element.createElement
import kotlinx.coroutines.await
import kotlinx.coroutines.test.runTest
import kotlin.js.Promise
import kotlinx.coroutines.test.TestScope
import web.dom.document
import web.html.HtmlTagName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.js.unsafeCast

/**
 * `data-*` through `dataset`: the dashed name is the storage detail, and both spellings address the
 * same key.
 */
class DataAttributeTest {

    /** As in the other coroutine test cases: 
unTest hands back coroutines-test's Promise type. */
    private fun running(block: suspend TestScope.() -> Unit): Promise<Unit> =
        runTest(testBody = block).unsafeCast<Promise<Unit>>()


    @Test
    fun dashedNameLandsInTheCamelCaseKey() {
        val element = HtmlTagName.div.createElement()
        val width = element.dataIntAttribute("pswp-width")

        width.value = 1200

        assertEquals("1200", element.getAttribute("data-pswp-width"))
        assertEquals("1200", element.dataset["pswpWidth"])
        assertEquals(1200, width.value)
    }

    @Test
    fun bareSuffixAndDashedNameAreTheSameAttribute() {
        val element = HtmlTagName.div.createElement()
        element.dataAttribute("pswp-height").value = "640"

        assertEquals("640", element.dataAttribute("data-pswp-height").value)
        assertTrue(element.hasAttribute("data-pswp-height"))
    }

    @Test
    fun clearingRemovesTheKey() {
        val element = HtmlTagName.div.createElement()
        val role = element.dataAttribute("theme-action")
        role.value = "toggle"

        assertEquals("toggle", role.raw)
        assertTrue(role.present)

        role.clear()

        assertNull(role.raw)
        assertFalse(role.present)
        assertNull(element.getAttribute("data-theme-action"))
    }

    @Test
    fun booleanIsPresence() {
        val element = HtmlTagName.div.createElement()
        val active = element.dataBooleanAttribute("active")

        assertFalse(active.value)
        active.value = true
        assertEquals("", element.getAttribute("data-active"))
        assertTrue(active.value)
        active.value = false
        assertFalse(element.hasAttribute("data-active"))
    }

    /** A reader that looks at the value keeps both states spelled out, `false` included. */
    @Test
    fun booleanTextKeepsFalseAsText() {
        val element = HtmlTagName.div.createElement()
        val active = element.dataBooleanTextAttribute("active")

        active.value = true
        assertEquals("true", element.getAttribute("data-active"))
        assertTrue(active.value)

        active.value = false
        assertEquals("false", element.getAttribute("data-active"))
        assertFalse(active.value)
        assertEquals("false", element.dataset["active"])
    }

    /**
     * A mutation observer reports on a microtask, so this case is a coroutine that waits for real
     * event-loop turns. Both spellings of the attribute feed the same watch: `dataset` is a live view.
     */
    @Test
    fun observeSeesWritesThroughTheDatasetAndThroughPlainAttribute(): Promise<Unit> = running {
        val element = HtmlTagName.div.createElement()
        document.body.appendChild(element)
        try {
            val changes = mutableListOf<Int>()
            val watch = element.dataIntAttribute("index").observe { changes += it }
            try {
                element.dataset["index"] = "2"
                nextTask()
                element.setAttribute("data-index", "3")
                nextTask()
                // Assert before disconnecting: `disconnect` drops the records still queued for delivery.
                assertEquals(listOf(2, 3), changes)
            } finally {
                watch.disconnect()
            }
        } finally {
            element.remove()
        }
    }

    /** One real event-loop turn; the mutation records flush on the microtask checkpoint before it. */
    private suspend fun nextTask() {
        // `setTimeout` is the only way to get a macrotask, and it is not part of kotlin-browser's
        // `web.*` surface (the `kotlinx.browser` copy is a separate type system, which detekt
        // forbids here). The one call that needs it stays untyped, the rest of the test does not.
        Promise<Unit> { resolve, _ -> js("setTimeout(resolve, 0)") }.await()
    }
}
