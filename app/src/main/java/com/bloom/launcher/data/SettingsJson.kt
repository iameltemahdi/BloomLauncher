package com.bloom.launcher.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.bloom.launcher.domain.LauncherSettings
import com.bloom.launcher.domain.validated
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlinx.serialization.json.Json

/** The on-device format and the portable single-file backup intentionally match. */
object SettingsJson : Serializer<LauncherSettings> {
    private const val LIMIT = 2 * 1024 * 1024
    private val codec = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
        encodeDefaults = true
    }
    override val defaultValue = LauncherSettings()

    fun encode(settings: LauncherSettings): ByteArray {
        val bytes = codec.encodeToString(settings.validated()).encodeToByteArray()
        require(bytes.size <= LIMIT)
        return bytes
    }

    fun decode(input: InputStream): LauncherSettings {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(bytes.size() + count <= LIMIT)
            bytes.write(buffer, 0, count)
        }
        val text = bytes.toByteArray().decodeToString(throwOnInvalidSequence = true)
        return codec.decodeFromString<LauncherSettings>(text).validated()
    }

    override suspend fun readFrom(input: InputStream): LauncherSettings = try {
        decode(input)
    } catch (e: IllegalArgumentException) {
        throw CorruptionException("Invalid Bloom settings", e)
    } catch (e: java.nio.charset.CharacterCodingException) {
        throw CorruptionException("Malformed UTF-8", e)
    }

    override suspend fun writeTo(t: LauncherSettings, output: OutputStream) {
        output.write(encode(t))
    }
}
