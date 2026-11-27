package io.github.shijianjs.ktjs.dom.i18n

/**
 * A component that owns its copy: it holds the site's [i18nBinder] and rewrites itself on a language
 * switch.
 *
 * Declaring the binder is the implementor's whole job — nothing here registers a walk, because the
 * registrations are page-wide (see [Bindings]) and the container's single
 * `I18nBinder.applyTranslation(lang)` reaches every component's nodes, however deep. The default
 * [applyTranslation] is the other direction, for a component switching *itself*, and the hook a
 * component overrides when it has copy no node carries:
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

    /** Rewrites every string this component owns to [lang]. */
    fun applyTranslation(lang: Lang) {
        i18nBinder.apply(lang)
    }
}
