package com.bloom.launcher.ui.theme

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme
import com.bloom.launcher.wallpaper.WallpaperColors

/** Keep foreground pairs legible on both very bright and near-black frame samples. */
internal fun bloomScheme(colors: WallpaperColors): androidx.compose.material3.ColorScheme {
    val accent = Color(colors.vibrant)
    val secondary = Color(colors.muted)
    val base = lerp(Color(colors.dominant), Color(0xFF06101B), 0.72f)
    val ink = Color(0xFF081725)
    val light = Color(0xFFF5FAFF)
    val focus = lerp(accent, Color.White, 0.75f)
    val container = lerp(ink, accent, 0.21f)
    val surface = lerp(base, secondary, 0.10f)
    return darkColorScheme(
        primary = focus, onPrimary = ink, primaryContainer = container, onPrimaryContainer = light,
        inversePrimary = container,
        secondary = lerp(secondary, light, 0.75f), onSecondary = ink,
        secondaryContainer = lerp(ink, secondary, 0.24f), onSecondaryContainer = light,
        tertiary = lerp(accent, light, 0.63f), onTertiary = ink,
        tertiaryContainer = container, onTertiaryContainer = light,
        background = base, onBackground = light,
        surface = surface, onSurface = light, onSurfaceVariant = lerp(light, secondary, 0.16f),
        surfaceTint = focus, surfaceVariant = lerp(ink, secondary, 0.25f),
        surfaceDim = base, surfaceBright = lerp(surface, light, 0.20f),
        surfaceContainerLowest = ink, surfaceContainerLow = base, surfaceContainer = surface,
        surfaceContainerHigh = lerp(surface, light, 0.08f),
        surfaceContainerHighest = lerp(surface, light, 0.15f),
        inverseSurface = light, inverseOnSurface = ink,
        outline = lerp(secondary, light, 0.6f), outlineVariant = lerp(base, light, 0.32f),
    )
}

@Composable
fun BloomTheme(colors: WallpaperColors, content: @Composable () -> Unit) {
    val scheme = remember(colors) { bloomScheme(colors) }
    val tv = remember(scheme) {
        with(scheme) {
            tvDarkColorScheme(
                primary = primary, onPrimary = onPrimary,
                primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
                secondary = secondary, onSecondary = onSecondary,
                secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
                tertiary = tertiary, onTertiary = onTertiary,
                tertiaryContainer = tertiaryContainer, onTertiaryContainer = onTertiaryContainer,
                surface = surface, onSurface = onSurface, surfaceVariant = surfaceVariant,
                onSurfaceVariant = onSurfaceVariant, background = background, onBackground = onBackground,
                border = outline, borderVariant = outlineVariant, inversePrimary = inversePrimary,
                inverseSurface = inverseSurface, inverseOnSurface = inverseOnSurface,
            )
        }
    }
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive()) {
        TvMaterialTheme(colorScheme = tv, content = content)
    }
}
