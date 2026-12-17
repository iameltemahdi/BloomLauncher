package com.bloom.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import com.bloom.launcher.R
import com.bloom.launcher.domain.Landscape
import com.bloom.launcher.domain.Profile
import com.bloom.launcher.domain.StatusBar
import com.bloom.launcher.i18n.Languages
import com.bloom.launcher.wallpaper.Scene

private enum class Action(val label: Int, val icon: Int) {
    WALLPAPER(R.string.wallpaper, R.drawable.ic_bloom_mono),
    LANGUAGE(R.string.language, R.drawable.ic_language),
    BACKUPS(R.string.backups, R.drawable.ic_backup),
    SYSTEM(R.string.tv_settings, R.drawable.ic_settings),
}

@Composable
fun SetupScreen(
    scene: Scene?,
    lowRam: Boolean,
    profile: Profile,
    language: String?,
    message: Int?,
    confirming: Boolean,
    setLanguage: (String?) -> Unit,
    setLandscape: (Landscape) -> Unit,
    export: () -> Unit,
    import: () -> Unit,
    previous: () -> Unit,
    confirm: () -> Unit,
    cancel: () -> Unit,
    systemSettings: () -> Unit,
) {
    var panel by rememberSaveable { mutableStateOf<Action?>(null) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val backdrop = Backdrop(scene, size, lowRam)
    val scheme = MaterialTheme.colorScheme
    val first = remember { FocusRequester() }
    val input = LocalInputModeManager.current
    LaunchedEffect(Unit) {
        input.requestInputMode(InputMode.Keyboard)
        first.requestFocus()
    }
    Box(Modifier.fillMaxSize().background(scheme.background).onSizeChanged { size = it }) {
        if (scene != null) {
            Image(remember(scene.frame) { scene.frame.asImageBitmap() }, null,
                Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 42.dp, vertical = 26.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Image(
                    bitmap = ImageBitmap.imageResource(R.drawable.ic_bloom),
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                    filterQuality = FilterQuality.Medium,
                )
                Text(stringResource(R.string.brand), color = scheme.onSurface,
                    style = MaterialTheme.typography.headlineMediumEmphasized)
            }
            if (profile.display.statusBar != StatusBar.HIDDEN) {
                StatusPill(backdrop, profile.display.clock)
            }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).padding(horizontal = 36.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (message != null) {
                Text(
                    stringResource(message),
                    Modifier.background(scheme.surface, CircleShape).padding(horizontal = 24.dp, vertical = 12.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    color = scheme.onSurface, style = MaterialTheme.typography.bodyLarge,
                )
            }
            Glass(backdrop, MaterialTheme.shapes.extraLargeIncreased, Modifier.widthIn(max = 680.dp)) {
                Row(
                    Modifier.padding(14.dp).height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    for (action in Action.entries) {
                        val focus = if (action == Action.WALLPAPER) Modifier.focusRequester(first) else Modifier
                        SetupTile(action, Modifier.weight(1f).fillMaxHeight().then(focus)) {
                            if (action == Action.SYSTEM) systemSettings() else panel = action
                        }
                    }
                }
            }
        }
    }

    val close = { panel = null }
    when (panel) {
        Action.WALLPAPER -> ChoiceDialog(
            R.string.wallpaper,
            listOf(R.string.moonlight, R.string.sunset, R.string.lilac, R.string.forest).map { stringResource(it) },
            profile.wallpaper.preset.ordinal, close,
        ) { setLandscape(Landscape.entries[it]); close() }
        Action.LANGUAGE -> ChoiceDialog(
            R.string.language,
            listOf(stringResource(R.string.follow_system)) + Languages.tags.map(Languages::nativeName),
            Languages.tags.indexOf(language) + 1, close,
        ) { setLanguage(Languages.tags.getOrNull(it - 1)); close() }
        Action.BACKUPS -> ChoiceDialog(
            R.string.backups,
            listOf(R.string.export_json, R.string.import_json, R.string.previous).map { stringResource(it) },
            null, close,
        ) { index ->
            close()
            when (index) {
                0 -> export()
                1 -> import()
                2 -> previous()
            }
        }
        else -> Unit
    }
    if (confirming) {
        ChoiceDialog(
            R.string.confirm_restore, listOf(stringResource(R.string.cancel), stringResource(R.string.restore)),
            null, cancel,
        ) { if (it == 1) confirm() else cancel() }
    }
}

@Composable
private fun SetupTile(action: Action, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val scale by animateFloatAsState(if (focused) 1.055f else 1f, motion.fastSpatialSpec(), label = "Focus scale")
    val background by animateColorAsState(
        if (focused) colors.primary else colors.onSurface.copy(alpha = .12f),
        motion.fastEffectsSpec(), label = "Focus fill",
    )
    val foreground = if (focused) colors.onPrimary else colors.onSurface
    val shape = MaterialTheme.shapes.largeIncreased
    Column(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .onFocusChanged { focused = it.isFocused }
            .clip(shape).background(background)
            .border(if (focused) 2.dp else 1.dp, if (focused) colors.onSurface else colors.outline.copy(.2f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // The lotus includes a wider transparent margin than the line icons.
        if (action == Action.WALLPAPER) {
            Image(
                bitmap = ImageBitmap.imageResource(action.icon),
                contentDescription = null,
                modifier = Modifier.size(30.dp).scale(1.2f),
                colorFilter = ColorFilter.tint(foreground),
                filterQuality = FilterQuality.Medium,
            )
        } else {
            Image(painterResource(action.icon), null, Modifier.size(30.dp), colorFilter = ColorFilter.tint(foreground))
        }
        Text(stringResource(action.label), color = foreground, textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMediumEmphasized)
    }
}
