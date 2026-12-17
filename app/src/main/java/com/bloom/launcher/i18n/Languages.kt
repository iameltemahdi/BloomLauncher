package com.bloom.launcher.i18n

import java.util.Locale

/** Null follows the system. BCP 47 tags keep files portable across Android releases. */
object Languages {
    val tags = listOf(
        "en", "ar", "fr", "es", "de", "it", "pt", "nl", "ru",
        "tr", "pl", "ja", "ko", "zh-Hans", "hi", "id", "sv", "uk",
    )

    fun nativeName(tag: String): String {
        val locale = Locale.forLanguageTag(tag)
        return locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
    }
}
