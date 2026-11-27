package io.github.shijianjs.ktjs.dom.element

import js.reflect.unsafeCast
import web.html.Hidden

/**
 * `hidden` 的布尔入口 —— union 里 `boolean` 那一支。
 *
 * 平台属性是 `web.html.Hidden` —— `boolean | "until-found"` 的 union，所以手里那个 `Boolean`
 * （任何 `isEmpty()` / `!matches` 的结果）赋不进去：`element.hidden = condition` 编译不过。
 * 这个函数只做一件事：把布尔包成 union 里对应的那一支，写下去的还是平台那个 property：
 *
 * ```kotlin
 * element.hidden = hidden(condition)   // 与 element.hidden = Hidden.true / Hidden.false 同一条路径
 * ```
 *
 * 名字小写是 Kotlin 对函数的写法，也顺手避开同名：`import web.html.Hidden` 与
 * `import io.github.shijianjs.ktjs.dom.element.hidden` 能并存，引用这个类型不必再起别名。
 *
 * `hidden(true)` 写 `hidden=""`，`hidden(false)` 移除属性，和 ``Hidden.`true` `` / ``Hidden.`false` ``
 * 逐字节一致 —— 不经过属性名的字符串，也不经过 `toggleAttribute`。
 *
 * 没有第二份状态，也没有丢语义：读回仍是 `element.hidden`（union 本身）。`Hidden.untilFound`
 * 没有布尔对应，它在 union 的字符串支上，布尔入口只说布尔能说的那部分，不假装知道它。
 */
fun hidden(value: Boolean): Hidden = unsafeCast(value)
