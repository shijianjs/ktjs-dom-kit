package io.github.shijianjs.ktjs.dom.element

import web.cssom.PropertyName
import web.cssom.Length
import web.cssom.get
import web.cssom.getComputedStyle
import web.cssom.set
import web.cssom.px
import web.dom.document
import web.html.HtmlTagName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val PROBE: PropertyName<Length> = PropertyName("--probe-length")

/**
 * `web.cssom` models a custom property as an index access, and a `CSSStyleDeclaration` ignores
 * index access for `--*`: the write lands as an own property on the object instead of a
 * declaration, so the style never applies and never serialises, while a read of the same index
 * still sees that value. [setCustomProperty] / [getCustomProperty] go through
 * `setProperty` / `getPropertyValue`, which is the path that reaches the declaration.
 */
class InlineStyleCustomPropertyTest {
    @Test
    fun theTypedIndexWritesTheObjectButNotTheDeclaration() {
        val element = HtmlTagName.div.createElement()
        element.inlineStyle[PROBE] = 10.px
        assertEquals("", element.style.getPropertyValue("--probe-length"))
        assertNull(element.getAttribute("style"))
        assertEquals("10px", element.inlineStyle[PROBE]?.toString())
        assertNull(element.getCustomProperty(PROBE))
    }

    @Test
    fun setCustomPropertyReachesTheDeclaration() {
        val element = HtmlTagName.div.createElement()
        element.setCustomProperty(PROBE, 10.px)
        assertEquals("10px", element.style.getPropertyValue("--probe-length"))
        assertEquals("--probe-length: 10px;", element.getAttribute("style"))
    }

    @Test
    fun getCustomPropertyReadsTheDeclaredValue() {
        val element = HtmlTagName.div.createElement()
        element.style.setProperty("--probe-length", "12px")
        assertEquals("12px", element.getCustomProperty(PROBE)?.toString())
    }

    @Test
    fun getCustomPropertyReadsNullWhenAbsent() {
        val element = HtmlTagName.div.createElement()
        assertNull(element.getCustomProperty(PROBE))
    }

    @Test
    fun aNullValueRemovesTheCustomProperty() {
        val element = HtmlTagName.div.createElement()
        element.setCustomProperty(PROBE, 10.px)
        element.setCustomProperty(PROBE, null)
        assertEquals("", element.style.getPropertyValue("--probe-length"))
        assertNull(element.getCustomProperty(PROBE))
    }

    @Test
    fun aCustomPropertyInheritsFromAnAncestor() {
        val host = HtmlTagName.div.createElement()
        val child = HtmlTagName.span.createElement()
        host.append(child)
        document.body?.append(host)
        host.setCustomProperty(PROBE, 14.px)
        assertEquals("14px", getComputedStyle(child).getPropertyValue("--probe-length"))
    }

    @Test
    fun ordinaryDeclarationsStillGoThroughInlineStyle() {
        val element = HtmlTagName.div.createElement()
        element.inlineStyle.width = 40.px
        assertEquals("40px", element.style.width.toString())
    }
}
