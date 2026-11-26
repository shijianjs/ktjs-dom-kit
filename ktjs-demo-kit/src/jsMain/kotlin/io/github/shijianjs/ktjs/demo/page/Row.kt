package io.github.shijianjs.ktjs.demo.page

import io.github.shijianjs.ktjs.dom.element.inlineStyle
import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.webcomponent.CustomElementAdapter
import io.github.shijianjs.ktjs.vaadin.horizontallayout.HorizontalLayoutElement
import io.github.shijianjs.ktjs.vaadin.horizontallayout.HorizontalLayoutVariants
import io.github.shijianjs.ktjs.vaadin.horizontallayout.createHorizontalLayout
import io.github.shijianjs.ktjs.vaadin.themablemixin.addTheme
import web.cssom.Display
import web.cssom.pct
import web.dom.Node
import web.html.HTMLElement

/**
 * A horizontal group of nodes — **as an element**: a `vaadin-horizontal-layout` with the site's gap,
 * vertically centred.
 *
 * The layout stays a real component inside the host, because the gap is the `spacing` theme variant
 * and the alignment is the page sheet's `.row` rule — the host cannot carry either without a layout
 * in the tree. Content goes into that layout, so [add] forwards to it:
 *
 * ```kotlin
 * val buttons = Row.NAME { add(save, reset) }
 * ```
 */
class Row : CustomElementAdapter() {
    /**
     * The layout inside the host. `internal` because the tests assert the `spacing` variant and the
     * `.row` class on it; nothing outside should reach for it — [add] is the way in.
     */
    internal val layout: HorizontalLayoutElement = createHorizontalLayout {
        addTheme(HorizontalLayoutVariants.spacing)
    }.apply {
        classList.add(ROW)
        inlineStyle.width = 100.pct
    }

    /** The row is its own root node. */
    val root: HTMLElement get() = this

    private var built = false

    /** Builds the row once: the host's own layout behaviour and the layout inside it. */
    fun show() {
        if (built) return
        built = true
        inlineStyle.display = Display.block
        append(layout)
    }

    /** Adds one item; the layout keeps the order they arrive in. */
    fun add(vararg children: Node) {
        show()
        if (children.isNotEmpty()) layout.append(*children)
    }

    companion object : RowDefaultReference(name = "ktjs-demo-row")
}
