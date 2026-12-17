package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.FavoriteThemeEntity
import com.example.data.local.OfflineRegionEntity
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.location.GeoMath
import com.example.data.location.LocationFix
import com.example.data.location.LocationTracker
import com.example.data.location.OfflineMapRepository
import com.example.data.location.VoiceNavigator
import com.example.data.network.CalculatedRoute
import com.example.data.network.GeocodingRepository
import com.example.data.network.PlaceSearchResult
import com.example.data.network.RoutingRepository
import com.example.data.network.TravelMode
import com.example.theme.catalog.GameThemes
import com.example.theme.model.GameThemeId
import com.example.theme.model.GameThemeSpec
import com.example.theme.model.MapColorOverrides
import com.example.theme.model.NavCharacterId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NavigationSession(
  val destination: PlaceSearchResult,
  val travelMode: TravelMode,
  val routes: List<CalculatedRoute>,
  val selectedRouteIndex: Int = 0,
  val isNavigating: Boolean = false,
  val currentStepIndex: Int = 0,
  val remainingDistanceMeters: Double = 0.0,
  val remainingDurationSeconds: Double = 0.0,
) {
  val activeRoute: CalculatedRoute?
    get() = routes.getOrNull(selectedRouteIndex) ?: routes.firstOrNull()
}

data class MapUiState(
  val hasLocationPermission: Boolean = false,
  val currentLocation: LocationFix? = null,
  val mapCenterLat: Double = 37.7749,
  val mapCenterLon: Double = -122.4194,
  val followUserLocation: Boolean = true,
  val searchQuery: String = "",
  val isSearchExpanded: Boolean = false,
  val isSearching: Boolean = false,
  val searchResults: List<PlaceSearchResult> = emptyList(),
  val searchError: String? = null,
  val isCalculatingRoute: Boolean = false,
  val routeError: String? = null,
  val navigation: NavigationSession? = null,
  val statusBanner: String? = null,
)

class GameverseViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = UserPreferencesRepository(application)
  private val db = AppDatabase.getInstance(application)
  private val dao = db.appDao()
  private val locationTracker = LocationTracker(application)
  private val geocodingRepo = GeocodingRepository()
  private val routingRepo = RoutingRepository()
  private val voiceNavigator = VoiceNavigator(application)
  private val offlineRepo = OfflineMapRepository(application, dao, viewModelScope)

  val settings: StateFlow<UserSettings> = prefsRepo.settingsFlow.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = UserSettings(),
  )

  val savedPlaces: StateFlow<List<SavedPlaceEntity>> = dao.observeSavedPlaces().stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val recentSearches: StateFlow<List<RecentSearchEntity>> = dao.observeRecentSearches().stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  val favoriteThemeIds: StateFlow<Set<GameThemeId>> = dao.observeFavoriteThemes()
    .combine(MutableStateFlow(Unit)) { list, _ ->
      list.mapNotNull { entity -> GameThemeId.entries.find { it.storageKey == entity.themeId } }.toSet()
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptySet(),
    )

  val offlineRegions: StateFlow<List<OfflineRegionEntity>> = dao.observeOfflineRegions().stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = emptyList(),
  )

  private val _mapState = MutableStateFlow(
    MapUiState(hasLocationPermission = locationTracker.hasLocationPermission())
  )
  val mapState: StateFlow<MapUiState> = _mapState.asStateFlow()

  private var locationJob: Job? = null
  private var searchJob: Job? = null
  private var lastSpokenStepIndex = -1

  init {
    if (locationTracker.hasLocationPermission()) {
      startLocationUpdates()
    }
  }

  fun onLocationPermissionResult(granted: Boolean) {
    _mapState.update { it.copy(hasLocationPermission = granted) }
    if (granted) {
      startLocationUpdates()
    }
  }

  private fun startLocationUpdates() {
    locationJob?.cancel()
    locationJob = viewModelScope.launch {
      locationTracker.observeLocationUpdates().collect { fix ->
        _mapState.update { state ->
          val updatedNav = updateActiveNavigationProgress(state.navigation, fix)
          state.copy(
            currentLocation = fix,
            mapCenterLat = if (state.followUserLocation) fix.latitude else state.mapCenterLat,
            mapCenterLon = if (state.followUserLocation) fix.longitude else state.mapCenterLon,
            navigation = updatedNav,
          )
        }
      }
    }
  }

  private fun updateActiveNavigationProgress(
    session: NavigationSession?,
    fix: LocationFix,
  ): NavigationSession? {
    if (session == null || !session.isNavigating) return session
    val route = session.activeRoute ?: return session
    val steps = route.steps
    if (steps.isEmpty()) return session

    val distToDest = GeoMath.distanceMeters(
      fix.latitude,
      fix.longitude,
      session.destination.latitude,
      session.destination.longitude,
    )

    var stepIdx = session.currentStepIndex.coerceIn(0, steps.lastIndex)
    if (stepIdx < steps.lastIndex) {
      val nextStep = steps[stepIdx + 1]
      val distToNext = GeoMath.distanceMeters(
        fix.latitude,
        fix.longitude,
        nextStep.location.latitude,
        nextStep.location.longitude,
      )
      if (distToNext < 35.0) {
        stepIdx += 1
        if (stepIdx != lastSpokenStepIndex) {
          lastSpokenStepIndex = stepIdx
          if (settings.value.voiceGuidanceEnabled) {
            voiceNavigator.speak(steps[stepIdx].instruction)
          }
        }
      }
    }

    val ratio = if (route.distanceMeters > 0) (distToDest / route.distanceMeters).coerceIn(0.0, 1.0) else 0.0
    val remainingDur = route.durationSeconds * ratio

    if (distToDest < 25.0 && lastSpokenStepIndex != Int.MAX_VALUE) {
      lastSpokenStepIndex = Int.MAX_VALUE
      if (settings.value.voiceGuidanceEnabled) {
        voiceNavigator.speak("You have arrived at ${session.destination.name}")
      }
    }

    return session.copy(
      currentStepIndex = stepIdx,
      remainingDistanceMeters = distToDest,
      remainingDurationSeconds = remainingDur,
    )
  }

  fun onSearchQueryChanged(query: String) {
    _mapState.update { it.copy(searchQuery = query, searchError = null) }
    searchJob?.cancel()
    if (query.isBlank()) {
      _mapState.update { it.copy(searchResults = emptyList(), isSearching = false) }
      return
    }
    searchJob = viewModelScope.launch {
      delay(350)
      executeSearch(query)
    }
  }

  fun submitSearch(query: String = _mapState.value.searchQuery) {
    searchJob?.cancel()
    if (query.isBlank()) return
    viewModelScope.launch { executeSearch(query) }
  }

  private suspend fun executeSearch(query: String) {
    _mapState.update { it.copy(isSearching = true, searchError = null) }
    val state = _mapState.value
    val biasLat = state.currentLocation?.latitude ?: state.mapCenterLat
    val biasLon = state.currentLocation?.longitude ?: state.mapCenterLon
    val result = geocodingRepo.search(query, biasLat, biasLon)
    result.fold(
      onSuccess = { places ->
        _mapState.update {
          it.copy(
            isSearching = false,
            searchResults = places,
            searchError = if (places.isEmpty()) "No matching locations found." else null,
          )
        }
      },
      onFailure = { err ->
        _mapState.update {
          it.copy(
            isSearching = false,
            searchError = err.message ?: "Unable to search right now. Check connection.",
          )
        }
      },
    )
  }

  fun setSearchExpanded(expanded: Boolean) {
    _mapState.update { it.copy(isSearchExpanded = expanded) }
  }

  fun selectDestination(place: PlaceSearchResult, mode: TravelMode = TravelMode.DRIVING) {
    viewModelScope.launch {
      dao.upsertRecentSearch(
        RecentSearchEntity(
          queryKey = "${place.latitude}_${place.longitude}",
          name = place.name,
          subtitle = place.subtitle,
          latitude = place.latitude,
          longitude = place.longitude,
        )
      )
    }
    _mapState.update {
      it.copy(
        isSearchExpanded = false,
        searchQuery = place.name,
        followUserLocation = false,
        mapCenterLat = place.latitude,
        mapCenterLon = place.longitude,
        routeError = null,
      )
    }
    calculateRoutesTo(place, mode)
  }

  fun onMapLongPressed(lat: Double, lon: Double) {
    viewModelScope.launch {
      _mapState.update { it.copy(statusBanner = "Pinpointing location…") }
      val res = geocodingRepo.reverseGeocode(lat, lon)
      val place = res.getOrElse {
        PlaceSearchResult(
          id = "pin_${lat}_${lon}",
          name = "Dropped Pin",
          subtitle = "${"%.5f".format(lat)}, ${"%.5f".format(lon)}",
          latitude = lat,
          longitude = lon,
          category = "pin",
        )
      }
      _mapState.update { it.copy(statusBanner = null) }
      selectDestination(place, _mapState.value.navigation?.travelMode ?: TravelMode.DRIVING)
    }
  }

  fun changeTravelMode(mode: TravelMode) {
    val dest = _mapState.value.navigation?.destination ?: return
    calculateRoutesTo(dest, mode)
  }

  private fun calculateRoutesTo(destination: PlaceSearchResult, mode: TravelMode) {
    val origin = _mapState.value.currentLocation
    if (origin == null) {
      // No GPS fix yet: show destination pin on map and prompt user for GPS or origin
      _mapState.update {
        it.copy(
          isCalculatingRoute = false,
          navigation = NavigationSession(
            destination = destination,
            travelMode = mode,
            routes = emptyList(),
            isNavigating = false,
          ),
          routeError = if (it.hasLocationPermission) {
            "Waiting for live GPS signal to compute route…"
          } else {
            "Enable GPS location permission to calculate turn-by-turn routes from your position."
          },
        )
      }
      return
    }

    viewModelScope.launch {
      _mapState.update { it.copy(isCalculatingRoute = true, routeError = null) }
      val result = routingRepo.getRoutes(
        originLat = origin.latitude,
        originLon = origin.longitude,
        destLat = destination.latitude,
        destLon = destination.longitude,
        mode = mode,
      )
      result.fold(
        onSuccess = { routes ->
          val primary = routes.first()
          _mapState.update {
            it.copy(
              isCalculatingRoute = false,
              routeError = null,
              navigation = NavigationSession(
                destination = destination,
                travelMode = mode,
                routes = routes,
                selectedRouteIndex = 0,
                isNavigating = false,
                currentStepIndex = 0,
                remainingDistanceMeters = primary.distanceMeters,
                remainingDurationSeconds = primary.durationSeconds,
              ),
            )
          }
        },
        onFailure = { err ->
          _mapState.update {
            it.copy(
              isCalculatingRoute = false,
              routeError = err.message ?: "Route calculation failed.",
              navigation = NavigationSession(
                destination = destination,
                travelMode = mode,
                routes = emptyList(),
                isNavigating = false,
              ),
            )
          }
        },
      )
    }
  }

  fun selectRouteAlternative(index: Int) {
    _mapState.update { state ->
      val nav = state.navigation ?: return@update state
      val chosen = nav.routes.getOrNull(index) ?: return@update state
      state.copy(
        navigation = nav.copy(
          selectedRouteIndex = index,
          currentStepIndex = 0,
          remainingDistanceMeters = chosen.distanceMeters,
          remainingDurationSeconds = chosen.durationSeconds,
        )
      )
    }
  }

  fun startNavigation() {
    val nav = _mapState.value.navigation ?: return
    val route = nav.activeRoute ?: return
    lastSpokenStepIndex = 0
    _mapState.update {
      it.copy(
        followUserLocation = true,
        navigation = nav.copy(isNavigating = true, currentStepIndex = 0),
      )
    }
    val firstInstruction = route.steps.firstOrNull()?.instruction
      ?: "Starting navigation to ${nav.destination.name}"
    if (settings.value.voiceGuidanceEnabled) {
      voiceNavigator.speak(firstInstruction)
    }
  }

  fun advanceTurnStep() {
    val nav = _mapState.value.navigation ?: return
    val steps = nav.activeRoute?.steps ?: return
    if (steps.isEmpty()) return
    val nextIdx = (nav.currentStepIndex + 1).coerceAtMost(steps.lastIndex)
    _mapState.update {
      it.copy(navigation = nav.copy(currentStepIndex = nextIdx))
    }
    if (settings.value.voiceGuidanceEnabled) {
      voiceNavigator.speak(steps[nextIdx].instruction)
    }
  }

  fun clearNavigation() {
    voiceNavigator.stop()
    lastSpokenStepIndex = -1
    _mapState.update {
      it.copy(
        navigation = null,
        routeError = null,
        searchQuery = "",
        followUserLocation = true,
      )
    }
  }

  fun onUserPannedMap() {
    _mapState.update { it.copy(followUserLocation = false) }
  }

  fun recenterOnUser() {
    val loc = _mapState.value.currentLocation
    _mapState.update {
      it.copy(
        followUserLocation = true,
        mapCenterLat = loc?.latitude ?: it.mapCenterLat,
        mapCenterLon = loc?.longitude ?: it.mapCenterLon,
      )
    }
  }

  fun updateMapCenter(lat: Double, lon: Double) {
    _mapState.update { it.copy(mapCenterLat = lat, mapCenterLon = lon) }
  }

  // Theme & Customization
  fun selectTheme(themeId: GameThemeId) {
    viewModelScope.launch {
      prefsRepo.setActiveTheme(themeId)
      if (settings.value.autoMatchCharacter) {
        val spec = GameThemes.byId(themeId)
        prefsRepo.setCharacter(spec.defaultCharacter, autoMatch = true)
      }
    }
  }

  fun toggleFavoriteTheme(themeId: GameThemeId) {
    viewModelScope.launch {
      if (favoriteThemeIds.value.contains(themeId)) {
        dao.removeFavoriteTheme(themeId.storageKey)
      } else {
        dao.addFavoriteTheme(FavoriteThemeEntity(themeId = themeId.storageKey))
      }
    }
  }

  fun selectCharacter(characterId: NavCharacterId, autoMatch: Boolean = false) {
    viewModelScope.launch {
      prefsRepo.setCharacter(characterId, autoMatch)
    }
  }

  fun toggleNightMode() {
    viewModelScope.launch {
      prefsRepo.setNightMode(!settings.value.isNightMode)
    }
  }

  fun toggleVoiceGuidance() {
    val next = !settings.value.voiceGuidanceEnabled
    if (!next) voiceNavigator.stop()
    viewModelScope.launch { prefsRepo.setVoiceGuidanceEnabled(next) }
  }

  fun toggleSpeedOverlay() {
    viewModelScope.launch { prefsRepo.setShowSpeedOverlay(!settings.value.showSpeedOverlay) }
  }

  fun updateColorOverrides(overrides: MapColorOverrides) {
    viewModelScope.launch { prefsRepo.setColorOverrides(overrides) }
  }

  // Saved Destinations & Recents
  fun saveDestination(place: PlaceSearchResult) {
    viewModelScope.launch {
      dao.insertSavedPlace(
        SavedPlaceEntity(
          name = place.name,
          address = place.subtitle,
          latitude = place.latitude,
          longitude = place.longitude,
          category = place.category,
        )
      )
      showTransientBanner("Saved ${place.name} to favourites")
    }
  }

  fun deleteSavedPlace(id: Long) {
    viewModelScope.launch { dao.deleteSavedPlace(id) }
  }

  fun clearRecentSearches() {
    viewModelScope.launch { dao.clearRecentSearches() }
  }

  // Offline Maps
  fun downloadCurrentRegion(regionName: String) {
    val cleanName = regionName.trim().ifBlank { "Sector ${System.currentTimeMillis() % 1000}" }
    val state = _mapState.value
    val lat = state.currentLocation?.latitude ?: state.mapCenterLat
    val lon = state.currentLocation?.longitude ?: state.mapCenterLon
    offlineRepo.downloadRegion(
      name = cleanName,
      centerLat = lat,
      centerLon = lon,
      onErrorMessage = { msg -> showTransientBanner("Offline download error: $msg") },
    )
    showTransientBanner("Downloading $cleanName for offline navigation…")
  }

  fun deleteOfflineRegion(entity: OfflineRegionEntity) {
    offlineRepo.deleteRegion(entity)
  }

  fun activeThemeSpec(): GameThemeSpec = GameThemes.byId(settings.value.activeThemeId)

  fun effectiveCharacterId(): NavCharacterId {
    val s = settings.value
    return if (s.autoMatchCharacter) GameThemes.byId(s.activeThemeId).defaultCharacter else s.selectedCharacterId
  }

  private fun showTransientBanner(msg: String) {
    viewModelScope.launch {
      _mapState.update { it.copy(statusBanner = msg) }
      delay(2600)
      _mapState.update { if (it.statusBanner == msg) it.copy(statusBanner = null) else it }
    }
  }

  override fun onCleared() {
    super.onCleared()
    voiceNavigator.shutdown()
  }
}
