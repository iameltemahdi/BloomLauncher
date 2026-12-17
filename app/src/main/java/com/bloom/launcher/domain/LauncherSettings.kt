package com.bloom.launcher.domain

import kotlinx.serialization.Required
import kotlinx.serialization.Serializable

/** List order is display order. The first section receives newly discovered apps. */
@Serializable
data class LauncherSettings(
    @Required val schemaVersion: Int = CURRENT_SCHEMA,
    val language: String? = null,
    @Required val activeProfileId: String = "home",
    @Required val profiles: List<Profile> = listOf(Profile("home")),
    val schedules: List<FamilySchedule> = emptyList(),
    val bootApp: String? = null,
) {
    val activeProfile: Profile get() = profiles.first { it.id == activeProfileId }

    fun editActive(change: (Profile) -> Profile) =
        copy(profiles = profiles.map { if (it.id == activeProfileId) change(it) else it })

    companion object {
        const val CURRENT_SCHEMA = 1
    }
}

@Serializable
data class Profile(
    val id: String,
    val name: String? = null,
    val avatar: String = "bloom",
    val layout: Layout = Layout.DOCK,
    val sections: List<Section> = listOf(Section("favorites")),
    val dock: List<Shortcut> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val lockedApps: Set<String> = emptySet(),
    val guestMode: Boolean = false,
    val settingsLocked: Boolean = false,
    val display: DisplaySettings = DisplaySettings(),
    val wallpaper: Wallpaper = Wallpaper(),
)

@Serializable
enum class Layout { DOCK, CAROUSEL, GRID }

@Serializable
data class Section(
    val id: String,
    // Null uses the localized built-in label, never a translated persistent identifier.
    val name: String? = null,
    val items: List<Shortcut> = emptyList(),
)

@Serializable
enum class ShortcutKind { APP, TV_INPUT }

@Serializable
data class Shortcut(val kind: ShortcutKind, val id: String)

@Serializable
enum class StatusBar { COMPACT, DASHBOARD, HIDDEN }

@Serializable
enum class ClockFormat { SYSTEM, H12, H24 }

@Serializable
data class DisplaySettings(
    val iconSizeDp: Int = 88,
    val spacingDp: Int = 14,
    val cornerRadiusDp: Int = 24,
    val showLabels: Boolean = true,
    val gridColumns: Int = 6,
    val clock: ClockFormat = ClockFormat.SYSTEM,
    val statusBar: StatusBar = StatusBar.COMPACT,
    val vpnApp: String? = null,
    val dynamicColor: Boolean = true,
    val weatherEnabled: Boolean = false,
)

@Serializable
enum class WallpaperSource { GRADIENT, PHOTO, GIF, VIDEO, AERIAL }

@Serializable
enum class Landscape { MOONLIGHT, SUNSET, LILAC, FOREST }

@Serializable
data class Wallpaper(
    val source: WallpaperSource = WallpaperSource.GRADIENT,
    val preset: Landscape = Landscape.MOONLIGHT,
    val customGradient: List<String> = emptyList(),
    val mediaUri: String? = null,
    val animated: Boolean = false,
    val timeBased: Boolean = false,
    val speed: Float = 1f,
    val crossfadeMs: Int = 600,
    val dimPercent: Int = 0,
    val blurDp: Int = 0,
    val brightnessPercent: Int = 100,
    val contrastPercent: Int = 100,
    val saturationPercent: Int = 100,
)

/** ISO weekdays 1–7. A start later than the end wraps past midnight. */
@Serializable
data class FamilySchedule(
    val id: String,
    val name: String,
    val profileId: String,
    val weekdays: Set<Int>,
    val startMinute: Int,
    val endMinute: Int,
    val restrictedApps: Set<String> = emptySet(),
    val switchToProfileId: String? = null,
    val enabled: Boolean = true,
)
