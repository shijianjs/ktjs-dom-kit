package io.github.shijianjs.ktjs.dom.internal

import js.collections.WeakMap
import js.memory.WeakRef

/**
 * 一张弱键动作表：对象 → 挂在它上面的一串动作；对象被回收，这条登记随之消失。
 *
 * 存两种索引，因为平台只有这种组合能同时满足两件事：`WeakMap` 能按弱键取到动作表，却**不能遍历**；
 * 而把键放进普通列表里又会让它永远回收不掉。于是 `WeakMap` 负责「按键取」，另一份
 * `WeakRef<Entry>` 列表负责「按登记顺序遍历」，遍历时把键已回收的项剪掉。
 *
 * 动作收到自己的键，所以它可以是任何以这个键为参数的动作（给节点写文案、给节点挂监听……）；
 * 同一个键可以挂多个动作，按登记顺序执行。键必须是对象 —— `WeakMap` 的键不能是不可回收的原始值。
 */
internal class WeakActions<K : Any> {

    /** 一个键及挂在它上面的全部动作；键用弱引用拿着，所以这份登记不替页面留住它。 */
    private class Entry<K : Any>(key: K) {
        private val reference: WeakRef<K> = WeakRef(key)
        private val actions: MutableList<(K) -> Unit> = mutableListOf()

        fun add(action: (K) -> Unit) {
            actions += action
        }

        /** 键还活着就按顺序跑一遍全部动作，返回 `true`；键已被回收则返回 `false`。 */
        fun run(): Boolean {
            val key = reference.deref() ?: return false
            for (action in actions) action(key)
            return true
        }
    }

    /** 按键取动作表；键被回收时这一项自动失效。 */
    private val byKey: WeakMap<K, Entry<K>> = WeakMap()

    /** 只为了能遍历 —— `WeakMap` 不行，而直接持有键又会让它永远回收不掉。 */
    private val order: MutableList<WeakRef<Entry<K>>> = mutableListOf()

    /** 往 [key] 上再挂一个 [action]，保留登记顺序；第一次挂时这条登记一并进入遍历顺序。 */
    fun add(key: K, action: (K) -> Unit) {
        val entry = byKey.get(key) ?: Entry(key).also {
            byKey.set(key, it)
            order += WeakRef(it)
        }
        entry.add(action)
    }

    /**
     * 按登记顺序让每个还活着的键跑一遍自己的动作，并剪掉键已回收的项。
     *
     * 遍历的是快照：动作里可能给新键登记（那是新的一次 [add]），直接遍历 `order` 会让遍历失效；
     * 新登记留在列表里，下一轮照样跑。
     */
    fun runAll() {
        for (reference in order.toList()) {
            val entry = reference.deref()
            if (entry == null || !entry.run()) order -= reference
        }
    }
}
