package dev.fossvault.app.ui.state

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.fossvault.app.FossVaultApp
import dev.fossvault.app.data.SeedData
import dev.fossvault.app.data.automation.LibraryAutomation
import dev.fossvault.app.data.backup.BackupManager
import dev.fossvault.app.data.db.AppDatabase
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.SortOption
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.data.model.ThemeMode
import dev.fossvault.app.data.model.VaultSettings
import dev.fossvault.app.data.network.FetchedMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed class VaultEvent {
    data class Message(val text: String, val isError: Boolean = false) : VaultEvent()
    data class UndoDelete(val entry: AppEntry) : VaultEvent()
}

enum class MainDestination(val label: String) {
    LIBRARY("Library"),
    TAGS("Tags"),
    SETTINGS("Settings")
}

data class VaultUiState(
    val apps: List<AppEntry> = emptyList(),
    val filteredApps: List<AppEntry> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val autoTagRules: List<AutoTagRule> = emptyList(),
    val bannedStrings: List<BannedString> = emptyList(),
    val settings: VaultSettings = VaultSettings(),
    val sourceCounts: Map<AppSource, Int> = emptyMap(),
    val searchQuery: String = "",
    val selectedSource: AppSource? = null,
    val selectedCategory: String? = null,
    val selectedStatusFilter: AppStatus? = null,
    val sortOption: SortOption = SortOption.NEWEST,
    val selectedAppId: Long? = null,
    val isMultiSelectMode: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val isBackupDue: Boolean = false
) {
    val selectedApp: AppEntry? get() = apps.firstOrNull { it.id == selectedAppId }
    val categories: List<TagEntity> get() = tags.filter { it.isCategory }
    val customTags: List<TagEntity> get() = tags.filter { !it.isCategory }
    val tagByName: Map<String, TagEntity>
        get() = tags.associateBy { it.name.lowercase() }

    /**
     * Resolves corner radius for an app card using per-tag override first
     * (category tag, then any matching custom tag), falling back to global radius.
     */
    fun cornerRadiusFor(entry: AppEntry): Int {
        val catOverride = tagByName[entry.category.lowercase()]?.cornerRadiusOverride ?: -1
        if (catOverride >= 0) return catOverride
        for (tag in entry.tagList) {
            val override = tagByName[tag.lowercase()]?.cornerRadiusOverride ?: -1
            if (override >= 0) return override
        }
        return settings.globalCornerRadiusDp
    }
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FossVaultApp
    private val db = app.database
    private val prefs = app.settingsRepository
    private val fetcher = app.metadataFetcher

    private val _searchQuery = MutableStateFlow("")
    private val _selectedSource = MutableStateFlow<AppSource?>(null)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _selectedStatusFilter = MutableStateFlow<AppStatus?>(null)
    private val _sortOption = MutableStateFlow(SortOption.INDEX)
    private val _selectedAppId = MutableStateFlow<Long?>(null)
    private val _isMultiSelectMode = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _pendingSharedUrl = MutableStateFlow<String?>(null)
    val pendingSharedUrl: StateFlow<String?> = _pendingSharedUrl.asStateFlow()

    private val _events = MutableSharedFlow<VaultEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val filterFlow = combine(
        _searchQuery,
        _selectedSource,
        _selectedCategory,
        _selectedStatusFilter,
        _sortOption
    ) { q, src, cat, status, sort ->
        FilterState(q, src, cat, status, sort)
    }

    private val selectionFlow = combine(
        _selectedAppId,
        _isMultiSelectMode,
        _selectedIds
    ) { appId, multi, ids ->
        SelectionState(appId, multi, ids)
    }

    val uiState: StateFlow<VaultUiState> = combine(
        db.appDao().observeAll(),
        db.tagDao().observeAll(),
        db.autoTagRuleDao().observeAll(),
        db.bannedStringDao().observeAll(),
        prefs.settingsFlow,
        filterFlow,
        selectionFlow
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val apps = args[0] as List<AppEntry>
        @Suppress("UNCHECKED_CAST")
        val tags = args[1] as List<TagEntity>
        @Suppress("UNCHECKED_CAST")
        val rules = args[2] as List<AutoTagRule>
        @Suppress("UNCHECKED_CAST")
        val banned = args[3] as List<BannedString>
        val settings = args[4] as VaultSettings
        val filter = args[5] as FilterState
        val selection = args[6] as SelectionState

        val sourceCounts = AppSource.entries.associateWith { src ->
            apps.count { it.parsedSource == src }
        }

        val query = filter.query.trim().lowercase()
        val filtered = apps.filter { entry ->
            val matchesSource = filter.source == null || entry.parsedSource == filter.source
            val matchesCategory = filter.category == null ||
                entry.category.equals(filter.category, ignoreCase = true)
            val matchesStatus = filter.status == null || entry.parsedStatus == filter.status
            val matchesQuery = query.isEmpty() ||
                entry.name.lowercase().contains(query) ||
                entry.description.lowercase().contains(query) ||
                entry.tags.lowercase().contains(query) ||
                entry.category.lowercase().contains(query) ||
                entry.url.lowercase().contains(query) ||
                entry.license.lowercase().contains(query)
            matchesSource && matchesCategory && matchesStatus && matchesQuery
        }.let { list ->
            when (filter.sort) {
                SortOption.INDEX -> list.sortedBy { it.id }
                SortOption.NEWEST -> list.sortedByDescending { it.createdAt }
                SortOption.NAME_ASC -> list.sortedBy { it.name.lowercase() }
                SortOption.STARS_DESC -> list.sortedByDescending { it.stars }
                SortOption.SOURCE -> list.sortedWith(compareBy({ it.parsedSource.displayName }, { it.name.lowercase() }))
                SortOption.STATUS -> list.sortedWith(compareBy({ it.parsedStatus.ordinal }, { it.name.lowercase() }))
            }
        }

        val validSelectedId = selection.appId?.takeIf { id -> apps.any { it.id == id } }
        val isBackupDue = settings.backupReminderEnabled &&
            apps.isNotEmpty() &&
            (System.currentTimeMillis() - settings.lastBackupAt) > settings.backupReminderDays * 86_400_000L

        val uniqueTags = tags.distinctBy { it.name.trim().lowercase() }
        val uniqueRules = rules.distinctBy { it.urlSubstring.trim().lowercase() }
        val uniqueBanned = banned.distinctBy { it.pattern.lowercase() }

        VaultUiState(
            apps = apps,
            filteredApps = filtered,
            tags = uniqueTags,
            autoTagRules = uniqueRules,
            bannedStrings = uniqueBanned,
            settings = settings,
            sourceCounts = sourceCounts,
            searchQuery = filter.query,
            selectedSource = filter.source,
            selectedCategory = filter.category,
            selectedStatusFilter = filter.status,
            sortOption = filter.sort,
            selectedAppId = validSelectedId,
            isMultiSelectMode = selection.multiSelect,
            selectedIds = selection.selectedIds.filter { id -> apps.any { it.id == id } }.toSet(),
            isBackupDue = isBackupDue
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState()
    )

    private data class FilterState(
        val query: String,
        val source: AppSource?,
        val category: String?,
        val status: AppStatus?,
        val sort: SortOption
    )

    private data class SelectionState(
        val appId: Long?,
        val multiSelect: Boolean,
        val selectedIds: Set<Long>
    )

    // --- Filters & selection ---
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSourceFilter(source: AppSource?) { _selectedSource.value = source }
    fun setCategoryFilter(category: String?) { _selectedCategory.value = category }
    fun setStatusFilter(status: AppStatus?) { _selectedStatusFilter.value = status }
    fun setSortOption(sort: SortOption) { _sortOption.value = sort }
    fun selectApp(id: Long?) { _selectedAppId.value = id }

    fun enterMultiSelect(initialId: Long? = null) {
        _isMultiSelectMode.value = true
        if (initialId != null) {
            _selectedIds.value = _selectedIds.value + initialId
        }
    }

    fun toggleSelection(id: Long) {
        val current = _selectedIds.value
        val next = if (id in current) current - id else current + id
        _selectedIds.value = next
        if (next.isEmpty() && !_isMultiSelectMode.value) {
            _isMultiSelectMode.value = false
        }
    }

    fun selectAllFiltered() {
        _selectedIds.value = uiState.value.filteredApps.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun exitMultiSelect() {
        _isMultiSelectMode.value = false
        _selectedIds.value = emptySet()
    }

    // --- Shared intent intake ---
    fun onIncomingSharedText(text: String) {
        val urlRegex = Regex("https?://\\S+")
        val extracted = urlRegex.find(text)?.value?.trimEnd('.', ',', ')', ']') ?: return
        _pendingSharedUrl.value = extracted
    }

    fun consumePendingSharedUrl() {
        _pendingSharedUrl.value = null
    }

    // --- App CRUD ---
    suspend fun fetchMetadata(url: String): Result<FetchedMetadata> {
        val state = uiState.value
        return fetcher.fetch(url, state.autoTagRules, state.bannedStrings)
    }

    fun saveApp(entry: AppEntry) {
        viewModelScope.launch {
            val cleanedName = LibraryAutomation.cleanTitle(entry.name, uiState.value.bannedStrings)
            val ruleMatch = LibraryAutomation.evaluateRules(entry.url, uiState.value.autoTagRules)
            val mergedTags = (entry.tagList.map { it.lowercase() } + ruleMatch.addedTags)
                .distinct()
                .joinToString(",")
            val finalEntry = entry.copy(
                name = cleanedName,
                tags = mergedTags,
                updatedAt = System.currentTimeMillis()
            )
            if (entry.id == 0L) {
                val id = db.appDao().insert(finalEntry)
                _selectedAppId.value = id
                _events.emit(VaultEvent.Message("Saved ${finalEntry.name}"))
            } else {
                db.appDao().update(finalEntry)
                _events.emit(VaultEvent.Message("Updated ${finalEntry.name}"))
            }
        }
    }

    fun updateAppStatus(entry: AppEntry, status: AppStatus) {
        viewModelScope.launch {
            db.appDao().update(entry.copy(status = status.name, updatedAt = System.currentTimeMillis()))
            _events.emit(VaultEvent.Message("Marked ${entry.name} as ${status.displayName}"))
        }
    }

    fun deleteApp(entry: AppEntry) {
        viewModelScope.launch {
            db.appDao().delete(entry)
            if (_selectedAppId.value == entry.id) _selectedAppId.value = null
            _events.emit(VaultEvent.UndoDelete(entry))
        }
    }

    fun restoreApp(entry: AppEntry) {
        viewModelScope.launch {
            db.appDao().insert(entry)
            _events.emit(VaultEvent.Message("Restored ${entry.name}"))
        }
    }

    // --- Bulk actions ---
    fun bulkDeleteSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            db.appDao().deleteByIds(ids)
            if (_selectedAppId.value in ids) _selectedAppId.value = null
            exitMultiSelect()
            _events.emit(VaultEvent.Message("Removed ${ids.size} apps"))
        }
    }

    fun bulkSetStatus(status: AppStatus) {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            db.appDao().updateStatusForIds(ids, status.name, System.currentTimeMillis())
            exitMultiSelect()
            _events.emit(VaultEvent.Message("Updated ${ids.size} apps to ${status.displayName}"))
        }
    }

    fun bulkSetCategory(category: String) {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            db.appDao().updateCategoryForIds(ids, category, System.currentTimeMillis())
            exitMultiSelect()
            _events.emit(VaultEvent.Message("Moved ${ids.size} apps to $category"))
        }
    }

    // --- Settings ---
    fun updateSettings(transform: (VaultSettings) -> VaultSettings) {
        viewModelScope.launch { prefs.update(transform) }
    }

    fun cycleTheme() {
        viewModelScope.launch {
            prefs.update { current ->
                val next = when (current.themeMode) {
                    ThemeMode.DARK -> ThemeMode.LIGHT
                    ThemeMode.LIGHT -> ThemeMode.SYSTEM
                    ThemeMode.SYSTEM -> ThemeMode.DARK
                }
                current.copy(themeMode = next)
            }
        }
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            prefs.resetDefaults()
            _events.emit(VaultEvent.Message("Appearance & QoL settings reset"))
        }
    }

    // --- Tags & custom circular icons ---
    fun saveTag(tag: TagEntity) {
        viewModelScope.launch {
            db.tagDao().insert(tag)
            _events.emit(VaultEvent.Message("Saved ${tag.name}"))
        }
    }

    fun deleteTag(tag: TagEntity) {
        viewModelScope.launch {
            if (_selectedCategory.value.equals(tag.name, ignoreCase = true)) {
                _selectedCategory.value = null
            }
            db.tagDao().delete(tag)
            _events.emit(VaultEvent.Message("Removed tag ${tag.name}"))
        }
    }

    /**
     * Copies a user-selected image from SAF into app internal storage (`filesDir/tag_icons/`)
     * so custom circular tag icons work offline forever.
     */
    suspend fun importLocalTagIcon(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "tag_icons").apply { mkdirs() }
            val target = File(dir, "icon_${UUID.randomUUID()}.img")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            target.absolutePath
        }.getOrNull()
    }

    // --- Automation Rules & Banned Title Strings ---
    fun saveAutoTagRule(rule: AutoTagRule) {
        viewModelScope.launch {
            if (rule.urlSubstring.isBlank()) return@launch
            db.autoTagRuleDao().insert(rule.copy(urlSubstring = rule.urlSubstring.trim()))
            _events.emit(VaultEvent.Message("Saved URL auto-tag rule"))
        }
    }

    fun deleteAutoTagRule(rule: AutoTagRule) {
        viewModelScope.launch { db.autoTagRuleDao().delete(rule) }
    }

    fun saveBannedString(item: BannedString) {
        viewModelScope.launch {
            if (item.pattern.isEmpty()) return@launch
            db.bannedStringDao().insert(item)
            _events.emit(VaultEvent.Message("Added cleaner string"))
        }
    }

    fun deleteBannedString(item: BannedString) {
        viewModelScope.launch { db.bannedStringDao().delete(item) }
    }

    fun cleanExistingLibrary() {
        viewModelScope.launch {
            val apps = db.appDao().getAll()
            val rules = db.autoTagRuleDao().getAll()
            val banned = db.bannedStringDao().getAll()
            val changed = LibraryAutomation.cleanLibrary(apps, rules, banned)
            if (changed.isNotEmpty()) {
                db.appDao().updateAll(changed)
                _events.emit(VaultEvent.Message("Cleaned ${changed.size} ${if (changed.size == 1) "entry" else "entries"}"))
            } else {
                _events.emit(VaultEvent.Message("Library is already clean"))
            }
        }
    }

    // --- Backup & Restore ---
    fun exportJsonToUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = BackupManager.serialize(
                    apps = db.appDao().getAll(),
                    tags = db.tagDao().getAll(),
                    rules = db.autoTagRuleDao().getAll(),
                    bannedStrings = db.bannedStringDao().getAll()
                )
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: error("Could not open export destination")
                prefs.update { it.copy(lastBackupAt = System.currentTimeMillis()) }
            }.onSuccess {
                _events.emit(VaultEvent.Message("Backup exported to JSON"))
            }.onFailure { err ->
                _events.emit(VaultEvent.Message("Export failed: ${err.message}", isError = true))
            }
        }
    }

    fun importJsonFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read file")
                val payload = BackupManager.deserialize(raw).getOrThrow()

                val existingApps = db.appDao().getAll()
                val existingUrls = existingApps.map { it.url.trim().lowercase() }.toMutableSet()
                val newApps = payload.apps.filter { entry ->
                    val normalized = entry.url.trim().lowercase()
                    normalized.isNotEmpty() && existingUrls.add(normalized)
                }.map { it.copy(id = 0L) }

                if (newApps.isNotEmpty()) {
                    db.appDao().insertAll(newApps)
                }

                val existingTagNames = db.tagDao().getAll().map { it.name.lowercase() }.toMutableSet()
                val newTags = payload.tags.filter { existingTagNames.add(it.name.lowercase()) }
                    .map { it.copy(id = 0L) }
                if (newTags.isNotEmpty()) db.tagDao().insertAll(newTags)

                val existingRuleKeys = db.autoTagRuleDao().getAll().map { it.urlSubstring.lowercase() }.toMutableSet()
                val newRules = payload.autoTagRules.filter { existingRuleKeys.add(it.urlSubstring.lowercase()) }
                    .map { it.copy(id = 0L) }
                if (newRules.isNotEmpty()) db.autoTagRuleDao().insertAll(newRules)

                val existingPatterns = db.bannedStringDao().getAll().map { it.pattern.lowercase() }.toMutableSet()
                val newBanned = payload.bannedStrings.filter { existingPatterns.add(it.pattern.lowercase()) }
                    .map { it.copy(id = 0L) }
                if (newBanned.isNotEmpty()) db.bannedStringDao().insertAll(newBanned)

                newApps.size
            }.onSuccess { count ->
                _events.emit(VaultEvent.Message("Imported $count new ${if (count == 1) "app" else "apps"}"))
            }.onFailure { err ->
                _events.emit(VaultEvent.Message("Import failed: ${err.message}", isError = true))
            }
        }
    }

    // --- Danger zone (always triggered after explicit Cancel/Confirm dialog!) ---
    fun wipeAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            db.appDao().deleteAll()
            db.tagDao().deleteAll()
            db.autoTagRuleDao().deleteAll()
            db.bannedStringDao().deleteAll()
            _selectedAppId.value = null
            exitMultiSelect()
            _events.emit(VaultEvent.Message("All vault data wiped"))
        }
    }

    fun restoreSampleLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            db.appDao().deleteAll()
            db.tagDao().deleteAll()
            db.autoTagRuleDao().deleteAll()
            db.bannedStringDao().deleteAll()
            AppDatabase.seedIfEmpty(db)
            _selectedAppId.value = null
            exitMultiSelect()
            _events.emit(VaultEvent.Message("Restored default sample library"))
        }
    }
}
