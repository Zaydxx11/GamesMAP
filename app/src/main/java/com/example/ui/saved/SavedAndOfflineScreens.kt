package com.example.ui.saved

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.local.OfflineRegionEntity
import com.example.data.local.RecentSearchEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.network.PlaceSearchResult
import com.example.theme.model.GameThemeSpec
import com.example.ui.theme.LocalGameUiPalette

@Composable
fun SavedPlacesScreen(
  savedPlaces: List<SavedPlaceEntity>,
  recentSearches: List<RecentSearchEntity>,
  theme: GameThemeSpec,
  onNavigateToPlace: (PlaceSearchResult) -> Unit,
  onDeleteSavedPlace: (Long) -> Unit,
  onClearRecents: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGameUiPalette.current
  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.statusBars),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = "SAVED DESTINATIONS",
        style = MaterialTheme.typography.headlineSmall,
        color = palette.primary,
      )
    }

    if (savedPlaces.isEmpty()) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.4f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(Icons.Default.Bookmark, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "No favourite destinations saved yet.",
              style = MaterialTheme.typography.titleMedium,
              color = palette.onSurface,
            )
            Text(
              text = "Search any place on the map and tap the bookmark icon to save it here.",
              style = MaterialTheme.typography.bodyMedium,
              color = palette.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(savedPlaces, key = { "saved_${it.id}" }) { place ->
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = BorderStroke(theme.borderWidth, palette.outline.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onNavigateToPlace(
                  PlaceSearchResult(
                    id = "saved_${place.id}",
                    name = place.name,
                    subtitle = place.address,
                    latitude = place.latitude,
                    longitude = place.longitude,
                    category = place.category,
                  )
                )
              }
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.Bookmark, contentDescription = null, tint = palette.secondary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = place.name,
                style = MaterialTheme.typography.titleMedium,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = place.address,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(onClick = { onDeleteSavedPlace(place.id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Delete saved destination", tint = palette.danger)
            }
          }
        }
      }
    }

    item {
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "RECENT SEARCHES",
          style = MaterialTheme.typography.titleMedium,
          color = palette.primary,
        )
        if (recentSearches.isNotEmpty()) {
          TextButton(onClick = onClearRecents) {
            Text("Clear All", color = palette.danger)
          }
        }
      }
    }

    if (recentSearches.isEmpty()) {
      item {
        Text(
          text = "Your recent search history will appear here.",
          style = MaterialTheme.typography.bodyMedium,
          color = palette.onSurfaceVariant,
        )
      }
    } else {
      items(recentSearches, key = { "recent_${it.queryKey}" }) { recent ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = palette.surfaceVariant.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onNavigateToPlace(
                  PlaceSearchResult(
                    id = recent.queryKey,
                    name = recent.name,
                    subtitle = recent.subtitle,
                    latitude = recent.latitude,
                    longitude = recent.longitude,
                    category = "recent",
                  )
                )
              }
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Default.History, contentDescription = null, tint = palette.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(recent.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
              Text(recent.subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.Navigation, contentDescription = "Route", tint = palette.primary, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
fun OfflineMapsScreen(
  centerLat: Double,
  centerLon: Double,
  offlineRegions: List<OfflineRegionEntity>,
  theme: GameThemeSpec,
  onDownloadRegion: (String) -> Unit,
  onDeleteRegion: (OfflineRegionEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGameUiPalette.current
  var regionName by remember { mutableStateOf("") }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.statusBars),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = "OFFLINE MAP SECTORS",
        style = MaterialTheme.typography.headlineSmall,
        color = palette.primary,
      )
      Text(
        text = "Download real vector map tiles around your current map viewport (${"%.4f".format(centerLat)}, ${"%.4f".format(centerLon)}) for offline viewing.",
        style = MaterialTheme.typography.bodyMedium,
        color = palette.onSurfaceVariant,
      )
    }

    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surface,
        border = BorderStroke(theme.borderWidth, palette.primary.copy(alpha = 0.6f)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = regionName,
            onValueChange = { regionName = it },
            label = { Text("Region Name (e.g. Downtown Sector)") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("offline_region_name_input"),
          )
          Button(
            onClick = {
              onDownloadRegion(regionName)
              regionName = ""
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("download_offline_region_button"),
          ) {
            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Download Current Map Area", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }

    if (offlineRegions.isEmpty()) {
      item {
        Text(
          text = "No offline map regions downloaded yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = palette.onSurfaceVariant,
        )
      }
    } else {
      items(offlineRegions, key = { it.id }) { region ->
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = palette.surface,
          border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = if (region.status == "READY") Icons.Default.CloudDone else Icons.Default.CloudDownload,
                contentDescription = null,
                tint = if (region.status == "READY") palette.success else palette.primary,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(region.name, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                Text(
                  text = "${region.status} • ${region.progressPercent}% • Zoom ${region.minZoom.toInt()}–${region.maxZoom.toInt()}",
                  style = MaterialTheme.typography.labelSmall,
                  color = palette.onSurfaceVariant,
                )
              }
              IconButton(onClick = { onDeleteRegion(region) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete offline region", tint = palette.danger)
              }
            }
            if (region.status == "DOWNLOADING") {
              LinearProgressIndicator(
                progress = { (region.progressPercent / 100f).coerceIn(0f, 1f) },
                color = palette.primary,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }
    }
  }
}
