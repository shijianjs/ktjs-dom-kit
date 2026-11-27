package io.github.shijianjs.ktjs.dom.demo

import io.github.shijianjs.ktjs.demo.nav.DemoMenu
import io.github.shijianjs.ktjs.demo.nav.Entry
import io.github.shijianjs.ktjs.demo.nav.Group
import io.github.shijianjs.ktjs.dom.demo.page.attribute.AttributePage
import io.github.shijianjs.ktjs.dom.demo.page.elements.ElementsPage
import io.github.shijianjs.ktjs.dom.demo.page.overview.OverviewPage
import io.github.shijianjs.ktjs.dom.demo.page.styling.StylingPage
import io.github.shijianjs.ktjs.dom.demo.page.webcomponent.WebComponentPage
import io.github.shijianjs.ktjs.dom.element.invoke

object SiteMenu {

    /** Version the page reports; keep it the module's `version`. */
    const val VERSION: String = "0.1.0"

    /** The documentation site of this kit; its guide pages describe the very demo next to it. */
    const val DOCS_URL: String = "https://shijianjs.github.io/ktjs-dom-kit/"

    /** Dokka entry point of the API reference, deployed next to the docs site. */
    const val API_URL: String = "https://shijianjs.github.io/ktjs-dom-kit/api/"

    /** Source repository, linked from the navbar's link menu. */
    const val SOURCE_URL: String = "https://github.com/shijianjs/ktjs-dom-kit"

    /** Group ids; `SiteTexts.groupTitles` is keyed by these. */
    object Groups {
        const val COMPONENTS: String = "components"
        const val DOM: String = "dom"
        const val OVERVIEW: String = "overview"
    }

    /** Page ids; the router keys pages by them, `SiteTexts.pageTitles` is keyed by these. */
    object Pages {
        const val ATTRIBUTES: String = "attributes"
        const val CUSTOM_ELEMENTS: String = "custom-elements"
        const val ELEMENTS: String = "elements"
        const val OVERVIEW: String = "overview"
        const val STYLESHEETS: String = "stylesheets"
    }

    private val overview: Group = Group(Groups.OVERVIEW, "lucide:home")

    private val dom: Group = Group(Groups.DOM, "lucide:layers")

    private val components: Group = Group(Groups.COMPONENTS, "lucide:package")

    /**
     * The site: one entry per page. Adding a page means one entry here and its titles in
     * [SiteTexts]; the sidebar, the breadcrumb and the router all derive from this list.
     */
    val menu: DemoMenu = DemoMenu(
        listOf(
            Entry(Pages.OVERVIEW, overview, "lucide:sparkles") { OverviewPage.NAME() },
            Entry(Pages.ELEMENTS, dom, "lucide:code-xml") { ElementsPage.NAME() },
            Entry(Pages.ATTRIBUTES, dom, "lucide:tags") { AttributePage.NAME() },
            Entry(Pages.STYLESHEETS, dom, "lucide:paintbrush") { StylingPage.NAME() },
            Entry(Pages.CUSTOM_ELEMENTS, components, "lucide:puzzle") { WebComponentPage.NAME() },
        ),
    )
}
