package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    HomeItemEntity::class,
    FolderEntity::class,
    AppMetaEntity::class,
    SearchHistoryEntity::class
  ],
  version = 1,
  exportSchema = false
)
abstract class AetherDatabase : RoomDatabase() {
  abstract fun homeItemDao(): HomeItemDao
  abstract fun folderDao(): FolderDao
  abstract fun appMetaDao(): AppMetaDao
  abstract fun searchHistoryDao(): SearchHistoryDao

  companion object {
    @Volatile
    private var INSTANCE: AetherDatabase? = null

    fun getInstance(context: Context): AetherDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AetherDatabase::class.java,
          "aether_glass_db"
        ).build().also { INSTANCE = it }
      }
    }
  }
}
