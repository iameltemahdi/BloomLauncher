package com.bloom.launcher

import com.bloom.launcher.backup.BackupHistory
import com.bloom.launcher.data.SettingsJson
import com.bloom.launcher.data.SettingsRepository
import com.bloom.launcher.domain.*
import com.bloom.launcher.i18n.Languages
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsTest {
    @get:Rule val temporary = TemporaryFolder()

    private val app = Shortcut(ShortcutKind.APP, "org.example.player")
    private val hdmi = Shortcut(ShortcutKind.TV_INPUT, "com.example/.Inputs/HDMI1")
    private val family = LauncherSettings(
        activeProfileId = "kids",
        language = "ar",
        profiles = listOf(
            Profile("home", layout = Layout.CAROUSEL, dock = listOf(hdmi, app)),
            Profile(
                id = "kids", name = "أطفال", guestMode = true, settingsLocked = true, layout = Layout.GRID,
                sections = listOf(Section("one", items = listOf(app, hdmi)), Section("two", "映像", listOf(app))),
                hiddenApps = setOf("org.example.tools"), lockedApps = setOf(app.id),
                display = DisplaySettings(iconSizeDp = 60, spacingDp = 8, cornerRadiusDp = 18,
                    showLabels = false, clock = ClockFormat.H12, statusBar = StatusBar.DASHBOARD),
                wallpaper = Wallpaper(source = WallpaperSource.VIDEO, mediaUri = "content://picker/1",
                    timeBased = true, dimPercent = 12, blurDp = 15, speed = .5f),
            ),
        ),
        schedules = listOf(FamilySchedule("night", "Bedtime", "kids", setOf(1, 2, 5), 1320, 360, setOf(app.id))),
        bootApp = app.id,
    )

    @Test fun portableRoundTripIncludesAllProfiles() {
        val bytes = SettingsJson.encode(family)
        assertTrue(bytes.decodeToString().contains("\n"))
        assertEquals(family, SettingsJson.decode(bytes.inputStream()))
    }

    @Test fun invalidStateCannotBeEncoded() {
        val invalid = listOf(
            family.copy(language = "none"), family.copy(profiles = emptyList()),
            family.copy(activeProfileId = "absent"), family.copy(profiles = family.profiles + family.activeProfile),
            family.editActive { it.copy(dock = listOf(app, app)) },
            family.editActive { it.copy(wallpaper = Wallpaper(dimPercent = 101)) },
            family.editActive { it.copy(display = DisplaySettings(gridColumns = 0)) },
            family.copy(schedules = listOf(family.schedules.single().copy(weekdays = setOf(0)))),
            family.copy(schedules = listOf(family.schedules.single().copy(switchToProfileId = "absent"))),
        )
        invalid.forEach { state -> assertThrows(IllegalArgumentException::class.java) { SettingsJson.encode(state) } }
    }

    @Test fun incompleteOversizedAndIncompatibleFilesAreRejected() {
        val source = SettingsJson.encode(family).decodeToString()
        for (text in listOf("{}", "[]", source.dropLast(4), source.replace("\"schemaVersion\": 1", "\"schemaVersion\": 99"),
            source.replace("\"dimPercent\": 12", "\"dimPercent\": 500"), " ".repeat(2 * 1024 * 1024 + 1))) {
            assertThrows(IllegalArgumentException::class.java) { SettingsJson.decode(text.byteInputStream()) }
        }
    }

    @Test fun backupsAreBoundedAndSkipDamagedFiles() {
        val root = temporary.newFolder()
        val history = BackupHistory(root)
        listOf("en", "de", "ar", "es", "hi").forEach { history.save(family.copy(language = it)) }
        assertEquals(3, root.listFiles()!!.size)
        assertEquals("hi", history.newest()?.language)
        File(root, "bloom-5.json").writeText("{")
        File(root, "pending.tmp").writeText("partial")
        assertEquals("es", history.newest()?.language)
        assertEquals("ar", history.newest(history.newest())?.language)
    }

    @Test fun dataStoreEditsSurviveRestartAndRecoverCorruption() = runBlocking {
        val root = temporary.newFolder()
        suspend fun session(block: suspend (SettingsRepository) -> Unit) {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            try {
                block(SettingsRepository(root, scope))
            } finally {
                scope.coroutineContext.job.cancelAndJoin()
            }
        }
        session { repo ->
            assertEquals(LauncherSettings(), repo.settings.first())
            repo.update { family }
            assertEquals(LauncherSettings(), repo.previous())
            repo.update { it.copy(language = "uk") }
            assertEquals(family, repo.previous())
            assertTrue(runCatching { repo.update { it.copy(profiles = emptyList()) } }.isFailure)
            assertEquals("uk", repo.settings.first().language)
        }
        session { assertEquals(family.copy(language = "uk"), it.settings.first()) }
        File(root, "settings.json").writeText("truncated")
        session { assertEquals(family.copy(language = "uk"), it.settings.first()) }
    }

    @Test fun allLanguagePacksMatchThePicker() {
        val base = File("src/main/res")
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        fun keys(file: File, tag: String, attr: String): Set<String> {
            val nodes = parser.parse(file).getElementsByTagName(tag)
            return (0 until nodes.length).map { nodes.item(it).attributes.getNamedItem(attr).nodeValue }.toSet()
        }
        val locales = keys(File(base, "xml/locales_config.xml"), "locale", "android:name")
        assertEquals(18, locales.size)
        assertEquals(Languages.tags.toSet(), locales.map { Locale.forLanguageTag(it).toLanguageTag() }.toSet())
        val expected = keys(File(base, "values/strings.xml"), "string", "name") - setOf("brand", "app_name")
        for (tag in locales - "en") {
            val suffix = if (tag == "zh-Hans") "b+zh+Hans" else tag
            assertEquals(tag, expected, keys(File(base, "values-$suffix/strings.xml"), "string", "name"))
        }
    }
}
