package dev.fossvault.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.fossvault.app.data.SeedData
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.DownloadedFile
import dev.fossvault.app.data.model.TagEntity
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        AppEntry::class,
        TagEntity::class,
        AutoTagRule::class,
        BannedString::class,
        DownloadedFile::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun tagDao(): TagDao
    abstract fun autoTagRuleDao(): AutoTagRuleDao
    abstract fun bannedStringDao(): BannedStringDao
    abstract fun downloadDao(): DownloadDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val seedMutex = Mutex()

        // Non-destructive migration preserving all user apps, tags, rules & cleaner lists!
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `downloads` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `downloadUrl` TEXT NOT NULL,
                        `localUri` TEXT NOT NULL,
                        `fileSizeBytes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `progress` INTEGER NOT NULL,
                        `errorMessage` TEXT NOT NULL,
                        `downloadedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `apps` ADD COLUMN `apkSizeBytes` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "foss_vault.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedIfEmpty(database: AppDatabase) = seedMutex.withLock {
            val existingTags = database.tagDao().getAll()
            if (existingTags.isEmpty()) {
                database.tagDao().insertAll(SeedData.defaultTags)
            } else {
                // Smoothly swap untouched old default categories (Media/Navigation/Privacy/System/Utility)
                // to the new source-named editable categories (GitHub/F-Droid/GitLab/Codeberg/IzzyOnDroid)
                val existingNamesLower = existingTags.map { it.name.trim().lowercase() }.toSet()
                val allOldUntouched = existingNamesLower.isNotEmpty() &&
                    existingNamesLower.all { it in SeedData.oldDefaultCategoryNames }
                if (allOldUntouched) {
                    database.tagDao().deleteAll()
                    database.tagDao().insertAll(SeedData.defaultTags)
                    val apps = database.appDao().getAll()
                    val remapped = apps.map { app ->
                        if (app.category.trim().lowercase() in SeedData.oldDefaultCategoryNames) {
                            app.copy(category = app.parsedSource.displayName)
                        } else {
                            app
                        }
                    }
                    if (remapped.isNotEmpty()) database.appDao().updateAll(remapped)
                }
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

            // Deduplicate any duplicates safely
            val seenTagNames = mutableSetOf<String>()
            database.tagDao().getAll().forEach { tag ->
                if (!seenTagNames.add(tag.name.trim().lowercase())) {
                    database.tagDao().delete(tag)
                }
            }

            val seenRules = mutableSetOf<String>()
            database.autoTagRuleDao().getAll().forEach { rule ->
                if (!seenRules.add(rule.urlSubstring.trim().lowercase())) {
                    database.autoTagRuleDao().delete(rule)
                }
            }

            val seenBanned = mutableSetOf<String>()
            database.bannedStringDao().getAll().forEach { item ->
                if (!seenBanned.add(item.pattern.lowercase())) {
                    database.bannedStringDao().delete(item)
                }
            }
        }
    }
}
