package io.github.shijianjs.ktjs.dom.element

import web.dom.document
import web.html.Hidden
import web.html.HtmlTagName
import web.html.`false`
import web.html.`true`
import web.html.untilFound
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * `hidden(condition)` 是平台 `hidden` union 的布尔入口，不是第二份状态：写下去的是
 * `HTMLElement.hidden` property，读回来的也是同一个 union。这些用例钉住三件事 ——
 * 属性文本与平台常量逐字节一致、元素真的退出布局、`until-found` 那一支没有被这条入口吞掉。
 *
 * 这里同时用到了类型 `Hidden` 和函数 `hidden`，两者不同名，不需要别名导入。
 */
class HiddenTest {

    @Test
    fun trueWritesTheEmptyAttribute() {
        val element = HtmlTagName.div.createElement()
        element.hidden = hidden(true)
        assertEquals("", element.getAttribute("hidden"))
        assertEquals(Hidden.`true`, element.hidden)
    }

    @Test
    fun falseRemovesTheAttribute() {
        val element = HtmlTagName.div.createElement()
        element.hidden = hidden(true)
        element.hidden = hidden(false)
        assertNull(element.getAttribute("hidden"))
        assertEquals(Hidden.`false`, element.hidden)
    }

    /** 布尔入口与平台常量是同一条路径：先写一个再写另一个，属性文本不变。 */
    @Test
    fun theBooleanEntranceAndThePlatformConstantsAgree() {
        val element = HtmlTagName.div.createElement()
        element.hidden = hidden(true)
        assertEquals("", element.getAttribute("hidden"))
        element.hidden = Hidden.`true`
        assertEquals("", element.getAttribute("hidden"))

        element.hidden = Hidden.`false`
        assertNull(element.getAttribute("hidden"))
        element.hidden = hidden(false)
        assertNull(element.getAttribute("hidden"))
    }

    /**
     * 写入的意义是元素不再参与布局，而不是属性字符串长什么样：放进文档里量 `offsetParent`。
     */
    @Test
    fun trueStopsTheElementFromBeingRendered() {
        val element = HtmlTagName.div.createElement()
        element.appendChild(HtmlTagName.span.createElement())
        document.body.appendChild(element)
        try {
            assertNotNull(element.offsetParent)
            element.hidden = hidden(true)
            assertNull(element.offsetParent)
            element.hidden = hidden(false)
            assertNotNull(element.offsetParent)
        } finally {
            element.remove()
        }
    }

    /** `until-found` 没有布尔对应：它仍写在属性上，而布尔入口写的是另一支。 */
    @Test
    fun untilFoundIsNotABooleanValue() {
        val element = HtmlTagName.div.createElement()
        element.hidden = Hidden.untilFound
        assertEquals("until-found", element.getAttribute("hidden"))

        element.hidden = hidden(true)
        assertEquals("", element.getAttribute("hidden"))
    }
}
