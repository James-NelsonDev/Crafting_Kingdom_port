package com.instinct.craftingkingdom

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** The three language choices, in the order the Options row cycles through them. */
const val LANG_FOLLOW = ""
const val LANG_ENGLISH = "en"
const val LANG_INDONESIAN = "in"

fun nextLanguage(current: String): String = when (current) {
    LANG_FOLLOW -> LANG_ENGLISH
    LANG_ENGLISH -> LANG_INDONESIAN
    else -> LANG_FOLLOW
}

/** The language a context is actually speaking, so the Options row can say it honestly. */
fun shownLanguage(ctx: Context): String {
    val tag = Settings.language(ctx)
    if (tag.isNotEmpty()) return tag
    val fromPhone = ctx.resources.configuration.locales[0]?.language ?: "en"
    return if (fromPhone == "in") LANG_INDONESIAN else LANG_ENGLISH
}

/**
 * Wraps a context in the language he picked in Options. With nothing picked the context is left
 * alone and the phone decides, which is the default he asked for.
 */
fun localised(base: Context): Context {
    val tag = Settings.language(base)
    if (tag.isEmpty()) return base
    val locale = Locale.forLanguageTag(tag)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
}
