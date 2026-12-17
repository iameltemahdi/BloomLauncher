package com.bloom.launcher.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader.TileMode.CLAMP
import androidx.core.graphics.ColorUtils.blendARGB
import androidx.core.graphics.ColorUtils.setAlphaComponent
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import com.bloom.launcher.domain.Landscape
import com.bloom.launcher.domain.Wallpaper
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class Scene(val frame: Bitmap, val colors: WallpaperColors)

private data class Tones(val zenith: Int, val sky: Int, val horizon: Int, val mist: Int, val land: Int)

private fun Landscape.tones() = when (this) {
    Landscape.MOONLIGHT -> Tones(0x071334, 0x204380, 0x82ddde, 0x447fab, 0x04142b)
    Landscape.SUNSET -> Tones(0x26193e, 0xb04964, 0xffc06f, 0xcb6559, 0x210f2b)
    Landscape.LILAC -> Tones(0x161238, 0x6553b9, 0xffbadb, 0x957ac4, 0x190e35)
    Landscape.FOREST -> Tones(0x05293a, 0x197877, 0xffe7a2, 0x60a895, 0x05212b)
}

private fun Int.opaque() = this or Color.BLACK

/** Render only on source changes. Limit bitmap memory to ~2 MiB on low-RAM TVs. */
suspend fun renderScene(source: Wallpaper, lowRam: Boolean): Scene = withContext(Dispatchers.Default) {
    val width = if (lowRam) 960 else 1920
    val bitmap = createBitmap(width, width * 9 / 16)
    val canvas = Canvas(bitmap)
    canvas.scale(width / 1600f, width / 1600f)
    if (source.customGradient.isNotEmpty()) {
        val colors = source.customGradient.map(Color::parseColor).toIntArray()
        canvas.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 1600f, 900f, colors, null, CLAMP) })
    } else {
        LandscapePainter(canvas, source.preset.tones()).draw(source.preset == Landscape.MOONLIGHT)
    }
    if (source.dimPercent > 0) canvas.drawColor(setAlphaComponent(Color.BLACK, source.dimPercent * 255 / 100))
    Scene(bitmap, PaletteEngine.extract(bitmap))
}

