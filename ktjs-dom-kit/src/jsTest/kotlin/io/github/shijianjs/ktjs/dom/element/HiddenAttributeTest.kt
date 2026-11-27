package io.github.shijianjs.ktjs.dom.element

import web.dom.document
import web.html.HtmlTagName
import web.html.Hidden
import web.html.`true`
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * `hidden` is a `Hidden` union on the element, so the write goes through the attribute; this pins the
 * two halves — the attribute is what changes, and the property's `Hidden.true` is what reads back.
 */
class HiddenAttributeTest {
    @Test
    fun writingTrueSetsTheAttribute() {
        val element = HtmlTagName.div.createElement()
        element.hiddenAttr.value = true
        assertEquals("", element.getAttribute("hidden"))
        assertEquals(Hidden.`true`, element.hidden)
    }

    @Test
    fun writingFalseRemovesTheAttribute() {
        val element = HtmlTagName.div.createElement()
        element.hiddenAttr.value = false
        assertNull(element.getAttribute("hidden"))
    }

    @Test
    fun readingIsTheAttribute() {
        val element = HtmlTagName.div.createElement()
        element.setAttribute("hidden", "")
        assertEquals(true, element.hiddenAttr.value)
        element.hiddenAttr.clear()
        assertNull(element.getAttribute("hidden"))
    }

    /**
     * The point of the write path is that the element stops being rendered, not that some attribute
     * string shows up: this puts the element in the document and reads the layout back.
     */
    @Test
    fun trueStopsTheElementFromBeingRendered() {
        val element = HtmlTagName.div.createElement()
        for (child in listOf(HtmlTagName.span.createElement())) element.appendChild(child)
        document.body.appendChild(element)
        try {
            assertNotNull(element.offsetParent)
            element.hiddenAttr.value = true
            assertNull(element.offsetParent)
            element.hiddenAttr.value = false
            assertNotNull(element.offsetParent)
        } finally {
            element.remove()
        }
    }
}
