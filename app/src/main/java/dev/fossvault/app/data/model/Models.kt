package dev.fossvault.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class AppSource(val displayName: String, val shortCode: String, val badgeHex: Long) {
    GITHUB("GitHub", "GITHUB", 0xFF0C0C0C),
    FDROID("F-Droid", "F-DROID", 0xFF0C0C0C),
    GITLAB("GitLab", "GITLAB", 0xFF0C0C0C),
    CODEBERG("Codeberg", "CODEBERG", 0xFF0C0C0C),
    IZZYONDROID("IzzyOnDroid", "IZZY", 0xFF0C0C0C),
    OTHER("Other", "WEB", 0xFF0C0C0C);

    companion object {
        fun fromUrl(url: String): AppSource {
            val lower = url.lowercase()
            return when {
                lower.contains("github.com") -> GITHUB
                lower.contains("apt.izzysoft.de") || lower.contains("izzyondroid") -> IZZYONDROID
                lower.contains("f-droid.org") -> FDROID
                lower.contains("gitlab.com") -> GITLAB
                lower.contains("codeberg.org") -> CODEBERG
                else -> OTHER
            }
        }

        fun fromNameSafe(raw: String): AppSource =
            entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.displayName.equals(raw, ignoreCase = true)
            } ?: OTHER
    }
}

@Serializable
enum class AppStatus(val displayName: String) {
    NONE("None"),
    SAVED("Saved"),
    FAVORITE("Favorite"),
    INSTALLED("Installed"),
    ARCHIVED("Archived");

    companion object {
        fun fromNameSafe(raw: String): AppStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SAVED
    }
}

@Serializable
enum class DownloadStatus {
    DOWNLOADING,
    COMPLETED,
    FAILED
}

enum class CloudSyncStatus(val label: String) {
    SIGNED_OUT("Signed out"),
    SYNCING("Syncing…"),
    SYNCED("Synced"),
    OFFLINE_QUEUED("Offline — queued"),
    ERROR("Sync error")
}

@Serializable
enum class TagIconType {
    NONE,
    COLOR,
    URL,
    LOCAL_FILE
}

@Serializable
enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

@Serializable
enum class AccentPreset(
    val label: String,
    val darkPrimaryHex: Long,
    val darkOnPrimaryHex: Long,
    val lightPrimaryHex: Long,
    val lightOnPrimaryHex: Long,
    val signalHex: Long
) {
    CHARTREUSE("Acid", 0xFFFFFFFF, 0xFF0C0C0C, 0xFF0E0E0E, 0xFFFFFFFF, 0xFFD8E800),
    TERRACOTTA("Coral", 0xFFFFFFFF, 0xFF0C0C0C, 0xFF0E0E0E, 0xFFFFFFFF, 0xFFD95F43),
    SAGE("Sage", 0xFFFFFFFF, 0xFF0C0C0C, 0xFF0E0E0E, 0xFFFFFFFF, 0xFF7CA886),
    MONO("Mono", 0xFFFFFFFF, 0xFF0C0C0C, 0xFF0E0E0E, 0xFFFFFFFF, 0xFF8A8A8A)
}

@Serializable
enum class ArtworkStyle(val label: String) {
    ICONS("Icons"),
    MONOGRAM("Mono")
}

@Serializable
enum class CardAspectRatio(val label: String, val ratio: Float) {
    WIDE("16:9", 16f / 9.5f),
    FOUR_THREE("4:3", 4f / 3f),
    SQUARE("1:1", 1f),
    THREE_FOUR("3:4", 3f / 4f),
    TWO_THREE("2:3", 2f / 3f)
}

@Serializable
enum class ArtworkScale(val label: String) {
    FIT("Fit"),
    CROP("Crop")
}

/**
 * Distinct column counts on BOTH phones (<600dp) and tablets (600-839dp / >=840dp).
 */
@Serializable
enum class CardDensity(
    val label: String,
    val phoneColumns: Int,
    val tabletColumns: Int,
    val largeTabletColumns: Int,
    val cardGapDp: Int
) {
    COMPACT("Compact", 3, 3, 4, 12),
    REGULAR("Regular", 2, 2, 3, 20),
    SPACIOUS("Spacious", 1, 1, 2, 28)
}

@Serializable
enum class LayoutMode(val label: String) {
    GRID("GRID"),
    INDEX("INDEX")
}

@Serializable
enum class SortOption(val label: String) {
    INDEX("Index"),
    NEWEST("Newest"),
    NAME_ASC("Name A–Z"),
    STARS_DESC("Stars"),
    SOURCE("Source"),
    STATUS("Status")
}

