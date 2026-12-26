package dev.fossvault.app.data

import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.TagIconType

object SeedData {
    val defaultTags = listOf(
        TagEntity(name = "Media", colorHex = 0xFFD95F43, iconType = TagIconType.COLOR.name, isCategory = true),
        TagEntity(name = "Privacy", colorHex = 0xFF6D9C7A, iconType = TagIconType.COLOR.name, isCategory = true),
        TagEntity(name = "Utility", colorHex = 0xFF6B8BA4, iconType = TagIconType.COLOR.name, isCategory = true),
        TagEntity(name = "Productivity", colorHex = 0xFFC29B48, iconType = TagIconType.COLOR.name, isCategory = true),
        TagEntity(name = "Dev Tools", colorHex = 0xFF8C7A6B, iconType = TagIconType.COLOR.name, isCategory = true),
        TagEntity(name = "Games", colorHex = 0xFF9C6B7C, iconType = TagIconType.COLOR.name, isCategory = true),
        TagEntity(name = "Other", colorHex = 0xFF6B6A66, iconType = TagIconType.COLOR.name, isCategory = true)
    )

    val defaultApps: List<AppEntry>
        get() {
            val now = System.currentTimeMillis()
            return listOf(
                AppEntry(
                    name = "AntennaPod",
                    url = "https://f-droid.org/packages/de.danoeh.antennapod/",
                    iconUrl = "https://f-droid.org/repo/icons-640/de.danoeh.antennapod.png",
                    description = "A podcast manager and player that gives you instant access to millions of free and paid podcasts, from independent podcasters to large publishing houses.",
                    source = AppSource.FDROID.name,
                    category = "Media",
                    tags = "podcasts,audio,rss",
                    license = "MIT",
                    stars = 6400,
                    latestVersion = "3.6.1",
                    status = AppStatus.FAVORITE.name,
                    createdAt = now - 5_000L,
                    updatedAt = now - 5_000L
                ),
                AppEntry(
                    name = "NewPipe",
                    url = "https://github.com/TeamNewPipe/NewPipe",
                    iconUrl = "https://avatars.githubusercontent.com/u/17008415?v=4",
                    description = "A libre lightweight streaming front-end for Android. Browse, watch, and download video and audio without proprietary APIs or ads.",
                    source = AppSource.GITHUB.name,
                    category = "Media",
                    tags = "video,streaming,privacy",
                    license = "GPL-3.0",
                    stars = 32500,
                    latestVersion = "0.27.4",
                    status = AppStatus.INSTALLED.name,
                    createdAt = now - 4_000L,
                    updatedAt = now - 4_000L
                ),
                AppEntry(
                    name = "KeePassDX",
                    url = "https://github.com/Kunzisoft/KeePassDX",
                    iconUrl = "https://avatars.githubusercontent.com/u/31404878?v=4",
                    description = "Lightweight password and credential vault for Android supporting KeePass database files with modern material design and biometric unlock.",
                    source = AppSource.GITHUB.name,
                    category = "Privacy",
                    tags = "passwords,security,kdbx",
                    license = "GPL-3.0",
                    stars = 5200,
                    latestVersion = "4.1.2",
                    status = AppStatus.FAVORITE.name,
                    createdAt = now - 3_000L,
                    updatedAt = now - 3_000L
                ),
                AppEntry(
                    name = "Syncthing",
                    url = "https://github.com/syncthing/syncthing",
                    iconUrl = "https://avatars.githubusercontent.com/u/7082394?v=4",
                    description = "Open-source continuous file synchronization between your devices directly over LAN or encrypted peer-to-peer relays without cloud storage.",
                    source = AppSource.GITHUB.name,
                    category = "Utility",
                    tags = "sync,p2p,backup",
                    license = "MPL-2.0",
                    stars = 66000,
                    latestVersion = "1.28.1",
                    status = AppStatus.INSTALLED.name,
                    createdAt = now - 2_000L,
                    updatedAt = now - 2_000L
                ),
                AppEntry(
                    name = "VLC Media Player",
                    url = "https://f-droid.org/packages/org.videolan.vlc/",
                    iconUrl = "https://f-droid.org/repo/icons-640/org.videolan.vlc.png",
                    description = "Free and open-source cross-platform multimedia player that plays most local video and audio files as well as network streams and subtitles.",
                    source = AppSource.FDROID.name,
                    category = "Media",
                    tags = "video,audio,player",
                    license = "GPL-2.0",
                    stars = 14800,
                    latestVersion = "3.5.7",
                    status = AppStatus.SAVED.name,
                    createdAt = now - 1_000L,
                    updatedAt = now - 1_000L
                )
            )
        }

    val defaultAutoTagRules = listOf(
        AutoTagRule(urlSubstring = "f-droid.org", assignSource = AppSource.FDROID.name, assignTag = "fdroid"),
        AutoTagRule(urlSubstring = "apt.izzysoft.de", assignSource = AppSource.IZZYONDROID.name, assignTag = "izzy"),
        AutoTagRule(urlSubstring = "github.com", assignSource = AppSource.GITHUB.name, assignTag = "open-source"),
        AutoTagRule(urlSubstring = "codeberg.org", assignSource = AppSource.CODEBERG.name, assignTag = "codeberg"),
        AutoTagRule(urlSubstring = "gitlab.com", assignSource = AppSource.GITLAB.name, assignTag = "gitlab")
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