/** A deterministic illustration on a 1600 × 900 canvas. No network or wallpaper assets. */
private class LandscapePainter(private val canvas: Canvas, tones: Tones) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val random = Random(418)
    private val top = tones.zenith.opaque()
    private val sky = tones.sky.opaque()
    private val horizon = tones.horizon.opaque()
    private val mist = tones.mist.opaque()
    private val land = tones.land.opaque()
    private val moonX = 1000f
    private val water = 537f

    fun draw(night: Boolean) {
        gradient(0f, water, top, sky, horizon)
        if (night) aurora()
        repeat(560) {
            val x = random.nextFloat() * 1600
            val y = random.nextFloat() * 420
            val a = random.nextInt(70, 255) * (1f - y / 440)
            paint.color = setAlphaComponent(Color.WHITE, a.toInt())
            canvas.drawCircle(x, y, if (it % 24 == 0) 1.9f else random.nextFloat() + 0.35f, paint)
        }
        val sun = blendARGB(horizon, Color.WHITE, if (night) .91f else .67f)
        glow(moonX, 286f, 290f, setAlphaComponent(horizon, 110))
        glow(moonX, 286f, 100f, setAlphaComponent(sun, 90))
        paint.color = sun
        canvas.drawCircle(moonX, 286f, 43f, paint)

        ridge(floatArrayOf(390f, 373f, 300f, 408f, 367f, 455f, 389f, 451f, 366f, 311f, 390f, 330f, 290f), .23f)
        ridge(floatArrayOf(300f, 390f, 408f, 490f, 448f, 392f, 463f, 505f, 444f, 410f, 320f, 370f), .47f)
        ridge(floatArrayOf(352f, 420f, 396f, 430f, 481f, 522f, 489f, 426f, 406f, 350f), .67f, 12f)
        ridge(floatArrayOf(375f, 437f, 502f, 524f, 539f, 524f, 476f, 414f), .86f, 29f)
        // The horizon is reflected in the still water before adding short glints.
        gradient(water, 900f, blendARGB(mist, horizon, .65f), sky, land)
        repeat(840) {
            val t = random.nextFloat()
            val x = random.nextFloat() * 1600
            val y = water + t * 345
            paint.color = setAlphaComponent(if (it % 3 == 0) sun else land, random.nextInt(8, 44))
            canvas.drawRect(x, y, x + random.nextFloat() * 75, y + 1 + t, paint)
        }
        repeat(120) {
            val t = random.nextFloat()
            val x = moonX + (random.nextFloat() - .5f) * (60 + 240 * t)
            val y = water + t * 214
            paint.color = setAlphaComponent(sun, (random.nextInt(80, 230) * (1 - t)).toInt())
            val length = 3 + random.nextFloat() * 30
            canvas.drawOval(x - length, y, x + length, y + 1.8f, paint)
        }
        shore(690f, 562f, 230f)
        canvas.withTranslation(x = 1600f) {
            scale(-1f, 1f)
            shore(412f, 601f, 310f)
        }
        gradient(620f, 900f, Color.TRANSPARENT, setAlphaComponent(land, 135))
    }

    private fun aurora() {
        val mint = 0xFF4AFCC7.toInt()
        for (i in 0..540) {
            val t = i / 540f
            val band = Path().apply {
                moveTo(-20f, 220f - t * 240)
                cubicTo(420f, 410f - t * 500, 453f, 58f - t * 110, 940f, -32f - t * 400)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2.5f
            paint.color = setAlphaComponent(mint, (18 * (1f - t) * (1f - t)).toInt())
            canvas.drawPath(band, paint)
        }
        paint.style = Paint.Style.FILL
    }

    private fun ridge(y: FloatArray, depth: Float, trees: Float = 0f) {
        val path = Path()
        val color = blendARGB(mist, land, depth)
        paint.color = color
        var noise = 0f
        path.moveTo(0f, water)
        for (x in 0..1600 step 4) {
            val u = x / 1600f * (y.size - 1)
            val i = u.toInt().coerceAtMost(y.size - 2)
            noise = noise * .82f + (random.nextFloat() - .5f) * 9f
            val height = y[i] + (y[i + 1] - y[i]) * (u - i) + noise + 4f * sin(x * .043f)
            path.lineTo(x.toFloat(), height)
            if (trees > 0) pine(x.toFloat(), height + 5, random.nextFloat() * trees + 8)
        }
        path.lineTo(1600f, water)
        path.close()
        paint.shader = LinearGradient(0f, 375f, 0f, water, color, blendARGB(color, horizon, .24f), CLAMP)
        canvas.drawPath(path, paint)
        paint.shader = null
    }

    private fun shore(width: Float, base: Float, height: Float) {
        paint.color = land
        val path = Path().apply { moveTo(0f, base + 50f) }
        for (x in 0..width.toInt() step 5) {
            val t = 1 - x / width
            val y = base - (height * .42f + 13 * sin(x * .024f)) * t
            path.lineTo(x.toFloat(), y)
            val h = t * height * (.15f + random.nextFloat() * .75f)
            if (h > 5) pine(x.toFloat(), y + 6, h)
        }
        path.quadTo(width * .52f, base + 9f, 0f, base + 58)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun pine(x: Float, base: Float, h: Float) {
        val tree = Path()
        tree.moveTo(x, base - h)
        for (side in listOf(1, -1)) {
            val count = if (h < 45) 4 else 11
            for (i in 1..count) {
                val t = i.toFloat() / count
                val w = side * h * (.035f + .16f * t) * (.68f + random.nextFloat() * .32f)
                tree.lineTo(x + w, base - h * (1 - t))
                tree.lineTo(x + w * .4f, base - h * (1 - t + .035f))
            }
            tree.lineTo(x, base + 2)
            tree.lineTo(x, base - h)
        }
        canvas.drawPath(tree, paint)
    }

    private fun glow(x: Float, y: Float, radius: Float, color: Int) {
        paint.alpha = 255
        paint.shader = RadialGradient(x, y, radius, color, setAlphaComponent(color, 0), CLAMP)
        canvas.drawCircle(x, y, radius, paint)
        paint.shader = null
    }

    private fun gradient(y1: Float, y2: Float, vararg colors: Int) {
        paint.shader = LinearGradient(0f, y1, 0f, y2, colors, null, CLAMP)
        canvas.drawRect(0f, y1, 1600f, y2, paint)
        paint.shader = null
    }
}
