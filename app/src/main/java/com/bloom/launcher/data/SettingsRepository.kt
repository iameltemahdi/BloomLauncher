package com.bloom.launcher.data

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.bloom.launcher.backup.BackupHistory
import com.bloom.launcher.domain.LauncherSettings
import com.bloom.launcher.domain.validated
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class SettingsRepository(
    root: File,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val history = BackupHistory(File(root, "history"))
    private val writer = Mutex()
    private val store = DataStoreFactory.create(
        serializer = SettingsJson,
        scope = scope,
        corruptionHandler = ReplaceFileCorruptionHandler { failure ->
            history.newest() ?: throw failure
        },
        produceFile = { File(root, "settings.json") },
    )
    val settings = store.data

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) = withContext(Dispatchers.IO) {
        // Serialize journal writes with commits so rapid D-pad changes cannot reorder snapshots.
        writer.withLock {
            val old = settings.first()
            val next = transform(old).validated()
            if (next != old) {
                if (history.newest() != old) history.save(old)
                store.updateData { next }
                history.save(next)
            }
        }
    }

    suspend fun reconcileHistory() = withContext(Dispatchers.IO) {
        writer.withLock {
            val current = settings.first()
            if (current != history.newest()) history.save(current)
        }
    }

    suspend fun previous(): LauncherSettings? = withContext(Dispatchers.IO) {
        writer.withLock { history.newest(excluding = settings.first()) }
    }
}
