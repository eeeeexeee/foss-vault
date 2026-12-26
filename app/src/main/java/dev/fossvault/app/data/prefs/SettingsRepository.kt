package dev.fossvault.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.fossvault.app.data.model.AccentPreset
import dev.fossvault.app.data.model.ArtworkScale
import dev.fossvault.app.data.model.CardAspectRatio
import dev.fossvault.app.data.model.CardDensity
import dev.fossvault.app.data.model.LayoutMode
import dev.fossvault.app.data.model.ThemeMode
import dev.fossvault.app.data.model.VaultSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "foss_vault_prefs")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val CARD_ASPECT_RATIO = stringPreferencesKey("card_aspect_ratio")
        val ARTWORK_SCALE = stringPreferencesKey("artwork_scale")
        val CARD_DENSITY = stringPreferencesKey("card_density")
        val CORNER_RADIUS = intPreferencesKey("corner_radius")

        val SHOW_STATS_STRIP = booleanPreferencesKey("show_stats_strip")
        val SHOW_SEARCH_BAR = booleanPreferencesKey("show_search_bar")
        val SHOW_SOURCE_BAR = booleanPreferencesKey("show_source_bar")
        val SHOW_CATEGORY_BAR = booleanPreferencesKey("show_category_bar")
        val SHOW_CARD_INDEX = booleanPreferencesKey("show_card_index")
        val SHOW_CARD_DESC = booleanPreferencesKey("show_card_desc")
        val SHOW_CARD_TAGS = booleanPreferencesKey("show_card_tags")
        val SHOW_LICENSE_STARS = booleanPreferencesKey("show_license_stars")
        val SHOW_SOURCE_BADGE = booleanPreferencesKey("show_source_badge")
        val SHOW_STATUS_BADGE = booleanPreferencesKey("show_status_badge")
        val SHOW_TAG_ICONS = booleanPreferencesKey("show_tag_icons")
        val COMPACT_OPEN_BTN = booleanPreferencesKey("compact_open_btn")

        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val CONFIRM_DELETE = booleanPreferencesKey("confirm_delete")
        val AUTO_FETCH_SHARE = booleanPreferencesKey("auto_fetch_share")
        val BACKUP_REMINDER_ENABLED = booleanPreferencesKey("backup_reminder_enabled")
        val BACKUP_REMINDER_DAYS = intPreferencesKey("backup_reminder_days")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
    }

    val settingsFlow: Flow<VaultSettings> = context.vaultDataStore.data.map { p ->
        VaultSettings(
            themeMode = p[Keys.THEME_MODE].toEnum(ThemeMode.DARK),
            accentPreset = p[Keys.ACCENT_PRESET].toEnum(AccentPreset.BONE),
            layoutMode = p[Keys.LAYOUT_MODE].toEnum(LayoutMode.GRID),
            cardAspectRatio = p[Keys.CARD_ASPECT_RATIO].toEnum(CardAspectRatio.FOUR_THREE),
            artworkScale = p[Keys.ARTWORK_SCALE].toEnum(ArtworkScale.CROP),
            cardDensity = p[Keys.CARD_DENSITY].toEnum(CardDensity.REGULAR),
            globalCornerRadiusDp = p[Keys.CORNER_RADIUS] ?: 8,
            showStatsStrip = p[Keys.SHOW_STATS_STRIP] ?: true,
            showSearchBar = p[Keys.SHOW_SEARCH_BAR] ?: true,
            showSourceBar = p[Keys.SHOW_SOURCE_BAR] ?: true,
            showCategoryBar = p[Keys.SHOW_CATEGORY_BAR] ?: true,
            showCardIndexNumbers = p[Keys.SHOW_CARD_INDEX] ?: true,
            showCardDescriptions = p[Keys.SHOW_CARD_DESC] ?: true,
            showCardTags = p[Keys.SHOW_CARD_TAGS] ?: true,
            showLicenseAndStars = p[Keys.SHOW_LICENSE_STARS] ?: true,
            showSourceBadgeOnArt = p[Keys.SHOW_SOURCE_BADGE] ?: true,
            showStatusBadgeOnArt = p[Keys.SHOW_STATUS_BADGE] ?: true,
            showTagIcons = p[Keys.SHOW_TAG_ICONS] ?: true,
            compactOpenButton = p[Keys.COMPACT_OPEN_BTN] ?: false,
            hapticFeedback = p[Keys.HAPTIC_FEEDBACK] ?: true,
            confirmBeforeDelete = p[Keys.CONFIRM_DELETE] ?: true,
            autoFetchOnShare = p[Keys.AUTO_FETCH_SHARE] ?: true,
            backupReminderEnabled = p[Keys.BACKUP_REMINDER_ENABLED] ?: true,
            backupReminderDays = p[Keys.BACKUP_REMINDER_DAYS] ?: 14,
            lastBackupAt = p[Keys.LAST_BACKUP_AT] ?: 0L
        )
    }

    suspend fun update(transform: (VaultSettings) -> VaultSettings) {
        context.vaultDataStore.edit { p ->
            val current = VaultSettings(
                themeMode = p[Keys.THEME_MODE].toEnum(ThemeMode.DARK),
                accentPreset = p[Keys.ACCENT_PRESET].toEnum(AccentPreset.BONE),
                layoutMode = p[Keys.LAYOUT_MODE].toEnum(LayoutMode.GRID),
                cardAspectRatio = p[Keys.CARD_ASPECT_RATIO].toEnum(CardAspectRatio.FOUR_THREE),
                artworkScale = p[Keys.ARTWORK_SCALE].toEnum(ArtworkScale.CROP),
                cardDensity = p[Keys.CARD_DENSITY].toEnum(CardDensity.REGULAR),
                globalCornerRadiusDp = p[Keys.CORNER_RADIUS] ?: 8,
                showStatsStrip = p[Keys.SHOW_STATS_STRIP] ?: true,
                showSearchBar = p[Keys.SHOW_SEARCH_BAR] ?: true,
                showSourceBar = p[Keys.SHOW_SOURCE_BAR] ?: true,
                showCategoryBar = p[Keys.SHOW_CATEGORY_BAR] ?: true,
                showCardIndexNumbers = p[Keys.SHOW_CARD_INDEX] ?: true,
                showCardDescriptions = p[Keys.SHOW_CARD_DESC] ?: true,
                showCardTags = p[Keys.SHOW_CARD_TAGS] ?: true,
                showLicenseAndStars = p[Keys.SHOW_LICENSE_STARS] ?: true,
                showSourceBadgeOnArt = p[Keys.SHOW_SOURCE_BADGE] ?: true,
                showStatusBadgeOnArt = p[Keys.SHOW_STATUS_BADGE] ?: true,
                showTagIcons = p[Keys.SHOW_TAG_ICONS] ?: true,
                compactOpenButton = p[Keys.COMPACT_OPEN_BTN] ?: false,
                hapticFeedback = p[Keys.HAPTIC_FEEDBACK] ?: true,
                confirmBeforeDelete = p[Keys.CONFIRM_DELETE] ?: true,
                autoFetchOnShare = p[Keys.AUTO_FETCH_SHARE] ?: true,
                backupReminderEnabled = p[Keys.BACKUP_REMINDER_ENABLED] ?: true,
                backupReminderDays = p[Keys.BACKUP_REMINDER_DAYS] ?: 14,
                lastBackupAt = p[Keys.LAST_BACKUP_AT] ?: 0L
            )
            val next = transform(current)
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.ACCENT_PRESET] = next.accentPreset.name
            p[Keys.LAYOUT_MODE] = next.layoutMode.name
            p[Keys.CARD_ASPECT_RATIO] = next.cardAspectRatio.name
            p[Keys.ARTWORK_SCALE] = next.artworkScale.name
            p[Keys.CARD_DENSITY] = next.cardDensity.name
            p[Keys.CORNER_RADIUS] = next.globalCornerRadiusDp.coerceIn(0, 24)
            p[Keys.SHOW_STATS_STRIP] = next.showStatsStrip
            p[Keys.SHOW_SEARCH_BAR] = next.showSearchBar
            p[Keys.SHOW_SOURCE_BAR] = next.showSourceBar
            p[Keys.SHOW_CATEGORY_BAR] = next.showCategoryBar
            p[Keys.SHOW_CARD_INDEX] = next.showCardIndexNumbers
            p[Keys.SHOW_CARD_DESC] = next.showCardDescriptions
            p[Keys.SHOW_CARD_TAGS] = next.showCardTags
            p[Keys.SHOW_LICENSE_STARS] = next.showLicenseAndStars
            p[Keys.SHOW_SOURCE_BADGE] = next.showSourceBadgeOnArt
            p[Keys.SHOW_STATUS_BADGE] = next.showStatusBadgeOnArt
            p[Keys.SHOW_TAG_ICONS] = next.showTagIcons
            p[Keys.COMPACT_OPEN_BTN] = next.compactOpenButton
            p[Keys.HAPTIC_FEEDBACK] = next.hapticFeedback
            p[Keys.CONFIRM_DELETE] = next.confirmBeforeDelete
            p[Keys.AUTO_FETCH_SHARE] = next.autoFetchOnShare
            p[Keys.BACKUP_REMINDER_ENABLED] = next.backupReminderEnabled
            p[Keys.BACKUP_REMINDER_DAYS] = next.backupReminderDays.coerceIn(1, 90)
            p[Keys.LAST_BACKUP_AT] = next.lastBackupAt
        }
    }

    suspend fun resetDefaults() {
        context.vaultDataStore.edit { p ->
            val lastBackup = p[Keys.LAST_BACKUP_AT] ?: 0L
            p.clear()
            p[Keys.LAST_BACKUP_AT] = lastBackup
        }
    }

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T {
        if (this == null) return default
        return enumValues<T>().firstOrNull { it.name == this } ?: default
    }
}
