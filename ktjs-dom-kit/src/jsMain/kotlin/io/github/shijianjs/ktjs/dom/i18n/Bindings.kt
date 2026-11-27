package io.github.shijianjs.ktjs.dom.i18n

import js.collections.WeakMap
import js.memory.WeakRef
import web.dom.Node

/**
 * The page's two i18n facts, in one place: which language is active, and which nodes carry copy.
 *
 * Both are page-wide by nature — a site shows exactly one language at a time, and a registration is a
 * DOM node plus a callback with no component in it. Holding either on an `I18nBinder` would mean as
 * many copies of the truth as there are components, and a second structure nobody wrote down: *who
 * walks whom*. That walk is what this object removes. A page that embedded a component with its own
 * copy had to remember `card.applyTranslation(lang)`; a layout holding a cache of pages looped over
 * the cache. Both go stale the moment a component is added and nobody updates the loop.
 *
 * Here nesting stops mattering: [switch] walks every live registration once, whatever component
 * created it and however deep it sits, and every block resolves its copy from [lang] while it runs —
 * so an `I18nBinder` stores nothing but the [Translations] it was given, and no switch has to be
 * handed down level by level.
 *
 * Lifetimes are unchanged: the map is [WeakMap]-keyed by node, so a registration lives exactly as
 * long as the node it writes to, and an element a list drops is collected together with its
 * registration. [registered] is a list of [WeakRef] only because a [WeakMap] cannot be iterated;
 * walking it is what [switch] does, and dead references are pruned on the way.
 */
internal object Bindings {

    /**
     * The language in force.
     *
     * `en` until something switches: not a guess about the site, because `Translations` falls back to
     * *its own* first declared language for a tag it has no entry for — a site without English copy
     * therefore renders its first language, not an empty page. `LanguageState` and
     * `I18nBinder.applyTranslation` are the two things that set it, and both go through [switch].
     */
    var lang: Lang = Langs.EN
        private set

    /** One write: a block with its type argument erased, resolving its own copy when it runs. */
    private class Write(val write: (Node) -> Unit)

    /** node → the writes registered on it, in registration order. Weak: the node owns the entry. */
    private val writes: WeakMap<Node, MutableList<Write>> = WeakMap()

    /** Only the walk order — a [WeakMap] cannot be iterated, a node list would pin the nodes. */
    private val registered: MutableList<WeakRef<Node>> = mutableListOf()

    /** Adds one write to [node]; the node is remembered the first time it is written to. */
    fun register(node: Node, write: (Node) -> Unit) {
        val list = writes.get(node)
        if (list == null) {
            writes.set(node, mutableListOf(Write(write)))
            registered += WeakRef(node)
        } else {
            list += Write(write)
        }
    }

    /** Sets [lang] and rewrites every registration on the page: one call, nesting irrelevant. */
    fun switch(lang: Lang) {
        this.lang = lang
        val alive = mutableListOf<WeakRef<Node>>()
        for (ref in registered) {
            val node = ref.deref() ?: continue
            val list = writes.get(node) ?: continue
            for (write in list) write.write(node)
            alive += ref
        }
        if (alive.size != registered.size) {
            registered.clear()
            registered.addAll(alive)
        }
    }
}
