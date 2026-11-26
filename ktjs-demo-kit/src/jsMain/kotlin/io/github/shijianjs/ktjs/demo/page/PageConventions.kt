package io.github.shijianjs.ktjs.demo.page

import io.github.shijianjs.ktjs.demo.style.Palette
import io.github.shijianjs.ktjs.dom.element.inlineStyle
import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
import io.github.shijianjs.ktjs.vaadin.card.CardElement
import io.github.shijianjs.ktjs.vaadin.card.CardVariants
import io.github.shijianjs.ktjs.vaadin.horizontallayout.HorizontalLayoutElement
import io.github.shijianjs.ktjs.vaadin.themablemixin.addTheme
import web.html.HTMLAnchorElement
import web.html.HTMLElement
import web.html.HTMLUListElement
import web.html.HtmlTagName
import web.window.WindowTarget
import web.window._blank

/**
 * The site's own conventions, as statements **inside** the DSL block that creates the element.
 *
 * A page creates nodes with the tags and factories themselves — `HtmlTagName.a { … }`,
 * `createCard { … }`, `createVerticalLayout { … }` — and keeps every capability those have (children,
 * attributes, `inlineStyle`, theme). What it does not have to repeat is the site's fixed additions:
 * a class the page sheet selects, the card an example sits on, the `rel` an external link needs.
 * Each of those is one call here, on the element being built, because the block's receiver is the
 * element:
 *
 * ```kotlin
 * HtmlTagName.a {
 *     textContent = copy.docs
 *     href = copy.url
 *     opensInNewTab()
 * }
 * createCard {
 *     exampleBox(copy.caption)
 *     append(readout, exampleBoxContent)
 * }
 * ```
 *
 * They are deliberately **not** factories: a function that returns a new element would be a second
 * way to create DOM, would hide which tag or component it made, and would lose whatever the caller
 * wanted to set at construction time. Here the creation stays at the call site; only the convention
 * is shared.
 */

/** An inline code fragment: the page sheet's `.code` box. */
fun HTMLElement.ink() {
    classList.add(CODE)
}

/** A caption line above an example box: the page sheet's `.example__caption`. */
fun HTMLElement.exampleCaption() {
    classList.add(EXAMPLE_CAPTION)
}

/**
 * Makes this card the box a page's example sits on: `outlined` (the hairline) over
 * [Palette.background] (the page's surface), so the example reads as a cut-out instead of another
 * grey block. Both come from the component — no border, radius or padding of the site's own.
 *
 * [caption] is optional and becomes the first child; a translated caption is appended by the caller
 * instead (`append(exampleCaptionNode)`), because the copy then comes from a binding.
 */
fun CardElement.exampleBox(caption: String? = null) {
    addTheme(CardVariants.outlined)
    inlineStyle.apply { backgroundColor = Palette.background }
    if (caption != null) append(HtmlTagName.p { textContent = caption }.apply { exampleCaption() })
}

/** A horizontal group the page sheet centres: `.row` sets `align-items: center`. */
fun HorizontalLayoutElement.row() {
    classList.add(ROW)
}

/** One `<li>` per entry, appended in order; the caller owns the `<ul>` it is called on. */
fun HTMLUListElement.bullets(items: List<String>) {
    items.forEach { item -> +HtmlTagName.li { textContent = item } }
}

/** A link that leaves the site: new tab, and no `window.opener` back to this page. */
fun HTMLAnchorElement.opensInNewTab() {
    target = WindowTarget.Companion._blank
    rel = "noopener noreferrer"
}
