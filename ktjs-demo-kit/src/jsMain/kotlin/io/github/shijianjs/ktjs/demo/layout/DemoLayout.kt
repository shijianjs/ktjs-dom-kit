package io.github.shijianjs.ktjs.demo.layout

import io.github.shijianjs.ktjs.demo.style.Palette
import io.github.shijianjs.ktjs.demo.style.RESET
import io.github.shijianjs.ktjs.demo.style.Theme
import io.github.shijianjs.ktjs.vaadin.theme.PageTheme
import io.github.shijianjs.ktjs.vaadin.VaadinTagName
import io.github.shijianjs.ktjs.vaadin.themablemixin.addTheme
import io.github.shijianjs.ktjs.vaadin.themablemixin.setTheme
import io.github.shijianjs.ktjs.vaadin.horizontallayout.HorizontalLayoutVariants
import io.github.shijianjs.ktjs.vaadin.menubar.MenuBarVariants
import io.github.shijianjs.ktjs.vaadin.verticallayout.VerticalLayoutVariants
import io.github.shijianjs.ktjs.dom.i18n.Lang
import io.github.shijianjs.ktjs.dom.i18n.LanguageState
import io.github.shijianjs.ktjs.demo.i18n.SiteTexts
import io.github.shijianjs.ktjs.demo.marker.dataActionAttr
import io.github.shijianjs.ktjs.demo.marker.dataMenuAttr
import io.github.shijianjs.ktjs.demo.marker.dataRouteAttr
import io.github.shijianjs.ktjs.dom.i18n.Translations
import io.github.shijianjs.ktjs.dom.i18n.code
import io.github.shijianjs.ktjs.demo.nav.DemoMenu
import io.github.shijianjs.ktjs.demo.nav.Entry
import io.github.shijianjs.ktjs.demo.nav.Group
import io.github.shijianjs.ktjs.demo.nav.Page
import io.github.shijianjs.ktjs.demo.nav.Router
import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
import io.github.shijianjs.ktjs.dom.element.hiddenAttr
import io.github.shijianjs.ktjs.dom.element.inlineStyle
import io.github.shijianjs.ktjs.dom.webcomponent.CustomElementAdapter
import io.github.shijianjs.ktjs.dom.webcomponent.attachStyledShadow
import io.github.shijianjs.ktjs.iconify.IconifyIconElement
import io.github.shijianjs.ktjs.iconify.StringOrIconifyIcon
import io.github.shijianjs.ktjs.iconify.createDecorativeIcon
import io.github.shijianjs.ktjs.vaadin.applayout.AppLayoutPrimarySections
import io.github.shijianjs.ktjs.vaadin.applayout.AppLayoutSlots
import io.github.shijianjs.ktjs.vaadin.breadcrumbs.BreadcrumbsItemElement
import io.github.shijianjs.ktjs.vaadin.breadcrumbs.pathAttr
import io.github.shijianjs.ktjs.vaadin.button.ButtonVariants
import io.github.shijianjs.ktjs.vaadin.horizontallayout.HorizontalLayoutElement
import io.github.shijianjs.ktjs.vaadin.lumostyles.LumoCustomProperties
import io.github.shijianjs.ktjs.vaadin.lumostyles.registerLumoIcons
import io.github.shijianjs.ktjs.vaadin.lumoutility.LumoUtility
import io.github.shijianjs.ktjs.vaadin.menubar.HTMLElementOrString
import io.github.shijianjs.ktjs.vaadin.menubar.MenuBarElement
import io.github.shijianjs.ktjs.vaadin.menubar.MenuBarEvents
import io.github.shijianjs.ktjs.vaadin.menubar.MenuBarItem
import io.github.shijianjs.ktjs.vaadin.menubar.MenuBarItemElement
import io.github.shijianjs.ktjs.vaadin.menubar.SubMenuItem
import io.github.shijianjs.ktjs.vaadin.menubar.componentElement
import io.github.shijianjs.ktjs.vaadin.sidenav.SideNavItemElement
import io.github.shijianjs.ktjs.vaadin.sidenav.SideNavItemSlots
import io.github.shijianjs.ktjs.vaadin.sidenav.currentAttr
import io.github.shijianjs.ktjs.vaadin.verticallayout.VerticalLayoutElement
import js.objects.unsafeJso
import web.aria.AriaHidden
import web.aria.AriaRole
import web.aria.`true`
import web.aria.link
import web.cssom.integer
import web.cssom.px
import web.cssom.`var`
import web.dom.clickEvent
import web.dom.document
import web.events.EventHandler
import web.events.addHandler
import web.events.addEventListener
import web.html.HTMLAnchorElement
import web.html.HTMLElement
import web.html.HtmlTagName
import web.window.WindowTarget
import web.window._blank
import web.window.window

