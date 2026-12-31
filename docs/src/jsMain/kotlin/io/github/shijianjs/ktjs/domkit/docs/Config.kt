package io.github.shijianjs.ktjs.domkit.docs

import io.github.shijianjs.ktjs.docusaurus.config.Config
import io.github.shijianjs.ktjs.docusaurus.config.Directions
import io.github.shijianjs.ktjs.docusaurus.config.I18nConfig
import io.github.shijianjs.ktjs.docusaurus.config.I18nLocaleConfig
import io.github.shijianjs.ktjs.docusaurus.config.MarkdownConfig
import io.github.shijianjs.ktjs.docusaurus.config.PluginConfig
import io.github.shijianjs.ktjs.docusaurus.config.PluginOptions
import io.github.shijianjs.ktjs.docusaurus.config.PresetConfig
import io.github.shijianjs.ktjs.docusaurus.config.ReportingSeverities
import io.github.shijianjs.ktjs.docusaurus.config.StringOrDouble
import io.github.shijianjs.ktjs.docusaurus.config.StringOrFalse
import io.github.shijianjs.ktjs.docusaurus.plugins.contentdocs.DocsOptions
import io.github.shijianjs.ktjs.docusaurus.plugins.themeclassic.StringOrStringArray
import io.github.shijianjs.ktjs.docusaurus.plugins.themeclassic.ThemeClassicOptions
import io.github.shijianjs.ktjs.docusaurus.presets.BlogOptionsOrFalse
import io.github.shijianjs.ktjs.docusaurus.presets.DocsOptionsOrFalse
import io.github.shijianjs.ktjs.docusaurus.presets.classicPreset
import io.github.shijianjs.ktjs.docusaurus.sidebars.SidebarCategoryLink
import io.github.shijianjs.ktjs.docusaurus.sidebars.SidebarCategoryLinkTypes
import io.github.shijianjs.ktjs.docusaurus.sidebars.SidebarItem
import io.github.shijianjs.ktjs.docusaurus.sidebars.SidebarItemTypes
import io.github.shijianjs.ktjs.docusaurus.sidebars.SidebarsConfig
import io.github.shijianjs.ktjs.docusaurus.theme.ColorModes
import io.github.shijianjs.ktjs.docusaurus.theme.Footer
import io.github.shijianjs.ktjs.docusaurus.theme.FooterStyles
import io.github.shijianjs.ktjs.docusaurus.theme.MermaidTheme
import io.github.shijianjs.ktjs.docusaurus.theme.MermaidThemeByColorMode
import io.github.shijianjs.ktjs.docusaurus.theme.MermaidThemeConfig
import io.github.shijianjs.ktjs.docusaurus.theme.NavbarItem
import io.github.shijianjs.ktjs.docusaurus.theme.NavbarItemPositions
import io.github.shijianjs.ktjs.docusaurus.theme.NavbarItemTypes
import io.github.shijianjs.ktjs.docusaurus.theme.NavbarLogo
import io.github.shijianjs.ktjs.docusaurus.theme.PrismThemes
import io.github.shijianjs.ktjs.docusaurus.theme.SimpleFooter
import io.github.shijianjs.ktjs.docusaurus.theme.ThemeConfig
import js.objects.Record
import js.objects.unsafeJso
import kotlin.js.JsAny
import kotlin.js.JsExport
import kotlin.js.JsName
import kotlin.js.unsafeCast

private const val REPOSITORY = "https://github.com/shijianjs/ktjs-dom-kit"

private const val SITE_URL = "https://shijianjs.github.io"

/**
 * Where the site is served from: the GitHub Pages root. `pagesSite` puts the documentation here and
 * the API reference under `/api/`.
 */
private const val SITE_BASE_URL = "/ktjs-dom-kit/"

