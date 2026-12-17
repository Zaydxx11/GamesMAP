package com.example.theme.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp

enum class GameThemeId(val storageKey: String, val displayName: String, val subtitle: String) {
  MINECRAFT("minecraft", "Minecraft", "Voxel blocks & grass-grid roads"),
  FREE_FIRE("free_fire", "Free Fire", "Battle royale drop-zone HUD"),
  FORTNITE("fortnite", "Fortnite", "Vibrant cel-shaded island"),
  BGMI("bgmi", "BGMI", "Tactical military recon ops"),
  AMONG_US("among_us", "Among Us", "Deep-space starship corridors"),
  GTA("gta", "GTA", "Urban street-crime radar"),
  ROBLOX("roblox", "Roblox", "Blocky 3D colorful obby city"),
  CYBERPUNK("cyberpunk", "Cyberpunk", "Neon-grid Night City matrix"),
}

enum class NavCharacterId(
  val storageKey: String,
  val displayName: String,
  val description: String,
) {
  VOXEL_EXPLORER("voxel_explorer", "Voxel Explorer", "Blocky pixel compass hero"),
  DROP_ARROW("drop_arrow", "Drop Chevron", "Tactical battle-zone glider"),
  VICTORY_GLIDER("victory_glider", "Storm Glider", "Winged island jet marker"),
  SPEC_OPS_CHOPPER("spec_ops", "Recon Arrow", "Armored tactical squad cursor"),
  SPACE_CREWMATE("space_crewmate", "Space Crewmate", "Visor starship navigator"),
  STREET_CRUISER("street_cruiser", "Street Coupe", "High-speed urban getaway car"),
  BLOCKY_AVATAR("blocky_avatar", "Stud Runner", "Classic blocky 3D explorer"),
  CYBER_RUNNER("cyber_runner", "Cyber Bike", "Neon holographic hover-arrow"),
}

data class MapColorOverrides(
  val roadHex: String? = null,
  val terrainHex: String? = null,
  val buildingHex: String? = null,
  val accentHex: String? = null,
) {
  val hasAnyOverride: Boolean
    get() = roadHex != null || terrainHex != null || buildingHex != null || accentHex != null
}

data class MapStylePalette(
  val backgroundHex: String,
  val landcoverGrassHex: String,
  val landcoverWoodHex: String,
  val parkHex: String,
  val waterHex: String,
  val waterwayHex: String,
  val buildingHex: String,
  val buildingOutlineHex: String,
  val motorwayHex: String,
  val motorwayCasingHex: String,
  val primaryRoadHex: String,
  val primaryCasingHex: String,
  val minorRoadHex: String,
  val pathHex: String,
  val railHex: String,
  val labelTextHex: String,
  val labelHaloHex: String,
  val routeLineHex: String,
  val routeGlowHex: String,
  val routeAltHex: String,
)

data class UiThemePalette(
  val primary: Color,
  val onPrimary: Color,
  val primaryContainer: Color,
  val onPrimaryContainer: Color,
  val secondary: Color,
  val onSecondary: Color,
  val tertiary: Color,
  val background: Color,
  val surface: Color,
  val surfaceVariant: Color,
  val onSurface: Color,
  val onSurfaceVariant: Color,
  val outline: Color,
  val danger: Color,
  val success: Color,
)

data class GameThemeSpec(
  val id: GameThemeId,
  val defaultCharacter: NavCharacterId,
  val displayFont: FontFamily,
  val bodyFont: FontFamily,
  val monoFont: FontFamily,
  val cornerRadius: Dp,
  val borderWidth: Dp,
  val use3dBuildings: Boolean,
  val buildingHeightScale: Float,
  val dashedMinorRoads: Boolean,
  val uppercaseMapLabels: Boolean,
  val routeLineWidth: Float,
  val dayMap: MapStylePalette,
  val nightMap: MapStylePalette,
  val dayUi: UiThemePalette,
  val nightUi: UiThemePalette,
  val loadingCaption: String,
) {
  fun effectiveMapPalette(isNight: Boolean, overrides: MapColorOverrides): MapStylePalette {
    val base = if (isNight) nightMap else dayMap
    return base.copy(
      backgroundHex = overrides.terrainHex ?: base.backgroundHex,
      motorwayHex = overrides.roadHex ?: base.motorwayHex,
      primaryRoadHex = overrides.roadHex ?: base.primaryRoadHex,
      buildingHex = overrides.buildingHex ?: base.buildingHex,
      routeLineHex = overrides.accentHex ?: base.routeLineHex,
      routeGlowHex = overrides.accentHex ?: base.routeGlowHex,
    )
  }

  fun effectiveUiPalette(isNight: Boolean, overrides: MapColorOverrides): UiThemePalette {
    val base = if (isNight) nightUi else dayUi
    val accentColor = overrides.accentHex?.let(::parseHexColorOrNull)
    return if (accentColor != null) {
      base.copy(primary = accentColor, outline = accentColor)
    } else {
      base
    }
  }
}

fun parseHexColorOrNull(hex: String): Color? =
  try {
    Color(android.graphics.Color.parseColor(hex))
  } catch (_: Exception) {
    null
  }

fun Color.toHexString(): String {
  val r = (red * 255).toInt().coerceIn(0, 255)
  val g = (green * 255).toInt().coerceIn(0, 255)
  val b = (blue * 255).toInt().coerceIn(0, 255)
  return String.format("#%02X%02X%02X", r, g, b)
}
