package dev.fossvault.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dev.fossvault.app.data.db.AppDatabase
import dev.fossvault.app.data.network.AppDownloader
import dev.fossvault.app.data.network.MetadataFetcher
import dev.fossvault.app.data.prefs.SettingsRepository
import dev.fossvault.app.data.sync.CloudSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Configures local Coil disk/memory caching (64 MB disk, 25% memory, RGB/hardware friendly)
 * and defers DB seed checks & Firebase initialization until after cold start begins painting.
 */
class FossVaultApp : Application(), ImageLoaderFactory {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val metadataFetcher: MetadataFetcher by lazy { MetadataFetcher() }
    val appDownloader: AppDownloader by lazy { AppDownloader() }
    val cloudSyncManager: CloudSyncManager by lazy {
        CloudSyncManager(this, database, settingsRepository)
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun startBackgroundInitAfterFirstFrame() {
        appScope.launch {
            AppDatabase.seedIfEmpty(database)
            cloudSyncManager.initAsync()
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(64L * 1024 * 1024) // 64 MB local thumbnail cache
                    .build()
            }
            .crossfade(false) // Instant crisp render, zero overdraw during fast fling scrolling
            .respectCacheHeaders(false) // Aggressive local offline caching
            .build()
    }
}
