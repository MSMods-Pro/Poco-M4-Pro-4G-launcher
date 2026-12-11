package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HomeItemDao {
  @Query("SELECT * FROM home_items ORDER BY isDock DESC, pageIndex ASC, cellY ASC, cellX ASC, dockOrder ASC")
  fun observeAllHomeItems(): Flow<List<HomeItemEntity>>

  @Query("SELECT * FROM home_items")
  suspend fun getAllHomeItemsOnce(): List<HomeItemEntity>

  @Query("SELECT COUNT(*) FROM home_items")
  suspend fun countHomeItems(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: HomeItemEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItems(items: List<HomeItemEntity>)

  @Update
  suspend fun updateItem(item: HomeItemEntity)

  @Query("DELETE FROM home_items WHERE id = :id")
  suspend fun deleteItemById(id: Long)

  @Query("DELETE FROM home_items WHERE packageName = :packageName")
  suspend fun deleteItemsForPackage(packageName: String)

  @Query("DELETE FROM home_items")
  suspend fun clearAll()
}

@Dao
interface FolderDao {
  @Query("SELECT * FROM folders ORDER BY id ASC")
  fun observeFolders(): Flow<List<FolderEntity>>

  @Query("SELECT * FROM folders")
  suspend fun getAllFoldersOnce(): List<FolderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFolder(folder: FolderEntity): Long

  @Update
  suspend fun updateFolder(folder: FolderEntity)

  @Query("DELETE FROM folders WHERE id = :id")
  suspend fun deleteFolderById(id: Long)

  @Query("DELETE FROM folders")
  suspend fun clearAll()
}

@Dao
interface AppMetaDao {
  @Query("SELECT * FROM app_meta")
  fun observeAllAppMeta(): Flow<List<AppMetaEntity>>

  @Query("SELECT * FROM app_meta")
  suspend fun getAllAppMetaOnce(): List<AppMetaEntity>

  @Query("SELECT * FROM app_meta WHERE packageName = :packageName LIMIT 1")
  suspend fun getByPackage(packageName: String): AppMetaEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(meta: AppMetaEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<AppMetaEntity>)

  @Query("DELETE FROM app_meta")
  suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
  @Query("SELECT * FROM search_history ORDER BY timestampMs DESC LIMIT 12")
  fun observeRecentQueries(): Flow<List<SearchHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertQuery(entry: SearchHistoryEntity)

  @Query("DELETE FROM search_history WHERE query = :query")
  suspend fun deleteQuery(query: String)

  @Query("DELETE FROM search_history")
  suspend fun clearHistory()
}
