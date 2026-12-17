package com.bloom.launcher.ui

import android.app.ActivityManager
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bloom.launcher.BloomApplication
import com.bloom.launcher.R
import com.bloom.launcher.domain.Landscape
import com.bloom.launcher.domain.LauncherSettings
import com.bloom.launcher.domain.WallpaperSource
import com.bloom.launcher.wallpaper.renderScene
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BloomApplication
    val lowRam = app.getSystemService(ActivityManager::class.java).isLowRamDevice
    private val _message = MutableStateFlow<Int?>(null)
    val message = _message.asStateFlow()
    private val _pending = MutableStateFlow<LauncherSettings?>(null)
    val pending = _pending.asStateFlow()
    private val _failed = MutableStateFlow(false)
    val failed = _failed.asStateFlow()

    private val retries = Channel<Unit>(Channel.CONFLATED)
    fun retry() { retries.trySend(Unit) }

    val settings = flow {
        val repository = withContext(Dispatchers.IO) { app.settings }
        emitAll(repository.settings)
    }.retryWhen { error, _ ->
        if (error !is IOException) throw error
        _failed.value = true
        retries.receive()
        _failed.value = false
        true
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val scene = settings.filterNotNull().map { it.activeProfile.wallpaper }.distinctUntilChanged()
        .map { renderScene(it, lowRam) }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun language(tag: String?) = perform {
        app.settings.update { it.copy(language = tag) }
    }

    fun landscape(preset: Landscape) = perform {
        app.settings.update { state ->
            state.editActive { profile ->
                profile.copy(wallpaper = profile.wallpaper.copy(
                    source = WallpaperSource.GRADIENT, preset = preset, customGradient = emptyList(),
                    mediaUri = null, timeBased = false,
                ))
            }
        }
    }

    fun export(uri: Uri) = perform {
        app.documents.write(uri, app.settings.settings.first())
        _message.value = R.string.saved
    }

    fun prepareImport(uri: Uri) = perform { _pending.value = app.documents.read(uri) }

    fun preparePrevious() = perform {
        _pending.value = app.settings.previous()
        if (_pending.value == null) _message.value = R.string.no_previous
    }

    fun confirmRestore() = perform {
        val replacement = _pending.value ?: return@perform
        cancelRestore()
        app.settings.update { replacement }
        _message.value = R.string.restored
    }

    fun cancelRestore() { _pending.value = null }
    fun reportFailure() { _message.value = R.string.failure }
    fun clearMessage() { _message.value = null }

    private fun perform(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (_: IOException) {
                reportFailure()
            } catch (_: IllegalArgumentException) {
                reportFailure()
            } catch (_: SecurityException) {
                reportFailure()
            }
        }
    }
}
