package io.github.shijianjs.ktjs.dom.i18n

import js.collections.WeakMap
import js.memory.WeakRef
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
 * 登记存两种形态，因为平台就这样：`WeakMap` 以节点作键、节点被回收自动失效，却**无法遍历**，所以
 * 另留一份按登记顺序排列的 `WeakRef<Registration>` 列表；两份结构描述的是同一件事，
 * 遍历时顺手把节点已回收的登记剪掉。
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

    /** 登记表：节点 → 这个节点上的全部写法（同一节点可挂多段，按登记顺序跑）。 */
    private val byNode: WeakMap<Node, Registration> = WeakMap()

    /** 只为了能遍历——`WeakMap` 不行，而持有节点又会让它永远回收不掉。 */
    private val order: MutableList<WeakRef<Registration>> = mutableListOf()

    /**
     * 在 [node] 上再挂一段写法；第一次往这个节点上挂时，登记一并进入遍历顺序。
     *
     * 写法自己负责从自己的文案表里取当前语言的那份（见 [Translations.bind]），所以这里只认节点。
     */
    fun register(node: Node, block: (Node) -> Unit) {
        val registration = byNode.get(node) ?: Registration(node).also {
            byNode.set(node, it)
            order += WeakRef(it)
        }
        registration.add(block)
    }

    /**
     * 换语言：[lang] 成为当前语言，然后让每一条还活着的登记按新语言重写一遍。
     *
     * 只有 [LanguageState] 调它——切语言是站点动作，不是某张文案表或某个组件的动作。
     */
    fun switchTo(lang: Lang) {
        this.lang = lang
        rewriteAll()
    }

    /**
     * 重写全部登记，并剪掉节点已被回收的那些。
     *
     * 遍历的是快照：写法里可能新建节点并登记（那是新的一次 `bind`，它自己已经写了当前语言），
     * 直接遍历 `order` 会让遍历失效；新登记的留在列表里，下一轮照样重写。
     */
    private fun rewriteAll() {
        for (reference in order.toList()) {
            val registration = reference.deref()
            if (registration == null || !registration.rewrite()) order -= reference
        }
    }
}

/**
 * 一个节点上的全部写法：状态（这个节点）与操作它的方法待在一起（见 `coding-preferences` 第二节）。
 *
 * 节点用 [WeakRef] 拿着，所以这块登记不会替页面把节点留住；节点没了，登记也就没有意义。
 */
private class Registration(node: Node) {

    /** 被登记的节点；已被回收时为 `null`。 */
    private val reference: WeakRef<Node> = WeakRef(node)

    /** 这个节点上的写法，按登记顺序执行；同一节点可有多段（标题一个字段、`name` 另一个）。 */
    private val blocks: MutableList<(Node) -> Unit> = mutableListOf()

    /** 再挂一段写法。 */
    fun add(block: (Node) -> Unit) {
        blocks += block
    }

    /** 节点还活着就按顺序跑一遍全部写法，返回 `true`；节点已回收则返回 `false`，调用方据此剪枝。 */
    fun rewrite(): Boolean {
        val node = reference.deref() ?: return false
        for (block in blocks) block(node)
        return true
    }
}
