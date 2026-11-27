package io.github.shijianjs.ktjs.dom.attribute.types

import io.github.shijianjs.ktjs.dom.attribute.AttributeCodec

/**
 * A boolean that is written as the text `true` / `false` rather than as the presence of an attribute.
 *
 * Two families of attributes work this way, and neither is the HTML boolean kind:
 *
 * - `aria-*` state (`aria-pressed`, `aria-expanded`, `aria-current` …): the value is the string
 *   `"true"` / `"false"`, and an *absent* attribute is a third state (unset), not `false`.
 * - a demo or app marker that a selector or a test reads **by value** — `[data-active='true']`,
 *   `getAttribute("data-active") == "true"` — where removing the attribute would change what those
 *   readers see.
 *
 * `BooleanAttributeCodec` (presence) would turn `false` into an absent attribute; this one keeps the
 * text. The distinction is the whole reason both codecs exist.
 */
object BooleanTextCodec : AttributeCodec<Boolean> {
    override fun encode(value: Boolean): String? = if (value) "true" else "false"

    override fun decode(value: String): Boolean = value == "true"

    override val absent: Boolean = false
}
