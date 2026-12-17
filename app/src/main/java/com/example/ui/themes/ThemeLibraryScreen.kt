package com.example.ui.themes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.theme.artwork.NavCharacterBadge
import com.example.theme.artwork.ThemeLoadingAnimation
import com.example.theme.artwork.ThemeMiniMapPreview
import com.example.theme.catalog.GameThemes
import com.example.theme.model.GameThemeId
import com.example.theme.model.GameThemeSpec
import com.example.ui.theme.LocalGameUiPalette

@Composable
fun ThemeLibraryScreen(
  activeThemeId: GameThemeId,
  favoriteThemeIds: Set<GameThemeId>,
  isNightMode: Boolean,
  onSelectTheme: (GameThemeId) -> Unit,
  onToggleFavorite: (GameThemeId) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGameUiPalette.current
  var previewTheme by remember { mutableStateOf<GameThemeSpec?>(null) }
  val favoriteThemes = remember(favoriteThemeIds) {
    GameThemes.all.filter { favoriteThemeIds.contains(it.id) }
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .windowInsetsPadding(WindowInsets.statusBars),
  ) {
    val columns = if (maxWidth >= 680.dp) 2 else 1

    LazyVerticalGrid(
      columns = GridCells.Fixed(columns),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      item(span = { GridItemSpan(columns) }) {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = palette.surface,
          border = BorderStroke(1.5.dp, palette.primary.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_gameverse_logo),
              contentDescription = "GAMEVERSE MAPS logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .size(width = 88.dp, height = 56.dp)
                .clip(MaterialTheme.shapes.medium),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "GAMEVERSE MAPS",
                style = MaterialTheme.typography.titleLarge,
                color = palette.primary,
              )
              Text(
                text = "Transform your real-world GPS map into 8 gaming universes.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (favoriteThemes.isNotEmpty()) {
        item(span = { GridItemSpan(columns) }) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "FAVOURITE THEMES",
              style = MaterialTheme.typography.labelLarge,
              color = palette.secondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              items(favoriteThemes, key = { it.id.storageKey }) { fav ->
                val favUi = fav.effectiveUiPalette(isNightMode, com.example.theme.model.MapColorOverrides())
                Surface(
                  onClick = { onSelectTheme(fav.id) },
                  shape = MaterialTheme.shapes.medium,
                  color = favUi.surface,
                  border = BorderStroke(
                    width = if (fav.id == activeThemeId) 2.dp else 1.dp,
                    color = if (fav.id == activeThemeId) favUi.primary else favUi.outline.copy(alpha = 0.5f),
                  ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    NavCharacterBadge(
                      characterId = fav.defaultCharacter,
                      primaryColor = favUi.primary,
                      secondaryColor = favUi.secondary,
                      badgeSize = 26.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      text = fav.id.displayName,
                      fontFamily = fav.displayFont,
                      fontWeight = FontWeight.Bold,
                      color = favUi.onSurface,
                    )
                  }
                }
              }
            }
          }
        }
      }

      item(span = { GridItemSpan(columns) }) {
        Text(
          text = "ALL UNIVERSE THEMES",
          style = MaterialTheme.typography.labelLarge,
          color = palette.primary,
        )
      }

      items(GameThemes.all, key = { it.id.storageKey }) { spec ->
        val isSelected = spec.id == activeThemeId
        val isFav = favoriteThemeIds.contains(spec.id)
        ThemeCard(
          spec = spec,
          isSelected = isSelected,
          isFavorite = isFav,
          isNightMode = isNightMode,
          onSelect = { onSelectTheme(spec.id) },
          onPreview = { previewTheme = spec },
          onToggleFavorite = { onToggleFavorite(spec.id) },
        )
      }
    }
  }

  previewTheme?.let { target ->
    ThemePreviewDialog(
      spec = target,
      isNightMode = isNightMode,
      isCurrentlyActive = target.id == activeThemeId,
      onApply = {
        onSelectTheme(target.id)
        previewTheme = null
      },
      onDismiss = { previewTheme = null },
    )
  }
}

