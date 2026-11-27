package io.github.shijianjs.ktjs.dom.i18n

import web.dom.document
import web.storage.localStorage

/**
 * The site's language, as one object: which one is active, which ones exist, and the switch.
 *
 * Scope (see `coding-preferences` section 1): this object is the **only writer** of the page's active
 * language — `I18n.lang` is module-level because it follows the page, but nothing else sets it, so there
 * is exactly one entry point into a switch. One instance per site, created in `main` and handed to the
 * layout; [languages] is the site's own registration list — the kit starts with [Langs.EN] and
 * [Langs.ZH_HANS], and a site adds any other `Lang(tag)` it has copy for; the language menu and the
 * stored value are both checked against it.
 *
 * The state is persisted so a reload keeps the language, and `document.documentElement.lang` follows
 * it — that is what screen readers and hyphenation read.
 *
 * Listeners are notified in place: switching rewrites the nodes that carry copy (never a rebuild),
 * and the listeners handle whatever copy is not a node — a menu rebuilt, a canvas redrawn.
 */
class LanguageState(
    val languages: List<Lang> = listOf(Langs.EN, Langs.ZH_HANS),
    private val storageKey: String = "ktjs-lang",
    initial: Lang = languages.first(),
) {
    init {
        require(languages.isNotEmpty()) { "a site needs at least one language" }
        require(languages.any { it == initial }) { "the initial language ${initial.code} is not registered" }
    }

    var current: Lang = readStored() ?: initial
        private set

    private val listeners: MutableList<(Lang) -> Unit> = mutableListOf()

    /**
     * Applies the stored language: `<html lang>`, the page's copy, then every listener once.
     *
     * This is the site's one switch — the layout's own labels and menus are listeners, the translation
     * of every node that carries copy is [I18n.switchTo], and a component never has to be told which
     * language is active. A site that draws no language menu still owns this object: it is what
     * makes a language choice exist at all.
     */
    fun init() {
        applyDocumentLang()
        I18n.switchTo(current)
        listeners.forEach { it(current) }
    }

    /** Switches to [lang] and tells every listener; a no-op when it is already active. */
    fun set(lang: Lang) {
        if (lang == current) return
        current = lang
        store(lang)
        applyDocumentLang()
        I18n.switchTo(lang)
        listeners.forEach { it(lang) }
    }

    /** Registers [listener] for later switches. */
    fun onChange(listener: (Lang) -> Unit) {
        listeners += listener
    }

    private fun applyDocumentLang() {
        document.documentElement.lang = current.code
    }

    private fun readStored(): Lang? =
        runCatching { localStorage.getItem(storageKey) }.getOrNull()?.let { stored ->
            languages.firstOrNull { it.code == stored }
        }

    private fun store(lang: Lang) {
        runCatching { localStorage.setItem(storageKey, lang.code) }
    }
}