/**
 * `<ktjs-demo-layout>`: the site frame, built from Vaadin's app layout.
 *
 * The layout owns the geometry that a hand-rolled layout always gets wrong: the navbar spans the whole
 * width on top, the drawer sits under it, and the page scrolls inside the content card — so the window
 * never grows a second scrollbar next to the navigation, and no panel has to fake a sticky position.
 * What the three regions *are* — a card on the page's canvas, the gutter around it, the gap to its
 * neighbour, the width of the drawer — is [LAYOUT_SHEET]'s decision, not a style this class puts on an
 * element.
 *
 * Navigation swaps the single child of the content column and keeps the built pages cached, so state
 * inside a page (typed input, selected rows, opened panels) survives a trip to another page and back.
 * The frame carries no copy of its own beyond what its own nodes are bound to, and a language switch
 * never drops the cache: [LanguageState] rewrites every bound node in one page-wide walk; the frame
 * itself only re-lays what is data rather than a node — the menus, the breadcrumb and the window
 * title.
 *
 * Configuration is handed over in [mount] rather than through a constructor argument, because the
 * browser creates custom elements itself; the element is configured while detached, before it is
 * appended.
 */
class DemoLayout : CustomElementAdapter() {
    private val appLayout = VaadinTagName.appLayout()

    /**
     * The drawer toggle, styled as an icon button: Lumo's default button padding leaves ~10px of blank
     * box on each side of a 24px glyph, which reads as a gap between the toggle and the wordmark rather
     * than as part of it. `theme="icon"` is the button's own variant for exactly one glyph, and
     * [LAYOUT_TOGGLE] removes the box the variant still keeps around it.
     */
    private val drawerToggle = VaadinTagName.drawerToggle {
        ariaLabelProperty = "Toggle navigation"
        addTheme(ButtonVariants.icon)
        classList.add(LAYOUT_TOGGLE)
    }

    /**
     * The site title: an `h1` in the navbar the way every app-layout example puts it, not a box
     * stacked back into the drawer.
     */
    private val siteTitle: HTMLElement = HtmlTagName.h1 { classList.add(LAYOUT_TITLE) }

    /**
     * The mark and the title together are the site's home link.
     *
     * A real `<a href="#/">` rather than a click handler on the `h1`: the browser keeps link behaviour
     * (middle-click, "copy link address", keyboard activation), and the fragment change is exactly what
     * [Router] listens for. `#/` parses to the router's default route, so the link means "home" for any
     * site without knowing which page that is.
     */
    private val siteLink: HTMLAnchorElement = HtmlTagName.a {
        classList.add(LAYOUT_TITLE_LINK)
        href = "#/"
        append(siteTitle)
    }

    private val titleVersion: HTMLElement = HtmlTagName.span { classList.add(LAYOUT_VERSION) }

    /** Left half of the navbar: toggle, optional mark, title, version and breadcrumbs on one line. */
    private val navbarStart: HorizontalLayoutElement = VaadinTagName.horizontalLayout {
        addTheme(HorizontalLayoutVariants.spacing)
        classList.add(LAYOUT_TOPBAR_START, LumoUtility.AlignItems.CENTER)
    }

    /**
     * The navbar's card: the bar keeps no surface of its own and only pads this row, so the row is the
     * white, rounded surface the reader sees, inset by the gutter ([LAYOUT_SHEET]).
     */
    private val navbar: HorizontalLayoutElement = VaadinTagName.horizontalLayout {
        addTheme(HorizontalLayoutVariants.spacing)
        classList.add(LAYOUT_TOPBAR, LAYOUT_CARD, LumoUtility.AlignItems.CENTER, LumoUtility.JustifyContent.BETWEEN)
        slot = AppLayoutSlots.navbar
    }

    private val breadcrumbs = VaadinTagName.breadcrumbs()

    private val crumbGroup: BreadcrumbsItemElement = VaadinTagName.breadcrumbsItem()