@Composable
private fun ThemeCard(
  spec: GameThemeSpec,
  isSelected: Boolean,
  isFavorite: Boolean,
  isNightMode: Boolean,
  onSelect: () -> Unit,
  onPreview: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val cardUi = spec.effectiveUiPalette(isNightMode, com.example.theme.model.MapColorOverrides())
  Card(
    shape = androidx.compose.foundation.shape.RoundedCornerShape(spec.cornerRadius),
    colors = CardDefaults.cardColors(containerColor = cardUi.surface),
    border = BorderStroke(
      width = if (isSelected) 2.5.dp else spec.borderWidth,
      color = if (isSelected) cardUi.primary else cardUi.outline.copy(alpha = 0.45f),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("theme_card_${spec.id.storageKey}"),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(132.dp)
          .clip(androidx.compose.foundation.shape.RoundedCornerShape(spec.cornerRadius)),
      ) {
        ThemeMiniMapPreview(
          theme = spec,
          isNightMode = isNightMode,
          modifier = Modifier.fillMaxSize(),
        )
        Surface(
          shape = androidx.compose.foundation.shape.RoundedCornerShape(spec.cornerRadius),
          color = cardUi.surface.copy(alpha = 0.88f),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            NavCharacterBadge(
              characterId = spec.defaultCharacter,
              primaryColor = cardUi.primary,
              secondaryColor = cardUi.secondary,
              badgeSize = 20.dp,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = spec.defaultCharacter.displayName,
              style = MaterialTheme.typography.labelSmall,
              color = cardUi.onSurface,
            )
          }
        }
        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .testTag("favorite_theme_${spec.id.storageKey}"),
        ) {
          Surface(
            shape = androidx.compose.foundation.shape.CircleShape,
            color = cardUi.surface.copy(alpha = 0.85f),
          ) {
            Icon(
              imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
              contentDescription = "Favourite theme",
              tint = if (isFavorite) cardUi.danger else cardUi.onSurface,
              modifier = Modifier.padding(6.dp).size(18.dp),
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = spec.id.displayName,
        fontFamily = spec.displayFont,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleLarge,
        color = cardUi.onSurface,
      )
      Text(
        text = spec.id.subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = cardUi.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onPreview,
          border = BorderStroke(1.dp, cardUi.outline),
          shape = androidx.compose.foundation.shape.RoundedCornerShape(spec.cornerRadius),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("preview_theme_${spec.id.storageKey}"),
        ) {
          Icon(Icons.Default.Visibility, contentDescription = null, tint = cardUi.onSurface, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Preview", color = cardUi.onSurface, fontFamily = spec.displayFont)
        }
        Button(
          onClick = onSelect,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelected) cardUi.success else cardUi.primary,
            contentColor = cardUi.onPrimary,
          ),
          shape = androidx.compose.foundation.shape.RoundedCornerShape(spec.cornerRadius),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("select_theme_${spec.id.storageKey}"),
        ) {
          if (isSelected) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Active", fontFamily = spec.displayFont)
          } else {
            Text("Select", fontFamily = spec.displayFont)
          }
        }
      }
    }
  }
}

@Composable
private fun ThemePreviewDialog(
  spec: GameThemeSpec,
  isNightMode: Boolean,
  isCurrentlyActive: Boolean,
  onApply: () -> Unit,
  onDismiss: () -> Unit,
) {
  val ui = spec.effectiveUiPalette(isNightMode, com.example.theme.model.MapColorOverrides())
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = androidx.compose.foundation.shape.RoundedCornerShape(spec.cornerRadius * 1.25f),
      color = ui.surface,
      border = BorderStroke(2.dp, ui.primary),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = "${spec.id.displayName} Preview",
          fontFamily = spec.displayFont,
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.headlineSmall,
          color = ui.primary,
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(spec.cornerRadius)),
        ) {
          ThemeMiniMapPreview(
            theme = spec,
            isNightMode = isNightMode,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            NavCharacterBadge(
              characterId = spec.defaultCharacter,
              primaryColor = ui.primary,
              secondaryColor = ui.secondary,
              badgeSize = 40.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = spec.defaultCharacter.displayName,
                fontFamily = spec.displayFont,
                color = ui.onSurface,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (spec.use3dBuildings) "3D Buildings • Custom Roads" else "Tactical Flat • High Contrast",
                style = MaterialTheme.typography.labelSmall,
                color = ui.onSurfaceVariant,
              )
            }
          }
          ThemeLoadingAnimation(
            theme = spec,
            primaryColor = ui.primary,
            secondaryColor = ui.secondary,
            showCaption = false,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = onDismiss) {
            Text("Close", color = ui.onSurfaceVariant)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = onApply,
            colors = ButtonDefaults.buttonColors(containerColor = ui.primary, contentColor = ui.onPrimary),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(spec.cornerRadius),
          ) {
            Text(if (isCurrentlyActive) "Keep Active" else "Apply Theme", fontFamily = spec.displayFont)
          }
        }
      }
    }
  }
}
