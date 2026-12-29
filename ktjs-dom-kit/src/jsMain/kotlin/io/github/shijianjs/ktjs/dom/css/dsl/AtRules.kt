package io.github.shijianjs.ktjs.dom.css.dsl

import js.objects.unsafeJso
import kotlin.js.JsAny
import web.cssom.AtRules
import web.cssom.Rules
import web.cssom.Selector
import web.cssom.supports
import web.cssom.set

/**
 * `@supports <condition> { … }` — the one at-rule the wrappers do not wrap.
 *
 * cssom already has `@media(query) { … }` as a context-parameter helper (plus `@container`,
 * `@font-face`, `@view-transition`), so those are used directly; `web.cssom.AtRules` types every
 * at-rule keyword (`media`, `supports`, `layer`, `page`, …) as an `AtRules` constant. cssom has no
 * supports-condition type, so `SupportsQuery` (in this package) mirrors `MediaQuery`: typed
 * declarations plus `and` / `or` / `not`.
 *
 * ```kotlin
 * cssSheet {
 *     `@media`(MediaType.screen and maxWidth(576.px)) {
 *         actionsClass { flexDirection = FlexDirection.column }
 *     }
 *     supports(
 *         supportsDeclaration(PropertyName.backgroundClip, BackgroundClip.text) or
 *             supportsDeclaration(webkitBackgroundClipName, BackgroundClip.text),
 *     ) {
 *         titleClass { backgroundClip = BackgroundClip.text }
 *     }
 * }
 * ```
 */
fun <T : JsAny> Rules<T>.supports(
    query: SupportsQuery,
    block: T.() -> Unit,
) {
    this[Selector("${AtRules.supports} $query")] = unsafeJso(block)
}
