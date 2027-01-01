package dev.fossvault.app.data.sync

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import dev.fossvault.app.BuildConfig
import dev.fossvault.app.data.db.AppDatabase
import dev.fossvault.app.data.model.AccentPreset
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AppStatus
import dev.fossvault.app.data.model.ArtworkScale
import dev.fossvault.app.data.model.ArtworkStyle
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.CardAspectRatio
import dev.fossvault.app.data.model.CardDensity
import dev.fossvault.app.data.model.CloudSyncStatus
import dev.fossvault.app.data.model.LayoutMode
import dev.fossvault.app.data.model.TagEntity
import dev.fossvault.app.data.model.TagIconType
import dev.fossvault.app.data.model.ThemeMode
import dev.fossvault.app.data.model.VaultSettings
import dev.fossvault.app.data.prefs.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class CloudSyncState(
    val isConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val userEmail: String = "",
    val uid: String = "",
    val status: CloudSyncStatus = CloudSyncStatus.SIGNED_OUT,
    val lastSyncedAt: Long = 0L,
    val errorMessage: String = ""
)

/**
 * Offline-first Firebase Auth + Firestore cross-device sync manager.
 *
 * Isolation rule: ALL synced documents live strictly under:
 *   - /users/{uid}/fossvault_items/{itemId}
 *   - /users/{uid}/fossvault_settings/config
 *
 * Never blocks app cold start; call [initAsync] after the first frame renders.
 * Never uploads raw base64 images or local file blobs.
 */
