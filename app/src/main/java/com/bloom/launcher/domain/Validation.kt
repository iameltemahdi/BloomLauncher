package com.bloom.launcher.domain

import com.bloom.launcher.i18n.Languages

private val rgb = Regex("#[a-fA-F0-9]{6}")

private fun String.isLabel() = isNotBlank() && length <= 256 && none(Char::isISOControl)
private fun String?.optionalLabel() = this == null || isLabel()

private fun List<Shortcut>.checkShortcuts() {
    require(size <= 1000 && all { it.id.isLabel() } && distinct().size == size)
}

fun LauncherSettings.validated(): LauncherSettings = apply {
    require(schemaVersion == LauncherSettings.CURRENT_SCHEMA)
    require(language == null || language in Languages.tags)
    require(bootApp.optionalLabel())
    val ids = profiles.map { it.id }.toSet()
    require(profiles.size in 1..32 && ids.size == profiles.size && activeProfileId in ids)
    for (profile in profiles) with(profile) {
        require(id.isLabel() && name.optionalLabel() && avatar.isLabel())
        require(sections.size in 1..128 && sections.distinctBy { it.id }.size == sections.size)
        dock.checkShortcuts()
        sections.forEach {
            require(it.id.isLabel() && it.name.optionalLabel())
            it.items.checkShortcuts()
        }
        require(hiddenApps.all { it.isLabel() } && lockedApps.all { it.isLabel() })
        with(display) {
            require(iconSizeDp in 32..256 && spacingDp in 0..64 && cornerRadiusDp in 0..128)
            require(gridColumns in 2..16 && vpnApp.optionalLabel())
        }
        with(wallpaper) {
            require(customGradient.isEmpty() ||
                (customGradient.size in 2..8 && customGradient.all(rgb::matches)))
            require(mediaUri == null || (mediaUri.length <= 4096 && mediaUri.startsWith("content://")))
            require(source == WallpaperSource.GRADIENT || source == WallpaperSource.AERIAL || mediaUri != null)
            require(speed in 0.25f..4f && crossfadeMs in 0..10_000)
            require(dimPercent in 0..100 && blurDp in 0..100)
            require(brightnessPercent in 0..200 && contrastPercent in 0..200 && saturationPercent in 0..200)
        }
    }
    require(schedules.size <= 128 && schedules.distinctBy { it.id }.size == schedules.size)
    for (schedule in schedules) with(schedule) {
        require(id.isLabel() && name.isLabel() && profileId in ids)
        require(weekdays.isNotEmpty() && weekdays.all { it in 1..7 })
        require(startMinute in 0..1439 && endMinute in 0..1439 && startMinute != endMinute)
        require(restrictedApps.all { it.isLabel() })
        require(switchToProfileId == null || (switchToProfileId in ids && switchToProfileId != profileId))
        require(switchToProfileId != null || restrictedApps.isNotEmpty())
    }
}
