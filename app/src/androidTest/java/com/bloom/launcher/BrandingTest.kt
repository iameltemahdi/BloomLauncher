package com.bloom.launcher

import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrandingTest {
    @Test fun launcherExposesTvBannerAndMaskedLotus() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = context.packageManager
        val banner = requireNotNull(manager.getApplicationBanner(context.packageName))
        assertEquals(16 * banner.intrinsicHeight, 9 * banner.intrinsicWidth)

        val icon = manager.getApplicationIcon(context.packageName)
        if (Build.VERSION.SDK_INT >= 26) {
            assertTrue(icon is AdaptiveIconDrawable)
            if (Build.VERSION.SDK_INT >= 33) {
                val mask = requireNotNull((icon as AdaptiveIconDrawable).monochrome)
                    .toBitmap(108, 108)
                var coverage = 0
                for (y in 0 until 108) for (x in 0 until 108) {
                    if (Color.alpha(mask.getPixel(x, y)) < 128) continue
                    // The artwork fits the 66 dp safe circle of a 108 dp adaptive layer.
                    assertTrue((x - 54) * (x - 54) + (y - 54) * (y - 54) <= 33 * 33)
                    coverage++
                }
                assertTrue(coverage > 1000)
            }
        }
    }
}
