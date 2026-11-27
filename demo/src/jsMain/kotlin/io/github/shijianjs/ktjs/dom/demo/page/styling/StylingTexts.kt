package io.github.shijianjs.ktjs.dom.demo.page.styling

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.i18n.Lang
import io.github.shijianjs.ktjs.dom.i18n.Localized

internal class StylingTexts(
    override val i18nLang: Lang,
    val title: String,
    val summary: String,
    val adoptedHeading: String,
    val adoptedHint: String,
    val adoptedNote: String,
    val hoverLabel: String,
    val ladderHeading: String,
    val inlineStep: String,
    val sheetStep: String,
    val sharedStep: String,
    val selectorHeading: String,
    val selectorHint: String,
    val selectorNote: String,
    val chipPlain: String,
    val chipSelected: String,
) : Localized
