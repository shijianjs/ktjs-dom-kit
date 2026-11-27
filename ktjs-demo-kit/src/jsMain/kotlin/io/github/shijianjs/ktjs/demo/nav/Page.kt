package io.github.shijianjs.ktjs.demo.nav

import web.html.HTMLElement

/**
 * What the router mounts.
 *
 * A page owns its copy by binding its nodes to its own `Translations` table. The active language is
 * one fact about the page, so a switch reaches every page through the page-wide registry
 * (`Translations.applyTranslation`) without any page being visited by name — and a page created
 * after a switch is written correctly at binding time. `Page` itself stays the router's contract:
 * `node`.
 */
interface Page {
    /** Root node the layout mounts. */
    val node: HTMLElement
}
