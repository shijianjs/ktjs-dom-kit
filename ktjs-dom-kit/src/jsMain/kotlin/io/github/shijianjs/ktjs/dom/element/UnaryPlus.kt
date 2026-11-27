package io.github.shijianjs.ktjs.dom.element

import web.dom.Node
import web.dom.ParentNode

/**
 * Appends this node to the parent in context and hands it back, so a subtree reads as
 * `+tag { … }` inside the block of the element that contains it:
 *
 * ```kotlin
 * val card = HtmlTagName.div {
 *     +HtmlTagName.h2 { textContent = "Title" }
 *     +HtmlTagName.p { textContent = "Body" }
 *     val note = +HtmlTagName.small { textContent = "…" }
 * }
 * ```
 *
 * [Node], not `HTMLElement`: the parts a sentence is assembled from are nodes too, and a `Text` node
 * (from `document.createTextNode`) is appended exactly like an element is — the operator swallows the
 * distinction, which is the point:
 *
 * ```kotlin
 * val lead: Text = document.createTextNode("")
 * HtmlTagName.p {
 *     +lead
 *     +HtmlTagName.code { textContent = "…" }
 *     +tail
 * }
 * ```
 *
 * The parent comes from the enclosing receiver, so `+` exists only where a [ParentNode] is in scope
 * — an element's block, most commonly. Anywhere else (`document.body`, a node held in a field, an
 * element that already exists) use `parent.appendChild(node)`: there is nothing to create, so the
 * two-part spelling is the honest one.
 *
 * Returning the node is what makes the operator useful in both positions: `+span { … }` on its own
 * appends and drops the value, `val x = +span { … }` keeps the child for later — to change its text
 * on the next tick, for instance — without a second `querySelector`.
 *
 * Previous siblings are kept in insertion order, exactly like repeated `appendChild` calls; nothing
 * is cleared first, so appending to a container that already has content adds to it.
 */
context(parent: ParentNode)
operator fun <T : Node> T.unaryPlus(): T {
    parent.appendChild(this)
    return this
}
