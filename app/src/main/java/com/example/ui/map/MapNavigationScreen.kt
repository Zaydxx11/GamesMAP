package com.example.ui.map

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Traffic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.UserSettings
import com.example.theme.artwork.NavCharacterBadge
import com.example.theme.artwork.ThemeLoadingAnimation
import com.example.theme.catalog.GameThemes
import com.example.theme.model.GameThemeId
import com.example.theme.model.GameThemeSpec
import com.example.theme.model.NavCharacterId
import com.example.ui.GameverseViewModel
import com.example.ui.MapUiState
import com.example.ui.theme.LocalGameUiPalette

@Composable
fun MapNavigationScreen(
  viewModel: GameverseViewModel,
  mapState: MapUiState,
  settings: UserSettings,
  savedPlaces: List<SavedPlaceEntity>,
  recentSearches: List<RecentSearchEntity>,
  theme: GameThemeSpec,
  characterId: NavCharacterId,
  onOpenSettings: () -> Unit,
  onOpenThemes: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGameUiPalette.current
  val focusManager = LocalFocusManager.current
  val mapController = remember { MapController() }
  var isStyleLoading by remember { mutableStateOf(false) }
  var showQuickThemeStrip by remember { mutableStateOf(false) }
  var voiceNotice by remember { mutableStateOf<String?>(null) }

  val locationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { result ->
    val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    viewModel.onLocationPermissionResult(granted)
  }

  val voiceLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult(),
  ) { res ->
    if (res.resultCode == Activity.RESULT_OK) {
      val spoken = res.data
        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        ?.firstOrNull()
      if (!spoken.isNullOrBlank()) {
        viewModel.setSearchExpanded(true)
        viewModel.onSearchQueryChanged(spoken)
        viewModel.submitSearch(spoken)
      }
    }
  }

  val audioPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak destination")
      }
      runCatching { voiceLauncher.launch(intent) }.onFailure {
        voiceNotice = "Speech recognition service unavailable on this device."
      }
    } else {
      voiceNotice = "Microphone permission is required for voice search."
    }
  }

  BackHandler(enabled = mapState.isSearchExpanded || showQuickThemeStrip) {
    if (mapState.isSearchExpanded) viewModel.setSearchExpanded(false)
    if (showQuickThemeStrip) showQuickThemeStrip = false
  }

  val nav = mapState.navigation
  val isDestinationSaved = nav != null && savedPlaces.any {
    kotlin.math.abs(it.latitude - nav.destination.latitude) < 0.0005 &&
      kotlin.math.abs(it.longitude - nav.destination.longitude) < 0.0005
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 640.dp

    // 1. Live Interactive MapLibre Map
    GameverseMapView(
      theme = theme,
      isNightMode = settings.isNightMode,
      colorOverrides = settings.colorOverrides,
      characterId = characterId,
      currentLocation = mapState.currentLocation,
      destination = nav?.destination,
      routes = nav?.routes ?: emptyList(),
      selectedRouteIndex = nav?.selectedRouteIndex ?: 0,
      isNavigating = nav?.isNavigating == true,
      followUserLocation = mapState.followUserLocation,
      showSpeedOverlay = settings.showSpeedOverlay,
      mapController = mapController,
      onUserPan = viewModel::onUserPannedMap,
      onCameraIdleCenter = viewModel::updateMapCenter,
      onMapLongClick = viewModel::onMapLongPressed,
      onStyleLoadingChange = { isStyleLoading = it },
      modifier = Modifier.fillMaxSize(),
    )

    // 2. Top Search / Active Navigation HUD
    Column(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .windowInsetsPadding(WindowInsets.statusBars)
        .padding(horizontal = 12.dp, vertical = 8.dp)
        .widthIn(max = if (isWide) 540.dp else 600.dp)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (nav != null && nav.isNavigating) {
        TurnByTurnTopBanner(
          session = nav,
          voiceEnabled = settings.voiceGuidanceEnabled,
          theme = theme,
          onToggleVoice = viewModel::toggleVoiceGuidance,
          onNextStep = viewModel::advanceTurnStep,
          onStop = viewModel::clearNavigation,
        )
      } else {
        // Search Bar
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          color = palette.surface.copy(alpha = 0.95f),
          border = BorderStroke(theme.borderWidth, palette.outline.copy(alpha = 0.75f)),
          tonalElevation = 8.dp,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NavCharacterBadge(
              characterId = characterId,
              primaryColor = palette.primary,
              secondaryColor = palette.secondary,
              badgeSize = 32.dp,
              modifier = Modifier.padding(start = 4.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
              modifier = Modifier
                .weight(1f)
                .clickable { viewModel.setSearchExpanded(true) }
                .padding(vertical = 10.dp),
            ) {
              if (mapState.searchQuery.isEmpty()) {
                Text(
                  text = stringResource(R.string.search_hint),
                  style = MaterialTheme.typography.bodyLarge,
                  color = palette.onSurfaceVariant,
                )
              }
              BasicTextField(
                value = mapState.searchQuery,
                onValueChange = {
                  viewModel.setSearchExpanded(true)
                  viewModel.onSearchQueryChanged(it)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.onSurface),
                cursorBrush = SolidColor(palette.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                  onSearch = {
                    focusManager.clearFocus()
                    viewModel.submitSearch()
                  }
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("destination_search_input"),
              )
            }
            if (mapState.searchQuery.isNotEmpty()) {
              IconButton(onClick = {
                viewModel.onSearchQueryChanged("")
                viewModel.setSearchExpanded(true)
              }) {
                Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = palette.onSurfaceVariant)
              }
            } else {
              IconButton(onClick = {
                viewModel.setSearchExpanded(!mapState.isSearchExpanded)
              }) {
                Icon(Icons.Default.Search, contentDescription = "Search", tint = palette.primary)
              }
            }
            IconButton(
              onClick = {
                voiceNotice = null
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              },
              modifier = Modifier.testTag("voice_search_button"),
            ) {
              Icon(
                Icons.Default.Mic,
                contentDescription = stringResource(R.string.voice_search_cd),
                tint = palette.secondary,
              )
            }
            IconButton(
              onClick = onOpenSettings,
              modifier = Modifier.testTag("top_settings_button"),
            ) {
              Icon(
                Icons.Default.Settings,
                contentDescription = stringResource(R.string.settings_cd),
                tint = palette.onSurface,
              )
            }
          }
        }
      }

      // GPS Permission Banner (only when not granted)
      if (!mapState.hasLocationPermission) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.primaryContainer.copy(alpha = 0.96f),
          border = BorderStroke(1.dp, palette.primary),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.location_permission_title),
                style = MaterialTheme.typography.titleMedium,
                color = palette.onPrimaryContainer,
              )
              Text(
                text = stringResource(R.string.location_permission_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onPrimaryContainer.copy(alpha = 0.85f),
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = {
                locationLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                  )
                )
              },
              colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary,
              ),
              modifier = Modifier.testTag("grant_location_button"),
            ) {
              Text(stringResource(R.string.grant_location))
            }
          }
        }
      }

      // Active Theme Badge + Quick Theme Switcher Strip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          onClick = { showQuickThemeStrip = !showQuickThemeStrip },
          shape = MaterialTheme.shapes.small,
          color = palette.surface.copy(alpha = 0.9f),
          border = BorderStroke(1.dp, palette.primary),
          modifier = Modifier.testTag("quick_theme_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.Palette, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = theme.id.displayName,
              style = MaterialTheme.typography.labelLarge,
              color = palette.onSurface,
            )
          }
        }

        Surface(
          onClick = viewModel::toggleNightMode,
          shape = MaterialTheme.shapes.small,
          color = palette.surface.copy(alpha = 0.9f),
          border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.5f)),
          modifier = Modifier.testTag("day_night_toggle_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (settings.isNightMode) Icons.Default.DarkMode else Icons.Default.LightMode,
              contentDescription = stringResource(R.string.day_night_cd),
              tint = palette.secondary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (settings.isNightMode) "Night" else "Day",
              style = MaterialTheme.typography.labelMedium,
              color = palette.onSurface,
            )
          }
        }

        if (mapState.statusBanner != null || voiceNotice != null) {
          Surface(
            shape = MaterialTheme.shapes.small,
            color = palette.primaryContainer,
          ) {
            Text(
              text = mapState.statusBanner ?: voiceNotice.orEmpty(),
              style = MaterialTheme.typography.labelMedium,
              color = palette.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }
        }
      }

      AnimatedVisibility(visible = showQuickThemeStrip) {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface.copy(alpha = 0.95f),
          border = BorderStroke(1.dp, palette.outline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            GameThemes.all.forEach { item ->
              FilterChip(
                selected = item.id == theme.id,
                onClick = {
                  viewModel.selectTheme(item.id)
                  showQuickThemeStrip = false
                },
                label = { Text(item.id.displayName, style = MaterialTheme.typography.labelMedium) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = palette.primary,
                  selectedLabelColor = palette.onPrimary,
                ),
              )
            }
            FilterChip(
              selected = false,
              onClick = {
                showQuickThemeStrip = false
                onOpenThemes()
              },
              label = { Text("All Previews →", style = MaterialTheme.typography.labelMedium) },
            )
          }
        }
      }

      // Search Suggestions / Recents Dropdown
      AnimatedVisibility(visible = mapState.isSearchExpanded) {
        SearchDropdownCard(
          state = mapState,
          recentSearches = recentSearches,
          savedPlaces = savedPlaces,
          theme = theme,
          onSelectPlace = { place ->
            focusManager.clearFocus()
            viewModel.selectDestination(place)
          },
        )
      }
    }

    // 3. Theme Loading Animation Overlay
    AnimatedVisibility(
      visible = isStyleLoading,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.Center),
    ) {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, palette.primary),
      ) {
        ThemeLoadingAnimation(
          theme = theme,
          primaryColor = palette.primary,
          secondaryColor = palette.secondary,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )
      }
    }

    // 4. Right-Side Navigation & Map Controls
    Column(
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .padding(end = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      horizontalAlignment = Alignment.End,
    ) {
      SmallFloatingActionButton(
        onClick = { showQuickThemeStrip = !showQuickThemeStrip },
        containerColor = palette.surface,
        contentColor = palette.primary,
        modifier = Modifier.testTag("side_theme_button"),
      ) {
        Icon(Icons.Default.Palette, contentDescription = stringResource(R.string.theme_switcher_cd))
      }

      SmallFloatingActionButton(
        onClick = viewModel::toggleSpeedOverlay,
        containerColor = if (settings.showSpeedOverlay) palette.primary else palette.surface,
        contentColor = if (settings.showSpeedOverlay) palette.onPrimary else palette.onSurface,
        modifier = Modifier.testTag("traffic_toggle_button"),
      ) {
        Icon(Icons.Default.Traffic, contentDescription = stringResource(R.string.traffic_cd))
      }

      SmallFloatingActionButton(
        onClick = mapController::zoomIn,
        containerColor = palette.surface,
        contentColor = palette.onSurface,
        modifier = Modifier.testTag("zoom_in_button"),
      ) {
        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.zoom_in_cd))
      }

      SmallFloatingActionButton(
        onClick = mapController::zoomOut,
        containerColor = palette.surface,
        contentColor = palette.onSurface,
        modifier = Modifier.testTag("zoom_out_button"),
      ) {
        Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.zoom_out_cd))
      }

      SmallFloatingActionButton(
        onClick = mapController::resetNorth,
        containerColor = palette.surface,
        contentColor = palette.secondary,
        modifier = Modifier.testTag("compass_button"),
      ) {
        Icon(Icons.Default.Explore, contentDescription = stringResource(R.string.compass_cd))
      }

      FloatingActionButton(
        onClick = {
          if (mapState.hasLocationPermission) {
            viewModel.recenterOnUser()
            val loc = mapState.currentLocation
            if (loc != null) {
              mapController.animateTo(loc.latitude, loc.longitude, zoom = 16.0)
            }
          } else {
            locationLauncher.launch(
              arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
              )
            )
          }
        },
        containerColor = palette.primary,
        contentColor = palette.onPrimary,
        modifier = Modifier.testTag("recenter_gps_fab"),
      ) {
        Icon(Icons.Default.MyLocation, contentDescription = stringResource(R.string.recenter_cd))
      }
    }

    // 5. Bottom-Right Short Name Brand Badge
    AnimatedVisibility(
      visible = nav == null || isWide,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 12.dp, bottom = 12.dp),
    ) {
      Surface(
        shape = MaterialTheme.shapes.small,
        color = palette.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.65f)),
        tonalElevation = 4.dp,
        modifier = Modifier.testTag("bottom_right_short_name"),
      ) {
        Text(
          text = stringResource(R.string.short_app_name),
          style = MaterialTheme.typography.labelLarge,
          color = palette.primary,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }

    // 6. Bottom Route & ETA Card (when destination selected)
    if (nav != null) {
      RouteDetailsBottomPanel(
        session = nav,
        isCalculating = mapState.isCalculatingRoute,
        routeError = mapState.routeError,
        isDestinationSaved = isDestinationSaved,
        theme = theme,
        onChangeMode = viewModel::changeTravelMode,
        onSelectRouteIndex = viewModel::selectRouteAlternative,
        onSaveDestination = { viewModel.saveDestination(nav.destination) },
        onStartNavigation = viewModel::startNavigation,
        onStopNavigation = viewModel::clearNavigation,
        modifier = Modifier
          .align(if (isWide) Alignment.BottomStart else Alignment.BottomCenter)
          .padding(12.dp)
          .widthIn(max = if (isWide) 440.dp else 600.dp),
      )
    }
  }
}
