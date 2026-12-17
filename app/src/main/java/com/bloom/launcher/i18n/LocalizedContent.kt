package com.bloom.launcher.i18n

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

@Composable
fun LocalizedContent(tag: String?, content: @Composable () -> Unit) {
    val base = LocalContext.current
    val system = LocalConfiguration.current
    val config = remember(system, tag) {
        Configuration(system).apply {
            if (tag != null) setLocale(Locale.forLanguageTag(tag))
        }
    }
    val context = remember(base, config) { base.createConfigurationContext(config) }
    val direction = if (config.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL) {
        LayoutDirection.Rtl
    } else LayoutDirection.Ltr
    CompositionLocalProvider(
        LocalContext provides context,
        LocalConfiguration provides config,
        LocalLayoutDirection provides direction,
        content = content,
    )
}