    private val crumbPage: BreadcrumbsItemElement = VaadinTagName.breadcrumbsItem()

    private val actions: HorizontalLayoutElement = VaadinTagName.horizontalLayout {
        addTheme(HorizontalLayoutVariants.spacing)
        classList.add(LAYOUT_ACTIONS, LumoUtility.AlignItems.CENTER)
    }

    /**
     * Links are a menu, not a row of anchors: the site's own pages, the API reference and the
     * repository are three destinations of the same kind.
     *
     * `tertiary` as well, and for the same reason on all three menus: an app layout's menu bar is a
     * bar, and a filled button belongs on a bar — on a white card three filled buttons read as blocks
     * dropped into the title line. A tertiary keeps the label and the dropdown chevron and drops the
     * container, which is what a nav bar's secondary actions look like in the systems this shell is
     * drawn after. The theme is declared on the menu bar, not on its buttons: the bar hands its own
     * theme down to each button it creates.
     */
    private val docsMenu: MenuBarElement =
        VaadinTagName.menuBar { addTheme(MenuBarVariants.dropdownIndicators, MenuBarVariants.tertiary) }

    /** One entry per [Lang]; the label of a language is always that language's own name. */
    private val languageMenu: MenuBarElement = VaadinTagName.menuBar { addTheme(MenuBarVariants.dropdownIndicators, MenuBarVariants.tertiary) }

    /** Light / dark / follow-the-browser. */
    private val themeMenu: MenuBarElement = VaadinTagName.menuBar { addTheme(MenuBarVariants.dropdownIndicators, MenuBarVariants.tertiary) }

    /**
     * The whole left column is one `vaadin-side-nav`, the component Vaadin builds for a drawer:
     * groups are parent items (no `path`, so a click only expands them) and pages are their
     * `slot="children"` items.
     *
     * It carries the drawer's card class as well: the column itself stays transparent, so the nav *is*
     * the surface the reader sees — inset by the column's padding, and the thing that scrolls when the
     * catalogue is longer than the window.
     */
    private val sideNav = VaadinTagName.sideNav().apply { classList.add(LAYOUT_CARD, LAYOUT_DRAWER) }

    /**
     * The content column: the page's surface. Like the drawer it is the card, and the column around it
     * is only the gutter — the app layout supplies the column, the card supplies the sheet the reader
     * sees, and the page inside the card is what scrolls ([LAYOUT_SHEET]).
     */
    private val content: VerticalLayoutElement = VaadinTagName.verticalLayout {
        setTheme(VerticalLayoutVariants.padding, VerticalLayoutVariants.spacing)
        classList.add(LAYOUT_CARD, LAYOUT_CONTENT)
    }

    private lateinit var menu: DemoMenu

    private lateinit var language: LanguageState

    private lateinit var theme: Theme

    private lateinit var config: LayoutConfig

    /** 应用交来的文案表：布局自己的字符串（导航、菜单、面包屑）都从它取。 */
    private lateinit var siteCopy: Translations<SiteTexts>

    private lateinit var router: Router

    private val navItems: MutableMap<String, SideNavItemElement> = mutableMapOf()

    private val pages: MutableMap<String, Page> = mutableMapOf()

    private var shownRoute: String? = null

    /**
     * What a menu entry does, keyed by the action id carried on the entry's own element.
     *
     * A `MenuBarItem` is a plain JS object and the menu keeps the very instance it was given, but the
     * *element* is easier to read back from the `item-selected` event: it travels with the item into
     * the overlay, and its `data-action` is also what the end-to-end test clicks.
     */
    private val menuActions: MutableMap<String, () -> Unit> = mutableMapOf()

    /**
     * Each entry's label node, keyed by action: the emphasis of "current language" and "current theme"
     * moves between these nodes, and the nodes themselves stay.
     */
    private val entryLabels: MutableMap<String, HTMLElement> = mutableMapOf()

    /** The theme button's icon follows the mode, so it is held and rewritten instead of re-created. */
    private val themeTopIcon: IconifyIconElement = menuIcon("lucide:sun")

