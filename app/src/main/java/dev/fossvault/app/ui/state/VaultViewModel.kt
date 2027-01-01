package dev.fossvault.app.ui.state

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.fossvault.app.FossVaultApp
import dev.fossvault.app.data.automation.LibraryAutomation
import dev.fossvault.app.data.backup.BackupManager
import dev.fossvault.app.data.db.AppDatabase
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.DownloadStatus
import dev.fossvault.app.data.model.DownloadedFile
import dev.fossvault.app.data.model.SortOption
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.ThemeMode
import dev.fossvault.app.data.model.VaultSettings
import dev.fossvault.app.data.network.FetchedMetadata
import dev.fossvault.app.data.network.ReleaseAsset
import dev.fossvault.app.data.sync.CloudSyncState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

sealed class VaultEvent {
    data class Message(val text: String, val isError: Boolean = false) : VaultEvent()
    data class UndoDelete(val entry: AppEntry) : VaultEvent()
}

enum class ImportMode {
    MERGE,
    REPLACE_ALL
}

enum class MainDestination(val label: String) {
    LIBRARY("Library"),
    DOWNLOADS("Downloads"),
    TAGS("Tags"),
    SETTINGS("Settings")
}

data class VaultUiState(
    val apps: List<AppEntry> = emptyList(),
    val filteredApps: List<AppEntry> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val autoTagRules: List<AutoTagRule> = emptyList(),
    val bannedStrings: List<BannedString> = emptyList(),
    val downloads: List<DownloadedFile> = emptyList(),
    val settings: VaultSettings = VaultSettings(),
    val cloudSync: CloudSyncState = CloudSyncState(),
    val sourceCounts: Map<AppSource, Int> = emptyMap(),
    val searchQuery: String = "",
    val selectedSource: AppSource? = null,
    val selectedCategory: String? = null,
    val selectedStatusFilter: AppStatus? = null,
    val sortOption: SortOption = SortOption.INDEX,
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
    val activeDownloadCount: Int
        get() = downloads.count { it.parsedStatus == DownloadStatus.DOWNLOADING }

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

@OptIn(FlowPreview::class)
class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FossVaultApp
    private val db = app.database
    private val prefs = app.settingsRepository
    private val fetcher = app.metadataFetcher
    private val downloader = app.appDownloader
    private val sync = app.cloudSyncManager

    // Raw query updates instantaneously for smooth typing; debounced query drives list filtering (140ms)
    private val _searchQuery = MutableStateFlow("")
    private val debouncedSearchQuery = _searchQuery.debounce(140L).distinctUntilChanged()
    private val _selectedSource = MutableStateFlow<AppSource?>(null)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _selectedStatusFilter = MutableStateFlow<AppStatus?>(null)
    private val _sortOption = MutableStateFlow(SortOption.INDEX)
    private val _selectedAppId = MutableStateFlow<Long?>(null)
    private val _isMultiSelectMode = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _pendingSharedUrl = MutableStateFlow<String?>(null)
    val pendingSharedUrl: StateFlow<String?> = _pendingSharedUrl.asStateFlow()

    // Pending JSON import URI shown in Merge / Replace All modal when signed in
    private val _pendingImportUri = MutableStateFlow<Uri?>(null)
    val pendingImportUri: StateFlow<Uri?> = _pendingImportUri.asStateFlow()

    private val _events = MutableSharedFlow<VaultEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val filterFlow = combine(
        debouncedSearchQuery,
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

    private val dataFlow = combine(
        db.appDao().observeAll(),
        db.tagDao().observeAll(),
        db.autoTagRuleDao().observeAll(),
        db.bannedStringDao().observeAll(),
        db.downloadDao().observeAll()
    ) { apps, tags, rules, banned, downloads ->
        LocalDataSnapshot(apps, tags, rules, banned, downloads)
    }

    val uiState: StateFlow<VaultUiState> = combine(
        dataFlow,
        prefs.settingsFlow,
        sync.state,
        filterFlow,
        selectionFlow,
        _searchQuery
    ) { args ->
        val data = args[0] as LocalDataSnapshot
        val settings = args[1] as VaultSettings
        val cloudSync = args[2] as CloudSyncState
        val filter = args[3] as FilterState
        val selection = args[4] as SelectionState
        val rawSearch = args[5] as String

        // Defensive tombstone filter (SQL already filters deleted = 0)
        val activeApps = data.apps.filter { !it.deleted }

        val sourceCounts = AppSource.entries.associateWith { src ->
            activeApps.count { it.parsedSource == src }
        }

        val query = filter.query.trim().lowercase()
        val filtered = activeApps.filter { entry ->
            val matchesSource = filter.source == null || entry.parsedSource == filter.source
            val matchesCategory = filter.category == null ||
                entry.category.equals(filter.category, ignoreCase = true) ||
                entry.tagList.any { it.equals(filter.category, ignoreCase = true) }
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

        val validSelectedId = selection.appId?.takeIf { id -> activeApps.any { it.id == id } }
        val isBackupDue = settings.backupReminderEnabled &&
            activeApps.isNotEmpty() &&
            (System.currentTimeMillis() - settings.lastBackupAt) > settings.backupReminderDays * 86_400_000L

        VaultUiState(
            apps = activeApps,
            filteredApps = filtered,
            tags = data.tags.distinctBy { it.name.trim().lowercase() },
            autoTagRules = data.rules.distinctBy { it.urlSubstring.trim().lowercase() },
            bannedStrings = data.banned.distinctBy { it.pattern.lowercase() },
            downloads = data.downloads,
            settings = settings,
            cloudSync = cloudSync,
            sourceCounts = sourceCounts,
            searchQuery = rawSearch,
            selectedSource = filter.source,
            selectedCategory = filter.category,
            selectedStatusFilter = filter.status,
            sortOption = filter.sort,
            selectedAppId = validSelectedId,
            isMultiSelectMode = selection.multiSelect,
            selectedIds = selection.selectedIds.filter { id -> activeApps.any { it.id == id } }.toSet(),
            isBackupDue = isBackupDue
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = VaultUiState()
        )

    private data class LocalDataSnapshot(
        val apps: List<AppEntry>,
        val tags: List<TagEntity>,
        val rules: List<AutoTagRule>,
        val banned: List<BannedString>,
        val downloads: List<DownloadedFile>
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

    // --- Cloud Sync Actions ---
    fun signInToCloud(email: String, password: String) {
        viewModelScope.launch {
            sync.signIn(email, password)
                .onSuccess { _events.emit(VaultEvent.Message("Signed in & syncing")) }
                .onFailure { err -> _events.emit(VaultEvent.Message(err.message ?: "Sign-in failed", isError = true)) }
        }
    }

    fun signOutFromCloud() {
        sync.signOut()
        viewModelScope.launch { _events.emit(VaultEvent.Message("Signed out — offline mode active")) }
    }

    fun syncCloudNow() {
        sync.triggerSyncNow()
    }

    // --- Filters & selection ---
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setSourceFilter(source: AppSource?) { _selectedSource.value = source }
    fun setCategoryFilter(category: String?) { _selectedCategory.value = category }
    fun setStatusFilter(status: AppStatus?) { _selectedStatusFilter.value = status }
    fun setSortOption(sort: SortOption) { _sortOption.value = sort }
    fun selectApp(id: Long?) { _selectedAppId.value = id }

    fun enterMultiSelect(initialId: Long? = null) {
        _isMultiSelectMode.value = true
        if (initialId != null) _selectedIds.value = _selectedIds.value + initialId
    }

    fun toggleSelection(id: Long) {
        val current = _selectedIds.value
        val next = if (id in current) current - id else current + id
        _selectedIds.value = next
        if (next.isEmpty()) _isMultiSelectMode.value = false
    }

    fun selectAllFiltered() {
        _selectedIds.value = uiState.value.filteredApps.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
        _isMultiSelectMode.value = false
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

    fun consumePendingSharedUrl() { _pendingSharedUrl.value = null }

    // --- App CRUD (Optimistic local Room write + async Firestore push) ---
    suspend fun fetchMetadata(url: String): Result<FetchedMetadata> {
        val state = uiState.value
        return fetcher.fetch(url, state.autoTagRules, state.bannedStrings)
    }

    fun saveApp(entry: AppEntry) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val cleanedName = LibraryAutomation.cleanTitle(entry.name, uiState.value.bannedStrings)
            val ruleMatch = LibraryAutomation.evaluateRules(entry.url, uiState.value.autoTagRules)
            val mergedTags = (entry.tagList.map { it.lowercase() } + ruleMatch.addedTags)
                .distinct()
                .joinToString(",")
            val finalCategory = if (ruleMatch.categoryOverride != null && entry.id == 0L && entry.category.isBlank()) {
                ruleMatch.categoryOverride
            } else {
                entry.category
            }
            val stableSyncId = entry.syncId.ifBlank { AppDatabase.stableSyncIdForUrl(entry.url, entry.id) }
            val finalEntry = entry.copy(
                syncId = stableSyncId,
                name = cleanedName,
                category = finalCategory,
                tags = mergedTags,
                updatedAt = now,
                deleted = false
            )
            val savedEntry = if (entry.id == 0L) {
                val id = db.appDao().insert(finalEntry)
                _selectedAppId.value = id
                _events.emit(VaultEvent.Message("Saved ${finalEntry.name}"))
                finalEntry.copy(id = id)
            } else {
                db.appDao().update(finalEntry)
                _events.emit(VaultEvent.Message("Updated ${finalEntry.name}"))
                finalEntry
            }
            sync.pushItemAsync(savedEntry)
        }
    }

    fun updateAppStatus(entry: AppEntry, status: AppStatus) {
        viewModelScope.launch {
            val updated = entry.copy(status = status.name, updatedAt = System.currentTimeMillis())
            db.appDao().update(updated)
            sync.pushItemAsync(updated)
            _events.emit(VaultEvent.Message("Marked ${entry.name} as ${status.displayName}"))
        }
    }

    // Tombstone soft delete (never hard-deletes synced docs!)
    fun deleteApp(entry: AppEntry) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val tombstone = entry.copy(deleted = true, updatedAt = now)
            db.appDao().softDeleteById(entry.id, now)
            sync.pushItemAsync(tombstone)
            if (_selectedAppId.value == entry.id) _selectedAppId.value = null
            _events.emit(VaultEvent.UndoDelete(tombstone))
        }
    }

    // Undo delete: sets deleted = false and updates updatedAt = now
    fun restoreApp(entry: AppEntry) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val restored = entry.copy(deleted = false, updatedAt = now)
            db.appDao().restoreBySyncId(restored.syncId, now)
            sync.pushItemAsync(restored)
            _events.emit(VaultEvent.Message("Restored ${restored.name}"))
        }
    }

    // --- Bulk actions (with tombstone propagation) ---
    fun bulkDeleteSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val tombstones = uiState.value.apps.filter { it.id in ids }.map { it.copy(deleted = true, updatedAt = now) }
            db.appDao().softDeleteByIds(ids, now)
            sync.pushItemsAsync(tombstones)
            if (_selectedAppId.value in ids) _selectedAppId.value = null
            exitMultiSelect()
            _events.emit(VaultEvent.Message("Removed ${ids.size} apps"))
        }
    }

    fun bulkSetStatus(status: AppStatus) {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updated = uiState.value.apps.filter { it.id in ids }.map { it.copy(status = status.name, updatedAt = now) }
            db.appDao().updateStatusForIds(ids, status.name, now)
            sync.pushItemsAsync(updated)
            exitMultiSelect()
            _events.emit(VaultEvent.Message("Updated ${ids.size} apps to ${status.displayName}"))
        }
    }

    fun bulkSetCategory(category: String) {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updated = uiState.value.apps.filter { it.id in ids }.map { it.copy(category = category, updatedAt = now) }
            db.appDao().updateCategoryForIds(ids, category, now)
            sync.pushItemsAsync(updated)
            exitMultiSelect()
            _events.emit(VaultEvent.Message("Moved ${ids.size} apps to $category"))
        }
    }

    // --- Downloads ---
    suspend fun resolveApkAssets(entry: AppEntry): Result<List<ReleaseAsset>> =
        downloader.resolveApkAssets(entry, uiState.value.settings).onSuccess { assets ->
            val bestSize = assets.firstOrNull { it.sizeBytes > 0L }?.sizeBytes ?: 0L
            if (bestSize > 0L && entry.apkSizeBytes != bestSize) {
                viewModelScope.launch {
                    val updated = entry.copy(apkSizeBytes = bestSize, updatedAt = System.currentTimeMillis())
                    db.appDao().update(updated)
                    sync.pushItemAsync(updated)
                }
            }
        }

    fun startApkDownload(entry: AppEntry, asset: ReleaseAsset) {
        val currentSettings = uiState.value.settings
        viewModelScope.launch {
            val rowId = db.downloadDao().insert(
                DownloadedFile(
                    appName = entry.name,
                    fileName = asset.name,
                    version = asset.version.ifBlank { entry.latestVersion },
                    sourceUrl = entry.url,
                    downloadUrl = asset.downloadUrl,
                    status = DownloadStatus.DOWNLOADING.name,
                    progress = 0,
                    downloadedAt = System.currentTimeMillis()
                )
            )
            _events.emit(VaultEvent.Message("Downloading ${asset.name}..."))

            downloader.downloadToStorage(
                context = app.applicationContext,
                asset = asset,
                source = entry.parsedSource,
                settings = currentSettings,
                onProgress = { pct, bytes ->
                    db.downloadDao().update(
                        DownloadedFile(
                            id = rowId,
                            appName = entry.name,
                            fileName = asset.name,
                            version = asset.version.ifBlank { entry.latestVersion },
                            sourceUrl = entry.url,
                            downloadUrl = asset.downloadUrl,
                            fileSizeBytes = bytes,
                            status = DownloadStatus.DOWNLOADING.name,
                            progress = pct,
                            downloadedAt = System.currentTimeMillis()
                        )
                    )
                }
            ).onSuccess { (localUri, totalBytes) ->
                db.downloadDao().update(
                    DownloadedFile(
                        id = rowId,
                        appName = entry.name,
                        fileName = asset.name,
                        version = asset.version.ifBlank { entry.latestVersion },
                        sourceUrl = entry.url,
                        downloadUrl = asset.downloadUrl,
                        localUri = localUri,
                        fileSizeBytes = totalBytes,
                        status = DownloadStatus.COMPLETED.name,
                        progress = 100,
                        downloadedAt = System.currentTimeMillis()
                    )
                )
                if (totalBytes > 0L && entry.apkSizeBytes != totalBytes) {
                    val updated = entry.copy(apkSizeBytes = totalBytes, updatedAt = System.currentTimeMillis())
                    db.appDao().update(updated)
                    sync.pushItemAsync(updated)
                }
                _events.emit(VaultEvent.Message("Downloaded ${entry.name}"))
            }.onFailure { err ->
                db.downloadDao().update(
                    DownloadedFile(
                        id = rowId,
                        appName = entry.name,
                        fileName = asset.name,
                        version = asset.version.ifBlank { entry.latestVersion },
                        sourceUrl = entry.url,
                        downloadUrl = asset.downloadUrl,
                        status = DownloadStatus.FAILED.name,
                        progress = 0,
                        errorMessage = err.message ?: "Download failed",
                        downloadedAt = System.currentTimeMillis()
                    )
                )
                _events.emit(VaultEvent.Message(err.message ?: "Download failed", isError = true))
            }
        }
    }

    fun installDownload(context: Context, item: DownloadedFile) {
        downloader.installApk(context, item).onFailure { err ->
            viewModelScope.launch {
                _events.emit(VaultEvent.Message("Install failed: ${err.message}", isError = true))
            }
        }
    }

    fun deleteDownload(context: Context, item: DownloadedFile) {
        viewModelScope.launch(Dispatchers.IO) {
            downloader.deleteLocalFile(context, item.localUri)
            db.downloadDao().delete(item)
            _events.emit(VaultEvent.Message("Deleted ${item.fileName}"))
        }
    }

    fun setCustomDownloadFolder(context: Context, treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val label = runCatching {
                DocumentsContract.getTreeDocumentId(treeUri).substringAfterLast(':').ifBlank { "Custom Folder" }
            }.getOrDefault("Custom Folder")
            prefs.update { it.copy(customDownloadTreeUri = treeUri.toString(), customDownloadFolderLabel = label) }
            _events.emit(VaultEvent.Message("Download folder set to $label"))
        }
    }

    fun resetDownloadFolderToDefault() {
        viewModelScope.launch {
            prefs.update { it.copy(customDownloadTreeUri = "", customDownloadFolderLabel = "") }
            _events.emit(VaultEvent.Message("Download folder reset to Downloads/FOSSVault"))
        }
    }

    // --- Settings ---
    fun updateSettings(transform: (VaultSettings) -> VaultSettings) {
        viewModelScope.launch {
            var updatedSnapshot: VaultSettings? = null
            prefs.update { cur ->
                val next = transform(cur)
                updatedSnapshot = next
                next
            }
            updatedSnapshot?.let { sync.pushConfigAsync(it) }
        }
    }

    fun cycleTheme() {
        updateSettings { current ->
            val next = when (current.themeMode) {
                ThemeMode.DARK -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.SYSTEM
                ThemeMode.SYSTEM -> ThemeMode.DARK
            }
            current.copy(themeMode = next)
        }
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch {
            prefs.resetDefaults()
            sync.pushConfigAsync(VaultSettings())
            _events.emit(VaultEvent.Message("Appearance & QoL settings reset"))
        }
    }

    // --- Tags & custom circular icons ---
    fun saveTag(tag: TagEntity) {
        viewModelScope.launch {
            val existing = db.tagDao().getAll()
                .firstOrNull { it.id != tag.id && it.name.trim().equals(tag.name.trim(), ignoreCase = true) }
            if (existing != null && tag.id == 0L) {
                db.tagDao().update(tag.copy(id = existing.id))
            } else {
                db.tagDao().insert(tag)
            }
            sync.pushConfigAsync()
            _events.emit(VaultEvent.Message("Saved ${tag.name}"))
        }
    }

    fun deleteTag(tag: TagEntity) {
        viewModelScope.launch {
            if (_selectedCategory.value.equals(tag.name, ignoreCase = true)) {
                _selectedCategory.value = null
            }
            db.tagDao().delete(tag)
            sync.pushConfigAsync()
            _events.emit(VaultEvent.Message("Removed tag ${tag.name}"))
        }
    }

    suspend fun importLocalTagIcon(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "tag_icons").apply { mkdirs() }
            val target = File(dir, "icon_${UUID.randomUUID()}.img")
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            target.absolutePath
        }.getOrNull()
    }

    // --- Automation Rules & Banned Title Strings ---
    fun saveAutoTagRule(rule: AutoTagRule) {
        viewModelScope.launch {
            val cleanSub = rule.urlSubstring.trim()
            if (cleanSub.isBlank()) return@launch
            val inferredSource = rule.assignSource.ifBlank {
                AppSource.fromUrl(cleanSub).takeIf { it != AppSource.OTHER }?.name.orEmpty()
            }
            val inferredCategory = rule.assignCategory.ifBlank {
                uiState.value.categories.firstOrNull { cat ->
                    rule.assignTag.split(",").any { it.trim().equals(cat.name, ignoreCase = true) } ||
                        cat.name.equals(AppSource.fromNameSafe(inferredSource).displayName, ignoreCase = true)
                }?.name.orEmpty()
            }

            if (rule.id != 0L) {
                db.autoTagRuleDao().update(
                    rule.copy(
                        urlSubstring = cleanSub,
                        assignTag = rule.assignTag.trim(),
                        assignSource = inferredSource,
                        assignCategory = inferredCategory
                    )
                )
                sync.pushConfigAsync()
                _events.emit(VaultEvent.Message("Updated rule for $cleanSub"))
                return@launch
            }

            val existing = db.autoTagRuleDao().getAll()
                .firstOrNull { it.urlSubstring.trim().equals(cleanSub, ignoreCase = true) }

            if (existing != null) {
                db.autoTagRuleDao().update(
                    existing.copy(
                        urlSubstring = cleanSub,
                        assignTag = rule.assignTag.trim(),
                        assignSource = inferredSource.ifBlank { existing.assignSource },
                        assignCategory = inferredCategory.ifBlank { existing.assignCategory },
                        enabled = true
                    )
                )
                _events.emit(VaultEvent.Message("Updated rule for $cleanSub"))
            } else {
                db.autoTagRuleDao().insert(
                    rule.copy(
                        urlSubstring = cleanSub,
                        assignTag = rule.assignTag.trim(),
                        assignSource = inferredSource,
                        assignCategory = inferredCategory
                    )
                )
                _events.emit(VaultEvent.Message("Added rule for $cleanSub"))
            }
            sync.pushConfigAsync()
        }
    }

    fun deleteAutoTagRule(rule: AutoTagRule) {
        viewModelScope.launch {
            db.autoTagRuleDao().delete(rule)
            sync.pushConfigAsync()
            _events.emit(VaultEvent.Message("Deleted rule for ${rule.urlSubstring}"))
        }
    }

    fun saveBannedString(item: BannedString) {
        viewModelScope.launch {
            if (item.pattern.isEmpty()) return@launch
            if (item.id != 0L) {
                db.bannedStringDao().update(item)
                sync.pushConfigAsync()
                _events.emit(VaultEvent.Message("Updated cleaner string"))
                return@launch
            }
            val existing = db.bannedStringDao().getAll()
                .firstOrNull { it.pattern.equals(item.pattern, ignoreCase = true) }
            if (existing != null) {
                _events.emit(VaultEvent.Message("Pattern already exists"))
            } else {
                db.bannedStringDao().insert(item)
                sync.pushConfigAsync()
                _events.emit(VaultEvent.Message("Added cleaner string"))
            }
        }
    }

    fun deleteBannedString(item: BannedString) {
        viewModelScope.launch {
            db.bannedStringDao().delete(item)
            sync.pushConfigAsync()
            _events.emit(VaultEvent.Message("Deleted cleaner string"))
        }
    }

    fun cleanExistingLibrary() {
        viewModelScope.launch {
            val apps = db.appDao().getAll()
            val rules = db.autoTagRuleDao().getAll()
            val banned = db.bannedStringDao().getAll()
            val changed = LibraryAutomation.cleanLibrary(apps, rules, banned)
            if (changed.isNotEmpty()) {
                db.appDao().updateAll(changed)
                sync.pushItemsAsync(changed)
                _events.emit(VaultEvent.Message("Cleaned ${changed.size} ${if (changed.size == 1) "entry" else "entries"}"))
            } else {
                _events.emit(VaultEvent.Message("Library is already clean"))
            }
        }
    }

    // --- Backup & Restore (tombstone-aware Merge / Replace All) ---
    fun exportJsonToUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val activeApps = db.appDao().getAll() // strictly excludes deleted = 1 tombstones
                val json = BackupManager.serialize(
                    apps = activeApps,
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

    fun onImportFilePicked(context: Context, uri: Uri) {
        if (uiState.value.cloudSync.isSignedIn) {
            // Prompt user to choose Merge vs Replace All when signed in!
            _pendingImportUri.value = uri
        } else {
            importJsonFromUri(context, uri, ImportMode.MERGE)
        }
    }

    fun cancelPendingImport() {
        _pendingImportUri.value = null
    }

    fun importJsonFromUri(context: Context, uri: Uri, mode: ImportMode) {
        _pendingImportUri.value = null
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read file")
                val payload = BackupManager.deserialize(raw).getOrThrow()
                val now = System.currentTimeMillis()
                val toSync = mutableListOf<AppEntry>()

                if (mode == ImportMode.REPLACE_ALL) {
                    // Mark all current active items deleted = true with fresh updatedAt
                    val activeNow = db.appDao().getAll()
                    val tombstones = activeNow.map { it.copy(deleted = true, updatedAt = now) }
                    db.appDao().softDeleteAllActive(now)
                    toSync.addAll(tombstones)

                    // Write imported active items with newer updatedAt = now + 1
                    val importedAt = now + 1L
                    val incoming = payload.apps.filter { !it.deleted }.map { entry ->
                        val syncId = entry.syncId.ifBlank { AppDatabase.stableSyncIdForUrl(entry.url) }
                        val existing = db.appDao().getBySyncId(syncId)
                        entry.copy(
                            id = existing?.id ?: 0L,
                            syncId = syncId,
                            deleted = false,
                            updatedAt = importedAt
                        )
                    }
                    incoming.forEach { item ->
                        if (item.id == 0L) db.appDao().insert(item) else db.appDao().update(item)
                    }
                    toSync.addAll(incoming)
                    sync.pushItemsAsync(toSync)

                    if (payload.tags.isNotEmpty()) {
                        db.tagDao().deleteAll()
                        db.tagDao().insertAll(payload.tags.map { it.copy(id = 0L) })
                    }
                    if (payload.autoTagRules.isNotEmpty()) {
                        db.autoTagRuleDao().deleteAll()
                        db.autoTagRuleDao().insertAll(payload.autoTagRules.map { it.copy(id = 0L) })
                    }
                    if (payload.bannedStrings.isNotEmpty()) {
                        db.bannedStringDao().deleteAll()
                        db.bannedStringDao().insertAll(payload.bannedStrings.map { it.copy(id = 0L) })
                    }
                    sync.pushConfigAsync()
                    incoming.size
                } else {
                    // MERGE: upsert imported items with fresh updatedAt without deleting unrelated cloud items
                    val existingAll = db.appDao().getAllIncludingDeleted()
                    val existingBySyncId = existingAll.associateBy { it.syncId }.toMutableMap()
                    val existingByUrl = existingAll.associateBy { it.url.trim().lowercase() }.toMutableMap()
                    var count = 0

                    for (entry in payload.apps.filter { !it.deleted }) {
                        val normUrl = entry.url.trim().lowercase()
                        if (normUrl.isEmpty()) continue
                        val targetSyncId = entry.syncId.ifBlank { AppDatabase.stableSyncIdForUrl(entry.url) }
                        val existing = existingBySyncId[targetSyncId] ?: existingByUrl[normUrl]
                        val upserted = entry.copy(
                            id = existing?.id ?: 0L,
                            syncId = existing?.syncId?.ifBlank { targetSyncId } ?: targetSyncId,
                            deleted = false,
                            updatedAt = now
                        )
                        if (existing == null) {
                            val newId = db.appDao().insert(upserted)
                            val saved = upserted.copy(id = newId)
                            existingBySyncId[saved.syncId] = saved
                            existingByUrl[normUrl] = saved
                            toSync.add(saved)
                        } else {
                            db.appDao().update(upserted)
                            toSync.add(upserted)
                        }
                        count++
                    }

                    val existingTagNames = db.tagDao().getAll().map { it.name.lowercase() }.toMutableSet()
                    val newTags = payload.tags.filter { existingTagNames.add(it.name.lowercase()) }.map { it.copy(id = 0L) }
                    if (newTags.isNotEmpty()) db.tagDao().insertAll(newTags)

                    val existingRuleKeys = db.autoTagRuleDao().getAll().map { it.urlSubstring.lowercase() }.toMutableSet()
                    val newRules = payload.autoTagRules.filter { existingRuleKeys.add(it.urlSubstring.lowercase()) }.map { it.copy(id = 0L) }
                    if (newRules.isNotEmpty()) db.autoTagRuleDao().insertAll(newRules)

                    val existingPatterns = db.bannedStringDao().getAll().map { it.pattern.lowercase() }.toMutableSet()
                    val newBanned = payload.bannedStrings.filter { existingPatterns.add(it.pattern.lowercase()) }.map { it.copy(id = 0L) }
                    if (newBanned.isNotEmpty()) db.bannedStringDao().insertAll(newBanned)

                    sync.pushItemsAsync(toSync)
                    if (newTags.isNotEmpty() || newRules.isNotEmpty() || newBanned.isNotEmpty()) {
                        sync.pushConfigAsync()
                    }
                    count
                }
            }.onSuccess { count ->
                val verb = if (mode == ImportMode.REPLACE_ALL) "Replaced library with" else "Merged"
                _events.emit(VaultEvent.Message("$verb $count ${if (count == 1) "app" else "apps"}"))
            }.onFailure { err ->
                _events.emit(VaultEvent.Message("Import failed: ${err.message}", isError = true))
            }
        }
    }

    fun wipeAllData() {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            if (uiState.value.cloudSync.isSignedIn) {
                val tombstones = db.appDao().getAll().map { it.copy(deleted = true, updatedAt = now) }
                db.appDao().softDeleteAllActive(now)
                sync.pushItemsAsync(tombstones)
            } else {
                db.appDao().deleteAll()
            }
            db.tagDao().deleteAll()
            db.autoTagRuleDao().deleteAll()
            db.bannedStringDao().deleteAll()
            db.downloadDao().deleteAll()
            sync.pushConfigAsync()
            _selectedAppId.value = null
            exitMultiSelect()
            _events.emit(VaultEvent.Message("All vault data wiped"))
        }
    }

    fun restoreSampleLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            if (uiState.value.cloudSync.isSignedIn) {
                val tombstones = db.appDao().getAll().map { it.copy(deleted = true, updatedAt = now) }
                db.appDao().softDeleteAllActive(now)
                sync.pushItemsAsync(tombstones)
            } else {
                db.appDao().deleteAll()
            }
            db.tagDao().deleteAll()
            db.autoTagRuleDao().deleteAll()
            db.bannedStringDao().deleteAll()
            AppDatabase.seedIfEmpty(db)
            if (uiState.value.cloudSync.isSignedIn) {
                sync.pushItemsAsync(db.appDao().getAll())
                sync.pushConfigAsync()
            }
            _selectedAppId.value = null
            exitMultiSelect()
            _events.emit(VaultEvent.Message("Restored default sample library"))
        }
    }
}
