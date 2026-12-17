package com.bloom.launcher.backup

import com.bloom.launcher.data.SettingsJson
import com.bloom.launcher.domain.LauncherSettings
import java.io.File
import java.io.IOException

/** Accessed only by the single settings writer or during DataStore recovery, on IO. */
class BackupHistory(private val directory: File) {
    private val fileName = Regex("bloom-[0-9]+[.]json")
    private fun snapshots() = directory.listFiles().orEmpty()
        .filter { it.name.matches(fileName) }
        .sortedByDescending { it.nameWithoutExtension.substringAfter('-').toLong() }

    fun newest(excluding: LauncherSettings? = null): LauncherSettings? {
        for (file in snapshots()) {
            val snapshot = try {
                file.inputStream().use(SettingsJson::decode)
            } catch (_: IOException) {
                continue
            } catch (_: IllegalArgumentException) {
                continue
            }
            if (snapshot != excluding) return snapshot
        }
        return null
    }

    fun save(settings: LauncherSettings) {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Backup directory unavailable")
        val previous = snapshots()
        val next = (previous.firstOrNull()?.nameWithoutExtension?.substringAfter('-')?.toLong() ?: 0L) + 1
        val pending = File(directory, "pending.tmp")
        pending.outputStream().use {
            it.write(SettingsJson.encode(settings))
            it.fd.sync()
        }
        // Rename in the same directory before pruning. A partial write never replaces a good file.
        if (!pending.renameTo(File(directory, "bloom-$next.json"))) throw IOException("Backup failed")
        previous.drop(2).forEach { it.delete() }
    }
}
