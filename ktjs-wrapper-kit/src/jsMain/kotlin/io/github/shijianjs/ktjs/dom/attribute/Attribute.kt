package io.github.shijianjs.ktjs.dom.attribute

import io.github.shijianjs.ktjs.dom.attribute.types.BooleanAttributeCodec
import io.github.shijianjs.ktjs.dom.attribute.types.BooleanTextCodec
import io.github.shijianjs.ktjs.dom.attribute.types.DoubleAttributeCodec
import io.github.shijianjs.ktjs.dom.attribute.types.IntAttributeCodec
import io.github.shijianjs.ktjs.dom.attribute.types.LiteralAttributeCodec
import io.github.shijianjs.ktjs.dom.attribute.types.StringAttributeCodec
import io.github.shijianjs.ktjs.dom.attribute.types.StringTokenCodec
import io.github.shijianjs.ktjs.dom.attribute.types.TokenCodec
import web.html.HTMLElement

/**
 * Where an [Attribute] keeps its value.
 *
 * Two storages exist because the DOM has two standard paths for the same text: the attribute map
 * (`getAttribute` / `setAttribute`) and `dataset`, which is the dedicated index for `data-*` names and
 * spells them in camelCase (`data-pswp-width` ↔ `dataset["pswpWidth"]`). Reading a `data-*` name
 * through the attribute map works, but then the dashed spelling has to be retyped at every call site.
 */
interface AttributeStorage {
    fun read(element: HTMLElement, name: String): String?

    fun write(element: HTMLElement, name: String, value: String)

    fun erase(element: HTMLElement, name: String)

    fun contains(element: HTMLElement, name: String): Boolean

    /** The name this attribute has in the markup — what a mutation observer watches. */
    fun markupName(name: String): String = name
}

/** The attribute map, where [AttributeStorage] names are the names in the markup. */
object AttributeNames : AttributeStorage {
    override fun read(element: HTMLElement, name: String): String? = element.getAttribute(name)

    override fun write(element: HTMLElement, name: String, value: String) {
        element.setAttribute(name, value)
    }

    override fun erase(element: HTMLElement, name: String) {
        element.removeAttribute(name)
    }

    override fun contains(element: HTMLElement, name: String): Boolean = element.hasAttribute(name)
}

/**
 * `dataset`, for `data-*` names.
 *
 * Handed a dashed `data-*` name it converts to the camelCase key dataset uses; handed a bare key it
 * uses it as-is. `data-*` names are the same attribute either way, which is also why [Attribute.observe]
 * still watches the attribute `data-…` in the markup.
 */
object DatasetKeys : AttributeStorage {
    override fun read(element: HTMLElement, name: String): String? = element.dataset[key(name)]

    override fun write(element: HTMLElement, name: String, value: String) {
        element.dataset[key(name)] = value
    }

    override fun erase(element: HTMLElement, name: String) {
        // `dataset` is a live view of the `data-*` attributes, so removing the attribute removes the
        // key; there is no `delete` on `DOMStringMap` to reach for.
        element.removeAttribute(markupName(name))
    }

    override fun contains(element: HTMLElement, name: String): Boolean = element.hasAttribute(markupName(name))

    /** `data-pswp-width` → `pswpWidth`; `pswpWidth` stays `pswpWidth`. */
    fun key(name: String): String {
        val bare = name.removePrefix("data-")
        if (!bare.contains('-')) return bare
        return bare.split('-').filter { it.isNotEmpty() }
            .mapIndexed { index, part -> if (index == 0) part else part.replaceFirstChar { it.uppercase() } }
            .joinToString("")
    }

    override fun markupName(name: String): String = if (name.startsWith("data-")) name else "data-$name"
}

/**
 * One attribute **of one element**: a name, the [AttributeCodec] that turns its text into a value,
 * and the element it belongs to.
 *
 * This is the wrapper path. `attr { }` is a *member* of a component you own — it registers itself,
 * reports changes and holds a default — while a wrapper element (`VaadinTagName.button()` → `ButtonElement`)
 * is an `external` class: you cannot add members to it, and Kotlin does not delegate extension
 * properties. So the operation lives on an object instead, and the extension property only hands that
 * object out:
 *
 * ```kotlin
 * val ButtonElement.labelText: Attribute<String> get() = attribute("aria-label")
 *
 * button.labelText.value = "Close"        // aria-label="Close"
 * button.labelText.value                  // "Close"
 * button.labelText.clear()                // attribute removed
 * ```
 *
 * The object is stateless: every read goes through the storage and every write through it too. There
 * is no cached copy that can drift, so a value written by another component, devtools or a raw
 * `setAttribute` is visible on the next read; and creating one costs nothing, which is why the
 * extension property can build one per access.
 *
 * What is deliberately *not* here: registration, `default` and change callbacks that belong to an
 * element's owner. Those are `attr`'s job. A wrapper gets the same reactivity from [observe] instead
 * of a delegate, and the absent-versus-empty distinction from [valueOrNull] / [setOrClear].
 */
