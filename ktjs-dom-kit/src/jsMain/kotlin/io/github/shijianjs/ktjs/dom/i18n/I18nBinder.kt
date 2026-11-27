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
 * **A binder holds no state but its text.** Which language is active is a fact about the page, not
 * about this object ([Bindings.lang]), and so is every registration: one node, one block. That leaves
 * this class with exactly what a component owns — *its own translations* — and makes [current] a
 * lookup rather than a stored value, so text composed by hand (`"Error: " + i18nBinder.current.msg`)
 * can never lag behind a switch.
 *
 * Switching is therefore one call for the whole page, and it is not handed down:
 *
 * ```kotlin
 * I18nBinder.applyTranslation(Langs.ZH_HANS)   // every node, every component, however deep
 * ```
 */
class I18nBinder<T : Any>(internal val translations: Translations<T>) {

    /**
     * The copy of the language in force, for text a page composes itself (`"Error: " + message`).
     *
     * Computed on read: the binder stores nothing, so nothing has to be updated in it on a switch, and
     * no page can hold a copy that disagrees with the active language.
     */
    val current: T
        get() = translations[Bindings.lang]

    /**
     * Registers [node] and returns it, still typed as the concrete node.
     *
     * [block] runs **before** it is registered, with [current]: a node built now already carries the
     * copy of the language in force, so nothing on screen waits for a switch that may never come. Then
     * it is stored — a block plus the [Translations] behind it, nothing else — and runs again on every
     * [applyTranslation].
     *
     * The same node may be registered more than once — a card whose title comes from one field and
     * whose `name` from another — and every block runs, in registration order.
     *
     * [Node] rather than `HTMLElement`: a [Text] node is where a sentence's copy may live when an
     * inline element splits it, and a `DocumentFragment` is a node as well.
     */
    fun <E : Node> bind(node: E, block: E.(T) -> Unit): E {
        node.block(current)
        Bindings.register(node) { target ->
            @Suppress("UNCHECKED_CAST")
            (block as Node.(T) -> Unit)(target, translations[Bindings.lang] as T)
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
     * The node comes back holding the current language's copy, because [bind] runs the block before
     * registering it. Where that node sits is still the caller's business — `+` appends it, and a page
     * that wants to reach it later keeps the return value in a field.
     */
    fun createTextNode(block: Text.(T) -> Unit): Text = bind(document.createTextNode(""), block)

    companion object {
        /**
         * Switches **the page** to [lang]: every registration, from every binder, in every component,
         * however deep it sits — and every `I18nBinder.current` resolves to [lang] from then on.
         *
         * One call replaces the walk a container used to write by hand: a page iterating the children
         * it happens to remember, a layout looping over its page cache. Registrations are a page-wide
         * fact ([Bindings]), so the answer to "who has copy" is not a list someone maintains — it is
         * the registry itself. `LanguageState` calls this too, so a site that owns a language menu
         * never calls it directly.
         */
        fun applyTranslation(lang: Lang) {
            Bindings.switch(lang)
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