    init {
        appLayout.primarySection = AppLayoutPrimarySections.navbar

        sideNav.slot = AppLayoutSlots.drawer

        breadcrumbs.append(crumbGroup, crumbPage)
        navbarStart.append(drawerToggle, siteLink, titleVersion, breadcrumbs)
        navbar.append(navbarStart, actions)

        docsMenu.dataMenuAttr.value = "docs"
        languageMenu.dataMenuAttr.value = "lang"
        themeMenu.dataMenuAttr.value = "theme"
        attachSelection(docsMenu)
        attachSelection(languageMenu)
        attachSelection(themeMenu)

        appLayout.append(navbar, sideNav, content)
        attachStyledShadow(RESET, LAYOUT_SHEET).append(appLayout)
    }

    /**
     * Builds the drawer, the navbar and the router, then shows the route already in the URL.
     *
     * The single argument is a [LayoutConfig], so this method stays one line no matter how many knobs
     * the layout grows. `texts` inside it is the application's translation table: one [SiteTexts] per
     * language, each carrying its own `i18nLang`, gathered by `Translations(englishSite, chineseSite)`.
     * The layout carries no copy of its own and lists the language menu from
     * [LanguageState.languages], so registering a language is entirely the application's call.
     */
    fun mount(config: LayoutConfig) {
        this.menu = config.menu
        this.language = config.language
        this.theme = config.theme
        this.config = config
        this.siteCopy = config.texts

        registerLumoIcons()
        buildLogo()

        // The shell fills the viewport, so the document must not keep the default 8px body margin:
        // those 8px push the shell past the viewport and the page grows a second scrollbar next to
        // the app layout's own content scroller. A document-level reset, not a component style - the
        // shell is the thing that owns the document it fills.
        document.body.style.margin = "0"

        titleVersion.textContent = config.siteVersion
        titleVersion.hiddenAttr.value = config.siteVersion.isEmpty()

        siteCopy.bind(siteTitle) { textContent = it.siteTitle }

        buildGroups()
        buildActions()

        // The bound nodes rewrite themselves inside `LanguageState.set`; the menus hold their items
        // and nodes for good, so a switch only moves the state emphasis (`applyMenuState`).
        language.onChange { onLanguageChanged() }

        val defaultRoute = menu.entries.firstOrNull()?.id ?: "overview"
        router = Router(defaultRoute) { show(it) }
        appLayout.drawerOpened = true
        onLanguageChanged()
        router.start()
    }

    /** Navigates to [route]. */
    fun navigate(route: String) {
        router.navigate(route)
    }

    /** 当前语言的文案：表自己按 `I18n.lang` 回答，布局不再存一份。 */
    private val copy: SiteTexts get() = siteCopy.current

    /** 页面标题：`Entry.id` 在文案里没有对应时就是 id 本身，所以新页面在译文到位前也显示得出来。 */
    private fun titleOf(copy: SiteTexts, entry: Entry): String = copy.pageTitles[entry.id] ?: entry.id

    private fun titleOf(entry: Entry): String = titleOf(copy, entry)

    /** 分组标题同理：缺译文时用组的 id，抽屉与面包屑都认这一条规则。 */
    private fun groupTitle(copy: SiteTexts, group: Group): String = copy.groupTitles[group.id] ?: group.id

    /** The mark sits immediately left of the name inside the home link, so it reads as one lock-up. */
    private fun buildLogo() {
        val src = config.logoSrc ?: return
        val logo = HtmlTagName.img {
            classList.add(LAYOUT_LOGO)
            // `src` / `alt` are the element's own reflected properties; `aria-hidden` is ARIA text,
            // so it goes through the typed attribute instead of a bare `setAttribute("true")`.
            this.src = src
            this.alt = ""
            ariaHidden = AriaHidden.`true`
        }
        siteLink.insertBefore(logo, siteTitle)
    }

    private fun buildGroups() {
        menu.groups.forEach { group ->
            val entries = menu.entriesOf(group)

            // A group with one page has nothing to fold: the parent row would exist only to be opened
            // again, and it would carry the same mark as the page under it. The page itself moves up
            // to the top level and keeps the group's mark, so the drawer loses a level without losing
            // the section its icon identifies.
            if (entries.size == 1) {
                sideNav.append(pageRow(entries.single(), nested = false, icon = group.icon))
                return@forEach
            }

            // A group is a parent item without a path: Vaadin renders it as a collapsible section, and
            // a click toggles the children instead of navigating. It starts expanded so every page
            // stays one click away, the same as the old always-visible group heading.
            val groupItem = VaadinTagName.sideNavItem { expanded = true }
            val groupLabel = HtmlTagName.span()
            siteCopy.bind(groupLabel) { textContent = groupTitle(it, group) }
            group.icon?.let { groupItem.append(navIcon(it)) }
            groupItem.append(groupLabel)

            entries.forEach { entry -> groupItem.append(pageRow(entry, nested = true)) }

            sideNav.append(groupItem)
        }
    }

