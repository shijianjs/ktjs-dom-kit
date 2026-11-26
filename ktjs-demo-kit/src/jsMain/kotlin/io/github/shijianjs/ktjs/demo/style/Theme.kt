package io.github.shijianjs.ktjs.demo.style

import io.github.shijianjs.ktjs.vaadin.theme.PageTheme
import io.github.shijianjs.ktjs.vaadin.theme.pageTheme
import web.dom.document
import web.storage.localStorage

/**
 * Light / dark / follow-the-browser theme of the site, remembered between visits.
 *
 * The switching itself belongs to the Vaadin wrapper: [PageTheme] names the three states of Lumo's
 * `color-scheme.css`, and `documentElement.pageTheme` writes the `theme` attribute they key off. This
 * class adds the one thing a page needs on top of that — the choice survives a reload — and the site
 * shares no other theme state: the attribute lives on the document element, so custom properties are
 * inherited into every shadow tree, and no component carries its own `[data-theme]` selector.
 */
class Theme(private val storageKey: String = "ktjs-demo-theme") {
    var mode: PageTheme = readStored() ?: PageTheme.SYSTEM
        private set

    /** Applies the stored mode; call once before building the layout. */
    fun applyStored() {
        apply(mode)
    }

    /** Applies [mode] and persists it. */
    fun apply(mode: PageTheme) {
        this.mode = mode
        document.documentElement.pageTheme = mode
        runCatching { localStorage.setItem(storageKey, mode.name.lowercase()) }
    }

    private fun readStored(): PageTheme? = runCatching { localStorage.getItem(storageKey) }.getOrNull()
        ?.let { stored -> PageTheme.entries.firstOrNull { it.name.lowercase() == stored } }
}
