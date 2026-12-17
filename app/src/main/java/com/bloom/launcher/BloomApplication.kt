package com.bloom.launcher

import android.app.Application
import com.bloom.launcher.backup.BackupDocuments
import com.bloom.launcher.data.SettingsRepository
import java.io.File

class BloomApplication : Application() {
    val settings by lazy { SettingsRepository(File(noBackupFilesDir, "bloom")) }
    val documents by lazy { BackupDocuments(contentResolver) }
}