/**
 * The API reference sits next to the documentation on the same Pages deployment.
 *
 * A full URL rather than a path: it is not a route of this Docusaurus build, and Docusaurus reports
 * an absolute internal path (`/ktjs-dom-kit/api/`) as a broken link. A full URL is treated as
 * external, and it also survives the locale prefixes, where a relative link would resolve to nothing.
 */
private const val API_URL = "$SITE_URL$SITE_BASE_URL" + "api/"

/**
 * The site configuration, imported by the generated `docusaurus.config.mjs`.
 *
 * Everything a `docusaurus.config.ts` can express is a Kotlin value here; the Gradle plugin turns
 * the exported function into the default export Docusaurus loads.
 */
@JsExport
fun docusaurusConfig(): Config = unsafeJso {
    title = "ktjs-dom-kit"
    tagline = "DOM helpers for Kotlin/JS"
    url = SITE_URL
    baseUrl = SITE_BASE_URL
    favicon = "img/ktjs-dom-kit-logo.svg"
    trailingSlash = true
    // A broken internal link fails the build instead of shipping a 404 to the Pages site.
    onBrokenLinks = ReportingSeverities.`throw`

    // ```mermaid fences render as diagrams. Two halves, and both are needed: this flag is what
    // compiles the fence into a `<Mermaid>` element, and the theme registered below is what provides
    // that element in the browser.
    markdown = unsafeJso<MarkdownConfig> {
        mermaid = true
    }

    // The kit's element bundle is loaded from here after every route change; see `ClientModule.kt`.
    // Mermaid 13 draws its SVG through its own writer and no longer depends on `d3` /
    // `d3-transition`, so no side-effect import is needed alongside it.
    clientModules = arrayOf("./client-module.mjs")

    // English is the source language; every page under `src/jsMain/resources` has a translation in
    // `i18n/zh-Hans/`, in the directory owned by the plugin that serves it.
    i18n = unsafeJso<I18nConfig> {
        defaultLocale = "en"
        locales = arrayOf("en", "zh-Hans")
        localeConfigs = unsafeJso<LocaleConfigs> {
            en = unsafeJso<I18nLocaleConfig> {
                label = "English"
                direction = Directions.ltr
                htmlLang = "en"
            }
            zhHans = unsafeJso<I18nLocaleConfig> {
                label = "简体中文"
                direction = Directions.ltr
                htmlLang = "zh-Hans"
            }
        }.unsafeCast<Record<JsAny, I18nLocaleConfig>>()
    }

    // `@docusaurus/theme-mermaid` provides `@theme/Mermaid`, the element a ```mermaid fence
    // compiles into. Its palette and look are site configuration (`themeConfig.mermaid` below).
    // The empty options object is not decoration: the wrapper this site builds against
    // (`3.10.2-kt.2`) turns `PluginConfig(name)` into a one-element array, and Docusaurus' schema
    // accepts only a bare string or an exactly two-element `[name, options]` tuple — the
    // one-argument form fails at config load with "Bad Docusaurus theme value themes[0]". Once a
    // wrapper carrying the fix is released the bare name is enough again.
    themes = arrayOf<PluginConfig?>(
        PluginConfig("@docusaurus/theme-mermaid", unsafeJso<PluginOptions> { }),
    )

    presets = arrayOf<PresetConfig?>(
        classicPreset(
            unsafeJso {
                docs = DocsOptionsOrFalse(
                    unsafeJso<DocsOptions> {
                        // Generated by the Gradle plugin from `sidebars()` below.
                        sidebarPath = StringOrFalse("sidebars.mjs")
                        // The docs are the whole site, so they sit at the base URL instead of
                        // under an extra `/docs/` segment.
                        routeBasePath = "/"
                        breadcrumbs = true
                    },
                )
                // No blog: a library documents an API, and an empty plugin still builds a blog route.
                blog = BlogOptionsOrFalse(false)
                theme = unsafeJso<ThemeClassicOptions> {
                    customCss = StringOrStringArray("src/css/custom.css")
                }
            },
        ),
    )

    themeConfig = unsafeJso<ThemeConfig> {
        navbar = unsafeJso {
            title = "ktjs-dom-kit"
            // The same file the favicon uses, so the navbar logo costs no extra download; `alt` is
            // left out because the title next to it already names the site.
            logo = unsafeJso<NavbarLogo> {
                src = "img/ktjs-dom-kit-logo.svg"
                width = StringOrDouble(32.0)
                height = StringOrDouble(32.0)
            }
            hideOnScroll = true
            items = arrayOf(
                unsafeJso<NavbarItem> {
                    type = NavbarItemTypes.docSidebar
                    sidebarId = "guide"
                    label = "User guide"
                    position = NavbarItemPositions.left
                },
                // Every published library gets its own section, one sidebar each; the first one is
                // the DOM helpers this repository is named after.
                unsafeJso<NavbarItem> {
                    type = NavbarItemTypes.docSidebar
                    sidebarId = "domKit"
                    label = "DOM kit"
                    position = NavbarItemPositions.left
                },
                unsafeJso<NavbarItem> {
                    type = NavbarItemTypes.docSidebar
                    sidebarId = "wrapperKit"
                    label = "Wrapper kit"
                    position = NavbarItemPositions.left
                },
                unsafeJso<NavbarItem> {
                    type = NavbarItemTypes.docSidebar
                    sidebarId = "demoKit"
                    label = "Demo kit"
                    position = NavbarItemPositions.left
                },
                // How this repository is built, kept apart from how the libraries are used.
                unsafeJso<NavbarItem> {
                    type = NavbarItemTypes.docSidebar
                    sidebarId = "development"
                    label = "Development"
                    position = NavbarItemPositions.left
                },
                unsafeJso<NavbarItem> {
                    type = NavbarItemTypes.localeDropdown
                    position = NavbarItemPositions.right
                },
                unsafeJso<NavbarItem> {
                    label = "API"
                    href = API_URL
                    position = NavbarItemPositions.right
                },
                // A plain link has no `type`: Docusaurus rejects an explicit "default" or "link".
                unsafeJso<NavbarItem> {
                    label = "GitHub"
                    href = REPOSITORY
                    position = NavbarItemPositions.right
                },
            )
        }
        colorMode = unsafeJso {
            defaultMode = ColorModes.light
            respectPrefersColorScheme = true
        }
        docs = unsafeJso {
            sidebar = unsafeJso { hideable = true }
        }
        prism = unsafeJso {
            theme = PrismThemes.github
            darkTheme = PrismThemes.dracula
            additionalLanguages = arrayOf("bash", "kotlin", "json")
        }
        // Both names are mermaid's own and both come from its `redux` family: a white card with a
        // dark outline in light mode, its dark counterpart in dark mode. `MermaidThemes` lists the
        // five older names (default / neutral / dark / forest / base), so these two enter through the
        // factory that wraps a value mermaid defines.
        //
        // `options` is spread into `mermaid.initialize` as `{startOnLoad: false, ...options, theme}`,
        // the theme above winning over anything set here. Mermaid *ignores* a value it does not
        // recognise rather than reporting it, so the palette and `look: 'neo'` are verified in a
        // browser, never by a build.
        mermaid = unsafeJso<MermaidThemeConfig> {
            theme = unsafeJso<MermaidThemeByColorMode> {
                light = MermaidTheme("redux-color")
                dark = MermaidTheme("redux-dark-color")
            }
            options = unsafeJso<MermaidOptions> {
                look = "neo"
            }
        }
        footer = Footer(
            unsafeJso<SimpleFooter> {
                style = FooterStyles.dark
                links = arrayOf(
                    unsafeJso {
                        label = "API"
                        href = API_URL
                    },
                    unsafeJso {
                        label = "GitHub"
                        href = REPOSITORY
                    },
                )
                copyright = "Built with Docusaurus from a Kotlin/JS project."
            },
        )
    }
}

