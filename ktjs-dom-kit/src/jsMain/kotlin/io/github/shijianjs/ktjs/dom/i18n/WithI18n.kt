package io.github.shijianjs.ktjs.dom.i18n

/**
 * A component that owns its copy: it declares the [i18nBinder] its nodes are registered with.
 *
 * That declaration is the whole interface. There is nothing to implement and nothing to pass down: the
 * registrations are page-wide ([Bindings]) and the active language is one fact about the page, so
 * a single `I18nBinder.applyTranslation(lang)` reaches every component's nodes, however deep. A
 * component created after the switch is even simpler — its blocks run at binding time with the
 * language already in force, so it never needs a second pass.
 *
 * ```kotlin
 * class OverviewPage : DemoPage() {
 *     override val i18nBinder: I18nBinder<OverviewTexts> = I18nBinder(overviewTexts)
 * }
 * ```
 *
 * `i18nBinder` is star-projected here on purpose: it lets a **non-generic** supertype (`Page`, a page
 * base class, `CustomElementAdapter`) require the member, while the implementor still overrides it with
 * its own `I18nBinder<Copy>` and keeps `i18nBinder { textContent = it.intro }` fully typed — an
 * `I18nBinder<OverviewTexts>` is an `I18nBinder<*>`.
 */
interface WithI18n {
    /** The binder this component registers its nodes with. */
    val i18nBinder: I18nBinder<*>
}
