package dev.fossvault.app.data

import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.TagIconType

object SeedData {
    // Editable, deletable default categories matching FOSS sources (GitHub, F-Droid, GitLab, Codeberg, IzzyOnDroid)
    val defaultTags = listOf(
        TagEntity(name = "GitHub", colorHex = 0xFF8C8C8C, iconType = TagIconType.NONE.name, isCategory = true),
        TagEntity(name = "F-Droid", colorHex = 0xFF7CA886, iconType = TagIconType.NONE.name, isCategory = true),
        TagEntity(name = "GitLab", colorHex = 0xFFD95F43, iconType = TagIconType.NONE.name, isCategory = true),
        TagEntity(name = "Codeberg", colorHex = 0xFF7A9AB5, iconType = TagIconType.NONE.name, isCategory = true),
        TagEntity(name = "IzzyOnDroid", colorHex = 0xFFC29B48, iconType = TagIconType.NONE.name, isCategory = true)
    )

    val oldDefaultCategoryNames = setOf("media", "navigation", "privacy", "system", "utility")

    val defaultApps: List<AppEntry>
        get() {
            val base = System.currentTimeMillis() - 80_000L
            return listOf(
                AppEntry(
                    syncId = dev.fossvault.app.data.db.AppDatabase.stableSyncIdForUrl("https://github.com/RikkaApps/Shizuku"),
                    name = "Shizuku",
                    url = "https://github.com/RikkaApps/Shizuku",
                    iconUrl = "",
                    description = "Using system APIs directly with adb/root privileges from normal apps through a Java process started with app_process.",
                    source = AppSource.GITHUB.name,
                    category = "GitHub",
                    tags = "adb,rootless,system",
                    license = "Apache-2.0",
                    stars = 12400,
                    latestVersion = "13.5.4",
                    status = AppStatus.INSTALLED.name,
                    createdAt = base + 8_000L,
                    updatedAt = base + 8_000L
                ),
                AppEntry(
                    syncId = dev.fossvault.app.data.db.AppDatabase.stableSyncIdForUrl("https://github.com/samolego/Canta"),
                    name = "Canta",
                    url = "https://github.com/samolego/Canta",
                    iconUrl = "",
                    description = "Uninstall any Android app without root using Shizuku and Universal Android Debloater recommendations.",
                    source = AppSource.GITHUB.name,
                    category = "GitHub",
                    tags = "debloat,shizuku,android",
                    license = "GPL-3.0",
                    stars = 2100,
                    latestVersion = "2.5.1",
                    status = AppStatus.SAVED.name,
                    createdAt = base + 7_000L,
                    updatedAt = base + 7_000L
                ),
                AppEntry(
                    syncId = dev.fossvault.app.data.db.AppDatabase.stableSyncIdForUrl("https://github.com/AhmetCanArslan/ShizuWall"),
                    name = "ShizuWall",
                    url = "https://github.com/AhmetCanArslan/ShizuWall",
                    iconUrl = "",
                    description = "Rootless firewall for Android powered by Shizuku to isolate per-app network access without VPN overhead.",
                    source = AppSource.GITHUB.name,
                    category = "GitHub",
                    tags = "firewall,shizuku,privacy",
                    license = "GPL-3.0",
                    stars = 640,
                    latestVersion = "1.2.0",
                    status = AppStatus.SAVED.name,
                    createdAt = base + 6_000L,
                    updatedAt = base + 6_000L
                ),
                AppEntry(
                    syncId = dev.fossvault.app.data.db.AppDatabase.stableSyncIdForUrl("https://f-droid.org/packages/net.osmand.plus/"),
                    name = "OsmAnd~",
                    url = "https://f-droid.org/packages/net.osmand.plus/",
                    iconUrl = "",
                    description = "Offline mobile maps and GPS navigation built on OpenStreetMap data with routing, contours, and trail overlays.",
                    source = AppSource.FDROID.name,
                    category = "F-Droid",
                    tags = "maps,gps,offline",
                    license = "GPL-3.0",
                    stars = 0,
                    latestVersion = "4.9.10",
                    status = AppStatus.INSTALLED.name,
                    createdAt = base + 5_000L,
                    updatedAt = base + 5_000L
                ),
                AppEntry(
                    syncId = dev.fossvault.app.data.db.AppDatabase.stableSyncIdForUrl("https://github.com/Helium314/HeliBoard"),
                    name = "HeliBoard",
                    url = "https://github.com/Helium314/HeliBoard",
                    iconUrl = "",
                    description = "Customizable and privacy-conscious open-source keyboard based on AOSP with zero internet permission.",
                    source = AppSource.GITHUB.name,
                    category = "GitHub",
                    tags = "keyboard,aosp,privacy",
                    license = "GPL-3.0",
                    stars = 3200,
                    latestVersion = "2.2",
                    status = AppStatus.FAVORITE.name,
                    createdAt = base + 4_000L,
                    updatedAt = base + 4_000L
                ),
                AppEntry(
                    syncId = dev.fossvault.app.data.db.AppDatabase.stableSyncIdForUrl("https://github.com/localsend/localsend"),
                    name = "LocalSend",
                    url = "https://github.com/localsend/localsend",
                    iconUrl = "",
                    description = "Cross-platform AirDrop alternative for sharing files and messages securely over your local Wi-Fi network.",
                    source = AppSource.GITHUB.name,
                    category = "GitHub",
                    tags = "lan,sharing,cross-platform",
                    license = "Apache-2.0",
                    stars = 54800,
                    latestVersion = "1.16.1",
                    status = AppStatus.FAVORITE.name,
                    createdAt = base + 3_000L,
                    updatedAt = base + 3_000L
                ),
                AppEntry(
                    syncId = dev.fossvault.app.data.db.AppDatabase.stableSyncIdForUrl("https://github.com/ImranR98/Obtainium"),
                    name = "Obtainium",
                    url = "https://github.com/ImranR98/Obtainium",
                    iconUrl = "",
                    description = "Get Android app updates straight from the source — GitHub, GitLab, F-Droid, Codeberg, and direct APK links.",
                    source = AppSource.GITHUB.name,
                    category = "GitHub",
                    tags = "updater,apk,foss",
                    license = "GPL-3.0",
                    stars = 9800,
                    latestVersion = "1.1.32",
                    status = AppStatus.INSTALLED.name,
                    createdAt = base + 2_000L,
                    updatedAt = base + 2_000L
                ),
                AppEntry(
                    syncId = dev.fossvault.app.data.db.AppDatabase.stableSyncIdForUrl("https://github.com/JunkFood02/Seal"),
                    name = "Seal",
                    url = "https://github.com/JunkFood02/Seal",
                    iconUrl = "",
                    description = "Video and audio downloader for Android built around yt-dlp with clean Material You aesthetics and command templates.",
                    source = AppSource.GITHUB.name,
                    category = "GitHub",
                    tags = "yt-dlp,video,audio",
                    license = "GPL-3.0",
                    stars = 18200,
                    latestVersion = "1.13.1",
                    status = AppStatus.FAVORITE.name,
                    createdAt = base + 1_000L,
                    updatedAt = base + 1_000L
                )
            )
        }

