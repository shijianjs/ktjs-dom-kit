package io.github.shijianjs.ktjs.dom.element

import io.github.shijianjs.ktjs.dom.webcomponent.attachStyledShadow
import js.reflect.unsafeCast
import kotlin.js.JsAny
import web.cssom.PropertyName
import web.cssom.StandardProperties
import web.html.HTMLElement

/**
 * This element's inline style, typed.
 *
 * `HTMLElement.style` comes from lib.dom, where every property is a plain `String`. [StandardProperties] is
 * cssom's view of the very same `CSSStyleDeclaration` object, so this is a cast to a richer
 * interface over the same data — it lets a component write its own box and colours with real types
 * (`Display.flex`, `1.5.rem`, `Color(…)`, `Padding(top, horizontal, bottom)`) instead of hand-built
 * strings:
 *
 * ```kotlin
 * card.inlineStyle.apply {
 *     display = Display.flex
 *     padding = Padding(1.5.rem)
 *     borderRadius = 1.rem
 * }
 * ```
 *
 * Style belongs here, on the node that owns it. A stylesheet is for what inline styles cannot say
 * (`:hover`, `::before`, media queries) — see [attachStyledShadow] — and adoption is for what
 * several components really share — the same call with more sheets.
 *
 * Custom properties are the one thing this cast cannot express: `PropertyName<T>` models them as
 * an index access, and `CSSStyleDeclaration` serves index access for its supported property names
 * only, so `inlineStyle[name] = value` is a silent no-op and `inlineStyle[name]` is `undefined`.
 * Use [setCustomProperty] / [getCustomProperty] instead; the module's tests pin down what each
 * path actually does against a real `CSSStyleDeclaration`.
 */
val HTMLElement.inlineStyle: StandardProperties
    get() = unsafeCast(style)

/**
 * Writes the custom property [name] with [value], or removes it when [value] is `null`.
 *
 * A plain typed write does not reach the declaration: `StandardProperties.set` compiles to
 * `style[name] = value`, and a `CSSStyleDeclaration` only serves index access for *supported*
 * property names — `--*` is not one of them, so the write is silently dropped. `setProperty` is
 * the call that reaches it, and it takes two strings; the value keeps its type here and is
 * serialised on the way in.
 *
 * ```kotlin
 * card.setCustomProperty(CardCustomProperties.BACKGROUND, var(LumoCustomProperties.SURFACE))
 * ```
 */
fun <T : JsAny> HTMLElement.setCustomProperty(name: PropertyName<T>, value: T?) {
    if (value == null) style.removeProperty(name.toString()) else style.setProperty(name.toString(), value.toString())
}

/**
 * Reads the custom property [name], or `null` when the declaration has no value for it.
 *
 * The typed index reads `undefined` for every custom property (same reason as [setCustomProperty]),
 * so this reads `getPropertyValue` and turns its empty string back into `null`.
 */
inline fun <T : JsAny> HTMLElement.getCustomProperty(name: PropertyName<T>): T? {
    val value = style.getPropertyValue(name.toString())
    return if (value.isEmpty()) null else unsafeCast(value)
}
