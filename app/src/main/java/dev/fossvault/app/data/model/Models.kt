package dev.fossvault.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class AppSource(val displayName: String, val shortCode: String, val badgeHex: Long) {
    GITHUB("GitHub", "GH", 0xFF3A3A40),
    FDROID("F-Droid", "FD", 0xFF4F7A5D),
    GITLAB("GitLab", "GL", 0xFFB85D3B),
    CODEBERG("Codeberg", "CB", 0xFF4B6D8A),
    IZZYONDROID("IzzyOnDroid", "IZ", 0xFF8C6B43),
    OTHER("Other", "WEB", 0xFF5D5952);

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
    BONE("Bone", 0xFFECEAE4, 0xFF0E0E10, 0xFF141416, 0xFFF4F2ED, 0xFFD95F43),
    TERRACOTTA("Terracotta", 0xFFD95F43, 0xFFFFFFFF, 0xFFC24C31, 0xFFFFFFFF, 0xFFD95F43),
    SAGE("Sage", 0xFF7CA886, 0xFF0E0E10, 0xFF3E6B4B, 0xFFFFFFFF, 0xFF7CA886),
    STEEL("Steel", 0xFF7A9AB5, 0xFF0E0E10, 0xFF3B5A73, 0xFFFFFFFF, 0xFF7A9AB5)
}

@Serializable
enum class CardAspectRatio(val label: String, val ratio: Float) {
    SQUARE("1:1", 1f),
    FOUR_THREE("4:3", 4f / 3f),
    WIDE("16:9", 16f / 9f),
    THREE_FOUR("3:4", 3f / 4f),
    TWO_THREE("2:3", 2f / 3f)
}

@Serializable
enum class ArtworkScale(val label: String) {
    CROP("Crop"),
    FIT("Fit")
}

@Serializable
enum class CardDensity(val label: String, val phoneColumns: Int, val tabletColumns: Int, val largeTabletColumns: Int, val cardPaddingDp: Int) {
    COMPACT("Compact", 2, 3, 3, 10),
    REGULAR("Regular", 2, 2, 3, 14),
    SPACIOUS("Spacious", 1, 2, 2, 18)
}

@Serializable
enum class LayoutMode(val label: String) {
    GRID("Grid"),
    INDEX("Index")
}

@Serializable
enum class SortOption(val label: String) {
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
    val name: String,
    val url: String,
    val iconUrl: String = "",
    val description: String = "",
    val source: String = AppSource.OTHER.name,
    val category: String = "Other",
    val tags: String = "", // comma-separated tags
    val license: String = "",
    val stars: Int = 0,
    val latestVersion: String = "",
    val status: String = AppStatus.SAVED.name,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val parsedSource: AppSource get() = AppSource.fromNameSafe(source)
    val parsedStatus: AppStatus get() = AppStatus.fromNameSafe(status)
    val tagList: List<String>
        get() = tags.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
}

@Serializable
@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long = 0xFF6B6A66,
    val iconType: String = TagIconType.COLOR.name,
    val iconValue: String = "", // URL or local absolute file path in filesDir/tag_icons/
    val cornerRadiusOverride: Int = -1, // -1 means inherit global corner radius
    val isCategory: Boolean = true
) {
    val parsedIconType: TagIconType
        get() = TagIconType.entries.firstOrNull { it.name == iconType } ?: TagIconType.COLOR
}

@Serializable
@Entity(tableName = "auto_tag_rules")
data class AutoTagRule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val urlSubstring: String, // raw unquoted substring match
    val assignCategory: String = "",
    val assignTag: String = "",
    val assignSource: String = "", // optional override
    val enabled: Boolean = true
)

@Serializable
@Entity(tableName = "banned_strings")
data class BannedString(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String, // raw unquoted case-insensitive string to strip
    val enabled: Boolean = true
)

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val apps: List<AppEntry> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val autoTagRules: List<AutoTagRule> = emptyList(),
    val bannedStrings: List<BannedString> = emptyList()
)

data class VaultSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.BONE,
    val layoutMode: LayoutMode = LayoutMode.GRID,
    val cardAspectRatio: CardAspectRatio = CardAspectRatio.FOUR_THREE,
    val artworkScale: ArtworkScale = ArtworkScale.CROP,
    val cardDensity: CardDensity = CardDensity.REGULAR,
    val globalCornerRadiusDp: Int = 8,
    // Bar & UI element visibility toggles
    val showStatsStrip: Boolean = true,
    val showSearchBar: Boolean = true,
    val showSourceBar: Boolean = true,
    val showCategoryBar: Boolean = true,
    val showCardIndexNumbers: Boolean = true,
    val showCardDescriptions: Boolean = true,
    val showCardTags: Boolean = true,
    val showLicenseAndStars: Boolean = true,
    val showSourceBadgeOnArt: Boolean = true,
    val showStatusBadgeOnArt: Boolean = true,
    val showTagIcons: Boolean = true,
    val compactOpenButton: Boolean = false,
    // Interaction & safety QoL toggles
    val hapticFeedback: Boolean = true,
    val confirmBeforeDelete: Boolean = true,
    val autoFetchOnShare: Boolean = true,
    val backupReminderEnabled: Boolean = true,
    val backupReminderDays: Int = 14,
    val lastBackupAt: Long = 0L
)
