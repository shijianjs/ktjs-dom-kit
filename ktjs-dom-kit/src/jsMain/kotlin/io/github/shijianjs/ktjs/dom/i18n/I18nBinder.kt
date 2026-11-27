package io.github.shijianjs.ktjs.dom.i18n

import js.collections.WeakMap
import js.memory.WeakRef
import web.html.HTMLElement

/**
 * The site's i18n hook: **where a node is created, register what that node does with the copy**.
 *
 * Nothing is decided here beyond *when*: the block is the consumer's, it receives the text object of
 * the active language and the element as its receiver, and it writes whatever the page wants — text,
 * a label, `alt`, an attribute, two properties at once:
 *
 * ```kotlin
 * HtmlTagName.p { i18nBinder { textContent = it.intro } }
 * HtmlTagName.a { href = DOCS; i18nBinder { textContent = it.docs } }
 * navBar { i18nBinder { label = it.menuLabel } }
 * ```
 *
 * The call site needs no node argument: `i18nBinder { … }` takes the element from the enclosing
 * block's receiver (the same mechanism `Pseudos.hover { … }` uses), so registration happens in the
 * block that creates or configures the element. Import the operator at the call site:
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

    /** What one element does with the copy: one or more blocks, run in the order they were added. */
    private class Binding<T : Any>(val writes: MutableList<HTMLElement.(T) -> Unit> = mutableListOf())

    /** element → its blocks. Weak: an element the page no longer keeps is not held here. */
    private val bindings: WeakMap<HTMLElement, Binding<T>> = WeakMap()

    /** Only the order [apply] walks — a [WeakMap] cannot be iterated, an element list would pin them. */
    private val registered: MutableList<WeakRef<HTMLElement>> = mutableListOf()

    /** The copy [apply] last resolved, for text a page composes itself (`"Error: " + message`). */
    var current: T = translations[translations.languages.first()]
        private set

    /**
     * Registers [node] and returns it, still typed as the concrete element.
     *
     * The same element may be registered more than once — a card whose title comes from one field and
     * whose `name` from another — and every block runs, in registration order.
     */
    fun <E : HTMLElement> bind(node: E, block: E.(T) -> Unit): E {
        @Suppress("UNCHECKED_CAST")
        val write = block as HTMLElement.(T) -> Unit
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
     * Rewrites every registered element with the text object of [lang], and drops the registrations
     * whose element has been collected since the last switch.
     */
    fun apply(lang: Lang) {
        current = translations[lang]
        val alive = mutableListOf<WeakRef<HTMLElement>>()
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
 */
context(element: E)
operator fun <E : HTMLElement, T : Any> I18nBinder<T>.invoke(block: E.(T) -> Unit): E =
    bind(element, block)
