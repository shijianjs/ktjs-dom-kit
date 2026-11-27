package io.github.shijianjs.ktjs.dom.i18n

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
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
 * What [I18nBinder] promises: registration writes nothing by itself, `apply` runs the blocks with the
 * chosen language, and the call site never spells out the element.
 *
 * These run in a real Chromium: [I18nBinder] holds a [js.collections.WeakMap] and [js.memory.WeakRef],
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

    @Test
    fun `registration writes nothing until a language is applied`() {
        val paragraph = HtmlTagName.p { i18nBinder { textContent = it.greeting } }

        assertEquals("", paragraph.textContent)

        i18nBinder.apply(Langs.EN)
        assertEquals("Hello", paragraph.textContent)
        assertEquals("Hello", i18nBinder.current.greeting)
    }

    @Test
    fun `a language switch rewrites the element already built`() {
        val paragraph = HtmlTagName.p { i18nBinder { textContent = it.greeting } }
        i18nBinder.apply(Langs.EN)

        i18nBinder.apply(Langs.ZH_HANS)

        assertEquals("你好", paragraph.textContent)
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
        i18nBinder.apply(Langs.EN)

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
        i18nBinder.apply(Langs.ZH_HANS)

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

        i18nBinder.apply(Langs.EN)
        assertEquals(1, runs, "apply walks each element once, however many blocks it has")
    }

    @Test
    fun `the operator returns the element it was registered on`() {
        val link: HTMLAnchorElement = HtmlTagName.a {
            href = "#docs"
            i18nBinder { textContent = it.greeting }
        }
        i18nBinder.apply(Langs.EN)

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

    @Test
    fun `implementing WithI18n is enough to be switched`() {
        val banner = Banner()
        assertEquals("", banner.label.textContent, "nothing is written before the first switch")

        banner.applyTranslation(Langs.ZH_HANS)

        assertEquals("你好", banner.label.textContent, "the default walks the binder it was given")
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
        assertEquals("", lead.data, "creation writes nothing; the first apply does")

        i18nBinder.apply(Langs.EN)

        assertEquals("Hello", lead.data)
        assertEquals("Second field", tail.data)
        assertSame(code, paragraph.childNodes.item(1), "the inline node keeps its position")

        i18nBinder.apply(Langs.ZH_HANS)

        assertEquals("你好", lead.data)
        assertEquals("第二个字段", tail.data)
        assertSame(code, paragraph.childNodes.item(1), "a switch rewrites text, it does not rebuild the tree")
        assertEquals(3, paragraph.childNodes.length, "two text nodes and one code node, still three")
        assertSame(lead, paragraph.firstChild, "the leading text node stays first")
        assertSame(tail, paragraph.lastChild, "the trailing text node stays last")
    }
}
