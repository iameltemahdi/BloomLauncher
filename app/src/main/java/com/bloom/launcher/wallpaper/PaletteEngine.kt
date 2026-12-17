package com.bloom.launcher.wallpaper

import android.graphics.Bitmap
import android.os.Build
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class WallpaperColors(val dominant: Int, val vibrant: Int, val muted: Int) {
    companion object {
        val Default = WallpaperColors(0xff112a48.toInt(), 0xff4adfc6.toInt(), 0xff507387.toInt())
    }
}

object PaletteEngine {
    /** Accepts a rendered gradient, decoded still or sampled video frame. Caller owns the bitmap. */
    suspend fun extract(frame: Bitmap): WallpaperColors = withContext(Dispatchers.Default) {
        val source = if (Build.VERSION.SDK_INT >= 26 && frame.config == Bitmap.Config.HARDWARE) {
            frame.copy(Bitmap.Config.ARGB_8888, false) ?: return@withContext WallpaperColors.Default
        } else frame
        val palette = try {
            Palette.from(source).resizeBitmapArea(112 * 112).maximumColorCount(16).generate()
        } finally {
            if (source !== frame) source.recycle()
        }
        val dominant = palette.getDominantColor(WallpaperColors.Default.dominant)
        WallpaperColors(
            dominant = dominant,
            vibrant = palette.getVibrantColor(palette.getLightVibrantColor(dominant)),
            muted = palette.getMutedColor(palette.getDarkMutedColor(dominant)),
        )
    }
}