    val defaultAutoTagRules = listOf(
        AutoTagRule(urlSubstring = "f-droid.org", assignSource = AppSource.FDROID.name, assignCategory = "F-Droid", assignTag = "fdroid"),
        AutoTagRule(urlSubstring = "apt.izzysoft.de", assignSource = AppSource.IZZYONDROID.name, assignCategory = "IzzyOnDroid", assignTag = "izzy"),
        AutoTagRule(urlSubstring = "github.com", assignSource = AppSource.GITHUB.name, assignCategory = "GitHub", assignTag = "open-source"),
        AutoTagRule(urlSubstring = "codeberg.org", assignSource = AppSource.CODEBERG.name, assignCategory = "Codeberg", assignTag = "codeberg"),
        AutoTagRule(urlSubstring = "gitlab.com", assignSource = AppSource.GITLAB.name, assignCategory = "GitLab", assignTag = "gitlab")
    )

    val defaultBannedStrings = listOf(
        BannedString(pattern = " - F-Droid - Free and Open Source Android App Repository"),
        BannedString(pattern = " | F-Droid - Free and Open Source Android App Repository"),
        BannedString(pattern = " - F-Droid"),
        BannedString(pattern = " · GitHub"),
        BannedString(pattern = "GitHub - "),
        BannedString(pattern = " · GitLab"),
        BannedString(pattern = " - Codeberg.org"),
        BannedString(pattern = " for Android")
    )
}
