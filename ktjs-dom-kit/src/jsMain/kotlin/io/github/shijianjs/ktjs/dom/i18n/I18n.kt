package io.github.shijianjs.ktjs.dom.i18n

import io.github.shijianjs.ktjs.dom.internal.WeakActions
import web.dom.Node

/**
 * 这一页的 i18n 状态：**当前语言**，以及**哪些节点带了文案**。
 *
 * 两件事都是页面级的：一个站点同时只显示一种语言，而一份登记就是「一个 DOM 节点 + 它那几段写法」，
 * 里面没有任何组件。把它们挂在某张文案表上就等于有多少个组件写多少份真相，还会多出一张没人写下来
 * 的图：谁遍历谁。那张图就是这里要消掉的东西——页面里嵌了带自己文案的组件、布局缓存着一堆页面，
 * 都得有人记得去挨个调用，漏掉一处，组件就悄悄留在旧语言。
 *
 * 归类上是**模块级单例**（见 `coding-preferences` 第一节）：语言跟着页面活，登记跟着节点活，
 * 两者都不属于任何组件。谁都能顺着单例往下读（`Translations.current` 就是读这里的 `lang`），
 * 但写只有 [LanguageState] 一处。
 *
 * 登记本身不归它管：那是 [WeakActions]（以对象为弱键、可遍历、键没了登记就没了）的事，
 * 这里只剩两件事——「当前语言是哪个」和「切了就把它跑一遍」。
 */
internal object I18n {

    /**
     * 当前语言。
     *
     * 默认 `en` 不是对站点的猜测：`Translations` 对没有条目的语言回退到**自己第一声明**的那条，
     * 所以没有英文文案的站点会显示它的第一语言，而不是空页面。[LanguageState] 是唯一改它的地方。
     */
    var lang: Lang = Langs.EN
        private set

    /** 节点 → 它那几段写法；节点被回收，这条登记随之消失。 */
    private val bindings: WeakActions<Node> = WeakActions()

    /**
     * 在 [node] 上再挂一段写法；写法自己从自己的文案表里取当前语言的那份（见 [Translations.bind]）。
     */
    fun register(node: Node, block: (Node) -> Unit) {
        bindings.add(node, block)
    }

    /**
     * 换语言：[lang] 成为当前语言，然后让每一条还活着的登记按新语言重写一遍。
     *
     * 只有 [LanguageState] 调它——切语言是站点动作，不是某张文案表或某个组件的动作。
     */
    fun switchTo(lang: Lang) {
        this.lang = lang
        bindings.runAll()
    }
}
