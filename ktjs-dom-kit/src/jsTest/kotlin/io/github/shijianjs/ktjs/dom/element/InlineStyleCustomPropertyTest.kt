package io.github.shijianjs.ktjs.dom.element

import web.cssom.CustomPropertyName
import web.cssom.Length
import web.cssom.getComputedStyle
import web.cssom.px
import web.dom.document
import web.html.HtmlTagName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val PROBE: CustomPropertyName<Length> = CustomPropertyName("--probe-length")

/**
 * `web.cssom.CustomProperties` gives a custom property a typed `get`/`set` pair, and both
 * operations compile to an index access on the `CSSStyleDeclaration`. Chromium's
 * `CSSStyleDeclaration` only performs index access for its *supported* property names, and `--*`
 * is not one of them: the write is a silent no-op and the read is `undefined`.
 *
 * So the typed pair exists, but it does not reach the declaration. `style.setProperty("--name",
 * value)` is the only call that does, and it takes two strings — see the exception noted in the
 * `AGENTS.md` section on inline styles. These tests pin the actual behaviour down instead of
 * leaving the next reader to rediscover it.
 */
class InlineStyleCustomPropertyTest {
    @Test
    fun typedCustomPropertyIndexWriteIsIgnoredByTheDeclaration() {
        val element = HtmlTagName.div.createElement()
        element.inlineStyle[PROBE] = 10.px
        assertEquals("", element.style.getPropertyValue("--probe-length"))
        assertNull(element.getAttribute("style"))
    }

    @Test
    fun typedCustomPropertyIndexReadIsUndefinedEvenAfterSetProperty() {
        val element = HtmlTagName.div.createElement()
        element.style.setProperty("--probe-length", "12px")
        assertEquals("12px", element.style.getPropertyValue("--probe-length"))
        assertNull(element.inlineStyle[PROBE])
    }

    @Test
    fun setPropertyIsThePathThatDoesReachTheDeclaration() {
        val element = HtmlTagName.div.createElement()
        document.body?.append(element)
        element.style.setProperty("--probe-length", "14px")
        assertEquals("14px", element.style.getPropertyValue("--probe-length"))
        assertEquals("--probe-length: 14px;", element.getAttribute("style"))
        assertEquals("14px", getComputedStyle(element).getPropertyValue("--probe-length"))
    }
}
