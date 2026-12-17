package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.theme.catalog.GameThemes
import com.example.theme.model.GameThemeId
import com.example.theme.model.GameThemeSpec
import com.example.theme.model.MapColorOverrides
import com.example.theme.model.UiThemePalette

val LocalGameThemeSpec = staticCompositionLocalOf { GameThemes.byId(GameThemeId.CYBERPUNK) }
val LocalGameUiPalette = staticCompositionLocalOf { GameThemes.byId(GameThemeId.CYBERPUNK).nightUi }
val LocalIsNightMode = staticCompositionLocalOf { true }

@Composable
fun GameverseTheme(
  themeSpec: GameThemeSpec = GameThemes.byId(GameThemeId.CYBERPUNK),
  isNightMode: Boolean = true,
  colorOverrides: MapColorOverrides = MapColorOverrides(),
  content: @Composable () -> Unit,
) {
  val uiPalette: UiThemePalette = themeSpec.effectiveUiPalette(isNightMode, colorOverrides)

  val colorScheme =
    darkColorScheme(
      primary = uiPalette.primary,
      onPrimary = uiPalette.onPrimary,
      primaryContainer = uiPalette.primaryContainer,
      onPrimaryContainer = uiPalette.onPrimaryContainer,
      secondary = uiPalette.secondary,
      onSecondary = uiPalette.onSecondary,
      tertiary = uiPalette.tertiary,
      background = uiPalette.background,
      onBackground = uiPalette.onSurface,
      surface = uiPalette.surface,
      onSurface = uiPalette.onSurface,
      surfaceVariant = uiPalette.surfaceVariant,
      onSurfaceVariant = uiPalette.onSurfaceVariant,
      outline = uiPalette.outline,
      error = uiPalette.danger,
    )

  val shapes =
    Shapes(
      extraSmall = RoundedCornerShape(themeSpec.cornerRadius),
      small = RoundedCornerShape(themeSpec.cornerRadius),
      medium = RoundedCornerShape(themeSpec.cornerRadius),
      large = RoundedCornerShape(themeSpec.cornerRadius * 1.25f),
      extraLarge = RoundedCornerShape(themeSpec.cornerRadius * 1.5f),
    )

  val typography = buildGameTypography(themeSpec.displayFont, themeSpec.bodyFont)

  CompositionLocalProvider(
    LocalGameThemeSpec provides themeSpec,
    LocalGameUiPalette provides uiPalette,
    LocalIsNightMode provides isNightMode,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      shapes = shapes,
      content = content,
    )
  }
}
