package io.github.shijianjs.ktjs.demo.page

import io.github.shijianjs.ktjs.demo.style.Palette
import io.github.shijianjs.ktjs.dom.element.hidden
import io.github.shijianjs.ktjs.dom.element.inlineStyle
import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.webcomponent.CustomElementAdapter
import io.github.shijianjs.ktjs.vaadin.card.CardElement
import io.github.shijianjs.ktjs.vaadin.card.CardVariants
import io.github.shijianjs.ktjs.vaadin.VaadinTagName
import io.github.shijianjs.ktjs.vaadin.themablemixin.addTheme
import web.cssom.Display
import web.cssom.block
import web.cssom.pct
import web.dom.Node
import web.html.HTMLElement
import web.html.HtmlTagName

/**
 * The box an example sits on — **as an element**: an `outlined` Vaadin card over the page's surface,
 * with an optional caption line above its content.
 *
 * It was a factory (`VaadinTagName.card { exampleBox(caption) }`) and that was the wrong shape: the
 * combination "outlined card + surface + caption" is one thing with one name, and every page restated
 * it. Here the composition is the element's, so a page only says what goes *in* the box.
 *
 * The card stays a real `vaadin-card` inside the host, because the hairline, radius, padding and the
 * `::slotted` rules a card applies to its direct children are the component's, not this site's — the
 * host cannot borrow them without a card in the tree. Content goes into that card, so `add` forwards
 * to it instead of appending to the host:
 *
 * ```kotlin
 * val box = ExampleBox.NAME { add(readout) }
 * val titled = ExampleBox.NAME { show(copy.caption); add(swatch) }
 * ```
 *
 * [caption] is a node rather than a string slot on [show] for the same reason every string is bound
 * late here: the copy arrives from the page's translation, so a page registers
 * `pageTexts { caption.textContent = it.stepNote }` on the box it is building.
 */
class ExampleBox : CustomElementAdapter() {
    /**
     * The card the example sits on: `outlined` (the hairline) over [Palette.background] (the page's
     * surface), so the example reads as a cut-out instead of another grey block.
     */
    val card: CardElement = VaadinTagName.card {
        addTheme(CardVariants.outlined)
        inlineStyle.backgroundColor = Palette.background
    }

    /** The caption line; hidden until [show] is given text or a page binds its own. */
    val caption: HTMLElement = HtmlTagName.p {
        classList.add(EXAMPLE_CAPTION)
        hidden = hidden(true)
    }

    /** The box is its own root node. */
    val root: HTMLElement get() = this

    private var built = false

    /** Builds the box once: the host's own sizing, the caption and the card. */
    fun show(captionText: String? = null) {
        if (built) return
        built = true
        // A custom element is inline by default and a section body sizes children to their content;
        // an example box always spans the section, like the card inside it.
        inlineStyle.apply {
            display = Display.block
            width = 100.pct
        }
        card.append(caption)
        if (!captionText.isNullOrEmpty()) setCaption(captionText)
        append(card)
    }

    /** Writes the caption; `null` or `""` hides the line instead of leaving an empty paragraph. */
    fun setCaption(text: String?) {
        caption.textContent = text.orEmpty()
        caption.hidden = hidden(text.isNullOrEmpty())
    }

    /** Puts the example's content into the card; the host itself stays a single card. */
    fun add(vararg children: Node) {
        show()
        if (children.isNotEmpty()) card.append(*children)
    }

    companion object : ExampleBoxDefaultReference(name = "ktjs-demo-example")
}
