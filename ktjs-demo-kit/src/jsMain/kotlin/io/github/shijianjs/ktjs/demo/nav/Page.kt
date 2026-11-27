package io.github.shijianjs.ktjs.demo.nav

import io.github.shijianjs.ktjs.dom.i18n.WithI18n
import web.html.HTMLElement

/**
 * What the router mounts and the layout switches language on.
 *
 * A page owns its copy through [WithI18n]: it declares its `i18nBinder` and inherits the
 * `applyTranslation` that walks it, so "the layout asked this page to switch language" is one
 * interface method rather than a convention each page restates.
 */
interface Page : WithI18n {
    /** Root node the layout mounts. */
    val node: HTMLElement
}