/**
 * The sidebars, imported by the generated `sidebars.mjs`.
 *
 * One id-matched sidebar per section; the navbar links to each by id. Doc ids are file paths without
 * the extension (`dom-kit/overview` is `docs/dom-kit/overview.md`).
 *
 * Every content directory is a category whose label links to a `generated-index` page, so the parent
 * directory has a landing page of its own instead of just listing its children flat. The slug is
 * explicit because the default derives from the label, which is translated. Only categories carry a
 * label here; docs keep their own translated labels.
 */
@JsExport
fun sidebars(): SidebarsConfig = unsafeJso<Sidebars> {
    guide = arrayOf<SidebarItem>(
        unsafeJso {
            type = SidebarItemTypes.doc
            id = "intro"
        },
        unsafeJso {
            type = SidebarItemTypes.category
            label = "Guide"
            collapsed = false
            link = unsafeJso<SidebarCategoryLink> {
                type = SidebarCategoryLinkTypes.generatedIndex
                slug = "category/guide"
            }
            items = arrayOf(
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "guide/getting-started"
                },
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "guide/demo"
                },
            )
        },
    )
    domKit = arrayOf<SidebarItem>(
        unsafeJso {
            type = SidebarItemTypes.category
            label = "DOM kit"
            collapsed = false
            link = unsafeJso<SidebarCategoryLink> {
                type = SidebarCategoryLinkTypes.generatedIndex
                slug = "category/dom-kit"
            }
            items = arrayOf(
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "dom-kit/overview"
                },
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "dom-kit/elements"
                },
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "dom-kit/custom-elements"
                },
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "dom-kit/attributes"
                },
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "dom-kit/styling"
                },
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "dom-kit/css-sheet"
                },
            )
        },
    )
    wrapperKit = arrayOf<SidebarItem>(
        unsafeJso {
            type = SidebarItemTypes.category
            label = "Wrapper kit"
            collapsed = false
            link = unsafeJso<SidebarCategoryLink> {
                type = SidebarCategoryLinkTypes.generatedIndex
                slug = "category/wrapper-kit"
            }
            items = arrayOf(
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "wrapper-kit/overview"
                },
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "wrapper-kit/attributes"
                },
            )
        },
    )
    demoKit = arrayOf<SidebarItem>(
        unsafeJso {
            type = SidebarItemTypes.category
            label = "Demo kit"
            collapsed = false
            link = unsafeJso<SidebarCategoryLink> {
                type = SidebarCategoryLinkTypes.generatedIndex
                slug = "category/demo-kit"
            }
            items = arrayOf(
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "demo-kit/overview"
                },
                unsafeJso {
                    type = SidebarItemTypes.doc
                    id = "demo-kit/pages"
                },
            )
        },
    )
    development = arrayOf<SidebarItem>(
        unsafeJso {
            type = SidebarItemTypes.autogenerated
            dirName = "development"
        },
    )
}.unsafeCast<SidebarsConfig>()

/** The locale record the site declares; keys must match the ids in `Config.i18n.locales`. */
private external interface LocaleConfigs {
    var en: I18nLocaleConfig?

    @JsName("zh-Hans")
    var zhHans: I18nLocaleConfig?
}

/**
 * The one key this site sets in mermaid's `Config`; upstream type is the whole `mermaidAPI.Config`,
 * which the wrapper leaves opaque. Declared rather than built from a raw object literal so the key
 * name and the value are checked here — add a property per key this site needs.
 */
private external interface MermaidOptions {
    var look: String
}

/** The sidebar record: one property per sidebar id. */
private external interface Sidebars {
    var guide: Array<SidebarItem>?

    var domKit: Array<SidebarItem>?

    var wrapperKit: Array<SidebarItem>?

    var demoKit: Array<SidebarItem>?

    var development: Array<SidebarItem>?
}
