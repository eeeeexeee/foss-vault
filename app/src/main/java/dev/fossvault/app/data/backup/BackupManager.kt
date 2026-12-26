package dev.fossvault.app.data.backup

import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BackupPayload
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.TagEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object BackupManager {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun serialize(
        apps: List<AppEntry>,
        tags: List<TagEntity>,
        rules: List<AutoTagRule>,
        bannedStrings: List<BannedString>
    ): String {
        val payload = BackupPayload(
            schemaVersion = 1,
            exportedAt = System.currentTimeMillis(),
            apps = apps,
            tags = tags,
            autoTagRules = rules,
            bannedStrings = bannedStrings
        )
        return json.encodeToString(payload)
    }

    /**
     * Parses either a full BackupPayload JSON object or a bare JSON array of AppEntry
     * (compatible with exports from the web FOSS Vault version!).
     */
    fun deserialize(rawJson: String): Result<BackupPayload> = runCatching {
        val trimmed = rawJson.trim()
        if (trimmed.startsWith("[")) {
            val apps = json.decodeFromString<List<AppEntry>>(trimmed)
            BackupPayload(apps = apps)
        } else {
            json.decodeFromString<BackupPayload>(trimmed)
        }
    }
}
