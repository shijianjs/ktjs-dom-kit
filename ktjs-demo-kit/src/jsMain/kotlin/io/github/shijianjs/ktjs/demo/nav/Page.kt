package io.github.shijianjs.ktjs.demo.nav

import io.github.shijianjs.ktjs.dom.i18n.WithI18n
import web.html.HTMLElement

/**
 * What the router mounts.
 *
 * A page owns its copy through [WithI18n]: it declares its `i18nBinder`, and the layout's language
 * switch reaches it through the page-wide registry
 * ([I18nBinder.applyTranslation][io.github.shijianjs.ktjs.dom.i18n.I18nBinder.applyTranslation]),
 * so no page has to be visited by name. [Page] stays the router's contract — `node` — and
 * [WithI18n] stays the hook for copy no node carries.
 */
interface Page : WithI18n {
    /** Root node the layout mounts. */
    val node: HTMLElement
}
