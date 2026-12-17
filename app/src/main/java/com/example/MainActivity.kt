package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.theme.catalog.GameThemes
import com.example.ui.GameverseViewModel
import com.example.ui.map.MapNavigationScreen
import com.example.ui.saved.OfflineMapsScreen
import com.example.ui.saved.SavedPlacesScreen
import com.example.ui.settings.SettingsCustomizeScreen
import com.example.ui.theme.GameverseTheme
import com.example.ui.theme.LocalGameUiPalette
import com.example.ui.themes.ThemeLibraryScreen

sealed class AppRoute(val route: String, val labelRes: Int, val icon: ImageVector) {
  data object Map : AppRoute("map", R.string.nav_map, Icons.Default.Map)
  data object Themes : AppRoute("themes", R.string.nav_themes, Icons.Default.Palette)
  data object Saved : AppRoute("saved", R.string.nav_saved, Icons.Default.Bookmark)
  data object Offline : AppRoute("offline", R.string.nav_offline, Icons.Default.CloudDownload)
  data object Settings : AppRoute("settings", R.string.nav_settings, Icons.Default.Settings)

  companion object {
    val items = listOf(Map, Themes, Saved, Offline, Settings)
  }
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      GameverseMapsApp()
    }
  }
}

@Composable
fun GameverseMapsApp(
  viewModel: GameverseViewModel = viewModel(),
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val mapState by viewModel.mapState.collectAsStateWithLifecycle()
  val savedPlaces by viewModel.savedPlaces.collectAsStateWithLifecycle()
  val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
  val favoriteThemes by viewModel.favoriteThemeIds.collectAsStateWithLifecycle()
  val offlineRegions by viewModel.offlineRegions.collectAsStateWithLifecycle()

  val activeTheme = GameThemes.byId(settings.activeThemeId)
  val effectiveCharacter = if (settings.autoMatchCharacter) {
    activeTheme.defaultCharacter
  } else {
    settings.selectedCharacterId
  }

  GameverseTheme(
    themeSpec = activeTheme,
    isNightMode = settings.isNightMode,
    colorOverrides = settings.colorOverrides,
  ) {
    val palette = LocalGameUiPalette.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateToTab(route: String) {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
          saveState = true
        }
        launchSingleTop = true
        restoreState = true
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavigationRail = maxWidth >= 680.dp

      Scaffold(
        containerColor = palette.background,
        bottomBar = {
          if (!useNavigationRail) {
            NavigationBar(
              containerColor = palette.surface.copy(alpha = 0.96f),
              modifier = Modifier.navigationBarsPadding(),
            ) {
              AppRoute.items.forEach { dest ->
                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                val label = stringResource(dest.labelRes)
                NavigationBarItem(
                  selected = selected,
                  onClick = { navigateToTab(dest.route) },
                  icon = { Icon(dest.icon, contentDescription = label) },
                  label = { Text(label) },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = palette.onPrimary,
                    selectedTextColor = palette.primary,
                    indicatorColor = palette.primary,
                    unselectedIconColor = palette.onSurfaceVariant,
                    unselectedTextColor = palette.onSurfaceVariant,
                  ),
                  modifier = Modifier.testTag("nav_tab_${dest.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
          if (useNavigationRail) {
            NavigationRail(
              containerColor = palette.surface,
            ) {
              AppRoute.items.forEach { dest ->
                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                val label = stringResource(dest.labelRes)
                NavigationRailItem(
                  selected = selected,
                  onClick = { navigateToTab(dest.route) },
                  icon = { Icon(dest.icon, contentDescription = label) },
                  label = { Text(label) },
                  colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = palette.onPrimary,
                    selectedTextColor = palette.primary,
                    indicatorColor = palette.primary,
                    unselectedIconColor = palette.onSurfaceVariant,
                    unselectedTextColor = palette.onSurfaceVariant,
                  ),
                  modifier = Modifier.testTag("nav_rail_${dest.route}"),
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            NavHost(
              navController = navController,
              startDestination = AppRoute.Map.route,
            ) {
              composable(AppRoute.Map.route) {
                MapNavigationScreen(
                  viewModel = viewModel,
                  mapState = mapState,
                  settings = settings,
                  savedPlaces = savedPlaces,
                  recentSearches = recentSearches,
                  theme = activeTheme,
                  characterId = effectiveCharacter,
                  onOpenSettings = { navigateToTab(AppRoute.Settings.route) },
                  onOpenThemes = { navigateToTab(AppRoute.Themes.route) },
                )
              }
              composable(AppRoute.Themes.route) {
                ThemeLibraryScreen(
                  activeThemeId = settings.activeThemeId,
                  favoriteThemeIds = favoriteThemes,
                  isNightMode = settings.isNightMode,
                  onSelectTheme = { themeId ->
                    viewModel.selectTheme(themeId)
                    navigateToTab(AppRoute.Map.route)
                  },
                  onToggleFavorite = viewModel::toggleFavoriteTheme,
                )
              }
              composable(AppRoute.Saved.route) {
                SavedPlacesScreen(
                  savedPlaces = savedPlaces,
                  recentSearches = recentSearches,
                  theme = activeTheme,
                  onNavigateToPlace = { place ->
                    viewModel.selectDestination(place)
                    navigateToTab(AppRoute.Map.route)
                  },
                  onDeleteSavedPlace = viewModel::deleteSavedPlace,
                  onClearRecents = viewModel::clearRecentSearches,
                )
              }
              composable(AppRoute.Offline.route) {
                OfflineMapsScreen(
                  centerLat = mapState.currentLocation?.latitude ?: mapState.mapCenterLat,
                  centerLon = mapState.currentLocation?.longitude ?: mapState.mapCenterLon,
                  offlineRegions = offlineRegions,
                  theme = activeTheme,
                  onDownloadRegion = viewModel::downloadCurrentRegion,
                  onDeleteRegion = viewModel::deleteOfflineRegion,
                )
              }
              composable(AppRoute.Settings.route) {
                SettingsCustomizeScreen(
                  settings = settings,
                  theme = activeTheme,
                  effectiveCharacter = effectiveCharacter,
                  locationFix = mapState.currentLocation,
                  onSelectCharacter = viewModel::selectCharacter,
                  onToggleNightMode = viewModel::toggleNightMode,
                  onToggleVoice = viewModel::toggleVoiceGuidance,
                  onToggleSpeedOverlay = viewModel::toggleSpeedOverlay,
                  onUpdateColorOverrides = viewModel::updateColorOverrides,
                )
              }
            }
          }
        }
      }
    }
  }
}