class Attribute<T>(
    /** The element whose attribute this object reads and writes. */
    val element: HTMLElement,
    /** Attribute name as it appears in markup and CSS selectors, e.g. `aria-label`. */
    val name: String,
    /** Converts between the attribute text and [T]. */
    val codec: AttributeCodec<T>,
    /** Where the text lives: the attribute map, or `dataset` for a `data-*` name. */
    val storage: AttributeStorage = AttributeNames,
) {

    /** The current value; assigning encodes it (a `null` encoding removes the attribute). */
    var value: T
        get() = storage.read(element, name)?.let(codec::decode) ?: codec.absent
        set(value) {
            write(codec.encode(value))
        }

    /**
     * The current value, or `null` when the attribute is absent — **or** when its text is not
     * something [codec] can read.
     *
     * Wrapper attributes are mostly optional, and absent is not the same as empty:
     * `aria-label=""` and no `aria-label` are different states. [value] cannot express that (it
     * answers [AttributeCodec.absent]), so the distinction lives here; pair it with [setOrClear].
     */
    val valueOrNull: T? get() = storage.read(element, name)?.let(codec::decode)

    /** The attribute text exactly as the browser stores it, `null` when the attribute is absent. */
    val raw: String? get() = storage.read(element, name)

    /** Whether the element carries the attribute at all. */
    val present: Boolean get() = storage.contains(element, name)

    /**
     * Sets [value], or removes the attribute when it is `null`.
     *
     * The nullable counterpart of the [value] setter: `setOrClear(null)` is [clear], anything else is
     * an ordinary write.
     */
    fun setOrClear(value: T?) {
        if (value == null) clear() else this.value = value
    }

    /**
     * Calls [onChange] with the new value whenever this attribute really changes, including writes
     * from markup, devtools or another component — the reactivity `attr` gives the element's owner,
     * without owning the element.
     *
     * Only real changes are reported: writing the same decoded value again, or a write that decodes
     * to the same value (`"3"` → `"03"` on an `Int` attribute), does not fire. A removal reports
     * [AttributeCodec.absent].
     *
     * The callback gets the new value only. The old one and the raw text belong to `AttributeChange`,
     * which is part of the *authoring* side of the kit (the `attr` delegate), not of the wrapper
     * layer — a wrapper reacts to what the element is now. Use [observeAttribute] when the raw text
     * matters.
     *
     * The returned watch holds a live `MutationObserver`: disconnect it when it is no longer needed
     * (normally in the owning component's `disconnectedCallback`).
     */
    fun observe(onChange: (T) -> Unit): AttributeWatch =
        observeRawAttribute(element, storage.markupName(name)) { raw ->
            onChange(raw?.let(codec::decode) ?: codec.absent)
        }

    /** Removes the attribute. */
    fun clear() {
        storage.erase(element, name)
    }

    private fun write(encoded: String?) {
        if (encoded == null) storage.erase(element, name) else storage.write(element, name, encoded)
    }
}

/** This element's `String` attribute [name]; a missing attribute reads as `""`. */
fun HTMLElement.attribute(name: String): Attribute<String> = Attribute(this, name, StringAttributeCodec)

/** This element's `Boolean` attribute [name]; presence semantics, like `hidden`. */
fun HTMLElement.booleanAttribute(name: String): Attribute<Boolean> = Attribute(this, name, BooleanAttributeCodec)

/** This element's `Int` attribute [name]; unreadable text falls back to `0`. */
fun HTMLElement.intAttribute(name: String): Attribute<Int> = Attribute(this, name, IntAttributeCodec)

/** This element's `Double` attribute [name]; unreadable text falls back to `0.0`. */
fun HTMLElement.doubleAttribute(name: String): Attribute<Double> = Attribute(this, name, DoubleAttributeCodec)

