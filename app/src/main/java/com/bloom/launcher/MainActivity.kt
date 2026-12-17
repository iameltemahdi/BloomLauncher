package com.bloom.launcher

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.tv.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import com.bloom.launcher.i18n.LocalizedContent
import com.bloom.launcher.ui.LauncherViewModel
import com.bloom.launcher.ui.SetupScreen
import com.bloom.launcher.ui.theme.BloomTheme
import com.bloom.launcher.wallpaper.WallpaperColors
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val model by viewModels<LauncherViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        setContent { Launcher() }
    }

    @Composable
    private fun Launcher() {
        val state by model.settings.collectAsStateWithLifecycle()
        val failed by model.failed.collectAsStateWithLifecycle()
        val scene by model.scene.collectAsStateWithLifecycle()
        val pending by model.pending.collectAsStateWithLifecycle()
        val message by model.message.collectAsStateWithLifecycle()
        val create = rememberLauncherForActivityResult(CreateDocument("application/json")) {
            if (it != null) model.export(it)
        }
        val open = rememberLauncherForActivityResult(OpenDocument()) {
            if (it != null) model.prepareImport(it)
        }
        LaunchedEffect(message) {
            if (message != null) {
                delay(3500)
                model.clearMessage()
            }
        }
        val active = state?.activeProfile
        val colors = scene?.colors?.takeIf { active?.display?.dynamicColor == true }
        LocalizedContent(state?.language) {
            BloomTheme(colors ?: WallpaperColors.Default) {
                if (failed) {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    ) {
                        Text(stringResource(R.string.failure), color = MaterialTheme.colorScheme.onSurface)
                        Button(onClick = model::retry) { Text(stringResource(R.string.retry)) }
                        Button(onClick = { openSystemSettings() }) { Text(stringResource(R.string.tv_settings)) }
                    }
                } else if (active != null) {
                    SetupScreen(
                        scene = scene,
                        lowRam = model.lowRam,
                        profile = active,
                        language = state?.language,
                        message = message,
                        confirming = pending != null,
                        setLanguage = model::language,
                        setLandscape = model::landscape,
                        export = { withHandler { create.launch("bloom.json") } },
                        import = { withHandler { open.launch(arrayOf("application/json", "text/plain")) } },
                        previous = model::preparePrevious,
                        confirm = model::confirmRestore,
                        cancel = model::cancelRestore,
                        systemSettings = ::openSystemSettings,
                    )
                }
            }
        }
    }

    private fun openSystemSettings() = withHandler { startActivity(Intent(Settings.ACTION_SETTINGS)) }

    // Some TV firmware ships without a Storage Access Framework document picker.
    private fun withHandler(action: () -> Unit) {
        try {
            action()
        } catch (_: ActivityNotFoundException) {
            model.reportFailure()
        } catch (_: SecurityException) {
            model.reportFailure()
        }
    }
}
