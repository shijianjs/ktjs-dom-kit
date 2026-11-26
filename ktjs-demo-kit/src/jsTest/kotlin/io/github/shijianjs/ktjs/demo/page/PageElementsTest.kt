package io.github.shijianjs.ktjs.demo.page

import io.github.shijianjs.ktjs.dom.element.invoke
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import web.html.HTMLElement
import web.html.HtmlTagName

/**
 * What [ExampleBox], [Row] and [Col] actually build.
 *
 * Each of them is a host element with **one real component** inside: the host cannot borrow a card's
 * surface or a layout's gap, so the component is part of the tree and the content goes into it.
 * These checks are about that shape — the host staying a single child, the content landing inside the
 * component, and the two settings a caller never spells out (the card's theme, the row's class).
 */
class PageElementsTest {

    @Test
    fun theExampleBoxIsOneCardThatKeepsTheContent() {
        val body = HtmlTagName.p { textContent = "body" }
        val box = ExampleBox.NAME {
            show("Caption")
            add(body)
        }

        assertEquals(1, box.childElementCount, "the host holds one card")
        val card = box.firstElementChild as HTMLElement
        assertEquals("VAADIN-CARD", card.tagName)
        assertEquals(2, card.childElementCount, "the caption and the content sit in the card")
        assertTrue((card.getAttribute("theme") ?: "").contains("outlined"))
        assertEquals("Caption", box.caption.textContent)
        assertFalse(box.caption.hasAttribute("hidden"))
        assertTrue(body.parentNode === card)
    }

    @Test
    fun aBoxWithoutShowStillBuildsItselfWhenContentArrives() {
        val body = HtmlTagName.p { textContent = "body" }
        val box = ExampleBox.NAME { add(body) }

        assertEquals(1, box.childElementCount)
        assertTrue(box.caption.hasAttribute("hidden"), "the caption stays hidden until it has text")
        assertTrue(body.parentNode === box.card)
    }

    @Test
    fun theRowIsOneSpacedLayoutThatKeepsTheItems() {
        val first = HtmlTagName.span()
        val second = HtmlTagName.span()
        val row = Row.NAME { add(first, second) }

        val layout = row.firstElementChild as HTMLElement
        assertEquals("VAADIN-HORIZONTAL-LAYOUT", layout.tagName)
        assertEquals(2, layout.childElementCount)
        assertTrue(layout.classList.contains(ROW), "the sheet's centring rule selects this class")
        assertTrue((layout.getAttribute("theme") ?: "").contains("spacing"))
        assertTrue(first.parentNode === layout)
    }

    @Test
    fun theColumnIsOneSpacedLayoutThatKeepsTheItems() {
        val first = HtmlTagName.span()
        val second = HtmlTagName.span()
        val col = Col.NAME { add(first, second) }

        val layout = col.firstElementChild as HTMLElement
        assertEquals("VAADIN-VERTICAL-LAYOUT", layout.tagName)
        assertEquals(2, layout.childElementCount)
        assertTrue((layout.getAttribute("theme") ?: "").contains("spacing"))
        assertTrue(second.parentNode === layout)
    }
}
