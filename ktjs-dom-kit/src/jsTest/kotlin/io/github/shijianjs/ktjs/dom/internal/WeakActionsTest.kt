package io.github.shijianjs.ktjs.dom.internal

import io.github.shijianjs.ktjs.dom.element.invoke
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import web.html.HTMLElement
import web.html.HtmlTagName

/**
 * What [WeakActions] promises: a key collects its actions in registration order, the walk runs each
 * live key once (however many actions it has), and an action receives the key it was registered on.
 *
 * These run in a real Chromium: the table is a `js.collections.WeakMap` plus a list of `js.memory.WeakRef`,
 * and whether those behave as promised is the browser's answer, not a stub's.
 */
class WeakActionsTest {

    @Test
    fun `actions of one key run in registration order, keys in registration order`() {
        val actions: WeakActions<HTMLElement> = WeakActions()
        val first: HTMLElement = HtmlTagName.div {}
        val second: HTMLElement = HtmlTagName.div {}
        val calls: MutableList<String> = mutableListOf()

        actions.add(first) { calls += "first one" }
        actions.add(second) { calls += "second one" }
        actions.add(first) { calls += "first two" }

        actions.runAll()

        assertEquals(listOf("first one", "first two", "second one"), calls)
    }

    @Test
    fun `each key runs once per walk, however many actions it has`() {
        val actions: WeakActions<HTMLElement> = WeakActions()
        val element: HTMLElement = HtmlTagName.span {}
        var runs = 0

        actions.add(element) { runs++ }
        actions.add(element) { runs++ }

        actions.runAll()
        assertEquals(2, runs, "both actions ran, once each")

        actions.runAll()
        assertEquals(4, runs, "a second walk runs them again")
    }

    @Test
    fun `an action receives the key it was registered on`() {
        val actions: WeakActions<HTMLElement> = WeakActions()
        val element: HTMLElement = HtmlTagName.p {}
        var seen: HTMLElement? = null

        actions.add(element) { seen = it }
        actions.runAll()

        assertSame(element, seen)
    }
}
