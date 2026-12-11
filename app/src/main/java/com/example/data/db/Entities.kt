package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

enum class HomeItemType {
  APP,
  FOLDER,
  BUILT_IN_CLOCK,
  BUILT_IN_WEATHER,
  BUILT_IN_BATTERY,
  NATIVE_WIDGET
}

@JsonClass(generateAdapter = true)
@Entity(tableName = "home_items")
data class HomeItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val itemType: String, // HomeItemType.name
  val pageIndex: Int,
  val cellX: Int,
  val cellY: Int,
  val spanX: Int = 1,
  val spanY: Int = 1,
  val isDock: Boolean = false,
  val dockOrder: Int = 0,
  val packageName: String? = null,
  val activityName: String? = null,
  val customTitle: String? = null,
  val folderId: Long? = null,
  val appWidgetId: Int = -1,
  val widgetProviderComponent: String? = null
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "folders")
data class FolderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val colorHex: Long = 0xFF00E5FF,
  val packageNamesCsv: String = "",
  val isDrawerFolder: Boolean = false
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "app_meta")
data class AppMetaEntity(
  @PrimaryKey val packageName: String,
  val customLabel: String? = null,
  val customCategory: String? = null,
  val isHidden: Boolean = false,
  val isFavorite: Boolean = false,
  val launchCount: Int = 0,
  val lastLaunchedMs: Long = 0L,
  val sortPriority: Int = 0
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
  @PrimaryKey val query: String,
  val timestampMs: Long = System.currentTimeMillis()
)
