package com.bloom.launcher.ui

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.bloom.launcher.wallpaper.Scene

internal data class Backdrop(val scene: Scene?, val size: IntSize, val lowRam: Boolean)

@Composable
internal fun Glass(
    backdrop: Backdrop,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val bitmap = backdrop.scene?.frame
    val blur = Build.VERSION.SDK_INT >= 31 && !backdrop.lowRam && bitmap != null && backdrop.size != IntSize.Zero
    val tint = colors.surface
    Box(modifier.clip(shape).border(1.dp, colors.onSurface.copy(alpha = .25f), shape)) {
        if (blur) {
            // Blur only the matching wallpaper crop. Foreground text and icons stay sharp.
            var origin by remember { mutableStateOf(IntOffset.Zero) }
            val image = remember(bitmap) { bitmap.asImageBitmap() }
            Canvas(Modifier.matchParentSize().onGloballyPositioned { origin = it.positionInRoot().round() }
                .blur(16.dp)) {
                drawImage(image, dstOffset = -origin, dstSize = backdrop.size)
            }
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            tint.copy(alpha = if (blur) .57f else .76f),
            colors.background.copy(alpha = .88f),
        ))))
        content()
    }
}
