package com.bloom.launcher

import android.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bloom.launcher.domain.Landscape
import com.bloom.launcher.domain.Wallpaper
import com.bloom.launcher.ui.theme.bloomScheme
import com.bloom.launcher.wallpaper.PaletteEngine
import com.bloom.launcher.wallpaper.WallpaperColors
import com.bloom.launcher.wallpaper.renderScene
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaletteTest {
    @Test fun gradientPalettesAreDistinctAndReadable() = runBlocking {
        val palettes = Landscape.entries.map { preset ->
            val scene = renderScene(Wallpaper(preset = preset), lowRam = true)
            assertEquals(960, scene.frame.width)
            scene.colors
        }
        assertEquals(palettes.size, palettes.toSet().size)
        val extremes = listOf(Color.BLACK, Color.WHITE).map { WallpaperColors(it, it, it) }
        for (colors in palettes + extremes) with(bloomScheme(colors)) {
            assertTrue(ColorUtils.calculateContrast(onPrimary.toArgb(), primary.toArgb()) >= 4.5)
            assertTrue(ColorUtils.calculateContrast(onSurface.toArgb(), surface.toArgb()) >= 4.5)
        }
    }

    @Test fun sampledFrameIsNotRecycled() = runBlocking {
        val frame = createBitmap(96, 54)
        frame.eraseColor(Color.rgb(35, 182, 133))
        val colors = PaletteEngine.extract(frame)
        assertTrue(Color.green(colors.dominant) > Color.red(colors.dominant))
        assertFalse(frame.isRecycled)
    }
}
