package dev.fossvault.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.fossvault.app.data.SeedData
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.TagEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        AppEntry::class,
        TagEntity::class,
        AutoTagRule::class,
        BannedString::class
    ],
    version = 1,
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "foss_vault.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scope.launch {
                            INSTANCE?.let { database ->
                                seedIfEmpty(database)
                            }
                        }
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
        }

        suspend fun seedIfEmpty(database: AppDatabase) {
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
        }
    }
}
