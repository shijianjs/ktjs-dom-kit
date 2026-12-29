package io.github.shijianjs.ktjs.demo.page

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import web.cssom.CSSStyleRule

/**
 * What the page sheet actually emits.
 *
 * The card rule is keyed by a `TagName` constant (`VaadinTagName.card`) rather than a `"vaadin-card"`
 * string; this is the check that the constant lands as a type selector in the parsed sheet, not just
 * that the DSL compiles.
 */
class PageSheetTest {

    @Test
    fun theCardRuleIsKeyedByItsTag() {
        val rules = PAGE_SHEET.cssRules
        val card = (0 until rules.length)
            .mapNotNull { rules.item(it) as? CSSStyleRule }
            .firstOrNull { it.selectorText == "vaadin-card" }

        assertNotNull(card, "the page sheet has a vaadin-card rule")
        assertEquals("100%", card.style.width.toString())
    }
}
