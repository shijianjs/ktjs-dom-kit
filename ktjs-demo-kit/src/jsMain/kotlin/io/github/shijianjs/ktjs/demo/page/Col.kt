package io.github.shijianjs.ktjs.demo.page

import io.github.shijianjs.ktjs.dom.element.inlineStyle
import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.webcomponent.CustomElementAdapter
import io.github.shijianjs.ktjs.vaadin.themablemixin.addTheme
import io.github.shijianjs.ktjs.vaadin.verticallayout.VerticalLayoutElement
import io.github.shijianjs.ktjs.vaadin.verticallayout.VerticalLayoutVariants
import io.github.shijianjs.ktjs.vaadin.verticallayout.createVerticalLayout
import web.cssom.Display
import web.cssom.pct
import web.dom.Node
import web.html.HTMLElement

/**
 * A vertical group of nodes — **as an element**: a `vaadin-vertical-layout` with the site's gap.
 *
 * The layout stays a real component inside the host, for the same reason as [Row]: the gap is the
 * `spacing` theme variant, and a host with its own flex column would be a second layout vocabulary.
 * Content goes into that layout, so [add] forwards to it:
 *
 * ```kotlin
 * val column = Col.NAME { add(badge, status) }
 * ```
 */
class Col : CustomElementAdapter() {
    /**
     * The layout inside the host. `internal` because the deprecated `Blocks.col` still hands it back
     * to pages written before [Col] existed; nothing new should reach for it.
     */
    internal val layout: VerticalLayoutElement = createVerticalLayout {
        addTheme(VerticalLayoutVariants.spacing)
    }.apply {
        inlineStyle.width = 100.pct
    }

    /** The column is its own root node. */
    val root: HTMLElement get() = this

    private var built = false

    /** Builds the column once: the host's own layout behaviour and the layout inside it. */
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

    companion object : ColDefaultReference(name = "ktjs-demo-col")
}
