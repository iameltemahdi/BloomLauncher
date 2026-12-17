package com.bloom.launcher.backup

import android.content.ContentResolver
import android.net.Uri
import com.bloom.launcher.data.SettingsJson
import com.bloom.launcher.domain.LauncherSettings
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Uses only the document grant returned by the system picker. Never opens a URI inside a backup. */
class BackupDocuments(private val resolver: ContentResolver) {
    suspend fun read(uri: Uri): LauncherSettings = withContext(Dispatchers.IO) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        resolver.openInputStream(uri)?.use(SettingsJson::decode)
            ?: throw IOException("Cannot open backup")
    }

    suspend fun write(uri: Uri, settings: LauncherSettings) = withContext(Dispatchers.IO) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        val encoded = SettingsJson.encode(settings)
        resolver.openOutputStream(uri, "wt")?.use { it.write(encoded) }
            ?: throw IOException("Cannot save backup")
    }
}
