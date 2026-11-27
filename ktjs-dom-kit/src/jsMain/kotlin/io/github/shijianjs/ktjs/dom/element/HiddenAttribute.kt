package io.github.shijianjs.ktjs.dom.element

import io.github.shijianjs.ktjs.dom.attribute.Attribute
import io.github.shijianjs.ktjs.dom.attribute.booleanAttribute
import web.html.HTMLElement

/**
 * `hidden` as a boolean, for the write path.
 *
 * The platform property is `web.html.Hidden` — a union of `Hidden.true` / `Hidden.false` /
 * `Hidden.untilFound` — so a plain condition cannot be assigned to it, and the usual workaround
 * (`toggleAttribute("hidden", …)`) spells the attribute name as a string. This is the typed boolean
 * view of that attribute: `hiddenAttr.value = condition` sets `hidden=""` or removes it, and the
 * property still reads `Hidden.true` afterwards because the attribute reflects into it.
 *
 * It is a view, not a second state: nothing is stored here, every read goes to the element.
 */
val HTMLElement.hiddenAttr: Attribute<Boolean>
    get() = booleanAttribute("hidden")
