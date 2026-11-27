package io.github.shijianjs.ktjs.dom.demo.page.attribute

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.i18n.Lang
import io.github.shijianjs.ktjs.dom.i18n.Localized

internal class AttributeTexts(
    override val i18nLang: Lang,
    val title: String,
    val summary: String,
    val demoHeading: String,
    val demoHint: String,
    val incrementLabel: String,
    val externalLabel: String,
    val demoNote: String,
    val declaredHeading: String,
    val declaredHint: String,
    val declaredNote: String,
    val wrapperHeading: String,
    val wrapperHint: String,
    val wrapperToggleLabel: String,
    val wrapperRawLabel: String,
    val wrapperNote: String,
    val typedHeading: String,
    val typedHint: String,
    val labelSetLabel: String,
    val labelClearLabel: String,
    val densityLabel: String,
    val typedNote: String,
) : Localized
