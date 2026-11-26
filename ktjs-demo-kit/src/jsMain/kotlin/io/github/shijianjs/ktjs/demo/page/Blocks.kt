package io.github.shijianjs.ktjs.demo.page

import io.github.shijianjs.ktjs.dom.element.inlineStyle
import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
import io.github.shijianjs.ktjs.iconify.createDecorativeIcon
import web.cssom.px
import web.html.HTMLAnchorElement
import web.html.HTMLHeadingElement
import web.html.HTMLElement
import web.html.HtmlTagName
import web.window.WindowTarget
import web.window._blank

/**
 * The one-node vocabulary a page is built from, as static members of one class.
 *
 * **A block that composes nodes is an element; a block that is one node is a factory.** The elements
 * of this vocabulary are classes of their own — [SectionBlock], [Grid], [Readout], [EventLog],
 * [ExampleBox], [Row], [Col] — and are created through their own tag (`ExampleBox.NAME { … }`),
 * never through a wrapper function here: a wrapper would only restate what the tag already does. What
 * is left for this file is the case where the thing really is **one native tag**:
 *
 * - [paragraph] / [heading] / [anchor] / [codeText] / [bulletList] / [exampleCaption] / [icon] return
 *   `<p>`, `<h1>`–`<h4>`, `<a>`, `<code>`, `<ul>`, a caption `<p>` or `<iconify-icon>`. Wrapping `<h2>`
 *   in a custom element would cost the document outline, wrapping `<a>` the link semantics. None
 *   of them takes a text argument: the copy arrives later through [Texts.bind], so the caller sets
 *   `textContent` (or appends) on the node it gets.
 *
 * Members are importable one by one (`import …page.Blocks.paragraph`), so a page writes `paragraph()`
 * while the declaration still belongs to a class rather than to the package.
 *
 * Nodes are created through dom-kit's typed helpers — `HtmlTagName.p { … }` for a standalone node,
 * `+HtmlTagName.li { … }` for a child inside its parent's block — so no tag name is ever written as a
 * string and no markup is parsed.
 */
object Blocks {

    /**
     * An empty `<p>` — the node that [Texts.bind] fills once the copy for this page is chosen.
     *
     * Why it exists at all: a page should import one vocabulary, not `HtmlTagName` plus
     * `dom.element.invoke` on every page. What it must not do is carry a text argument — the text is
     * the translation's, and it arrives through a binding, so no node is ever built with copy baked in.
     */
    fun paragraph(): HTMLElement = HtmlTagName.p {}

    /**
     * A heading of [level]; `1`–`4` are the levels this site uses, anything else is clamped to that
     * range so a bad call cannot produce an `<h5>` that the page sheet does not style.
     *
     * No text argument: the copy is bound later (`heading(3).apply { textContent = … }` / `Texts.bind`).
     */
    fun heading(level: Int): HTMLHeadingElement {
        val tag = when (level.coerceIn(1, 4)) {
            1 -> HtmlTagName.h1
            2 -> HtmlTagName.h2
            3 -> HtmlTagName.h3
            else -> HtmlTagName.h4
        }
        return tag {}
    }

    /** Creates an `<a>` pointing at [href]; external links open in a new tab. */
    fun anchor(text: String, href: String, external: Boolean = false): HTMLAnchorElement =
        HtmlTagName.a {
            this.textContent = text
            this.href = href
            if (external) {
                target = WindowTarget.Companion._blank
                rel = "noopener noreferrer"
            }
        }

    /** Creates an inline `<code>` fragment. */
    fun codeText(text: String): HTMLElement = HtmlTagName.code {
        classList.add(CODE)
        textContent = text
    }

    /** Creates a `<ul>` with one `<li>` per entry; each item is created and appended by `+`. */
    fun bulletList(items: List<String>): HTMLElement = HtmlTagName.ul {
        items.forEach { item -> +HtmlTagName.li { textContent = item } }
    }

    /**
     * A caption line for an example box, as its own node.
     *
     * Use it when the caption has to be translated: bind it to the page's copy and hand it to
     * [ExampleBox.setCaption], instead of building a paragraph with the class spelled out.
     */
    fun exampleCaption(text: String = ""): HTMLElement = HtmlTagName.p {
        classList.add(EXAMPLE_CAPTION)
        textContent = text
    }

    /**
     * An `<iconify-icon>` as a plain node, for marking a heading the way the drawer marks its group.
     *
     * The element type stays inside this module: pages get a node they can append, not the icon set.
     * Size is `font-size` — the element renders an `<svg width="1em">`, which `width`/`height` would
     * only stretch. The aria/observer presets come from [createDecorativeIcon]: this icon repeats
     * the heading next to it, so it stays out of the accessibility tree, and its glyph must survive
     * being scrolled or folded away.
     */
    fun icon(name: String, size: Int = 18): HTMLElement =
        createDecorativeIcon(name) {
            inlineStyle.apply { fontSize = size.px }
        }
}
