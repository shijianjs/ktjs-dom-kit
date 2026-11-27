package io.github.shijianjs.ktjs.demo.i18n

import io.github.shijianjs.ktjs.dom.i18n.Lang
import io.github.shijianjs.ktjs.dom.i18n.Localized

/**
 * Every string the layout and the navigation show, in one language.
 *
 * The site keeps one instance per language (`englishSite` / `chineseSite` … in the application), each
 * saying which language it is in [i18nLang]; [Translations] gathers them into one table without being
 * told the language again. A new language is one more instance there plus one in
 * `LanguageState.languages`, and no existing string is touched. Body copy of a page is not here:
 * each page owns its own text class the same way.
 *
 * The menu bars use fixed nouns for their buttons ([languageLabel], [themeLabel], [docsLabel]) and put
 * the current value in the menu itself, so opening and choosing never resizes the navbar.
 *
 * [groupTitles] and [pageTitles] are keyed by the stable ids of [Group] and [Entry]; an id missing
 * from the map falls back to the id itself, so a new page shows up in the navigation before its
 * translation lands.
 */
class SiteTexts(
    override val i18nLang: Lang,
    val siteTitle: String,
    /** Label of this language, shown as the entry in the language menu. */
    val langLabel: String,
    /** Button that opens the language menu. */
    val languageLabel: String,
    /** Button that opens the theme menu. */
    val themeLabel: String,
    /** Button that opens the link menu. */
    val docsLabel: String,
    /** Entry pointing at the documentation site. */
    val siteDocsLabel: String,
    /** Entry pointing at the API reference. */
    val apiLabel: String,
    /** Entry pointing at the source repository. */
    val sourceLabel: String,
    val lightLabel: String,
    val darkLabel: String,
    /** Theme entry that follows the browser's `prefers-color-scheme`. */
    val systemLabel: String,
    val groupTitles: Map<String, String>,
    val pageTitles: Map<String, String>,
) : Localized