class CloudSyncManager(
    private val context: Context,
    private val db: AppDatabase,
    private val prefs: SettingsRepository
) {
    companion object {
        const val APP_NAMESPACE = "fossvault"
        private const val ITEMS_COLLECTION = "${APP_NAMESPACE}_items"
        private const val SETTINGS_COLLECTION = "${APP_NAMESPACE}_settings"
        private const val CONFIG_DOC_ID = "config"
        private const val BATCH_LIMIT = 400
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val syncMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    private var firebaseAuth: FirebaseAuth? = null
    private var firestore: FirebaseFirestore? = null
    private var itemsListener: ListenerRegistration? = null
    private var configListener: ListenerRegistration? = null
    private var initialized = false

    private val _state = MutableStateFlow(CloudSyncState(isConfigured = hasValidConfig()))
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    private fun hasValidConfig(): Boolean =
        BuildConfig.FIREBASE_PROJECT_ID.isNotBlank() &&
            BuildConfig.FIREBASE_API_KEY.isNotBlank() &&
            BuildConfig.FIREBASE_APP_ID.isNotBlank()

    /**
     * Initializes Firebase Auth & Firestore with persistent offline cache.
     * Safe to call multiple times; runs entirely off the main thread.
     */
    fun initAsync() {
        if (initialized) return
        scope.launch {
            ensureInitialized()
            val user = firebaseAuth?.currentUser
            if (user != null) {
                val lastSync = prefs.getLastCloudSyncAt(user.uid)
                _state.value = CloudSyncState(
                    isConfigured = true,
                    isSignedIn = true,
                    userEmail = user.email.orEmpty(),
                    uid = user.uid,
                    status = CloudSyncStatus.SYNCING,
                    lastSyncedAt = lastSync
                )
                syncNowInternal(user.uid, isSignInBootstrap = !prefs.hasCompletedInitialCloudSync(user.uid))
                attachRealtimeListeners(user.uid)
            }
        }
    }

    private fun ensureInitialized(): Boolean {
        if (initialized) return firebaseAuth != null && firestore != null
        if (!hasValidConfig()) {
            initialized = true
            _state.value = CloudSyncState(
                isConfigured = false,
                status = CloudSyncStatus.SIGNED_OUT
            )
            return false
        }
        return runCatching {
            val existing = FirebaseApp.getApps(context).firstOrNull()
            val fbApp = existing ?: FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                    .setApiKey(BuildConfig.FIREBASE_API_KEY)
                    .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                    .setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET.ifBlank { null })
                    .setGcmSenderId(BuildConfig.FIREBASE_MESSAGING_SENDER_ID.ifBlank { null })
                    .build()
            )
            val auth = FirebaseAuth.getInstance(fbApp)
            val fs = FirebaseFirestore.getInstance(fbApp)
            val cacheSettings = PersistentCacheSettings.newBuilder().build()
            fs.firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(cacheSettings)
                .build()
            firebaseAuth = auth
            firestore = fs
            initialized = true
            true
        }.getOrElse { err ->
            _state.value = CloudSyncState(
                isConfigured = true,
                status = CloudSyncStatus.ERROR,
                errorMessage = err.message ?: "Firebase init failed"
            )
            false
        }
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        if (!ensureInitialized()) {
            throw IllegalStateException("Firebase Cloud Sync is not configured in this build")
        }
        val auth = firebaseAuth ?: throw IllegalStateException("Auth unavailable")
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.isBlank()) {
            throw IllegalArgumentException("Enter both email and password")
        }
        _state.value = _state.value.copy(status = CloudSyncStatus.SYNCING, errorMessage = "")
        val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
        val user = result.user ?: throw IllegalStateException("Sign-in succeeded without user record")

        _state.value = CloudSyncState(
            isConfigured = true,
            isSignedIn = true,
            userEmail = user.email.orEmpty(),
            uid = user.uid,
            status = CloudSyncStatus.SYNCING,
            lastSyncedAt = prefs.getLastCloudSyncAt(user.uid)
        )

        // Critical: ALWAYS check remote collection FIRST on sign-in before pushing local data
        val needsBootstrap = !prefs.hasCompletedInitialCloudSync(user.uid)
        syncNowInternal(user.uid, isSignInBootstrap = needsBootstrap)
        attachRealtimeListeners(user.uid)
    }.onFailure { err ->
        _state.value = _state.value.copy(
            status = CloudSyncStatus.ERROR,
            errorMessage = err.message ?: "Sign-in failed"
        )
    }

    fun signOut() {
        detachListeners()
        firebaseAuth?.signOut()
        _state.value = CloudSyncState(
            isConfigured = hasValidConfig(),
            isSignedIn = false,
            status = CloudSyncStatus.SIGNED_OUT
        )
    }

    fun triggerSyncNow() {
        val uid = firebaseAuth?.currentUser?.uid ?: return
        scope.launch {
            syncNowInternal(uid, isSignInBootstrap = !prefs.hasCompletedInitialCloudSync(uid))
        }
    }

    private fun itemsRef(uid: String) =
        firestore!!.collection("users").document(uid).collection(ITEMS_COLLECTION)

    private fun configRef(uid: String) =
        firestore!!.collection("users").document(uid).collection(SETTINGS_COLLECTION).document(CONFIG_DOC_ID)

    /**
     * Critical first-run bootstrap vs cross-device merge:
     * - Case A (remote collection completely empty — 0 docs including tombstones):
     *   one-time seed upload of all local items + settings.
     * - Case B (remote has 1+ docs): merge local & remote by stable `syncId` (highest `updatedAt` wins).
     */
    private suspend fun syncNowInternal(uid: String, isSignInBootstrap: Boolean) = syncMutex.withLock {
        if (firestore == null) return@withLock
        _state.value = _state.value.copy(status = CloudSyncStatus.SYNCING, errorMessage = "")

        runCatching {
            val remoteSnap = try {
                itemsRef(uid).get(Source.SERVER).await()
            } catch (_: Exception) {
                // Offline fallback — apply cached Firestore entries if present, never overwrite/push blindly
                val cached = runCatching { itemsRef(uid).get(Source.CACHE).await() }.getOrNull()
                if (cached != null && !cached.isEmpty) {
                    val cachedItems = cached.documents.mapNotNull { doc ->
                        doc.data?.let { mapToAppEntry(doc.id, it) }
                    }
                    if (cachedItems.isNotEmpty()) {
                        applyRemoteItemsToRoom(cachedItems)
                    }
                }
                _state.value = _state.value.copy(status = CloudSyncStatus.OFFLINE_QUEUED, errorMessage = "")
                return@withLock
            }

            val localAll = db.appDao().getAllIncludingDeleted()
            val localBySyncId = localAll.associateBy { it.syncId.ifBlank { AppDatabase.stableSyncIdForUrl(it.url, it.id) } }

            if (remoteSnap.isEmpty) {
                // Case A: Remote is completely empty (0 documents, including tombstones) -> seed upload!
                pushItemsInBatches(uid, localAll)
                pushConfigDoc(uid)
            } else {
                // Case B: Remote already has 1+ documents -> merge by highest updatedAt (never overwrite blindly!)
                val remoteItems = remoteSnap.documents.mapNotNull { doc ->
                    doc.data?.let { mapToAppEntry(doc.id, it) }
                }
                val remoteBySyncId = remoteItems.associateBy { it.syncId }

                val toInsertOrUpdateLocal = mutableListOf<AppEntry>()
                val toPushRemote = mutableListOf<AppEntry>()

                val allSyncIds = (localBySyncId.keys + remoteBySyncId.keys)
                for (syncId in allSyncIds) {
                    val local = localBySyncId[syncId]
                    val remote = remoteBySyncId[syncId]
                    when {
                        local == null && remote != null -> {
                            toInsertOrUpdateLocal.add(remote.copy(id = 0L))
                        }
                        local != null && remote == null -> {
                            toPushRemote.add(local)
                        }
                        local != null && remote != null -> {
                            if (remote.updatedAt > local.updatedAt) {
                                toInsertOrUpdateLocal.add(remote.copy(id = local.id))
                            } else if (local.updatedAt > remote.updatedAt) {
                                toPushRemote.add(local)
                            }
                        }
                    }
                }

                if (toInsertOrUpdateLocal.isNotEmpty()) {
                    applyRemoteItemsToRoom(toInsertOrUpdateLocal)
                }
                if (toPushRemote.isNotEmpty()) {
                    pushItemsInBatches(uid, toPushRemote)
                }

                // Merge config document by highest updatedAt
                mergeConfigWithRemote(uid)
            }

            if (isSignInBootstrap) {
                prefs.markInitialCloudSyncComplete(uid)
            }
            val now = System.currentTimeMillis()
            prefs.setLastCloudSyncAt(uid, now)
            val isOffline = _state.value.status == CloudSyncStatus.OFFLINE_QUEUED
            _state.value = _state.value.copy(
                status = if (isOffline) CloudSyncStatus.OFFLINE_QUEUED else CloudSyncStatus.SYNCED,
                lastSyncedAt = now,
                errorMessage = ""
            )
        }.onFailure { err ->
            val msg = err.message.orEmpty()
            val looksOffline = msg.contains("unavailable", true) ||
                msg.contains("offline", true) ||
                msg.contains("network", true)
            _state.value = _state.value.copy(
                status = if (looksOffline) CloudSyncStatus.OFFLINE_QUEUED else CloudSyncStatus.ERROR,
                errorMessage = if (looksOffline) "" else msg.ifBlank { "Sync failed" }
            )
        }
    }

    private suspend fun applyRemoteItemsToRoom(items: List<AppEntry>) {
        val toInsert = mutableListOf<AppEntry>()
        val toUpdate = mutableListOf<AppEntry>()
        for (item in items) {
            val existing = db.appDao().getBySyncId(item.syncId)
            if (existing == null) {
                toInsert.add(item.copy(id = 0L))
            } else if (item.updatedAt > existing.updatedAt) {
                toUpdate.add(item.copy(id = existing.id))
            }
        }
        if (toInsert.isNotEmpty()) db.appDao().insertAll(toInsert)
        if (toUpdate.isNotEmpty()) db.appDao().updateAll(toUpdate)
    }

    private suspend fun mergeConfigWithRemote(uid: String) {
        val remoteConfig = runCatching { configRef(uid).get(Source.SERVER).await() }.getOrNull()
        val localUpdated = prefs.getConfigUpdatedAt()
        if (remoteConfig == null || !remoteConfig.exists()) {
            pushConfigDoc(uid)
            return
        }
        val remoteUpdated = remoteConfig.getLong("updatedAt") ?: 0L
        if (remoteUpdated > localUpdated) {
            applyRemoteConfig(remoteConfig.data ?: return, remoteUpdated)
        } else if (localUpdated > remoteUpdated) {
            pushConfigDoc(uid)
        }
    }

    private suspend fun applyRemoteConfig(data: Map<String, Any>, remoteUpdatedAt: Long) {
        // Apply settings JSON safely (never touches local-only tokens/folders!)
        (data["settingsJson"] as? String)?.let { raw ->
            runCatching {
                val map = json.decodeFromString<Map<String, String>>(raw)
                prefs.update { cur ->
                    cur.copy(
                        themeMode = map["themeMode"]?.let { v -> ThemeMode.entries.firstOrNull { it.name == v } } ?: cur.themeMode,
                        accentPreset = map["accentPreset"]?.let { v -> AccentPreset.entries.firstOrNull { it.name == v } } ?: cur.accentPreset,
                        layoutMode = map["layoutMode"]?.let { v -> LayoutMode.entries.firstOrNull { it.name == v } } ?: cur.layoutMode,
                        artworkStyle = map["artworkStyle"]?.let { v -> ArtworkStyle.entries.firstOrNull { it.name == v } } ?: cur.artworkStyle,
                        cardAspectRatio = map["cardAspectRatio"]?.let { v -> CardAspectRatio.entries.firstOrNull { it.name == v } } ?: cur.cardAspectRatio,
                        artworkScale = map["artworkScale"]?.let { v -> ArtworkScale.entries.firstOrNull { it.name == v } } ?: cur.artworkScale,
                        cardDensity = map["cardDensity"]?.let { v -> CardDensity.entries.firstOrNull { it.name == v } } ?: cur.cardDensity,
                        globalCornerRadiusDp = map["globalCornerRadiusDp"]?.toIntOrNull() ?: cur.globalCornerRadiusDp,
                        showStatsStrip = map["showStatsStrip"]?.toBooleanStrictOrNull() ?: cur.showStatsStrip,
                        showSearchBar = map["showSearchBar"]?.toBooleanStrictOrNull() ?: cur.showSearchBar,
                        showTelemetryBar = map["showTelemetryBar"]?.toBooleanStrictOrNull() ?: cur.showTelemetryBar,
                        showCategoryBar = map["showCategoryBar"]?.toBooleanStrictOrNull() ?: cur.showCategoryBar,
                        showSourceBar = map["showSourceBar"]?.toBooleanStrictOrNull() ?: cur.showSourceBar,
                        showCardIndexNumbers = map["showCardIndexNumbers"]?.toBooleanStrictOrNull() ?: cur.showCardIndexNumbers,
                        showCardDescriptions = map["showCardDescriptions"]?.toBooleanStrictOrNull() ?: cur.showCardDescriptions,
                        showCardTags = map["showCardTags"]?.toBooleanStrictOrNull() ?: cur.showCardTags,
                        showLicenseAndStars = map["showLicenseAndStars"]?.toBooleanStrictOrNull() ?: cur.showLicenseAndStars,
                        showSourceBadgeOnArt = map["showSourceBadgeOnArt"]?.toBooleanStrictOrNull() ?: cur.showSourceBadgeOnArt,
                        showCategoryWatermarkOnArt = map["showCategoryWatermarkOnArt"]?.toBooleanStrictOrNull() ?: cur.showCategoryWatermarkOnArt,
                        showStatusBadgeOnArt = map["showStatusBadgeOnArt"]?.toBooleanStrictOrNull() ?: cur.showStatusBadgeOnArt,
                        showTagIcons = map["showTagIcons"]?.toBooleanStrictOrNull() ?: cur.showTagIcons,
                        showSettingsIcons = map["showSettingsIcons"]?.toBooleanStrictOrNull() ?: cur.showSettingsIcons,
                        showRepoSlugInFooter = map["showRepoSlugInFooter"]?.toBooleanStrictOrNull() ?: cur.showRepoSlugInFooter,
                        compactOpenButton = map["compactOpenButton"]?.toBooleanStrictOrNull() ?: cur.compactOpenButton,
                        hapticFeedback = map["hapticFeedback"]?.toBooleanStrictOrNull() ?: cur.hapticFeedback,
                        confirmBeforeDelete = map["confirmBeforeDelete"]?.toBooleanStrictOrNull() ?: cur.confirmBeforeDelete,
                        autoFetchOnShare = map["autoFetchOnShare"]?.toBooleanStrictOrNull() ?: cur.autoFetchOnShare,
                        backupReminderEnabled = map["backupReminderEnabled"]?.toBooleanStrictOrNull() ?: cur.backupReminderEnabled,
                        backupReminderDays = map["backupReminderDays"]?.toIntOrNull() ?: cur.backupReminderDays
                    )
                }
            }
        }

        // Sync tags/categories (preserving local-only file icons if already set locally!)
        (data["tagsJson"] as? String)?.let { raw ->
            runCatching {
                val remoteTags = json.decodeFromString<List<TagEntity>>(raw)
                if (remoteTags.isNotEmpty()) {
                    val localByName = db.tagDao().getAll().associateBy { it.name.trim().lowercase() }
                    db.tagDao().deleteAll()
                    val merged = remoteTags.map { r ->
                        val local = localByName[r.name.trim().lowercase()]
                        if (local != null && local.parsedIconType == TagIconType.LOCAL_FILE) {
                            r.copy(id = 0L, iconType = local.iconType, iconValue = local.iconValue)
                        } else {
                            r.copy(id = 0L)
                        }
                    }
                    db.tagDao().insertAll(merged)
                }
            }
        }

        (data["rulesJson"] as? String)?.let { raw ->
            runCatching {
                val remoteRules = json.decodeFromString<List<AutoTagRule>>(raw)
                db.autoTagRuleDao().deleteAll()
                if (remoteRules.isNotEmpty()) {
                    db.autoTagRuleDao().insertAll(remoteRules.map { it.copy(id = 0L) })
                }
            }
        }

        (data["bannedJson"] as? String)?.let { raw ->
            runCatching {
                val remoteBanned = json.decodeFromString<List<BannedString>>(raw)
                db.bannedStringDao().deleteAll()
                if (remoteBanned.isNotEmpty()) {
                    db.bannedStringDao().insertAll(remoteBanned.map { it.copy(id = 0L) })
                }
            }
        }

        prefs.setConfigUpdatedAt(remoteUpdatedAt)
    }

    /**
     * Real-time incremental sync listeners (strictly detached on sign-out).
     */
    private fun attachRealtimeListeners(uid: String) {
        detachListeners()
        itemsListener = itemsRef(uid).addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
            if (err != null || snap == null) return@addSnapshotListener
            val isQueued = snap.metadata.hasPendingWrites()
            val isFromCache = snap.metadata.isFromCache
            scope.launch {
                val remoteItems = snap.documents.mapNotNull { doc ->
                    doc.data?.let { mapToAppEntry(doc.id, it) }
                }
                if (remoteItems.isNotEmpty()) {
                    applyRemoteItemsToRoom(remoteItems)
                }
                val newStatus = when {
                    isQueued || isFromCache -> CloudSyncStatus.OFFLINE_QUEUED
                    else -> CloudSyncStatus.SYNCED
                }
                val ts = if (!isFromCache && !isQueued) System.currentTimeMillis() else _state.value.lastSyncedAt
                if (!isFromCache && !isQueued) prefs.setLastCloudSyncAt(uid, ts)
                _state.value = _state.value.copy(status = newStatus, lastSyncedAt = ts, errorMessage = "")
            }
        }

        configListener = configRef(uid).addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
            if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
            scope.launch {
                val remoteUpdated = snap.getLong("updatedAt") ?: 0L
                val localUpdated = prefs.getConfigUpdatedAt()
                if (remoteUpdated > localUpdated) {
                    applyRemoteConfig(snap.data ?: return@launch, remoteUpdated)
                }
            }
        }
    }

    private fun detachListeners() {
        itemsListener?.remove()
        itemsListener = null
        configListener?.remove()
        configListener = null
    }

    /**
     * Optimistic background push for a single item (create, edit, soft-delete tombstone, or undo).
     * Never blocks the UI thread; queues automatically in Firestore offline persistence.
     */
    fun pushItemAsync(entry: AppEntry) {
        val uid = firebaseAuth?.currentUser?.uid ?: return
        val fs = firestore ?: return
        val syncId = entry.syncId.ifBlank { AppDatabase.stableSyncIdForUrl(entry.url, entry.id) }
        val payload = appEntryToMap(entry.copy(syncId = syncId))
        _state.value = _state.value.copy(status = CloudSyncStatus.SYNCING)
        fs.collection("users").document(uid).collection(ITEMS_COLLECTION).document(syncId)
            .set(payload, SetOptions.merge())
            .addOnSuccessListener {
                scope.launch {
                    val now = System.currentTimeMillis()
                    prefs.setLastCloudSyncAt(uid, now)
                    _state.value = _state.value.copy(status = CloudSyncStatus.SYNCED, lastSyncedAt = now, errorMessage = "")
                }
            }
            .addOnFailureListener {
                _state.value = _state.value.copy(status = CloudSyncStatus.OFFLINE_QUEUED)
            }
    }

    fun pushItemsAsync(entries: List<AppEntry>) {
        val uid = firebaseAuth?.currentUser?.uid ?: return
        if (entries.isEmpty()) return
        scope.launch {
            runCatching { pushItemsInBatches(uid, entries) }
                .onSuccess {
                    val now = System.currentTimeMillis()
                    prefs.setLastCloudSyncAt(uid, now)
                    _state.value = _state.value.copy(status = CloudSyncStatus.SYNCED, lastSyncedAt = now, errorMessage = "")
                }
                .onFailure {
                    _state.value = _state.value.copy(status = CloudSyncStatus.OFFLINE_QUEUED)
                }
        }
    }

    private suspend fun pushItemsInBatches(uid: String, entries: List<AppEntry>) {
        val col = itemsRef(uid)
        for (chunk in entries.chunked(BATCH_LIMIT)) {
            val batch = firestore!!.batch()
            for (entry in chunk) {
                val syncId = entry.syncId.ifBlank { AppDatabase.stableSyncIdForUrl(entry.url, entry.id) }
                batch.set(col.document(syncId), appEntryToMap(entry.copy(syncId = syncId)), SetOptions.merge())
            }
            batch.commit().await()
        }
    }

    fun pushConfigAsync(settingsSnapshot: VaultSettings? = null) {
        val uid = firebaseAuth?.currentUser?.uid ?: return
        scope.launch {
            val now = System.currentTimeMillis()
            prefs.setConfigUpdatedAt(now)
            runCatching { pushConfigDoc(uid, now, settingsSnapshot) }
                .onFailure { _state.value = _state.value.copy(status = CloudSyncStatus.OFFLINE_QUEUED) }
        }
    }

    private suspend fun pushConfigDoc(
        uid: String,
        updatedAt: Long = System.currentTimeMillis(),
        settingsSnapshot: VaultSettings? = null
    ) {
        // Strip local-only file paths & raw base64 blobs from tags before syncing!
        val safeTags = db.tagDao().getAll().map { t ->
            if (t.parsedIconType == TagIconType.LOCAL_FILE || isBinaryOrBase64(t.iconValue)) {
                t.copy(iconType = TagIconType.COLOR.name, iconValue = "")
            } else {
                t
            }
        }
        val rules = db.autoTagRuleDao().getAll()
        val banned = db.bannedStringDao().getAll()

        val settingsMap = settingsSnapshot?.let { s ->
            mapOf(
                "themeMode" to s.themeMode.name,
                "accentPreset" to s.accentPreset.name,
                "layoutMode" to s.layoutMode.name,
                "artworkStyle" to s.artworkStyle.name,
                "cardAspectRatio" to s.cardAspectRatio.name,
                "artworkScale" to s.artworkScale.name,
                "cardDensity" to s.cardDensity.name,
                "globalCornerRadiusDp" to s.globalCornerRadiusDp.toString(),
                "showStatsStrip" to s.showStatsStrip.toString(),
                "showSearchBar" to s.showSearchBar.toString(),
                "showTelemetryBar" to s.showTelemetryBar.toString(),
                "showCategoryBar" to s.showCategoryBar.toString(),
                "showSourceBar" to s.showSourceBar.toString(),
                "showCardIndexNumbers" to s.showCardIndexNumbers.toString(),
                "showCardDescriptions" to s.showCardDescriptions.toString(),
                "showCardTags" to s.showCardTags.toString(),
                "showLicenseAndStars" to s.showLicenseAndStars.toString(),
                "showSourceBadgeOnArt" to s.showSourceBadgeOnArt.toString(),
                "showCategoryWatermarkOnArt" to s.showCategoryWatermarkOnArt.toString(),
                "showStatusBadgeOnArt" to s.showStatusBadgeOnArt.toString(),
                "showTagIcons" to s.showTagIcons.toString(),
                "showSettingsIcons" to s.showSettingsIcons.toString(),
                "showRepoSlugInFooter" to s.showRepoSlugInFooter.toString(),
                "compactOpenButton" to s.compactOpenButton.toString(),
                "hapticFeedback" to s.hapticFeedback.toString(),
                "confirmBeforeDelete" to s.confirmBeforeDelete.toString(),
                "autoFetchOnShare" to s.autoFetchOnShare.toString(),
                "backupReminderEnabled" to s.backupReminderEnabled.toString(),
                "backupReminderDays" to s.backupReminderDays.toString()
            )
        }

        val payload = hashMapOf<String, Any>(
            "updatedAt" to updatedAt,
            "tagsJson" to json.encodeToString(safeTags),
            "rulesJson" to json.encodeToString(rules),
            "bannedJson" to json.encodeToString(banned)
        )
        if (settingsMap != null) {
            payload["settingsJson"] = json.encodeToString(settingsMap)
        }
        configRef(uid).set(payload, SetOptions.merge()).await()
    }

    private fun isBinaryOrBase64(value: String): Boolean {
        val v = value.trim().lowercase()
        return v.startsWith("data:") || v.startsWith("file:") || v.startsWith("content:") || v.startsWith("/")
    }

    private fun appEntryToMap(entry: AppEntry): Map<String, Any> = hashMapOf(
        "id" to entry.syncId,
        "name" to entry.name,
        "url" to entry.url,
        // Never upload raw base64 / local file paths to Firestore!
        "iconUrl" to if (isBinaryOrBase64(entry.iconUrl)) "" else entry.iconUrl,
        "description" to entry.description,
        "source" to entry.source,
        "category" to entry.category,
        "tags" to entry.tags,
        "license" to entry.license,
        "stars" to entry.stars,
        "latestVersion" to entry.latestVersion,
        "apkSizeBytes" to entry.apkSizeBytes,
        "status" to entry.status,
        "notes" to entry.notes,
        "createdAt" to entry.createdAt,
        "updatedAt" to entry.updatedAt,
        "deleted" to entry.deleted
    )

    private fun mapToAppEntry(docId: String, data: Map<String, Any>): AppEntry? {
        val name = data["name"] as? String ?: return null
        val url = data["url"] as? String ?: return null
        return AppEntry(
            id = 0L,
            syncId = (data["id"] as? String)?.ifBlank { docId } ?: docId,
            name = name,
            url = url,
            iconUrl = (data["iconUrl"] as? String).orEmpty().let { if (isBinaryOrBase64(it)) "" else it },
            description = (data["description"] as? String).orEmpty(),
            source = (data["source"] as? String) ?: AppSource.fromUrl(url).name,
            category = (data["category"] as? String) ?: "GitHub",
            tags = (data["tags"] as? String).orEmpty(),
            license = (data["license"] as? String).orEmpty(),
            stars = (data["stars"] as? Number)?.toInt() ?: 0,
            latestVersion = (data["latestVersion"] as? String).orEmpty(),
            apkSizeBytes = (data["apkSizeBytes"] as? Number)?.toLong() ?: 0L,
            status = (data["status"] as? String) ?: AppStatus.SAVED.name,
            notes = (data["notes"] as? String).orEmpty(),
            createdAt = (data["createdAt"] as? Number)?.toLong() ?: 0L,
            updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: 0L,
            deleted = (data["deleted"] as? Boolean) ?: false
        )
    }
}
