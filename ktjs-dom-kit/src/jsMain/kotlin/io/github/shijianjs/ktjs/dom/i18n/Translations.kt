package io.github.shijianjs.ktjs.dom.i18n

import web.dom.Node
import web.dom.Text
import web.dom.document

/**
 * One text object per language — and the site's i18n hook, because a table is all a node needs to know.
 *
 * This is the whole of the site's translation model: a class holds a `Translations<XxxTexts>` and asks
 * it for a language — no `if (lang == …)` chain, no index into a list, no per-class function.
 *
 * ```kotlin
 * private val overviewTexts: Translations<OverviewTexts> = Translations(
 *     overviewEnglish,
 *     overviewChinese,
 * )
 * ```
 *
 * **A copy object says which language it is** ([Localized.i18nLang]), and the table is built from that
 * alone: the language is declared where the copy is written, not again at the table. So a table can
 * neither pair the wrong language with a copy nor hold two copies of one language — both are
 * constructor errors, not silent overrides.
 *
 * A language that has no entry falls back to the **first** declared one, so a newly registered
 * language (`Lang("ja")`) shows something sensible before its own copy lands, and the language menu
 * can list it immediately. The declaration order is also the order of the menu.
 *
 * **Where a node is created, register what that node does with the copy** — the table is the receiver,
 * so the call site names its own copy and nothing else:
 *
 * ```kotlin
 * HtmlTagName.p { overviewTexts { textContent = it.intro } }
 * HtmlTagName.a { href = DOCS; overviewTexts { textContent = it.docs } }
 * links { overviewTexts { label = it.menuLabel } }
 * ```
 *
 * A `web.dom.Text` node is a node too — the copy of a sentence that an inline element splits in the
 * middle lives in its own text piece, and [createTextNode] makes one and registers it in one call:
 *
 * ```kotlin
 * HtmlTagName.p {
 *     +overviewTexts.createTextNode { data = it.lead }
 *     +HtmlTagName.code { textContent = "…" }
 *     +overviewTexts.createTextNode { data = it.tail }
 * }
 * ```
 *
 * The call site needs no node argument: the operator takes the node from the enclosing block's
 * receiver (the same mechanism `Pseudos.hover { … }` uses), so registration happens in the block that
 * creates or configures the node. Import it at the call site:
 * `import io.github.shijianjs.ktjs.dom.i18n.invoke`.
 *
 * **A table holds no state but its copy.** Which language is active is a fact about the page
 * (`I18n.lang`), and so is every registration: one node, the blocks that write it. That makes [current]
 * a lookup rather than a stored value, so text composed by hand (`"Error: " + overviewTexts.current.msg`)
 * can never lag behind a switch. Switching is a site action — `LanguageState.set(lang)` — which rewrites
 * every node on the page in one walk and hands nothing down.
 */
/**
 * A copy object that knows which language it is written in.
 *
 * The language of a piece of copy is a property **of that copy**, not of the table that gathers it:
 * `overviewChinese` is Chinese whether or not anyone lists it there, and the table's only job is to
 * index the copies it is given. Declaring it again — `Langs.ZH_HANS to overviewChinese` — would be a
 * second place to get the same fact wrong, so [Translations] takes the language from here.
 *
 * Every text class a site declares implements this; nothing else has to.
 */
interface Localized {
    /** The language this copy is written in; also the key of the table that holds it. */
    val i18nLang: Lang
}

/**
 * One text object per language, indexed by the language each copy declares ([Localized.i18nLang]) —
 * and the site's i18n hook, because a table is all a node needs to know.
 */
class Translations<T : Localized>(vararg copies: T) {

    init {
        require(copies.isNotEmpty()) { "Translations(...) needs at least one language" }
        require(copies.map { it.i18nLang }.distinct().size == copies.size) {
            "Translations(...) holds two copies of the same language"
        }
    }

    private val byLanguage: Map<Lang, T> = copies.associateBy { it.i18nLang }

    /** The languages this object has copy for, in declaration order. */
    val languages: List<Lang> = byLanguage.keys.toList()

    private val fallback: T = copies.first()

    /** Text for [lang], or the first declared language when [lang] has no entry. */
    operator fun get(lang: Lang): T = byLanguage[lang] ?: fallback

    /**
     * The copy of the language in force, for text a page composes itself (`"Error: " + message`).
     *
     * Computed on read: the table stores nothing, so nothing has to be updated on a switch, and no
     * page can hold a copy that disagrees with the active language.
     */
    val current: T
        get() = this[I18n.lang]

    /**
     * Registers [node] and returns it, still typed as the concrete node.
     *
     * [block] runs **before** it is registered, with [current]: a node built now already carries the
     * copy of the language in force, so nothing on screen waits for a switch that may never come. Then
     * it is stored — a block plus this table, nothing else — and runs again whenever the page switches
     * language (`LanguageState.set`).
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
        val write = block as Node.(T) -> Unit
        I18n.register(node) { target -> write(target, this[I18n.lang]) }
        return node
    }

    /**
     * Creates a `web.dom.Text` node and registers [block] on it, in one call — the piece of a sentence
     * that an inline node splits off:
     *
     * ```kotlin
     * HtmlTagName.p {
     *     +overviewTexts.createTextNode { data = it.said }
     *     +HtmlTagName.code { textContent = "Translations" }
     *     +overviewTexts.createTextNode { data = it.notYet }
     * }
     * ```
     *
     * The node comes back holding the current language's copy, because [bind] runs the block before
     * registering it. Where that node sits is still the caller's business — `+` appends it, and a page
     * that wants to reach it later keeps the return value in a field.
     */
    fun createTextNode(block: Text.(T) -> Unit): Text = bind(document.createTextNode(""), block)
}

/**
 * Registers [element] — the receiver of the enclosing block — and returns it:
 * `HtmlTagName.p { overviewTexts { textContent = it.intro } }`.
 *
 * `element` is a context parameter, not a parameter of the call: inside `HtmlTagName.p { … }` the
 * receiver is the element being built, and Kotlin fills the context argument from it. Import
 * `…dom.i18n.invoke` at the call site, as with any operator extension.
 *
 * [Node] rather than `HTMLElement` for the same reason [Translations.bind] takes one: the block's
 * receiver is whatever concrete node it was registered on, so an element keeps `classList`/`title`
 * while a [Text] node keeps `data`.
 */
context(element: E)
operator fun <E : Node, T : Localized> Translations<T>.invoke(block: E.(T) -> Unit): E =
    bind(element, block)