    /**
     * One page row of the drawer.
     *
     * No `path`: the component matches `location.pathname`, which cannot see a `#/…` hash, and a
     * `#/…` path would make *every* item look current. The row is therefore a plain item that the frame
     * turns into a link and highlights itself.
     *
     * [nested] decides the slot. A group's children have to declare `slot=children` to be projected
     * into the group's collapsible body; a top-level row must not, or it would disappear into the
     * previous group.
     *
     * [nested] also decides the mark: children of a group carry no icon. The group row above them already
     * names the section, and repeating the same mark on every child would say nothing new — only top-level
     * rows (and the pages a one-page group lifts up) are marked.
     */
    private fun pageRow(entry: Entry, nested: Boolean, icon: String? = null): SideNavItemElement {
        val item = VaadinTagName.sideNavItem()
        val label = HtmlTagName.span()
        siteCopy.bind(label) { textContent = titleOf(it, entry) }
        (icon ?: entry.icon.takeIf { !nested })?.let { item.append(navIcon(it)) }
        item.append(label)
        item.dataRouteAttr.value = entry.id
        if (nested) item.slot = SideNavItemSlots.children
        item.role = AriaRole.link
        item.tabIndex = 0
        item.clickEvent.addHandler { navigate(entry.id) }
        navItems[entry.id] = item
        return item
    }

    /**
     * A sidebar icon: `<iconify-icon>` in the item's `prefix` slot.
     *
     * The icon name is an Iconify id (`lucide:layers`), so the site carries no SVG of its own; the size
     * is [LAYOUT_NAV_ICON] via the frame's sheet and never a `width`/`height` attribute (the element
     * renders an `<svg width="1em">`, which those attributes would only stretch).
     *
     * `noobserver` is not about size, it is what keeps the glyph alive: `iconify-icon` drops its own
     * `<svg>` as soon as an IntersectionObserver reports the element as not visible, yet leaves
     * `status === "rendered"` behind. For a dropdown entry that happens every time the menu closes —
     * the entry is teleported into the overlay and hidden. On the next open the observer reports
     * "visible again", but the element reset `_visible` to `true` when it disconnected, so nothing
     * sees a change and nothing re-renders: the icon is gone from the second open on. The same trap
     * applies to sidebar icons inside a collapsed group. `noobserver` is iconify-icon's own opt-out;
     * every icon in this layout lives as long as its owner, so it should stay rendered.
     */
    private fun navIcon(name: String): IconifyIconElement =
        createDecorativeIcon(name) {
            slot = SideNavItemSlots.prefix
            classList.add(LAYOUT_NAV_ICON)
        }

    /**
     * The three menu bars, built once.
     *
     * Each entry's element and the `MenuBarItem` around it are kept for the life of the frame: a
     * language switch rewrites the label nodes in place (they are bound), and the state emphasis
     * moves between the same nodes ([applyMenuState]). Nothing is rebuilt — which is also what makes
     * `item-selected` hand back the very item the menu was built with.
     */
    private fun buildActions() {
        actions.append(docsMenu, languageMenu, themeMenu)
        docsMenu.items = docsMenuItems()
        languageMenu.items = arrayOf(
            menuButton("lang", menuIcon("lucide:languages"), { textContent = it.languageLabel }, languageEntries()),
        )
        themeMenu.items = arrayOf(
            menuButton("theme", themeTopIcon, { textContent = it.themeLabel }, themeEntries()),
        )
        applyMenuState()
    }

    private fun docsMenuItems(): Array<MenuBarItem> {
        val entries = mutableListOf<SubMenuItem>()

        config.docsUrl?.let { url ->
            entries += menuEntry("docs:site", menuIcon("lucide:book"), { textContent = it.siteDocsLabel }) { openLink(url) }
        }
        config.apiUrl?.let { url ->
            entries += menuEntry("docs:api", menuIcon("lucide:file-code"), { textContent = it.apiLabel }) { openLink(url) }
        }
        config.sourceUrl?.let { url ->
            entries += menuEntry("docs:source", menuIcon("lucide:github"), { textContent = it.sourceLabel }) { openLink(url) }
        }

        docsMenu.hiddenAttr.value = entries.isEmpty()
        if (entries.isEmpty()) return emptyArray()

        return arrayOf(
            menuButton("docs", menuIcon("lucide:book-open"), { textContent = it.docsLabel }, entries.toTypedArray()),
        )
    }

