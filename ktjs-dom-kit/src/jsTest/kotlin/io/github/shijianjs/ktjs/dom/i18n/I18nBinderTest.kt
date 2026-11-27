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
import web.html.HTMLParagraphElement
import web.html.HtmlTagName

private val REGISTERED: ClassName = ClassName("registered")

/**
 * What [I18nBinder] promises: a binding writes the copy of the language in force, `applyTranslation`
 * rewrites every registration on the page once, and the call site never spells out the element.
 *
 * The language is a page-wide fact, so every test starts from the same one — otherwise a switch here
 * would carry over into the next test, which is exactly what the browser shares.
 *
 * These run in a real Chromium: the registry holds a [js.collections.WeakMap] and [js.memory.WeakRef],
 * and whether those behave as promised is the browser's answer, not a stub's.
 */
class I18nBinderTest {

    private class Copy(val greeting: String, val note: String)

    private val i18nBinder: I18nBinder<Copy> = I18nBinder(
        texts(
            Langs.EN to Copy(greeting = "Hello", note = "Second field"),
            Langs.ZH_HANS to Copy(greeting = "你好", note = "第二个字段"),
        ),
    )

    /** One active language per page: each test starts and ends on English. */
    @BeforeTest
    fun startInEnglish() {
        I18nBinder.applyTranslation(Langs.EN)
    }

    @Test
    fun `a binding writes the copy of the language in force right away`() {
        val paragraph = HtmlTagName.p { i18nBinder { textContent = it.greeting } }

        assertEquals("Hello", paragraph.textContent, "the block ran before it was registered, with `current`")

        I18nBinder.applyTranslation(Langs.ZH_HANS)
        assertEquals("你好", paragraph.textContent)
        assertEquals("你好", i18nBinder.current.greeting)
    }

    @Test
    fun `a language switch rewrites the element already built`() {
        val paragraph = HtmlTagName.p { i18nBinder { textContent = it.greeting } }

        I18nBinder.applyTranslation(Langs.ZH_HANS)

        assertEquals("你好", paragraph.textContent)
    }

    /**
     * `current` is a lookup, not a stored copy: a page composing text by hand reads the active language
     * without registering anything, and cannot be left behind by a switch.
     */
    @Test
    fun `current follows the active language without being written`() {
        assertEquals("Hello", i18nBinder.current.greeting)

        I18nBinder.applyTranslation(Langs.ZH_HANS)

        assertEquals("你好", i18nBinder.current.greeting)
    }

    /**
     * One call reaches every component, however deep — no loop over "the children I remember", and
     * nothing handed down from the container.
     */
    @Test
    fun `one call switches every binder, nesting included`() {
        val outer: I18nBinder<Copy> = I18nBinder(
            texts(Langs.EN to Copy("outer", "-"), Langs.ZH_HANS to Copy("外层", "-")),
        )
        val nested: I18nBinder<Copy> = I18nBinder(
            texts(Langs.EN to Copy("nested", "-"), Langs.ZH_HANS to Copy("内层", "-")),
        )

        // A component inside a component: the outer element builds the inner one and never learns
        // that it has copy of its own.
        val inner: HTMLElement = HtmlTagName.span { nested { textContent = it.greeting } }
        val outerNode: HTMLElement = HtmlTagName.div {
            outer { textContent = it.greeting }
            +inner
        }

        I18nBinder.applyTranslation(Langs.ZH_HANS)

        assertEquals("外层", outerNode.firstChild?.textContent)
        assertEquals("内层", inner.textContent)
    }

    @Test
    fun `the block receives the element and writes more than text`() {
        val div = HtmlTagName.div {
            i18nBinder {
                textContent = it.greeting
                title = it.note
                classList.add(REGISTERED)
            }
        }
        I18nBinder.applyTranslation(Langs.EN)

        assertEquals("Hello", div.textContent)
        assertEquals("Second field", div.title, "a second property is the block's business, not the binder's")
        assertTrue(div.classList.contains(REGISTERED), "the receiver is the element that was created")
    }

    @Test
    fun `one element takes more than one block, in registration order`() {
        val div = HtmlTagName.div {
            i18nBinder { textContent = it.greeting }
            i18nBinder { title = it.note }
        }
        I18nBinder.applyTranslation(Langs.ZH_HANS)

        assertEquals("你好", div.textContent)
        assertEquals("第二个字段", div.title)
    }

    @Test
    fun `a second block on the same element does not register it twice`() {
        var runs = 0
        val span = HtmlTagName.span {
            i18nBinder {
                runs++
                textContent = it.greeting
            }
            i18nBinder { title = it.note }
        }
        assertEquals(1, runs, "the block ran once while being bound")

        I18nBinder.applyTranslation(Langs.ZH_HANS)
        assertEquals(2, runs, "the walk runs each element once, however many blocks it has")
    }

    @Test
    fun `the operator returns the element it was registered on`() {
        val link: HTMLAnchorElement = HtmlTagName.a {
            href = "#docs"
            i18nBinder { textContent = it.greeting }
        }
        I18nBinder.applyTranslation(Langs.EN)

        assertEquals("A", link.tagName, "the expression keeps the concrete element type")
        assertEquals("Hello", link.textContent)
        assertSame(link, i18nBinder.bind(link) { title = it.note }, "bind hands the node back untouched")
    }

    private class Banner : WithI18n {
        override val i18nBinder: I18nBinder<Copy> = I18nBinder(
            texts(
                Langs.EN to Copy(greeting = "Hello", note = "Second field"),
                Langs.ZH_HANS to Copy(greeting = "你好", note = "第二个字段"),
            ),
        )

        val label: HTMLParagraphElement = HtmlTagName.p { i18nBinder { textContent = it.greeting } }
    }

    /** The interface declares the binder and nothing else; the switch never visits the component. */
    @Test
    fun `implementing WithI18n needs nothing but the binder`() {
        val banner = Banner()
        assertEquals("Hello", banner.label.textContent, "the label carries copy from the moment it is built")

        I18nBinder.applyTranslation(Langs.ZH_HANS)

        assertEquals("你好", banner.label.textContent, "the page-wide switch reached it without a per-component call")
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
            +i18nBinder.createTextNode { data = it.greeting }
            +code
            +i18nBinder.createTextNode { data = it.note }
        }
        assertEquals(3, paragraph.childNodes.length, "two text nodes and one code node")

        val lead: Text = paragraph.firstChild as Text
        val tail: Text = paragraph.lastChild as Text
        assertEquals("Hello", lead.data, "the node is born holding the current copy")
        assertEquals("Second field", tail.data)
        assertSame(code, paragraph.childNodes.item(1), "the inline node keeps its position")

        I18nBinder.applyTranslation(Langs.ZH_HANS)

        assertEquals("你好", lead.data)
        assertEquals("第二个字段", tail.data)
        assertSame(code, paragraph.childNodes.item(1), "a switch rewrites text, it does not rebuild the tree")
        assertEquals(3, paragraph.childNodes.length, "two text nodes and one code node, still three")
        assertSame(lead, paragraph.firstChild, "the leading text node stays first")
        assertSame(tail, paragraph.lastChild, "the trailing text node stays last")
    }
}
