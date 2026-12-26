package dev.fossvault.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import dev.fossvault.app.data.SeedData
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.TagEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        AppEntry::class,
        TagEntity::class,
        AutoTagRule::class,
        BannedString::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun tagDao(): TagDao
    abstract fun autoTagRuleDao(): AutoTagRuleDao
    abstract fun bannedStringDao(): BannedStringDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Prevents concurrent double-seeding races between app startup and DB creation.
        private val seedMutex = Mutex()

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "foss_vault.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }

        /**
         * Seeds default entries only once (guarded by Mutex) and removes any duplicate
         * tags / rules / banned strings left behind by earlier unguarded concurrent seeding.
         */
        suspend fun seedIfEmpty(database: AppDatabase) = seedMutex.withLock {
            // 1. Seed tables individually when completely empty
            if (database.tagDao().getAll().isEmpty()) {
                database.tagDao().insertAll(SeedData.defaultTags)
            }
            if (database.appDao().getAll().isEmpty()) {
                database.appDao().insertAll(SeedData.defaultApps)
            }
            if (database.autoTagRuleDao().getAll().isEmpty()) {
                database.autoTagRuleDao().insertAll(SeedData.defaultAutoTagRules)
            }
            if (database.bannedStringDao().getAll().isEmpty()) {
                database.bannedStringDao().insertAll(SeedData.defaultBannedStrings)
            }

            // 2. Clean up any pre-existing duplicates safely without touching user data
            val allTags = database.tagDao().getAll()
            val seenTagNames = mutableSetOf<String>()
            allTags.forEach { tag ->
                val key = tag.name.trim().lowercase()
                if (!seenTagNames.add(key)) {
                    database.tagDao().delete(tag)
                }
            }

            val allRules = database.autoTagRuleDao().getAll()
            val seenRules = mutableSetOf<String>()
            allRules.forEach { rule ->
                val key = rule.urlSubstring.trim().lowercase()
                if (!seenRules.add(key)) {
                    database.autoTagRuleDao().delete(rule)
                }
            }

            val allBanned = database.bannedStringDao().getAll()
            val seenBanned = mutableSetOf<String>()
            allBanned.forEach { item ->
                val key = item.pattern.lowercase()
                if (!seenBanned.add(key)) {
                    database.bannedStringDao().delete(item)
                }
            }
        }
    }
}
