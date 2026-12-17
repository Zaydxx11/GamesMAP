package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.UserSettings
import com.example.data.location.LocationFix
import com.example.theme.artwork.NavCharacterBadge
import com.example.theme.model.GameThemeSpec
import com.example.theme.model.MapColorOverrides
import com.example.theme.model.NavCharacterId
import com.example.theme.model.parseHexColorOrNull
import com.example.ui.theme.LocalGameUiPalette

private val RoadSwatches = listOf("#00F0FF", "#FF8C1A", "#FFD43B", "#FFFFFF", "#F94144", "#B08456", "#00F5D4")
private val TerrainSwatches = listOf("#090B14", "#629438", "#5CD675", "#7A8258", "#CFC3A6", "#1B2138", "#181C17")
private val BuildingSwatches = listOf("#1B1F3B", "#9E7855", "#FF7F6B", "#3A86FF", "#F3722C", "#7A7D6D", "#999387")
private val AccentSwatches = listOf("#FCE300", "#39FF14", "#00E5FF", "#FF2E93", "#FF9F1C", "#55FF55", "#FF2E4C")

@Composable
fun SettingsCustomizeScreen(
  settings: UserSettings,
  theme: GameThemeSpec,
  effectiveCharacter: NavCharacterId,
  locationFix: LocationFix?,
  onSelectCharacter: (NavCharacterId, Boolean) -> Unit,
  onToggleNightMode: () -> Unit,
  onToggleVoice: () -> Unit,
  onToggleSpeedOverlay: () -> Unit,
  onUpdateColorOverrides: (MapColorOverrides) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGameUiPalette.current
  val overrides = settings.colorOverrides

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.statusBars),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "CUSTOMISE & SETTINGS",
        style = MaterialTheme.typography.headlineSmall,
        color = palette.primary,
      )
      Text(
        text = "Active Theme: ${theme.id.displayName}",
        style = MaterialTheme.typography.bodyMedium,
        color = palette.onSurfaceVariant,
      )
    }

    // Navigation Display & Audio Toggles
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surface,
        border = BorderStroke(theme.borderWidth, palette.outline.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("NAVIGATION & DISPLAY", style = MaterialTheme.typography.labelLarge, color = palette.primary)
          SettingToggleRow(
            title = "Night Mode Map",
            subtitle = "Switch between dark night ops and bright day terrain",
            checked = settings.isNightMode,
            onToggle = onToggleNightMode,
            tag = "setting_night_mode_switch",
          )
          SettingToggleRow(
            title = "Voice Turn-by-Turn",
            subtitle = "Speak maneuvers aloud using Android Text-to-Speech",
            checked = settings.voiceGuidanceEnabled,
            onToggle = onToggleVoice,
            tag = "setting_voice_switch",
          )
          SettingToggleRow(
            title = "Route Speed & Flow Overlay",
            subtitle = "Color route segments using real OSRM road speed telemetry",
            checked = settings.showSpeedOverlay,
            onToggle = onToggleSpeedOverlay,
            tag = "setting_speed_switch",
          )
        }
      }
    }

    // Navigation Character Selector
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surface,
        border = BorderStroke(theme.borderWidth, palette.outline.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("NAVIGATION CHARACTER", style = MaterialTheme.typography.labelLarge, color = palette.primary)
          SettingToggleRow(
            title = "Auto-Match Theme Character",
            subtitle = "Automatically equip each game theme's signature avatar",
            checked = settings.autoMatchCharacter,
            onToggle = { onSelectCharacter(effectiveCharacter, !settings.autoMatchCharacter) },
            tag = "setting_auto_char_switch",
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            NavCharacterId.entries.forEach { charId ->
              val selected = effectiveCharacter == charId && !settings.autoMatchCharacter
              val highlighted = effectiveCharacter == charId
              Surface(
                onClick = { onSelectCharacter(charId, false) },
                shape = MaterialTheme.shapes.medium,
                color = if (highlighted) palette.primaryContainer else palette.surfaceVariant,
                border = BorderStroke(
                  width = if (highlighted) 2.dp else 1.dp,
                  color = if (highlighted) palette.primary else palette.outline.copy(alpha = 0.3f),
                ),
                modifier = Modifier.testTag("character_option_${charId.storageKey}"),
              ) {
                Column(
                  modifier = Modifier
                    .width(104.dp)
                    .padding(10.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  NavCharacterBadge(
                    characterId = charId,
                    primaryColor = palette.primary,
                    secondaryColor = palette.secondary,
                    badgeSize = 40.dp,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = charId.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = palette.onSurface,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Map Color Customizer
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = palette.surface,
        border = BorderStroke(theme.borderWidth, palette.outline.copy(alpha = 0.5f)),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("CUSTOMISE MAP COLOURS", style = MaterialTheme.typography.labelLarge, color = palette.primary)
            if (overrides.hasAnyOverride) {
              OutlinedButton(
                onClick = { onUpdateColorOverrides(MapColorOverrides()) },
                modifier = Modifier.testTag("reset_colors_button"),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
              }
            }
          }

          ColorSwatchRow(
            label = "Roads",
            swatches = RoadSwatches,
            selectedHex = overrides.roadHex,
            onSelect = { hex -> onUpdateColorOverrides(overrides.copy(roadHex = hex)) },
          )
          ColorSwatchRow(
            label = "Terrain",
            swatches = TerrainSwatches,
            selectedHex = overrides.terrainHex,
            onSelect = { hex -> onUpdateColorOverrides(overrides.copy(terrainHex = hex)) },
          )
          ColorSwatchRow(
            label = "Buildings",
            swatches = BuildingSwatches,
            selectedHex = overrides.buildingHex,
            onSelect = { hex -> onUpdateColorOverrides(overrides.copy(buildingHex = hex)) },
          )
          ColorSwatchRow(
            label = "Route & Accent",
            swatches = AccentSwatches,
            selectedHex = overrides.accentHex,
            onSelect = { hex -> onUpdateColorOverrides(overrides.copy(accentHex = hex)) },
          )
        }
      }
    }

    // Live GPS & Service Telemetry
    item {
      Surface(
        shape = MaterialTheme.shapes.small,
        color = palette.surfaceVariant.copy(alpha = 0.6f),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("NAVIGATION TELEMETRY", style = MaterialTheme.typography.labelSmall, color = palette.primary)
          Text(
            text = if (locationFix != null) {
              "GPS: ${"%.5f".format(locationFix.latitude)}, ${"%.5f".format(locationFix.longitude)} (±${locationFix.accuracyMeters.toInt()}m)"
            } else {
              "GPS: Waiting for live location permission or fix"
            },
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurface,
          )
          Text(
            text = "Map Tiles: OpenFreeMap Vector • Routing: OSRM • Search: Photon/OSM",
            style = MaterialTheme.typography.labelSmall,
            color = palette.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onToggle: () -> Unit,
  tag: String,
) {
  val palette = LocalGameUiPalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onToggle)
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
      Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.onSurfaceVariant)
    }
    Spacer(modifier = Modifier.width(12.dp))
    Switch(
      checked = checked,
      onCheckedChange = { onToggle() },
      modifier = Modifier.testTag(tag),
    )
  }
}

@Composable
private fun ColorSwatchRow(
  label: String,
  swatches: List<String>,
  selectedHex: String?,
  onSelect: (String?) -> Unit,
) {
  val palette = LocalGameUiPalette.current
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(label, style = MaterialTheme.typography.labelMedium, color = palette.onSurfaceVariant)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      swatches.forEach { hex ->
        val color = parseHexColorOrNull(hex) ?: Color.Gray
        val isSelected = selectedHex.equals(hex, ignoreCase = true)
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { onSelect(if (isSelected) null else hex) }
            .semantics { contentDescription = "$label colour $hex" },
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(color)
              .border(
                width = if (isSelected) 3.dp else 1.dp,
                color = if (isSelected) palette.primary else palette.onSurface.copy(alpha = 0.4f),
                shape = CircleShape,
              ),
            contentAlignment = Alignment.Center,
          ) {
            if (isSelected) {
              Icon(
                Icons.Default.Check,
                contentDescription = "Selected",
                tint = Color.Black,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }
  }
}
