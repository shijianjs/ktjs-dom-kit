package io.github.shijianjs.ktjs.dom.i18n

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
 * middle lives in its own text piece, and [createTextNode] makes one and registers it in one call:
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
 * **What this class owns, and what it does not.** A binder is the per-component part: which
 * [Translations] its blocks read ([current]) and the object a component hands around. The
 * registrations themselves are a page-wide fact — a node plus a callback — and live in [Bindings], so
 * a language switch is one call ([applyTranslation]) instead of a walk the container has to write:
 *
 * ```kotlin
 * I18nBinder.applyTranslation(Langs.ZH_HANS)   // every node, every component, however deep
 * ```
 *
 * [apply] stays for the component that switches only itself; [WithI18n] is that case expressed as
 * an interface.
 */
class I18nBinder<T : Any>(internal val translations: Translations<T>) {

    /** The copy [apply] last resolved, for text a page composes itself (`"Error: " + message`). */
    var current: T = translations[translations.languages.first()]
        private set

    /** Set once this binder has a registration, so [Bindings] can resolve it on a page-wide switch. */
    internal var tracked: Boolean = false

    /** Resolves the copy of [lang]; called by [Bindings] before it walks this binder's nodes. */
    internal fun switchTo(lang: Lang) {
        current = translations[lang]
    }

    /** The resolved copy with its type argument erased — what a page-wide walk hands a stored write. */
    internal fun copyOfCurrent(): Any = current

    /**
     * Registers [node] and returns it, still typed as the concrete node.
     *
     * [block] runs **before** it is registered, with [current]: a node built now already carries the
     * copy of the language in force, so nothing on screen waits for a switch that may never come. Then
     * it is stored, and runs again on every [apply] / [applyTranslation].
     *
     * The same node may be registered more than once — a card whose title comes from one field and
     * whose `name` from another — and every block runs, in registration order.
     *
     * [Node] rather than `HTMLElement`: a [Text] node is where a sentence's copy may live when an
     * inline element splits it, and a `DocumentFragment` is a node as well.
     */
    fun <E : Node> bind(node: E, block: E.(T) -> Unit): E {
        node.block(current)
        @Suppress("UNCHECKED_CAST")
        val typed = block as Node.(T) -> Unit
        Bindings.register(this, node) { target, copy -> typed(target, copy as T) }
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
     * The node comes back holding the current language's copy, because [bind] runs the block before
     * registering it. Where that node sits is still the caller's business — `+` appends it, and a page
     * that wants to reach it later keeps the return value in a field.
     */
    fun createTextNode(block: Text.(T) -> Unit): Text = bind(document.createTextNode(""), block)

    /**
     * Rewrites the nodes registered **with this binder** and resolves [current] to [lang].
     *
     * This is the component switching itself — one card, one dialog, one page reopened in another
     * language. When a whole page or site switches, call [applyTranslation] instead: it walks the same
     * registrations plus everyone else's, so no container has to know which components have copy.
     */
    fun apply(lang: Lang) {
        Bindings.apply(this, lang)
    }

    companion object {
        /**
         * Switches **everything registered on the page** to [lang] — every binder, in every component,
         * however deep it sits.
         *
         * One call replaces the walk a container used to write by hand: a page iterating the children
         * it happens to remember, a layout looping over its page cache. Registrations are a page-wide
         * fact ([Bindings]), so the answer to "who has copy" is not a list someone maintains — it is
         * the registry itself. Components that keep copy outside a node still override
         * [WithI18n.applyTranslation] and are reached through it.
         */
        fun applyTranslation(lang: Lang) {
            Bindings.applyAll(lang)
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
