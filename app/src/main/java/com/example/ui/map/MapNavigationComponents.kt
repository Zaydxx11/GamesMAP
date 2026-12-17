package com.example.ui.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.network.PlaceSearchResult
import com.example.data.network.TravelMode
import com.example.theme.artwork.ThemeLoadingAnimation
import com.example.theme.model.GameThemeSpec
import com.example.ui.Formatters
import com.example.ui.MapUiState
import com.example.ui.NavigationSession
import com.example.ui.theme.LocalGameUiPalette

@Composable
fun SearchDropdownCard(
  state: MapUiState,
  recentSearches: List<RecentSearchEntity>,
  savedPlaces: List<SavedPlaceEntity>,
  theme: GameThemeSpec,
  onSelectPlace: (PlaceSearchResult) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGameUiPalette.current
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = palette.surface.copy(alpha = 0.97f),
    border = BorderStroke(theme.borderWidth, palette.outline.copy(alpha = 0.6f)),
    tonalElevation = 8.dp,
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      if (state.isSearching) {
        ThemeLoadingAnimation(
          theme = theme,
          primaryColor = palette.primary,
          secondaryColor = palette.secondary,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        )
      } else if (state.searchError != null && state.searchResults.isEmpty()) {
        Text(
          text = state.searchError,
          style = MaterialTheme.typography.bodyMedium,
          color = palette.danger,
          modifier = Modifier.padding(8.dp),
        )
      } else if (state.searchResults.isNotEmpty()) {
        Text(
          text = "SEARCH RESULTS",
          style = MaterialTheme.typography.labelSmall,
          color = palette.primary,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
        LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
          items(state.searchResults, key = { it.id }) { item ->
            PlaceSuggestionRow(
              title = item.name,
              subtitle = item.subtitle,
              isSaved = false,
              onClick = { onSelectPlace(item) },
            )
          }
        }
      } else {
        if (savedPlaces.isNotEmpty()) {
          Text(
            text = "FAVOURITE DESTINATIONS",
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
          )
          savedPlaces.take(3).forEach { saved ->
            PlaceSuggestionRow(
              title = saved.name,
              subtitle = saved.address,
              isSaved = true,
              onClick = {
                onSelectPlace(
                  PlaceSearchResult(
                    id = "saved_${saved.id}",
                    name = saved.name,
                    subtitle = saved.address,
                    latitude = saved.latitude,
                    longitude = saved.longitude,
                    category = saved.category,
                  )
                )
              },
            )
          }
        }
        if (recentSearches.isNotEmpty()) {
          if (savedPlaces.isNotEmpty()) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
          Text(
            text = "RECENT SEARCHES",
            style = MaterialTheme.typography.labelSmall,
            color = palette.primary,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
          )
          recentSearches.take(4).forEach { recent ->
            PlaceSuggestionRow(
              title = recent.name,
              subtitle = recent.subtitle,
              isSaved = false,
              isHistory = true,
              onClick = {
                onSelectPlace(
                  PlaceSearchResult(
                    id = recent.queryKey,
                    name = recent.name,
                    subtitle = recent.subtitle,
                    latitude = recent.latitude,
                    longitude = recent.longitude,
                    category = "recent",
                  )
                )
              },
            )
          }
        }
        if (savedPlaces.isEmpty() && recentSearches.isEmpty()) {
          Text(
            text = "Search any address, landmark, or long-press the map to drop a waypoint.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurfaceVariant,
            modifier = Modifier.padding(8.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PlaceSuggestionRow(
  title: String,
  subtitle: String,
  isSaved: Boolean,
  isHistory: Boolean = false,
  onClick: () -> Unit,
) {
  val palette = LocalGameUiPalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = when {
        isSaved -> Icons.Default.Bookmark
        isHistory -> Icons.Default.History
        else -> Icons.Default.LocationOn
      },
      contentDescription = null,
      tint = if (isSaved) palette.secondary else palette.primary,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = palette.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = palette.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun TurnByTurnTopBanner(
  session: NavigationSession,
  voiceEnabled: Boolean,
  theme: GameThemeSpec,
  onToggleVoice: () -> Unit,
  onNextStep: () -> Unit,
  onStop: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGameUiPalette.current
  val route = session.activeRoute
  val currentStep = route?.steps?.getOrNull(session.currentStepIndex)

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = palette.primaryContainer.copy(alpha = 0.96f),
    border = BorderStroke(theme.borderWidth, palette.primary),
    tonalElevation = 8.dp,
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          shape = MaterialTheme.shapes.small,
          color = palette.primary,
          modifier = Modifier.size(44.dp),
        ) {
          Icon(
            imageVector = Icons.Default.TurnRight,
            contentDescription = "Turn maneuver",
            tint = palette.onPrimary,
            modifier = Modifier.padding(10.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = currentStep?.let { Formatters.formatDistance(it.distanceMeters) }
              ?: Formatters.formatDistance(session.remainingDistanceMeters),
            style = MaterialTheme.typography.titleLarge,
            color = palette.primary,
          )
          Text(
            text = currentStep?.instruction ?: "Proceed to ${session.destination.name}",
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = palette.onPrimaryContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(onClick = onToggleVoice) {
          Icon(
            imageVector = if (voiceEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            contentDescription = "Toggle voice guidance",
            tint = palette.onPrimaryContainer,
          )
        }
        IconButton(onClick = onNextStep) {
          Icon(
            imageVector = Icons.Default.SkipNext,
            contentDescription = "Next step",
            tint = palette.onPrimaryContainer,
          )
        }
        IconButton(onClick = onStop) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Stop navigation",
            tint = palette.danger,
          )
        }
      }
    }
  }
}

@Composable
fun RouteDetailsBottomPanel(
  session: NavigationSession,
  isCalculating: Boolean,
  routeError: String?,
  isDestinationSaved: Boolean,
  theme: GameThemeSpec,
  onChangeMode: (TravelMode) -> Unit,
  onSelectRouteIndex: (Int) -> Unit,
  onSaveDestination: () -> Unit,
  onStartNavigation: () -> Unit,
  onStopNavigation: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGameUiPalette.current
  var showSteps by remember { mutableStateOf(false) }
  val activeRoute = session.activeRoute

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    color = palette.surface.copy(alpha = 0.96f),
    border = BorderStroke(theme.borderWidth, palette.outline.copy(alpha = 0.7f)),
    tonalElevation = 10.dp,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = session.destination.name,
            style = MaterialTheme.typography.titleLarge,
            color = palette.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = session.destination.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = onSaveDestination,
          modifier = Modifier.testTag("save_destination_button"),
        ) {
          Icon(
            imageVector = if (isDestinationSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            contentDescription = "Save destination",
            tint = palette.secondary,
          )
        }
        IconButton(
          onClick = onStopNavigation,
          modifier = Modifier.testTag("close_route_button"),
        ) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Clear destination",
            tint = palette.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // Travel Mode Selector
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TravelMode.entries.forEach { mode ->
          val selected = session.travelMode == mode
          FilterChip(
            selected = selected,
            onClick = { onChangeMode(mode) },
            label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
            leadingIcon = {
              Icon(
                imageVector = when (mode) {
                  TravelMode.DRIVING -> Icons.Default.DirectionsCar
                  TravelMode.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
                  TravelMode.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
                },
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = palette.primary,
              selectedLabelColor = palette.onPrimary,
              selectedLeadingIconColor = palette.onPrimary,
            ),
            modifier = Modifier.weight(1f),
          )
        }
      }

      if (isCalculating) {
        ThemeLoadingAnimation(
          theme = theme,
          primaryColor = palette.primary,
          secondaryColor = palette.secondary,
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        )
      } else if (routeError != null && activeRoute == null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = routeError,
          style = MaterialTheme.typography.bodyMedium,
          color = palette.secondary,
        )
      } else if (activeRoute != null) {
        // Alternative routes row
        if (session.routes.size > 1) {
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            session.routes.forEachIndexed { idx, route ->
              val isSelected = idx == session.selectedRouteIndex
              FilterChip(
                selected = isSelected,
                onClick = { onSelectRouteIndex(idx) },
                label = {
                  Text(
                    text = "Alt ${idx + 1}: ${Formatters.formatDuration(route.durationSeconds)} (${Formatters.formatDistance(route.distanceMeters)})",
                    style = MaterialTheme.typography.labelMedium,
                  )
                },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = palette.secondary,
                  selectedLabelColor = palette.onSecondary,
                ),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val dist = if (session.isNavigating) session.remainingDistanceMeters else activeRoute.distanceMeters
        val dur = if (session.isNavigating) session.remainingDurationSeconds else activeRoute.durationSeconds

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(
              text = "${Formatters.formatDuration(dur)}  •  ${Formatters.formatDistance(dist)}",
              style = MaterialTheme.typography.headlineSmall,
              color = palette.primary,
            )
            Text(
              text = "ETA ${Formatters.formatEtaClock(dur)} via ${activeRoute.summary}",
              style = MaterialTheme.typography.labelSmall,
              color = palette.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          IconButton(onClick = { showSteps = !showSteps }) {
            Icon(
              imageVector = if (showSteps) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
              contentDescription = "Toggle turn-by-turn steps",
              tint = palette.onSurface,
            )
          }
        }

        AnimatedVisibility(visible = showSteps) {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 170.dp)
              .padding(top = 8.dp),
          ) {
            itemsIndexed(activeRoute.steps) { index, step ->
              val isActive = session.isNavigating && index == session.currentStepIndex
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${index + 1}.",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isActive) palette.primary else palette.onSurfaceVariant,
                  modifier = Modifier.width(24.dp),
                )
                Text(
                  text = step.instruction,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                  color = if (isActive) palette.primary else palette.onSurface,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = Formatters.formatDistance(step.distanceMeters),
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.onSurfaceVariant,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (!session.isNavigating) {
            Button(
              onClick = onStartNavigation,
              colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary,
              ),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("start_navigation_button"),
            ) {
              Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Start Navigation", style = MaterialTheme.typography.labelLarge)
            }
          } else {
            OutlinedButton(
              onClick = onStopNavigation,
              border = BorderStroke(1.5.dp, palette.danger),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("end_navigation_button"),
            ) {
              Text("End Navigation", color = palette.danger, style = MaterialTheme.typography.labelLarge)
            }
          }
        }
      }
    }
  }
}
