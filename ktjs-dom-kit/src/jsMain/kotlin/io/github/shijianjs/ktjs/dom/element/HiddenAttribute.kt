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
 * The property itself is not a second state: `element.hidden = Hidden.true` writes exactly the same
 * attribute and hides the element just the same — it is only the `Boolean` a Kotlin condition has
 * that the union cannot take. One value is therefore out of this view's range: `Hidden.untilFound`
 * (`hidden="until-found"`, hide but keep findable) reads here as `true`, because the attribute is
 * present, and writing `true` normalises it to `hidden=""`. A site that wants *until-found* writes
 * the property directly.
 *
 * It is a view, not a second state: nothing is stored here, every read goes to the element.
 */
val HTMLElement.hiddenAttr: Attribute<Boolean>
    get() = booleanAttribute("hidden")
