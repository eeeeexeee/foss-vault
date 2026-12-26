package dev.fossvault.app.data.automation

import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString

object LibraryAutomation {

    /**
     * Strips all enabled raw unquoted banned substrings (case-insensitive) from a title
     * and collapses extra whitespace or dangling separators.
     */
    fun cleanTitle(rawTitle: String, bannedStrings: List<BannedString>): String {
        var result = rawTitle.trim()
        val activePatterns = bannedStrings
            .filter { it.enabled && it.pattern.isNotBlank() }
            .map { it.pattern }
            .sortedByDescending { it.length }

        for (pattern in activePatterns) {
            result = result.replace(pattern, "", ignoreCase = true)
        }

        // Collapse duplicate spaces and trim stray punctuation at edges
        result = result
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .trim('-', '–', '—', '|', '·', ':')
            .trim()

        return result.ifBlank { rawTitle.trim() }
    }

    /**
     * Evaluates raw unquoted URL substring rules (case-insensitive) against an entry URL
     * and returns suggested source override, category override, and added tags.
     */
    data class RuleMatchResult(
        val sourceOverride: AppSource? = null,
        val categoryOverride: String? = null,
        val addedTags: List<String> = emptyList()
    )

    fun evaluateRules(url: String, rules: List<AutoTagRule>): RuleMatchResult {
        val lowerUrl = url.lowercase()
        var sourceOverride: AppSource? = null
        var categoryOverride: String? = null
        val tags = linkedSetOf<String>()

        for (rule in rules) {
            if (!rule.enabled || rule.urlSubstring.isBlank()) continue
            if (lowerUrl.contains(rule.urlSubstring.trim().lowercase())) {
                if (rule.assignSource.isNotBlank() && sourceOverride == null) {
                    sourceOverride = AppSource.fromNameSafe(rule.assignSource)
                }
                if (rule.assignCategory.isNotBlank() && categoryOverride == null) {
                    categoryOverride = rule.assignCategory.trim()
                }
                if (rule.assignTag.isNotBlank()) {
                    rule.assignTag.split(",")
                        .map { it.trim().lowercase() }
                        .filter { it.isNotEmpty() }
                        .forEach { tags.add(it) }
                }
            }
        }

        return RuleMatchResult(
            sourceOverride = sourceOverride,
            categoryOverride = categoryOverride,
            addedTags = tags.toList()
        )
    }

    /**
     * Applies both banned title cleaning and auto-tag rules across an entire library snapshot.
     * Returns only the entries that actually changed so Room updates stay minimal.
     */
    fun cleanLibrary(
        apps: List<AppEntry>,
        rules: List<AutoTagRule>,
        bannedStrings: List<BannedString>
    ): List<AppEntry> {
        val now = System.currentTimeMillis()
        val updated = mutableListOf<AppEntry>()

        for (app in apps) {
            val cleanedName = cleanTitle(app.name, bannedStrings)
            val match = evaluateRules(app.url, rules)

            val newSource = match.sourceOverride?.name ?: app.source
            val newCategory = if (match.categoryOverride != null && app.category.equals("Other", ignoreCase = true)) {
                match.categoryOverride
            } else {
                app.category
            }

            val mergedTags = (app.tagList.map { it.lowercase() } + match.addedTags)
                .distinct()
                .joinToString(",")

            if (cleanedName != app.name ||
                newSource != app.source ||
                newCategory != app.category ||
                mergedTags != app.tags
            ) {
                updated.add(
                    app.copy(
                        name = cleanedName,
                        source = newSource,
                        category = newCategory,
                        tags = mergedTags,
                        updatedAt = now
                    )
                )
            }
        }

        return updated
    }
}
