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
import dev.fossvault.app.data.model.ArtworkStyle
import dev.fossvault.app.data.model.CardAspectRatio
import dev.fossvault.app.data.model.CardDensity
import dev.fossvault.app.data.model.LayoutMode
import dev.fossvault.app.data.model.ThemeMode
import dev.fossvault.app.data.model.VaultSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore: DataStore<Preferences> by preferencesDataStore(name = "foss_vault_prefs_v3")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val ARTWORK_STYLE = stringPreferencesKey("artwork_style")
        val CARD_ASPECT_RATIO = stringPreferencesKey("card_aspect_ratio")
        val ARTWORK_SCALE = stringPreferencesKey("artwork_scale")
        val CARD_DENSITY = stringPreferencesKey("card_density")
        val CORNER_RADIUS = intPreferencesKey("corner_radius")

        val SHOW_STATS_STRIP = booleanPreferencesKey("show_stats_strip")
        val SHOW_SEARCH_BAR = booleanPreferencesKey("show_search_bar")
        val SHOW_TELEMETRY_BAR = booleanPreferencesKey("show_telemetry_bar")
        val SHOW_SOURCE_BAR = booleanPreferencesKey("show_source_bar")
        val SHOW_CATEGORY_BAR = booleanPreferencesKey("show_category_bar")
        val SHOW_CARD_INDEX = booleanPreferencesKey("show_card_index")
        val SHOW_CARD_DESC = booleanPreferencesKey("show_card_desc")
        val SHOW_CARD_TAGS = booleanPreferencesKey("show_card_tags")
        val SHOW_LICENSE_STARS = booleanPreferencesKey("show_license_stars")
        val SHOW_SOURCE_BADGE = booleanPreferencesKey("show_source_badge")
        val SHOW_CATEGORY_WATERMARK = booleanPreferencesKey("show_category_watermark")
        val SHOW_STATUS_BADGE = booleanPreferencesKey("show_status_badge")
        val SHOW_TAG_ICONS = booleanPreferencesKey("show_tag_icons")
        val SHOW_SETTINGS_ICONS = booleanPreferencesKey("show_settings_icons")
        val SHOW_REPO_SLUG = booleanPreferencesKey("show_repo_slug")
        val COMPACT_OPEN_BTN = booleanPreferencesKey("compact_open_btn")

        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val CONFIRM_DELETE = booleanPreferencesKey("confirm_delete")
        val AUTO_FETCH_SHARE = booleanPreferencesKey("auto_fetch_share")
        val BACKUP_REMINDER_ENABLED = booleanPreferencesKey("backup_reminder_enabled")
        val BACKUP_REMINDER_DAYS = intPreferencesKey("backup_reminder_days")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
    }

    val settingsFlow: Flow<VaultSettings> = context.vaultDataStore.data.map { p -> p.toSettings() }

    suspend fun update(transform: (VaultSettings) -> VaultSettings) {
        context.vaultDataStore.edit { p ->
            val next = transform(p.toSettings())
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.ACCENT_PRESET] = next.accentPreset.name
            p[Keys.LAYOUT_MODE] = next.layoutMode.name
            p[Keys.ARTWORK_STYLE] = next.artworkStyle.name
            p[Keys.CARD_ASPECT_RATIO] = next.cardAspectRatio.name
            p[Keys.ARTWORK_SCALE] = next.artworkScale.name
            p[Keys.CARD_DENSITY] = next.cardDensity.name
            p[Keys.CORNER_RADIUS] = next.globalCornerRadiusDp.coerceIn(0, 24)
            p[Keys.SHOW_STATS_STRIP] = next.showStatsStrip
            p[Keys.SHOW_SEARCH_BAR] = next.showSearchBar
            p[Keys.SHOW_TELEMETRY_BAR] = next.showTelemetryBar
            p[Keys.SHOW_SOURCE_BAR] = next.showSourceBar
            p[Keys.SHOW_CATEGORY_BAR] = next.showCategoryBar
            p[Keys.SHOW_CARD_INDEX] = next.showCardIndexNumbers
            p[Keys.SHOW_CARD_DESC] = next.showCardDescriptions
            p[Keys.SHOW_CARD_TAGS] = next.showCardTags
            p[Keys.SHOW_LICENSE_STARS] = next.showLicenseAndStars
            p[Keys.SHOW_SOURCE_BADGE] = next.showSourceBadgeOnArt
            p[Keys.SHOW_CATEGORY_WATERMARK] = next.showCategoryWatermarkOnArt
            p[Keys.SHOW_STATUS_BADGE] = next.showStatusBadgeOnArt
            p[Keys.SHOW_TAG_ICONS] = next.showTagIcons
            p[Keys.SHOW_SETTINGS_ICONS] = next.showSettingsIcons
            p[Keys.SHOW_REPO_SLUG] = next.showRepoSlugInFooter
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

    private fun Preferences.toSettings(): VaultSettings = VaultSettings(
        themeMode = this[Keys.THEME_MODE].toEnum(ThemeMode.DARK),
        accentPreset = this[Keys.ACCENT_PRESET].toEnum(AccentPreset.CHARTREUSE),
        layoutMode = this[Keys.LAYOUT_MODE].toEnum(LayoutMode.GRID),
        artworkStyle = this[Keys.ARTWORK_STYLE].toEnum(ArtworkStyle.ICONS),
        cardAspectRatio = this[Keys.CARD_ASPECT_RATIO].toEnum(CardAspectRatio.WIDE),
        artworkScale = this[Keys.ARTWORK_SCALE].toEnum(ArtworkScale.FIT),
        cardDensity = this[Keys.CARD_DENSITY].toEnum(CardDensity.REGULAR),
        globalCornerRadiusDp = this[Keys.CORNER_RADIUS] ?: 0,
        showStatsStrip = this[Keys.SHOW_STATS_STRIP] ?: true,
        showSearchBar = this[Keys.SHOW_SEARCH_BAR] ?: true,
        showTelemetryBar = this[Keys.SHOW_TELEMETRY_BAR] ?: true,
        showSourceBar = this[Keys.SHOW_SOURCE_BAR] ?: true,
        showCategoryBar = this[Keys.SHOW_CATEGORY_BAR] ?: false,
        showCardIndexNumbers = this[Keys.SHOW_CARD_INDEX] ?: true,
        showCardDescriptions = this[Keys.SHOW_CARD_DESC] ?: true,
        showCardTags = this[Keys.SHOW_CARD_TAGS] ?: false,
        showLicenseAndStars = this[Keys.SHOW_LICENSE_STARS] ?: true,
        showSourceBadgeOnArt = this[Keys.SHOW_SOURCE_BADGE] ?: true,
        showCategoryWatermarkOnArt = this[Keys.SHOW_CATEGORY_WATERMARK] ?: true,
        showStatusBadgeOnArt = this[Keys.SHOW_STATUS_BADGE] ?: false,
        showTagIcons = this[Keys.SHOW_TAG_ICONS] ?: true,
        showSettingsIcons = this[Keys.SHOW_SETTINGS_ICONS] ?: true,
        showRepoSlugInFooter = this[Keys.SHOW_REPO_SLUG] ?: true,
        compactOpenButton = this[Keys.COMPACT_OPEN_BTN] ?: false,
        hapticFeedback = this[Keys.HAPTIC_FEEDBACK] ?: true,
        confirmBeforeDelete = this[Keys.CONFIRM_DELETE] ?: true,
        autoFetchOnShare = this[Keys.AUTO_FETCH_SHARE] ?: true,
        backupReminderEnabled = this[Keys.BACKUP_REMINDER_ENABLED] ?: true,
        backupReminderDays = this[Keys.BACKUP_REMINDER_DAYS] ?: 14,
        lastBackupAt = this[Keys.LAST_BACKUP_AT] ?: 0L
    )

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T {
        if (this == null) return default
        return enumValues<T>().firstOrNull { it.name == this } ?: default
    }
}
