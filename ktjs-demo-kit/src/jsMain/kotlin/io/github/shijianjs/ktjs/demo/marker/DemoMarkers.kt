package io.github.shijianjs.ktjs.demo.marker

import io.github.shijianjs.ktjs.dom.attribute.Attribute
import io.github.shijianjs.ktjs.dom.attribute.dataAttribute
import io.github.shijianjs.ktjs.dom.attribute.dataBooleanAttribute
import web.html.HTMLElement

/**
 * The `data-*` hooks every demo page uses, declared once for the whole shell.
 *
 * These attributes are a contract with readers that are not Kotlin: the CSS that selects the page's
 * chrome, the end-to-end suites (`[data-test='grid-basic']`, `[data-route='…']`), and the shell itself
 * reading `data-action` back off the item a menu hands over. Written as `dataset["route"]` at each
 * call site, the name exists in dozens of places and a typo compiles and silently selects nothing;
 * declared here it exists once, and the call site is `dataRouteAttr.value = …`.
 *
 * Nothing here changes what the markup says — the attribute names are the published ones.
 */

/** The route a drawer entry or overview card navigates to. */
val HTMLElement.dataRouteAttr: Attribute<String>
    get() = dataAttribute("route")

/** What a clicked control does, looked up in the page's own action table. */
val HTMLElement.dataActionAttr: Attribute<String>
    get() = dataAttribute("action")

/** Which menu a top-bar button opens: `docs` / `lang` / `theme`. */
val HTMLElement.dataMenuAttr: Attribute<String>
    get() = dataAttribute("menu")

/** The end-to-end hook: one stable name per example, e.g. `grid-basic`. */
val HTMLElement.dataTestAttr: Attribute<String>
    get() = dataAttribute("test")

/** Which view the host is showing, where a page has more than one (`data-view="dayGridMonth"`). */
val HTMLElement.dataViewAttr: Attribute<String>
    get() = dataAttribute("view")

/** Marks the element a library is mounted into; read by `[data-canvas]`. */
val HTMLElement.dataCanvasAttr: Attribute<Boolean>
    get() = dataBooleanAttribute("canvas")

/** Marks the element that reports the page's run-time state; read by `[data-status]`. */
val HTMLElement.dataStatusAttr: Attribute<Boolean>
    get() = dataBooleanAttribute("status")

/** Marks the event log of a page; read by `[data-log]`. */
val HTMLElement.dataLogAttr: Attribute<Boolean>
    get() = dataBooleanAttribute("log")