@Serializable
@Entity(tableName = "apps")
data class AppEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val syncId: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val url: String,
    val iconUrl: String = "",
    val description: String = "",
    val source: String = AppSource.OTHER.name,
    val category: String = "GitHub",
    val tags: String = "",
    val license: String = "",
    val stars: Int = 0,
    val latestVersion: String = "",
    val apkSizeBytes: Long = 0L,
    val status: String = AppStatus.SAVED.name,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false
) {
    val parsedSource: AppSource get() = AppSource.fromNameSafe(source)
    val parsedStatus: AppStatus get() = AppStatus.fromNameSafe(status)
    val tagList: List<String>
        get() = tags.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    val repoSlug: String
        get() {
            val cleaned = url
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("www.")
                .trimEnd('/')
            val slash = cleaned.indexOf('/')
            if (slash == -1) return cleaned
            val path = cleaned.substring(slash + 1)
            return when {
                cleaned.startsWith("f-droid.org/") -> path.removePrefix("en/")
                path.isNotBlank() -> path.split("/").take(2).joinToString("/")
                else -> cleaned
            }
        }
}

@Serializable
@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF8A8A8A,
    val iconType: String = TagIconType.COLOR.name,
    val iconValue: String = "",
    val cornerRadiusOverride: Int = -1,
    val isCategory: Boolean = true
) {
    val parsedIconType: TagIconType
        get() = TagIconType.entries.firstOrNull { it.name == iconType } ?: TagIconType.COLOR
}

@Serializable
@Entity(tableName = "auto_tag_rules")
data class AutoTagRule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val urlSubstring: String,
    val assignCategory: String = "",
    val assignTag: String = "",
    val assignSource: String = "",
    val enabled: Boolean = true
)

@Serializable
@Entity(tableName = "banned_strings")
data class BannedString(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val enabled: Boolean = true
)

@Serializable
@Entity(tableName = "downloads")
data class DownloadedFile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val appName: String,
    val fileName: String,
    val version: String = "",
    val sourceUrl: String = "",
    val downloadUrl: String = "",
    val localUri: String = "",
    val fileSizeBytes: Long = 0L,
    val status: String = DownloadStatus.DOWNLOADING.name,
    val progress: Int = 0,
    val errorMessage: String = "",
    val downloadedAt: Long = System.currentTimeMillis()
) {
    val parsedStatus: DownloadStatus
        get() = DownloadStatus.entries.firstOrNull { it.name == status } ?: DownloadStatus.COMPLETED
}

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 3,
    val exportedAt: Long = System.currentTimeMillis(),
    val apps: List<AppEntry> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val autoTagRules: List<AutoTagRule> = emptyList(),
    val bannedStrings: List<BannedString> = emptyList()
)

data class VaultSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.CHARTREUSE,
    val layoutMode: LayoutMode = LayoutMode.GRID,
    val artworkStyle: ArtworkStyle = ArtworkStyle.ICONS,
    val cardAspectRatio: CardAspectRatio = CardAspectRatio.WIDE,
    val artworkScale: ArtworkScale = ArtworkScale.FIT,
    val cardDensity: CardDensity = CardDensity.REGULAR,
    val globalCornerRadiusDp: Int = 0,
    // Bar & UI element visibility toggles
    val showStatsStrip: Boolean = true,
    val showSearchBar: Boolean = true,
    val showTelemetryBar: Boolean = true,
    val showCategoryBar: Boolean = true,
    val showSourceBar: Boolean = false,
    val showCardIndexNumbers: Boolean = true,
    val showCardDescriptions: Boolean = true,
    val showCardTags: Boolean = false,
    val showLicenseAndStars: Boolean = true,
    val showSourceBadgeOnArt: Boolean = true,
    val showCategoryWatermarkOnArt: Boolean = true,
    val showStatusBadgeOnArt: Boolean = false,
    val showTagIcons: Boolean = true,
    val showSettingsIcons: Boolean = true,
    val showRepoSlugInFooter: Boolean = true,
    val compactOpenButton: Boolean = false,
    // Interaction & safety QoL toggles
    val hapticFeedback: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val autoFetchOnShare: Boolean = true,
    val backupReminderEnabled: Boolean = true,
    val backupReminderDays: Int = 14,
    val lastBackupAt: Long = 0L,
    // Downloads & optional source access tokens (stored strictly locally in DataStore)
    val customDownloadTreeUri: String = "",
    val customDownloadFolderLabel: String = "",
    val githubToken: String = "",
    val gitlabToken: String = "",
    val codebergToken: String = ""
)
