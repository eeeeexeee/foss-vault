package dev.fossvault.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import dev.fossvault.app.data.model.DownloadedFile
import dev.fossvault.app.data.model.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM apps WHERE deleted = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps WHERE deleted = 0 ORDER BY createdAt DESC")
    suspend fun getAll(): List<AppEntry>

    @Query("SELECT * FROM apps ORDER BY createdAt DESC")
    suspend fun getAllIncludingDeleted(): List<AppEntry>

    @Query("SELECT * FROM apps WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AppEntry?

    @Query("SELECT * FROM apps WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): AppEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: AppEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<AppEntry>): List<Long>

    @Update
    suspend fun update(entry: AppEntry)

    @Update
    suspend fun updateAll(entries: List<AppEntry>)

    @Delete
    suspend fun delete(entry: AppEntry)

    @Query("UPDATE apps SET deleted = 1, updatedAt = :updatedAt WHERE id = :id")
    suspend fun softDeleteById(id: Long, updatedAt: Long)

    @Query("UPDATE apps SET deleted = 1, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun softDeleteByIds(ids: List<Long>, updatedAt: Long)

    @Query("UPDATE apps SET deleted = 0, updatedAt = :updatedAt WHERE syncId = :syncId")
    suspend fun restoreBySyncId(syncId: String, updatedAt: Long)

    @Query("UPDATE apps SET deleted = 1, updatedAt = :updatedAt WHERE deleted = 0")
    suspend fun softDeleteAllActive(updatedAt: Long)

    @Query("DELETE FROM apps WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE apps SET status = :status, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun updateStatusForIds(ids: List<Long>, status: String, updatedAt: Long)

    @Query("UPDATE apps SET category = :category, updatedAt = :updatedAt WHERE id IN (:ids)")
    suspend fun updateCategoryForIds(ids: List<Long>, category: String, updatedAt: Long)

    @Query("DELETE FROM apps")
    suspend fun deleteAll()
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY isCategory DESC, id ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY isCategory DESC, id ASC")
    suspend fun getAll(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<TagEntity>)

    @Update
    suspend fun update(tag: TagEntity)

    @Delete
    suspend fun delete(tag: TagEntity)

    @Query("DELETE FROM tags")
    suspend fun deleteAll()
}

@Dao
interface AutoTagRuleDao {
    @Query("SELECT * FROM auto_tag_rules ORDER BY id ASC")
    fun observeAll(): Flow<List<AutoTagRule>>

    @Query("SELECT * FROM auto_tag_rules ORDER BY id ASC")
    suspend fun getAll(): List<AutoTagRule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: AutoTagRule): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<AutoTagRule>)

    @Update
    suspend fun update(rule: AutoTagRule)

    @Delete
    suspend fun delete(rule: AutoTagRule)

    @Query("DELETE FROM auto_tag_rules")
    suspend fun deleteAll()
}

@Dao
interface BannedStringDao {
    @Query("SELECT * FROM banned_strings ORDER BY id ASC")
    fun observeAll(): Flow<List<BannedString>>

    @Query("SELECT * FROM banned_strings ORDER BY id ASC")
    suspend fun getAll(): List<BannedString>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: BannedString): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<BannedString>)

    @Update
    suspend fun update(item: BannedString)

    @Delete
    suspend fun delete(item: BannedString)

    @Query("DELETE FROM banned_strings")
    suspend fun deleteAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY downloadedAt DESC")
    fun observeAll(): Flow<List<DownloadedFile>>

    @Query("SELECT * FROM downloads ORDER BY downloadedAt DESC")
    suspend fun getAll(): List<DownloadedFile>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DownloadedFile): Long

    @Update
    suspend fun update(item: DownloadedFile)

    @Delete
    suspend fun delete(item: DownloadedFile)

    @Query("DELETE FROM downloads")
    suspend fun deleteAll()
}
