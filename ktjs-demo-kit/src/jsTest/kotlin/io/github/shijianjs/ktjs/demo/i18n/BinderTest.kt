package io.github.shijianjs.ktjs.demo.i18n

import io.github.shijianjs.ktjs.dom.element.invoke
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue
import web.cssom.ClassName
import web.html.HTMLAnchorElement
import web.html.HtmlTagName

private val REGISTERED: ClassName = ClassName("registered")

/**
 * What [Binder] promises: registration writes nothing by itself, `apply` runs the blocks with the
 * chosen language, and the call site never spells out the element.
 *
 * These run in a real Chromium: [Binder] holds a [js.collections.WeakMap] and [js.memory.WeakRef], and
 * whether those behave as promised is the browser's answer, not a stub's.
 */
class BinderTest {

    private class Copy(val greeting: String, val note: String)

    private val binder: Binder<Copy> = Binder(
        texts(
            Langs.EN to Copy(greeting = "Hello", note = "Second field"),
            Langs.ZH_HANS to Copy(greeting = "你好", note = "第二个字段"),
        ),
    )

    @Test
    fun `registration writes nothing until a language is applied`() {
        val paragraph = HtmlTagName.p { binder { textContent = it.greeting } }

        assertEquals("", paragraph.textContent)

        binder.apply(Langs.EN)
        assertEquals("Hello", paragraph.textContent)
        assertEquals("Hello", binder.current.greeting)
    }

    @Test
    fun `a language switch rewrites the element already built`() {
        val paragraph = HtmlTagName.p { binder { textContent = it.greeting } }
        binder.apply(Langs.EN)

        binder.apply(Langs.ZH_HANS)

        assertEquals("你好", paragraph.textContent)
    }

    @Test
    fun `the block receives the element and writes more than text`() {
        val div = HtmlTagName.div {
            binder {
                textContent = it.greeting
                title = it.note
                classList.add(REGISTERED)
            }
        }
        binder.apply(Langs.EN)

        assertEquals("Hello", div.textContent)
        assertEquals("Second field", div.title, "a second property is the block's business, not the binder's")
        assertTrue(div.classList.contains(REGISTERED), "the receiver is the element that was created")
    }

    @Test
    fun `one element takes more than one block, in registration order`() {
        val div = HtmlTagName.div {
            binder { textContent = it.greeting }
            binder { title = it.note }
        }
        binder.apply(Langs.ZH_HANS)

        assertEquals("你好", div.textContent)
        assertEquals("第二个字段", div.title)
    }

    @Test
    fun `a second block on the same element does not register it twice`() {
        var runs = 0
        val span = HtmlTagName.span {
            binder {
                runs++
                textContent = it.greeting
            }
            binder { title = it.note }
        }

        binder.apply(Langs.EN)
        assertEquals(1, runs, "apply walks each element once, however many blocks it has")
    }

    @Test
    fun `the operator returns the element it was registered on`() {
        val link: HTMLAnchorElement = HtmlTagName.a {
            href = "#docs"
            binder { textContent = it.greeting }
        }
        binder.apply(Langs.EN)

        assertEquals("A", link.tagName, "the expression keeps the concrete element type")
        assertEquals("Hello", link.textContent)
        assertSame(link, binder.bind(link) { title = it.note }, "bind hands the node back untouched")
    }
}
