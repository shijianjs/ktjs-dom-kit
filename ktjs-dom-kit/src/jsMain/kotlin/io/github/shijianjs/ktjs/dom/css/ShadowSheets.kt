package io.github.shijianjs.ktjs.dom.css

import io.github.shijianjs.ktjs.dom.element.invoke
import js.array.jsArrayOf
import js.array.toList
import web.components.ShadowRoot
import web.cssom.CSSStyleSheet
import web.dom.Document
import web.dom.DocumentOrShadowRoot
import web.dom.ParentNode
import web.dom.document
import web.html.HTMLLinkElement
import web.html.HtmlTagName
import web.url.URL

/**
 * Adopts [sheets] on top of the ones this shadow root already has.
 *
 * [io.github.shijianjs.ktjs.dom.webcomponent.attachStyledShadow] takes its sheets at attach time, which
 * is right for the sheet a component class owns; this is for the second one, the one a page or a
 * caller adds later (a per-page rule, a third-party theme supplied as a constructed sheet).
 *
 * Adoption appends, never replaces: handing over the array as it stands would drop the reset or the
 * component's own sheet, and the element would go unstyled with no error.
 */
fun ShadowRoot.adoptSheets(vararg sheets: CSSStyleSheet): ShadowRoot {
    if (sheets.isEmpty()) return this
    adoptedStyleSheets = jsArrayOf(*(adoptedStyleSheets.toList() + sheets.toList()).toTypedArray())
    return this
}

/**
 * Links [hrefs] into this shadow tree — the way a stylesheet that ships as a *file* gets here.
 *
 * A `<link rel="stylesheet">` inside a shadow root styles that tree and nothing else, and the browser
 * resolves everything the file says against the link's own URL: relative `url(…)` values, `@import`s,
 * a font's `src`. That is why this is the default path for somebody else's CSS — copying the rule
 * text into a constructed sheet instead (`new CSSStyleSheet().replaceSync(...)`) throws that base
 * URL away, drops every `@import` (the spec ignores them), and leaves `url(…)` to be rewritten by
 * hand.
 *
 * Two consequences worth knowing: a link does not block the shadow tree's first paint, so a
 * stylesheet that arrives late shows one unstyled frame (adopt a constructed sheet instead when it
 * matters); and the same href linked into several trees is one underlying sheet, so it costs a
 * request per tree at most, usually none.
 *
 * Returns the elements, for a caller that wants to wait for `load` or remove one.
 */
fun ShadowRoot.linkSheets(vararg hrefs: String): Array<HTMLLinkElement> {
    val links = hrefs.map { href ->
        HtmlTagName.link {
            rel = "stylesheet"
            this.href = href
        }
    }
    links.forEach(::append)
    return links.toTypedArray()
}

/**
 * Links [hrefs] into the document — for the declarations that are global by nature.
 *
 * Design tokens, `@font-face` and `@property` are document-level: rules in a shadow tree can read a
 * custom property that is defined on `:root` (custom properties inherit across a shadow boundary, so
 * every `var(…)` inside resolves), but a shadow tree cannot register one for the page, and
 * `@property` in a shadow tree's sheet does not register at all.
 *
 * Idempotent by href: a sheet the page already links (the usual case — `index.html` carries it) is
 * left alone, so calling this from a library's `install()` cannot double-load a 240 KB theme.
 * Returns the elements it created, which is empty when every href was already there.
 */
fun Document.installSheets(vararg hrefs: String): Array<HTMLLinkElement> {
    val present = linkedSheetHrefs() + declaredLinkHrefs()
    val links = hrefs
        .map { URL(it, baseURI).href }
        .filterNot { it in present }
        .map { href ->
            HtmlTagName.link {
                rel = "stylesheet"
                this.href = href
            }
        }
    links.forEach(head::appendChild)
    return links.toTypedArray()
}

/**
 * The absolute href of the document stylesheet whose URL contains [hrefFragment], or `null`.
 *
 * The fragment form exists because a page cannot always spell the URL it linked — a bundler hashes
 * it, a server mounts it under a path the demo does not know. `StyleSheet.href` is the browser's
 * absolute URL, which is what a shadow tree needs.
 */
fun Document.stylesheetHref(hrefFragment: String): String? {
    val sheets = styleSheets
    for (index in 0 until sheets.length) {
        val href = sheets.item(index)?.href ?: continue
        if (href.contains(hrefFragment)) return href
    }
    return null
}

/**
 * Re-hosts the document stylesheet matching [hrefFragment] in this shadow tree, returning the link
 * now standing in for it — `null` when the page never linked such a sheet.
 *
 * This is the whole of "document styles never cross a shadow boundary", and the reason it does not
 * copy rule text: the fragment is only used to *find* the sheet, then the shadow tree links the
 * found href and the browser does the rest. Tokens the sheet defines on `:root` keep working
 * through inheritance from the document root.
 *
 * Idempotent: the link is returned without adding a second one when this tree already carries the
 * same href, so a page that re-hosts on every render costs nothing after the first.
 *
 * A sheet that only ever exists inside a shadow tree — nothing links it on the page — is out of
 * reach here; that case is the one that needs rules copied and `:root` re-pointed at `:host`.
 */
fun ShadowRoot.rehostLinkedSheet(hrefFragment: String): HTMLLinkElement? {
    val href = document.stylesheetHref(hrefFragment) ?: return null
    existingLink(href)?.let { return it }
    return linkSheets(href).single()
}

/** The hrefs of the sheets already loaded into this tree. */
private fun DocumentOrShadowRoot.linkedSheetHrefs(): List<String> {
    val sheets = styleSheets
    val hrefs = ArrayList<String>(sheets.length)
    for (index in 0 until sheets.length) {
        sheets.item(index)?.href?.let(hrefs::add)
    }
    return hrefs
}

/** The link this tree already carries for [href], if any. */
private fun ParentNode.existingLink(href: String): HTMLLinkElement? {
    val links = querySelectorAll("link[rel=stylesheet]")
    for (index in 0 until links.length) {
        val link = links.item(index) as? HTMLLinkElement ?: continue
        if (link.href == href) return link
    }
    return null
}

/** The hrefs of `<link rel="stylesheet">` elements in this tree, loaded or still in flight. */
private fun ParentNode.declaredLinkHrefs(): List<String> {
    val links = querySelectorAll("link[rel=stylesheet]")
    val hrefs = ArrayList<String>(links.length)
    for (index in 0 until links.length) {
        val href = (links.item(index) as? HTMLLinkElement)?.href ?: continue
        hrefs += href
    }
    return hrefs
}
