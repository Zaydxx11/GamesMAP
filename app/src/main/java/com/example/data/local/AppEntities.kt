package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val address: String,
  val latitude: Double,
  val longitude: Double,
  val category: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "recent_searches")
data class RecentSearchEntity(
  @PrimaryKey val queryKey: String,
  val name: String,
  val subtitle: String,
  val latitude: Double,
  val longitude: Double,
  val searchedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorite_themes")
data class FavoriteThemeEntity(
  @PrimaryKey val themeId: String,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "offline_regions")
data class OfflineRegionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val regionIdOnMapLibre: Long = -1L,
  val name: String,
  val minLat: Double,
  val minLon: Double,
  val maxLat: Double,
  val maxLon: Double,
  val minZoom: Double,
  val maxZoom: Double,
  val progressPercent: Int = 0,
  val status: String = "DOWNLOADING",
  val createdAt: Long = System.currentTimeMillis(),
)
