package io.github.shijianjs.ktjs.dom.demo.page.webcomponent

import io.github.shijianjs.ktjs.dom.element.invoke
import io.github.shijianjs.ktjs.dom.i18n.Lang
import io.github.shijianjs.ktjs.dom.i18n.Localized

internal class WebComponentTexts(
    override val i18nLang: Lang,
    val title: String,
    val summary: String,
    val instancesHeading: String,
    val instancesHint: String,
    val addInstanceLabel: String,
    val incrementLabel: String,
    val instancesNote: String,
    val definitionHeading: String,
    val definitionHint: String,
    val definitionNote: String,
    val registryHeading: String,
    val registryHint: String,
    val registryNote: String,
) : Localized
