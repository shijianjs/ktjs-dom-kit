package io.github.shijianjs.ktjs.dom.i18n

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import web.cssom.ClassName
import web.dom.Text
import web.html.HTMLElement
import web.html.HTMLAnchorElement
import web.html.HtmlTagName
import web.storage.localStorage

private val REGISTERED: ClassName = ClassName("registered")

/** Where a case keeps its language choice; cleared before each one, since the browser keeps it. */
private const val STORAGE_KEY = "ktjs-test-binding"

/**
 * What a translation table promises: a binding writes the copy of the language in force, a site-level
 * switch rewrites every registration on the page, and the call site names its own copy rather than
 * passing a node around.
 *
 * The language is a page-wide fact, so every test starts from the same one — otherwise a switch here
 * would carry over into the next test, which is exactly what the browser shares.
 *
 * These run in a real Chromium: the registry holds a `js.collections.WeakMap` and `js.memory.WeakRef`,
 * and whether those behave as promised is the browser's answer, not a stub's.
 */
class TranslationsBindingTest {

    private class Copy(override val i18nLang: Lang, val greeting: String, val note: String) : Localized

    private val copy: Translations<Copy> = Translations(
        Copy(Langs.EN, greeting = "Hello", note = "Second field"),
        Copy(Langs.ZH_HANS, greeting = "你好", note = "第二个字段"),
    )

    /** The site's language state: switching is a site action, in a test as anywhere else. */
    private lateinit var site: LanguageState

    /** One active language per page: each test starts on English, with no stored choice in the way. */
    @BeforeTest
    fun startInEnglish() {
        localStorage.removeItem(STORAGE_KEY)
        site = LanguageState(storageKey = STORAGE_KEY, initial = Langs.EN)
        site.init()
    }

    @Test
    fun `a binding writes the copy of the language in force right away`() {
        val paragraph = HtmlTagName.p { copy { textContent = it.greeting } }

        assertEquals("Hello", paragraph.textContent, "the block ran before it was registered, with `current`")

        site.set(Langs.ZH_HANS)
        assertEquals("你好", paragraph.textContent)
        assertEquals("你好", copy.current.greeting)
    }

    @Test
    fun `a language switch rewrites the element already built`() {
        val paragraph = HtmlTagName.p { copy { textContent = it.greeting } }

        site.set(Langs.ZH_HANS)

        assertEquals("你好", paragraph.textContent)
    }

    /**
     * `current` is a lookup, not a stored copy: a page composing text by hand reads the active language
     * without registering anything, and cannot be left behind by a switch.
     */
    @Test
    fun `current follows the active language without being written`() {
        assertEquals("Hello", copy.current.greeting)

        site.set(Langs.ZH_HANS)

        assertEquals("你好", copy.current.greeting)
    }

    /**
     * One call reaches every table, however deep — no loop over "the children I remember", and nothing
     * handed down from the container.
     */
    @Test
    fun `one call switches every table, nesting included`() {
        val outer: Translations<Copy> = Translations(
            Copy(Langs.EN, "outer", "-"),
            Copy(Langs.ZH_HANS, "外层", "-"),
        )
        val nested: Translations<Copy> = Translations(
            Copy(Langs.EN, "nested", "-"),
            Copy(Langs.ZH_HANS, "内层", "-"),
        )

        // A component inside a component: the outer element builds the inner one and never learns
        // that it has copy of its own.
        val inner: HTMLElement = HtmlTagName.span { nested { textContent = it.greeting } }
        val outerNode: HTMLElement = HtmlTagName.div {
            outer { textContent = it.greeting }
            +inner
        }

        site.set(Langs.ZH_HANS)

        assertEquals("外层", outerNode.firstChild?.textContent)
        assertEquals("内层", inner.textContent)
    }

    @Test
    fun `the block receives the element and writes more than text`() {
        val div = HtmlTagName.div {
            copy {
                textContent = it.greeting
                title = it.note
                classList.add(REGISTERED)
            }
        }
        site.set(Langs.EN)

        assertEquals("Hello", div.textContent)
        assertEquals("Second field", div.title, "a second property is the block's business, not the table's")
        assertTrue(div.classList.contains(REGISTERED), "the receiver is the element that was created")
    }

    @Test
    fun `one element takes more than one block, in registration order`() {
        val div = HtmlTagName.div {
            copy { textContent = it.greeting }
            copy { title = it.note }
        }
        site.set(Langs.ZH_HANS)

        assertEquals("你好", div.textContent)
        assertEquals("第二个字段", div.title)
    }

    @Test
    fun `a second block on the same element does not register it twice`() {
        var runs = 0
        val span = HtmlTagName.span {
            copy {
                runs++
                textContent = it.greeting
            }
            copy { title = it.note }
        }
        assertEquals(1, runs, "the block ran once while being bound")

        site.set(Langs.ZH_HANS)
        assertEquals(2, runs, "the walk runs each element once, however many blocks it has")
    }

    @Test
    fun `the operator returns the element it was registered on`() {
        val link: HTMLAnchorElement = HtmlTagName.a {
            href = "#docs"
            copy { textContent = it.greeting }
        }
        site.set(Langs.EN)

        assertEquals("A", link.tagName, "the expression keeps the concrete element type")
        assertEquals("Hello", link.textContent)
        assertSame(link, copy.bind(link) { title = it.note }, "bind hands the node back untouched")
    }

    /**
     * Text and an element node in one paragraph — the shape `textContent` cannot express.
     *
     * `createTextNode` is creation and registration in one call, so the paragraph is three `+` lines
     * with nothing named outside it. Nothing here has to guess how many text children the paragraph
     * has or where the inline node sits: the constructor says it, and a language switch keeps the
     * `code` node exactly where it was.
     */
    @Test
    fun `createTextNode registers the text node it creates, next to an inline node`() {
        val code: HTMLElement = HtmlTagName.code { textContent = "Copy" }

        val paragraph = HtmlTagName.p {
            +copy.createTextNode { data = it.greeting }
            +code
            +copy.createTextNode { data = it.note }
        }
        assertEquals(3, paragraph.childNodes.length, "two text nodes and one code node")

        val lead: Text = paragraph.firstChild as Text
        val tail: Text = paragraph.lastChild as Text
        assertEquals("Hello", lead.data, "the node is born holding the current copy")
        assertEquals("Second field", tail.data)
        assertSame(code, paragraph.childNodes.item(1), "the inline node keeps its position")

        site.set(Langs.ZH_HANS)

        assertEquals("你好", lead.data)
        assertEquals("第二个字段", tail.data)
        assertSame(code, paragraph.childNodes.item(1), "a switch rewrites text, it does not rebuild the tree")
        assertEquals(3, paragraph.childNodes.length, "two text nodes and one code node, still three")
        assertSame(lead, paragraph.firstChild, "the leading text node stays first")
        assertSame(tail, paragraph.lastChild, "the trailing text node stays last")
    }
}
