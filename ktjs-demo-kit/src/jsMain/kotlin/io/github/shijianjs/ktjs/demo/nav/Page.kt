package io.github.shijianjs.ktjs.demo.nav

import io.github.shijianjs.ktjs.dom.i18n.WithI18n
import web.html.HTMLElement

/**
 * What the router mounts.
 *
 * A page owns its copy through [WithI18n]: it declares its `i18nBinder` and binds the nodes that carry
 * text. The active language is one fact about the page, so a switch reaches every page through the
 * page-wide registry (`I18nBinder.applyTranslation`) without any page being visited by name — and a
 * page created after a switch is written correctly at binding time. `Page` itself stays the router's
 * contract: `node`.
 */
interface Page : WithI18n {
    /** Root node the layout mounts. */
    val node: HTMLElement
}
