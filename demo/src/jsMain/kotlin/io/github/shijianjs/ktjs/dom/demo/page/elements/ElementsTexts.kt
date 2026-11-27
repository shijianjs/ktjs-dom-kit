package io.github.shijianjs.ktjs.dom.demo.page.elements

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.element.unaryPlus
import io.github.shijianjs.ktjs.dom.i18n.Lang
import io.github.shijianjs.ktjs.dom.i18n.Localized

internal class ElementsTexts(
    override val i18nLang: Lang,
    val title: String,
    val summary: String,
    val typedHeading: String,
    val typedHint: String,
    val typedExample: String,
    val typedNode: String,
    /** The sentence's two text nodes; the inline code between them is not translatable. */
    val typedNoteLead: String,
    val typedNoteTail: String,
    val collectionHeading: String,
    val collectionHint: String,
    val addLabel: String,
    val collectionNote: String,
    val subtreeHeading: String,
    val subtreeHint: String,
    val subtreeCode: String,
    val subtreeNote: String,
) : Localized
