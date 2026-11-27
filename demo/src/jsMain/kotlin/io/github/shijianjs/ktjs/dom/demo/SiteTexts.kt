package io.github.shijianjs.ktjs.dom.demo

import io.github.shijianjs.ktjs.demo.i18n.SiteTexts as Copy
import io.github.shijianjs.ktjs.dom.i18n.Langs
import io.github.shijianjs.ktjs.dom.i18n.Translations

object SiteTexts {

    /**
     * Every string the layout and the navigation show, in English.
     *
     * One object per language, declared once in [translations]; adding a language is one more entry there
     * plus one in `LanguageState.languages`, and no existing string is touched.
     */
    private val englishSite: Copy = Copy(
        i18nLang = Langs.EN,
        siteTitle = "ktjs-dom-kit",
        langLabel = "English",
        languageLabel = "Language",
        themeLabel = "Theme",
        docsLabel = "Docs",
        siteDocsLabel = "Documentation",
        apiLabel = "API reference",
        sourceLabel = "GitHub",
        lightLabel = "Light",
        darkLabel = "Dark",
        systemLabel = "Follow browser",
        groupTitles = mapOf(
            SiteMenu.Groups.OVERVIEW to "Getting started",
            SiteMenu.Groups.DOM to "DOM",
            SiteMenu.Groups.COMPONENTS to "Custom elements",
        ),
        pageTitles = mapOf(
            SiteMenu.Pages.OVERVIEW to "Overview",
            SiteMenu.Pages.ELEMENTS to "Elements",
            SiteMenu.Pages.ATTRIBUTES to "Attributes",
            SiteMenu.Pages.STYLESHEETS to "Stylesheets",
            SiteMenu.Pages.CUSTOM_ELEMENTS to "Custom elements",
        ),
    )

    private val chineseSite: Copy = Copy(
        i18nLang = Langs.ZH_HANS,
        siteTitle = "ktjs-dom-kit",
        langLabel = "中文",
        languageLabel = "语言",
        themeLabel = "外观",
        docsLabel = "文档",
        siteDocsLabel = "使用文档",
        apiLabel = "API 文档",
        sourceLabel = "GitHub 仓库",
        lightLabel = "亮色",
        darkLabel = "暗色",
        systemLabel = "跟随浏览器",
        groupTitles = mapOf(
            SiteMenu.Groups.OVERVIEW to "开始",
            SiteMenu.Groups.DOM to "DOM",
            SiteMenu.Groups.COMPONENTS to "自定义元素",
        ),
        pageTitles = mapOf(
            SiteMenu.Pages.OVERVIEW to "概览",
            SiteMenu.Pages.ELEMENTS to "元素创建",
            SiteMenu.Pages.ATTRIBUTES to "属性绑定",
            SiteMenu.Pages.STYLESHEETS to "样式表",
            SiteMenu.Pages.CUSTOM_ELEMENTS to "自定义元素",
        ),
    )

    /** The layout's strings, one entry per registered language. */
    val translations: Translations<Copy> = Translations(englishSite, chineseSite)
}
