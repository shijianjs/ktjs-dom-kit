package io.github.shijianjs.ktjs.demo.page

import io.github.shijianjs.ktjs.demo.i18n.Lang
import io.github.shijianjs.ktjs.demo.nav.Page
import io.github.shijianjs.ktjs.demo.style.RESET
import io.github.shijianjs.ktjs.dom.css.rehostLinkedSheet
import io.github.shijianjs.ktjs.dom.element.inlineStyle
import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.webcomponent.CustomElementAdapter
import io.github.shijianjs.ktjs.dom.webcomponent.attachStyledShadow
import io.github.shijianjs.ktjs.vaadin.themablemixin.addTheme
import io.github.shijianjs.ktjs.vaadin.verticallayout.VerticalLayoutVariants
import io.github.shijianjs.ktjs.vaadin.verticallayout.VerticalLayoutElement
import io.github.shijianjs.ktjs.vaadin.verticallayout.createVerticalLayout
import js.array.jsArrayOf
import web.components.ShadowRoot
import web.cssom.CSSStyleSheet
import web.cssom.pct
import web.dom.Node
import web.dom.document
import web.html.HTMLHeadingElement
import web.html.HTMLParagraphElement
import web.html.HTMLElement
import web.html.HtmlTagName

/**
 * The frame of one page — title, summary, the links row and the [body] the page fills with sections.
 *
 * **A page extends this class and registers its own tag.** Everything that produces DOM in this demo
 * is a custom element, pages included: a page is a component like a counter or a styling box, it owns
 * its nodes and its text, and the router mounts it by tag instead of calling a function that returns
 * markup. A function returning a page is the one shape this architecture does not allow.
 */
open class DemoPage : CustomElementAdapter(), Page {
    private val titleElement: HTMLHeadingElement = HtmlTagName.h1 { classList.add(PAGE_TITLE) }

    private val summaryElement: HTMLParagraphElement = HtmlTagName.p { classList.add(PAGE_SUMMARY) }

    private val linksElement: HTMLElement = HtmlTagName.div { classList.add(PAGE_LINKS) }

    /**
     * The block a page appends its sections to.
     *
     * It is a `vaadin-vertical-layout` with `theme="spacing"`, not a plain `div`: a page appends several
     * section blocks, each of which is itself a vertical layout, and boxes that stack without a gap end
     * up touching (a card's bottom edge right against the next section's title). The gap belongs to the
     * container, so a page does not have to put a margin on every section it creates.
     */
    val body: VerticalLayoutElement = createVerticalLayout { addTheme(VerticalLayoutVariants.spacing) }.apply {
        // The page is the column: its body spans the frame instead of hugging its widest section.
        inlineStyle.width = 100.pct
    }

    /** The layout mounts the page itself; a page is its own root node. */
    override val node: HTMLElement get() = this

    /** The frame's shadow root: the only style scope this page has. */
    private val frame: ShadowRoot = attachStyledShadow(RESET, PAGE_SHEET)

    /** Sheets a page added on top of the frame's own, kept so the adopted list can be rebuilt. */
    private val extraSheets = mutableListOf<CSSStyleSheet>()

    init {
        frame.append(titleElement, summaryElement, linksElement, body)
    }

    /** A page rewrites its own copy; the frame carries none of its own. */
    open override fun applyTranslation(lang: Lang) {}

    fun setTitle(text: String) {
        titleElement.textContent = text
    }

    fun setSummary(text: String) {
        summaryElement.textContent = text
    }

    /**
     * Adopts one more sheet into the page's shadow tree.
     *
     * A page that needs a rule the blocks cannot express — a `::part()` selector, a screen-reader-only
     * helper — declares it in its own file and hands it to the frame here. The rule then lives next to
     * the page that uses it instead of in a site-wide stylesheet, and the frame stays the only owner of
     * the shadow tree.
     */
    fun addSheet(sheet: CSSStyleSheet) {
        extraSheets += sheet
        frame.adoptedStyleSheets = jsArrayOf(RESET, PAGE_SHEET, *extraSheets.toTypedArray())
    }

    /** Adds one entry to the link row; the frame owns the layout and colour of that row. */
    fun addLink(node: Node) {
        if (node is HTMLElement) node.classList.add(PAGE_LINK)
        linksElement.append(node)
    }

    /**
     * Re-hosts one linked document stylesheet inside this page's shadow tree.
     *
     * A wrapper around a library that ships its own CSS (`index.html` links `lf/index.css`, a
     * calendar theme, a grid theme) has a problem the library cannot solve: document styles never
     * cross a shadow boundary, so the canvas renders unstyled — usually with no error at all.
     *
     * The sheet is found by [hrefFragment] and its absolute href is linked into the shadow tree, which
     * is how the file gets here: the browser resolves that file's `url(…)` values against the link,
     * follows its `@import`s, and shares one underlying sheet across the pages that link it. Copying
     * the rule text instead would lose the base URL, drop every `@import` (the spec ignores them in a
     * constructed sheet) and leave `url(…)` to be rewritten by hand. Tokens the sheet defines on
     * `:root` keep resolving through inheritance from the document root.
     *
     * Returns whether a sheet matched, so a page can say so in its status line instead of failing
     * silently.
     */
    fun addLinkedSheet(hrefFragment: String): Boolean = frame.rehostLinkedSheet(hrefFragment) != null

    companion object : DemoPageDefaultReference()
}