/** This element's attribute [name] read through an arbitrary [codec] (an enum, a timestamp, JSON …). */
fun <T> HTMLElement.attribute(name: String, codec: AttributeCodec<T>): Attribute<T> = Attribute(this, name, codec)

/**
 * This element's `data-*` attribute [name], read and written through `dataset`.
 *
 * The value is the same attribute either way; the difference is the standard path. `dataset` is the
 * DOM's own index for `data-*` and spells the key in camelCase, so
 *
 * ```kotlin
 * val PhotoSwipeElement.width: Attribute<Int> get() = dataIntAttribute("pswp-width")
 *
 * photo.width.value = 1200        // dataset.pswpWidth = "1200"  →  data-pswp-width="1200"
 * photo.width.value               // 1200
 * ```
 *
 * keeps the dashed name in one place instead of at every `setAttribute("data-…")`. Pass the dashed
 * name (`data-pswp-width`) or the bare suffix (`pswp-width`) — both address the same key.
 */
fun HTMLElement.dataAttribute(name: String): Attribute<String> =
    Attribute(this, name, StringAttributeCodec, DatasetKeys)

/** This element's `data-*` attribute [name] as an `Int`; see [dataAttribute]. */
fun HTMLElement.dataIntAttribute(name: String): Attribute<Int> =
    Attribute(this, name, IntAttributeCodec, DatasetKeys)

/** This element's `data-*` attribute [name] as a `Double`; see [dataAttribute]. */
fun HTMLElement.dataDoubleAttribute(name: String): Attribute<Double> =
    Attribute(this, name, DoubleAttributeCodec, DatasetKeys)

/**
 * This element's `data-*` attribute [name] with presence semantics, like [booleanAttribute]: the key
 * existing at all is `true`, removing it is `false`.
 */
fun HTMLElement.dataBooleanAttribute(name: String): Attribute<Boolean> =
    Attribute(this, name, BooleanAttributeCodec, DatasetKeys)

/**
 * This element's `data-*` attribute [name] written as the text `true` / `false`.
 *
 * Use this when a reader looks at the **value** rather than at presence — a selector spelled
 * `[data-active='true']`, a test comparing `getAttribute("data-active")`, an `aria-*` style state.
 * `dataBooleanAttribute` would remove the attribute for `false`, which those readers would see as
 * "unset" rather than as `false`.
 */
fun HTMLElement.dataBooleanTextAttribute(name: String): Attribute<Boolean> =
    Attribute(this, name, BooleanTextCodec, DatasetKeys)

/** This element's `data-*` attribute [name] read through an arbitrary [codec]; see [dataAttribute]. */
fun <T> HTMLElement.dataAttribute(name: String, codec: AttributeCodec<T>): Attribute<T> =
    Attribute(this, name, codec, DatasetKeys)

/**
 * This element's attribute [name], limited to [values] — the typed form of a literal attribute like
 * `slot="navbar"` or `orientation="horizontal"`.
 *
 * [token] is how each value spells itself in the markup; wrapper libraries pass the table they
 * generate for their own vocabulary (`literalAttribute("theme", ButtonVariants.all, { it.name })`),
 * which is what turns a typo into a compile error instead of a silently ignored string. Decoding is
 * case-insensitive, and unknown text reads as the first value — see [LiteralAttributeCodec.absent].
 */
fun <T> HTMLElement.literalAttribute(name: String, values: List<T>, token: (T) -> String): Attribute<T> =
    Attribute(this, name, LiteralAttributeCodec(values, token))

/** This element's space-separated token attribute [name] as plain strings; see [TokenListAttribute]. */
fun HTMLElement.tokenListAttribute(name: String): TokenListAttribute<String> =
    TokenListAttribute(this, name, StringTokenCodec)

/**
 * This element's space-separated token attribute [name] read through [codec] — the typed form of a
 * token attribute like `theme="primary small"`.
 *
 * Same storage, two views: `values` hands back [T]s, `tokens` keeps the raw vocabulary so tokens the
 * codec does not know (hand written or third-party ones) survive a typed write.
 *
 * ```kotlin
 * button.tokenListAttribute("theme", ThemeVariantTokenCodec).add(ButtonVariants.primary)
 * ```
 */
fun <T> HTMLElement.tokenListAttribute(name: String, codec: TokenCodec<T>): TokenListAttribute<T> =
    TokenListAttribute(this, name, codec)