    private fun languageEntries(): Array<SubMenuItem> =
        language.languages.map { lang ->
            menuEntry("lang:${lang.code}", menuIcon("lucide:languages"), { textContent = siteCopy[lang].langLabel }) {
                language.set(lang)
            }
        }.toTypedArray()

    private fun themeEntries(): Array<SubMenuItem> = arrayOf(
        menuEntry("theme:light", menuIcon("lucide:sun"), { textContent = it.lightLabel }) { applyTheme(PageTheme.LIGHT) },
        menuEntry("theme:dark", menuIcon("lucide:moon"), { textContent = it.darkLabel }) { applyTheme(PageTheme.DARK) },
        menuEntry("theme:system", menuIcon("lucide:monitor"), { textContent = it.systemLabel }) {
            applyTheme(PageTheme.SYSTEM)
        },
    )

    /**
     * Puts the state-dependent parts on the menus that are already built: which entry is emphasised,
     * and the theme button's icon. Runs on mount, on a language switch and on a theme change; no node
     * is created here.
     */
    private fun applyMenuState() {
        language.languages.forEach { lang ->
            entryLabels["lang:${lang.code}"]?.markEmphasis(lang == language.current)
        }
        entryLabels["theme:light"]?.markEmphasis(theme.mode == PageTheme.LIGHT)
        entryLabels["theme:dark"]?.markEmphasis(theme.mode == PageTheme.DARK)
        entryLabels["theme:system"]?.markEmphasis(theme.mode == PageTheme.SYSTEM)
        themeTopIcon.icon = StringOrIconifyIcon(
            when (theme.mode) {
                PageTheme.LIGHT -> "lucide:sun"
                PageTheme.DARK -> "lucide:moon"
                PageTheme.SYSTEM -> "lucide:monitor"
            },
        )
    }

    /** The entry of the current language / theme is the one in primary ink and semi-bold. */
    private fun HTMLElement.markEmphasis(on: Boolean) {
        inlineStyle.apply {
            fontWeight = if (on) integer(600) else null
            color = if (on) `var`(LumoCustomProperties.PRIMARY_TEXT_COLOR) else null
        }
    }

    private fun applyTheme(mode: PageTheme) {
        theme.apply(mode)
        applyMenuState()
    }


    /**
     * A menu entry's content: a `vaadin-menu-bar-item` holding an icon and the label span.
     *
     * The label is a node [siteCopy] binds to, so a language switch rewrites the text and the item
     * stays; `entryLabels` keeps the node so [applyMenuState] can move the emphasis without touching
     * the tree.
     *
     * Everything here is inline on purpose: an entry is teleported into the menu's overlay, which
     * lives in the menu-bar's own shadow tree, so a class declared in [LAYOUT_SHEET] cannot reach it.
     * The inline declarations travel with the element; this is the documented exception for nodes
     * that leave their owner's tree.
     */
    private fun menuItemNode(
        action: String,
        icon: IconifyIconElement,
        label: HTMLElement.(SiteTexts) -> Unit,
    ): MenuBarItemElement {
        // `VaadinTagName.menuBarItem` is typed — `TagName<MenuBarItemElement>` — so the builder hands
        // back the wrapper type instead of an `HTMLElement` that had to be created from a string tag.
        return VaadinTagName.menuBarItem {
            if (action.isNotEmpty()) dataActionAttr.value = action
            +icon
            val text = +HtmlTagName.span()
            siteCopy.bind(text, label)
            if (action.isNotEmpty()) entryLabels[action] = text
        }
    }

    private fun menuIcon(name: String): IconifyIconElement =
        createDecorativeIcon(name) {
            inlineStyle.apply {
                fontSize = 18.px
                marginRight = 8.px
            }
        }

