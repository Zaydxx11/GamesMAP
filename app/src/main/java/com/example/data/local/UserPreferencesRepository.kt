package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.theme.model.GameThemeId
import com.example.theme.model.MapColorOverrides
import com.example.theme.model.NavCharacterId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gameverse_prefs")

data class UserSettings(
  val activeThemeId: GameThemeId = GameThemeId.CYBERPUNK,
  val autoMatchCharacter: Boolean = true,
  val selectedCharacterId: NavCharacterId = NavCharacterId.CYBER_RUNNER,
  val isNightMode: Boolean = true,
  val voiceGuidanceEnabled: Boolean = true,
  val showSpeedOverlay: Boolean = true,
  val colorOverrides: MapColorOverrides = MapColorOverrides(),
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val ACTIVE_THEME = stringPreferencesKey("active_theme")
    val AUTO_MATCH_CHAR = booleanPreferencesKey("auto_match_character")
    val SELECTED_CHAR = stringPreferencesKey("selected_character")
    val NIGHT_MODE = booleanPreferencesKey("is_night_mode")
    val VOICE_ENABLED = booleanPreferencesKey("voice_guidance_enabled")
    val SPEED_OVERLAY = booleanPreferencesKey("show_speed_overlay")
    val CUSTOM_ROAD_HEX = stringPreferencesKey("custom_road_hex")
    val CUSTOM_TERRAIN_HEX = stringPreferencesKey("custom_terrain_hex")
    val CUSTOM_BUILDING_HEX = stringPreferencesKey("custom_building_hex")
    val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
  }

  val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
    val themeId = GameThemeId.entries.find { it.storageKey == prefs[Keys.ACTIVE_THEME] }
      ?: GameThemeId.CYBERPUNK
    val charId = NavCharacterId.entries.find { it.storageKey == prefs[Keys.SELECTED_CHAR] }
      ?: NavCharacterId.CYBER_RUNNER
    UserSettings(
      activeThemeId = themeId,
      autoMatchCharacter = prefs[Keys.AUTO_MATCH_CHAR] ?: true,
      selectedCharacterId = charId,
      isNightMode = prefs[Keys.NIGHT_MODE] ?: true,
      voiceGuidanceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
      showSpeedOverlay = prefs[Keys.SPEED_OVERLAY] ?: true,
      colorOverrides = MapColorOverrides(
        roadHex = prefs[Keys.CUSTOM_ROAD_HEX],
        terrainHex = prefs[Keys.CUSTOM_TERRAIN_HEX],
        buildingHex = prefs[Keys.CUSTOM_BUILDING_HEX],
        accentHex = prefs[Keys.CUSTOM_ACCENT_HEX],
      ),
    )
  }

  suspend fun setActiveTheme(themeId: GameThemeId) {
    context.dataStore.edit { it[Keys.ACTIVE_THEME] = themeId.storageKey }
  }

  suspend fun setCharacter(characterId: NavCharacterId, autoMatch: Boolean) {
    context.dataStore.edit {
      it[Keys.SELECTED_CHAR] = characterId.storageKey
      it[Keys.AUTO_MATCH_CHAR] = autoMatch
    }
  }

  suspend fun setNightMode(isNight: Boolean) {
    context.dataStore.edit { it[Keys.NIGHT_MODE] = isNight }
  }

  suspend fun setVoiceGuidanceEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.VOICE_ENABLED] = enabled }
  }

  suspend fun setShowSpeedOverlay(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SPEED_OVERLAY] = enabled }
  }

  suspend fun setColorOverrides(overrides: MapColorOverrides) {
    context.dataStore.edit { prefs ->
      if (overrides.roadHex != null) prefs[Keys.CUSTOM_ROAD_HEX] = overrides.roadHex else prefs.remove(Keys.CUSTOM_ROAD_HEX)
      if (overrides.terrainHex != null) prefs[Keys.CUSTOM_TERRAIN_HEX] = overrides.terrainHex else prefs.remove(Keys.CUSTOM_TERRAIN_HEX)
      if (overrides.buildingHex != null) prefs[Keys.CUSTOM_BUILDING_HEX] = overrides.buildingHex else prefs.remove(Keys.CUSTOM_BUILDING_HEX)
      if (overrides.accentHex != null) prefs[Keys.CUSTOM_ACCENT_HEX] = overrides.accentHex else prefs.remove(Keys.CUSTOM_ACCENT_HEX)
    }
  }
}
