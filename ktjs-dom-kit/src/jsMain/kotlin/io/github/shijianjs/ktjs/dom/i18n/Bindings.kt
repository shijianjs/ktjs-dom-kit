package io.github.shijianjs.ktjs.dom.i18n

import js.collections.WeakMap
import js.memory.WeakRef
import web.dom.Node

/**
 * Every registration on the page, in one place.
 *
 * A registration is a DOM node plus a callback — nothing else — so keeping one registry per binder
 * forces a second, invisible structure on the page: *who walks whom*. That walk is the manual
 * recursion this object removes. A page that embeds a component with its own copy had to remember
 * `card.applyTranslation(lang)`; a layout holding a cache of pages looped over the cache. Both go
 * stale the moment a component is added and nobody updates the loop, and both are the same fact
 * ("this node has copy") written down twice.
 *
 * Here nesting stops mattering: [applyAll] walks every live registration once, whatever component
 * created it and however deep it sits. `I18nBinder` keeps the part that is genuinely per-component —
 * which [Translations] a node's block reads, and the resolved [I18nBinder.current] — and delegates
 * storage and traversal to this object.
 *
 * Lifetimes are unchanged: the map is [WeakMap]-keyed by node, so a registration lives exactly as
 * long as the node it writes to, and an element a list drops is collected together with its
 * registration. [binders] and [registered] are lists of [WeakRef] only because a [WeakMap] cannot be
 * iterated; walking them is what [apply] and [applyAll] do, and dead references are pruned on the way.
 */
internal object Bindings {

    /** One write: the binder whose copy it reads, and the block with its type arguments erased. */
    private class Write(val binder: I18nBinder<*>, val write: (Node, Any) -> Unit)

    /** node → the writes registered on it, in registration order. Weak: the node owns the entry. */
    private val writes: WeakMap<Node, MutableList<Write>> = WeakMap()

    /** Only the order [applyAll] walks — a [WeakMap] cannot be iterated, a node list would pin them. */
    private val registered: MutableList<WeakRef<Node>> = mutableListOf()

    /** The binders in play, so a switch can resolve their `current` even when nothing is registered. */
    private val binders: MutableList<WeakRef<I18nBinder<*>>> = mutableListOf()

    /** Adds one write to [node]; the node is remembered the first time it is written to. */
    fun register(binder: I18nBinder<*>, node: Node, write: (Node, Any) -> Unit) {
        val list = writes.get(node)
        if (list == null) {
            writes.set(node, mutableListOf(Write(binder, write)))
            registered += WeakRef(node)
        } else {
            list += Write(binder, write)
        }
        if (!binder.tracked) {
            binder.tracked = true
            binders += WeakRef(binder)
        }
    }

    /** Rewrites the registrations of [binder] only — what a component does when it switches itself. */
    fun apply(binder: I18nBinder<*>, lang: Lang) {
        binder.switchTo(lang)
        walk { it.binder === binder }
    }

    /** Rewrites every registration on the page: one call, nesting irrelevant. */
    fun applyAll(lang: Lang) {
        val alive = mutableListOf<WeakRef<I18nBinder<*>>>()
        for (ref in binders) {
            val binder = ref.deref() ?: continue
            binder.switchTo(lang)
            alive += ref
        }
        if (alive.size != binders.size) {
            binders.clear()
            binders.addAll(alive)
        }
        walk { true }
    }

    /**
     * Runs the writes [keep] accepts and prunes the references whose node has been collected.
     *
     * The copy each write needs is its own binder's `current`, resolved before the walk, so a node
     * registered by two binders gets both — in the order each was registered.
     */
    private fun walk(keep: (Write) -> Boolean) {
        val alive = mutableListOf<WeakRef<Node>>()
        for (ref in registered) {
            val node = ref.deref()
            if (node == null) continue
            val list = writes.get(node) ?: continue
            for (write in list) {
                if (keep(write)) write.write(node, write.binder.copyOfCurrent())
            }
            alive += ref
        }
        if (alive.size != registered.size) {
            registered.clear()
            registered.addAll(alive)
        }
    }
}
