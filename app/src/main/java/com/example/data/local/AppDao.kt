package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
  @Query("SELECT * FROM saved_places ORDER BY createdAt DESC")
  fun observeSavedPlaces(): Flow<List<SavedPlaceEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSavedPlace(place: SavedPlaceEntity)

  @Query("DELETE FROM saved_places WHERE id = :id")
  suspend fun deleteSavedPlace(id: Long)

  @Query("SELECT * FROM recent_searches ORDER BY searchedAt DESC LIMIT 12")
  fun observeRecentSearches(): Flow<List<RecentSearchEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecentSearch(item: RecentSearchEntity)

  @Query("DELETE FROM recent_searches")
  suspend fun clearRecentSearches()

  @Query("SELECT * FROM favorite_themes ORDER BY addedAt DESC")
  fun observeFavoriteThemes(): Flow<List<FavoriteThemeEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun addFavoriteTheme(entity: FavoriteThemeEntity)

  @Query("DELETE FROM favorite_themes WHERE themeId = :themeId")
  suspend fun removeFavoriteTheme(themeId: String)

  @Query("SELECT * FROM offline_regions ORDER BY createdAt DESC")
  fun observeOfflineRegions(): Flow<List<OfflineRegionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOfflineRegion(region: OfflineRegionEntity): Long

  @Query("UPDATE offline_regions SET regionIdOnMapLibre = :mapLibreId, progressPercent = :progress, status = :status WHERE id = :id")
  suspend fun updateOfflineRegionProgress(id: Long, mapLibreId: Long, progress: Int, status: String)

  @Query("DELETE FROM offline_regions WHERE id = :id")
  suspend fun deleteOfflineRegion(id: Long)
}
