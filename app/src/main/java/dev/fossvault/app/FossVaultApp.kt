package dev.fossvault.app

import android.app.Application
import dev.fossvault.app.data.db.AppDatabase
import dev.fossvault.app.data.network.AppDownloader
import dev.fossvault.app.data.network.MetadataFetcher
import dev.fossvault.app.data.prefs.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FossVaultApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val metadataFetcher: MetadataFetcher by lazy { MetadataFetcher() }
    val appDownloader: AppDownloader by lazy { AppDownloader() }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Ensure seed data exists even after app data clear or first open race
        appScope.launch {
            AppDatabase.seedIfEmpty(database)
        }
    }
}
