package io.github.shijianjs.ktjs.dom.i18n

import js.collections.WeakMap
import js.memory.WeakRef
import web.dom.Node
import web.dom.Text
import web.dom.document

/**
 * The site's i18n hook: **where a node is created, register what that node does with the copy**.
 *
 * Nothing is decided here beyond *when*: the block is the consumer's, it receives the text object of
 * the active language and the **node** as its receiver, and it writes whatever the page wants — text,
 * a label, `alt`, an attribute, two properties at once:
 *
 * ```kotlin
 * HtmlTagName.p { i18nBinder { textContent = it.intro } }
 * HtmlTagName.a { href = DOCS; i18nBinder { textContent = it.docs } }
 * navBar { i18nBinder { label = it.menuLabel } }
 * ```
 *
 * A `web.dom.Text` node is a node too — the copy of a sentence that an inline element splits in the
 * middle lives in its own text piece, and that piece registers its own write:
 *
 * ```kotlin
 * HtmlTagName.p {
 *     +i18nBinder.createTextNode { data = it.lead }
 *     +HtmlTagName.code { textContent = "…" }
 *     +i18nBinder.createTextNode { data = it.tail }
 * }
 * ```
 *
 * The call site needs no node argument: `i18nBinder { … }` takes the node from the enclosing block's
 * receiver (the same mechanism `Pseudos.hover { … }` uses), so registration happens in the block that
 * creates or configures the node. Import the operator at the call site:
 * `import io.github.shijianjs.ktjs.dom.i18n.invoke`.
 *
 * [apply] re-runs every block with the text object of the chosen language — no rebuild, no
 * `data-i18n` attributes, and a field that disappears from the text class fails to compile in the
 * block that reads it.
 *
 * **The binder does not keep the page alive.** Two structures, two jobs:
 *
 * - [bindings] is a [WeakMap]: it owns the lifetime, so a block lives exactly as long as its element.
 *   A list of `WeakRef<Binding>` would not do — nothing else holds a binding strongly, so the first
 *   GC would drop it while the element is still on screen, and switching language would silently stop
 *   updating. Keeping the binding alive instead means holding the element strongly, which pins every
 *   node a dynamic list has ever created.
 * - [registered] is a list of [WeakRef]: a [WeakMap] cannot be iterated, and this is the order [apply]
 *   walks. An element a list drops is collected together with its registration; [apply] skips it and
 *   drops the reference.
 */
class I18nBinder<T : Any>(private val translations: Translations<T>) {

    /** What one node does with the copy: one or more blocks, run in the order they were added. */
    private class Binding<T : Any>(val writes: MutableList<Node.(T) -> Unit> = mutableListOf())

    /** node → its blocks. Weak: a node the page no longer keeps is not held here. */
    private val bindings: WeakMap<Node, Binding<T>> = WeakMap()

    /** Only the order [apply] walks — a [WeakMap] cannot be iterated, a node list would pin them. */
    private val registered: MutableList<WeakRef<Node>> = mutableListOf()

    /** The copy [apply] last resolved, for text a page composes itself (`"Error: " + message`). */
    var current: T = translations[translations.languages.first()]
        private set

    /**
     * Registers [node] and returns it, still typed as the concrete node.
     *
     * The same node may be registered more than once — a card whose title comes from one field and
     * whose `name` from another — and every block runs, in registration order.
     *
     * [Node] rather than `HTMLElement`: a [Text] node is where a sentence's copy may live when an
     * inline element splits it, and a `DocumentFragment` is a node as well.
     */
    fun <E : Node> bind(node: E, block: E.(T) -> Unit): E {
        @Suppress("UNCHECKED_CAST")
        val write = block as Node.(T) -> Unit
        val binding = bindings.get(node)
        if (binding == null) {
            bindings.set(node, Binding(mutableListOf(write)))
            registered += WeakRef(node)
        } else {
            binding.writes += write
        }
        return node
    }

    /**
     * Creates a `web.dom.Text` node and registers [block] on it, in one call — the piece of a sentence
     * that an inline node splits off:
     *
     * ```kotlin
     * HtmlTagName.p {
     *     +i18nBinder.createTextNode { data = it.said }
     *     +HtmlTagName.code { textContent = "I18nBinder" }
     *     +i18nBinder.createTextNode { data = it.notYet }
     * }
     * ```
     *
     * The node starts empty and the block runs on the first [apply], exactly like any other binding:
     * creation never writes copy, so the position and the wording stay two separate decisions. Where
     * that node sits is still the caller's business — `+` appends it, and a page that wants to reach
     * it later keeps the return value in a field.
     */
    fun createTextNode(block: Text.(T) -> Unit): Text = bind(document.createTextNode(""), block)

    /**
     * Rewrites every registered node with the text object of [lang], and drops the registrations
     * whose node has been collected since the last switch.
     */
    fun apply(lang: Lang) {
        current = translations[lang]
        val alive = mutableListOf<WeakRef<Node>>()
        for (ref in registered) {
            val node = ref.deref() ?: continue
            val binding = bindings.get(node) ?: continue
            for (write in binding.writes) write(node, current)
            alive += ref
        }
        if (alive.size != registered.size) {
            registered.clear()
            registered.addAll(alive)
        }
    }
}

/**
 * Registers [element] — the receiver of the enclosing block — and returns it:
 * `HtmlTagName.p { i18nBinder { textContent = it.intro } }`.
 *
 * `element` is a context parameter, not a parameter of the call: inside `HtmlTagName.p { … }` the
 * receiver is the element being built, and Kotlin fills the context argument from it. Import
 * `…dom.i18n.invoke` at the call site, as with any operator extension.
 *
 * [Node] rather than `HTMLElement` for the same reason [I18nBinder.bind] takes one: the block's
 * receiver is whatever concrete node it was registered on, so an element keeps `classList`/`title`
 * while a [Text] node keeps `data`.
 */
context(element: E)
operator fun <E : Node, T : Any> I18nBinder<T>.invoke(block: E.(T) -> Unit): E =
    bind(element, block)
