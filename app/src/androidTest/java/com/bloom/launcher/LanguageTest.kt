package com.bloom.launcher

import android.content.res.Configuration
import android.view.View
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bloom.launcher.i18n.Languages
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageTest {
    @Test fun everyLanguageResolvesFromPackagedResources() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val translations = Languages.tags.map { tag ->
            val config = Configuration(context.resources.configuration)
            config.setLocale(Locale.forLanguageTag(tag))
            assertEquals(tag == "ar", config.layoutDirection == View.LAYOUT_DIRECTION_RTL)
            context.createConfigurationContext(config).getString(R.string.follow_system)
        }
        assertEquals(18, translations.distinct().size)
    }
}