    /**
     * A button of a menu bar; [children] make it a drop-down instead of an action.
     *
     * The button carries the [menu] id as well, so the end-to-end test opens a menu through the element
     * the menu itself renders — the top-level entry *is* our component, there is no internal button
     * element to reach for.
     */
    private fun menuButton(
        menu: String,
        icon: IconifyIconElement,
        bindLabel: HTMLElement.(SiteTexts) -> Unit,
        children: Array<SubMenuItem>,
    ): MenuBarItem =
        unsafeJso<MenuBarItem> {
            component = HTMLElementOrString(
                menuItemNode("", icon, bindLabel).also { it.dataMenuAttr.value = menu },
            )
            this.children = children
        }

    private fun menuEntry(
        action: String,
        icon: IconifyIconElement,
        bindLabel: HTMLElement.(SiteTexts) -> Unit,
        onClick: () -> Unit,
    ): SubMenuItem {
        menuActions[action] = onClick
        return unsafeJso<SubMenuItem> { component = HTMLElementOrString(menuItemNode(action, icon, bindLabel)) }
    }

    /**
     * Routes a selection to its entry. `item-selected` carries the very item object the menu was built
     * with, typed as [MenuBarEvents.itemSelected]'s `detail`: `value` is the [MenuBarItem], and its
     * `component` is the element that travelled into the overlay — `data-action` is what the map above
     * is keyed by.
     */
    private fun attachSelection(menu: MenuBarElement) {
        menu.addEventListener(MenuBarEvents.itemSelected, EventHandler { event ->
            val action = event.detail.value.componentElement?.dataActionAttr?.value
            action?.let { menuActions[it]?.invoke() }
        })
    }

    /**
     * Destinations open in a new tab: the demo is a place to try things out, and a reader following a
     * link to the API reference or the repository should not lose their place in it.
     */
    private fun openLink(url: String) {
        window.open(url, WindowTarget._blank)
    }

    private fun show(route: String) {
        val entry = menu.entry(route) ?: menu.entries.firstOrNull() ?: return
        // A page built now binds its nodes with the language already in force, so there is no switch
        // to hand it: the page-wide registry has no notion of "pages I created".
        val page = pages.getOrPut(entry.id) { entry.create() }

        if (shownRoute != entry.id) {
            shownRoute = entry.id
            // Vaadin paints the item carrying its `current` state attribute; hash routes are invisible
            // to the component's own URL matching (it compares `location.pathname`), so the frame sets
            // that state on every route change and the component does the highlighting. `current` is
            // read-only as a property, so the typed attribute is the write path.
            navItems.forEach { (id, item) -> item.currentAttr.value = id == entry.id }
            updateWindowTitle(entry)
        }
        setBreadcrumb(entry)

        // On a narrow screen the drawer is an overlay; a reader who just picked a page expects it to
        // get out of the way, so opening a route closes it. Wide screens keep it open — there it is a
        // standing column, and `drawerOpened = false` would hide the navigation altogether. The 800px
        // threshold is Vaadin app layout's own drawer-overlay breakpoint.
        if (window.innerWidth < 800) {
            appLayout.drawerOpened = false
        }

        if (content.firstElementChild !== page.node) {
            content.replaceChildren(page.node)
        }
    }

    private fun setBreadcrumb(entry: Entry) {
        crumbGroup.textContent = groupTitle(copy, entry.group)
        // The group is a real destination: the first page of that group. The page itself is the
        // current item, rendered without a path so breadcrumbs marks it `aria-current="page"`.
        menu.entriesOf(entry.group).firstOrNull()?.let { crumbGroup.path = "#/${it.id}" }
        crumbPage.textContent = titleOf(entry)
        // A breadcrumb item's path is what makes it a link; the page itself is not one.
        crumbPage.pathAttr.clear()
    }

    /**
     * What a language switch still has to do.
     *
     * Every label is a bound node — `siteTitle`, each group row, each page row, and every menu entry
     * — and `LanguageState.set` rewrites them in its one page-wide walk before this listener runs. No
     * node is created here: the menus keep the items and nodes they were built with, and the only
     * things left are the route's descriptions (breadcrumb, window title) and the state emphasis on
     * the menu entries.
     */
    private fun onLanguageChanged() {
        applyMenuState()
        val entry = shownRoute?.let { menu.entry(it) }
        if (entry != null) setBreadcrumb(entry)
        updateWindowTitle(entry)
    }

    /** `page · site`, or just the site title while no route is shown yet. */
    private fun updateWindowTitle(entry: Entry?) {
        document.title = if (entry == null) copy.siteTitle else "${titleOf(entry)} · ${copy.siteTitle}"
    }

    companion object : DemoLayoutDefaultReference()
}
