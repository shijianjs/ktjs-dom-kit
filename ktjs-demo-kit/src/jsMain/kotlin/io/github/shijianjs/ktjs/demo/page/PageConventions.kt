package io.github.shijianjs.ktjs.demo.page

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
import web.html.HTMLAnchorElement
import web.html.HTMLElement
import web.html.HTMLUListElement
import web.html.HtmlTagName
import web.window.WindowTarget
import web.window._blank

/**
 * The site's own conventions, as statements **inside** the DSL block that creates the element.
 *
 * A page creates nodes with the tags and the kit's elements themselves — `HtmlTagName.a { … }`,
 * `VaadinTagName.card { … }`, `ExampleBox.NAME { … }` — and keeps every capability those have (children,
 * attributes, `inlineStyle`, theme). What it does not have to repeat is the site's fixed additions:
 * a class the page sheet selects, the `rel` an external link needs, the items of a list. Each of those
 * is one call here, on the element being built, because the block's receiver is the element:
 *
 * ```kotlin
 * HtmlTagName.a {
 *     textContent = copy.docs
 *     href = copy.url
 *     opensInNewTab()
 * }
 * HtmlTagName.ul { bullets(copy.steps) }
 * ```
 *
 * They are deliberately **not** factories: a function that returns a new element would be a second
 * way to create DOM, would hide which tag or component it made, and would lose whatever the caller
 * wanted to set at construction time. Here the creation stays at the call site; only the convention
 * is shared. A convention with more than one fixed part — a card plus a caption, a layout plus a gap
 * plus a class — is not a statement but a component, and lives in its own element instead
 * ([ExampleBox], [Row], [Col]).
 */

/** An inline code fragment: the page sheet's `.code` box. */
fun HTMLElement.ink() {
    classList.add(CODE)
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
