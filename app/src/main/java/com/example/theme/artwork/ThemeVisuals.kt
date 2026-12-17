package com.example.theme.artwork

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.theme.model.GameThemeId
import com.example.theme.model.GameThemeSpec
import com.example.theme.model.MapColorOverrides
import com.example.theme.model.parseHexColorOrNull
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ThemeMiniMapPreview(
  theme: GameThemeSpec,
  isNightMode: Boolean,
  modifier: Modifier = Modifier,
  overrides: MapColorOverrides = MapColorOverrides(),
) {
  val mapPalette = theme.effectiveMapPalette(isNightMode, overrides)
  val uiPalette = theme.effectiveUiPalette(isNightMode, overrides)

  val bg = parseHexColorOrNull(mapPalette.backgroundHex) ?: uiPalette.background
  val water = parseHexColorOrNull(mapPalette.waterHex) ?: Color.Blue
  val park = parseHexColorOrNull(mapPalette.parkHex) ?: Color.Green
  val building = parseHexColorOrNull(mapPalette.buildingHex) ?: Color.Gray
  val buildingEdge = parseHexColorOrNull(mapPalette.buildingOutlineHex) ?: Color.Black
  val motorway = parseHexColorOrNull(mapPalette.motorwayHex) ?: Color.Yellow
  val primaryRoad = parseHexColorOrNull(mapPalette.primaryRoadHex) ?: Color.White
  val routeLine = parseHexColorOrNull(mapPalette.routeLineHex) ?: uiPalette.primary

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height

    // Base terrain
    drawRect(color = bg)

    // Theme-specific terrain texture (voxel grid for Minecraft, space stars for Among Us, cyber grid for Cyberpunk)
    when (theme.id) {
      GameThemeId.MINECRAFT -> {
        val step = w / 10f
        var x = 0f
        while (x < w) {
          drawLine(Color.Black.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f)
          x += step
        }
        var y = 0f
        while (y < h) {
          drawLine(Color.Black.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
          y += step
        }
      }
      GameThemeId.AMONG_US -> {
        val stars = listOf(0.12f to 0.18f, 0.28f to 0.72f, 0.65f to 0.15f, 0.84f to 0.42f, 0.48f to 0.85f)
        stars.forEach { (sx, sy) ->
          drawCircle(Color.White.copy(alpha = 0.55f), radius = 2.5f, center = Offset(w * sx, h * sy))
        }
      }
      GameThemeId.CYBERPUNK, GameThemeId.BGMI, GameThemeId.FREE_FIRE -> {
        val step = w / 8f
        var x = 0f
        while (x < w) {
          drawLine(routeLine.copy(alpha = 0.12f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
          x += step
        }
      }
      else -> Unit
    }

    // Water river / bay
    val waterPath = Path().apply {
      moveTo(0f, h * 0.78f)
      cubicTo(w * 0.30f, h * 0.62f, w * 0.55f, h * 0.92f, w, h * 0.72f)
      lineTo(w, h)
      lineTo(0f, h)
      close()
    }
    drawPath(waterPath, color = water)

    // Park / biome patch
    drawRoundRect(
      color = park,
      topLeft = Offset(w * 0.07f, h * 0.12f),
      size = Size(w * 0.28f, h * 0.26f),
      cornerRadius = CornerRadius(theme.cornerRadius.toPx(), theme.cornerRadius.toPx()),
    )

    // Road network
    drawLine(
      color = primaryRoad,
      start = Offset(0f, h * 0.46f),
      end = Offset(w, h * 0.32f),
      strokeWidth = 12f,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = motorway,
      start = Offset(w * 0.24f, 0f),
      end = Offset(w * 0.76f, h),
      strokeWidth = 16f,
      cap = if (theme.id == GameThemeId.MINECRAFT) StrokeCap.Square else StrokeCap.Round,
    )

    // Stylized buildings (3D offset shadow when use3dBuildings)
    val blocks = listOf(
      Offset(w * 0.56f, h * 0.16f) to Size(w * 0.16f, h * 0.18f),
      Offset(w * 0.76f, h * 0.12f) to Size(w * 0.14f, h * 0.24f),
      Offset(w * 0.12f, h * 0.52f) to Size(w * 0.18f, h * 0.16f),
      Offset(w * 0.66f, h * 0.50f) to Size(w * 0.20f, h * 0.18f),
    )
    val r = if (theme.id == GameThemeId.MINECRAFT || theme.id == GameThemeId.CYBERPUNK) 2f else 8f
    blocks.forEach { (pos, sz) ->
      if (theme.use3dBuildings) {
        drawRoundRect(
          color = buildingEdge,
          topLeft = pos + Offset(4f, 5f),
          size = sz,
          cornerRadius = CornerRadius(r, r),
        )
      }
      drawRoundRect(
        color = building,
        topLeft = pos,
        size = sz,
        cornerRadius = CornerRadius(r, r),
      )
      drawRoundRect(
        color = buildingEdge,
        topLeft = pos,
        size = sz,
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = 2f),
      )
    }

    // Active route line
    val routePath = Path().apply {
      moveTo(w * 0.26f, h * 0.86f)
      lineTo(w * 0.42f, h * 0.42f)
      lineTo(w * 0.74f, h * 0.24f)
    }
    drawPath(
      path = routePath,
      color = routeLine,
      style = Stroke(
        width = 8f,
        cap = StrokeCap.Round,
        pathEffect = if (theme.dashedMinorRoads) PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) else null,
      ),
    )

    // Mini character cursor at route start
    val cursorSize = h * 0.30f
    translate(left = w * 0.42f - cursorSize / 2f, top = h * 0.42f - cursorSize / 2f) {
      val origSize = this.size
      // Draw character centered in a scaled sub-box using direct vector shapes
      drawCircle(
        color = uiPalette.primary.copy(alpha = 0.28f),
        radius = cursorSize * 0.52f,
        center = Offset(cursorSize / 2f, cursorSize / 2f),
      )
      val arrow = Path().apply {
        moveTo(cursorSize * 0.5f, cursorSize * 0.14f)
        lineTo(cursorSize * 0.82f, cursorSize * 0.80f)
        lineTo(cursorSize * 0.5f, cursorSize * 0.65f)
        lineTo(cursorSize * 0.18f, cursorSize * 0.80f)
        close()
      }
      drawPath(arrow, color = uiPalette.primary)
      drawPath(arrow, color = Color.White, style = Stroke(width = 2.5f))
      origSize // keeps scope clean
    }

    // Destination pin
    drawCircle(uiPalette.secondary, radius = 9f, center = Offset(w * 0.74f, h * 0.24f))
    drawCircle(Color.White, radius = 4f, center = Offset(w * 0.74f, h * 0.24f))
  }
}

@Composable
fun ThemeLoadingAnimation(
  theme: GameThemeSpec,
  primaryColor: Color,
  secondaryColor: Color,
  modifier: Modifier = Modifier,
  showCaption: Boolean = true,
) {
  val transition = rememberInfiniteTransition(label = "theme_loader")
  val phase by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "loader_phase",
  )

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Canvas(modifier = Modifier.size(48.dp)) {
      val w = size.width
      val h = size.height
      val cx = w / 2f
      val cy = h / 2f

      when (theme.id) {
        GameThemeId.MINECRAFT, GameThemeId.ROBLOX -> {
          // Bouncing / cycling pixel blocks
          val blockSize = w * 0.24f
          for (i in 0 until 3) {
            val offsetPhase = (phase + i * 0.25f) % 1f
            val lift = sin(offsetPhase * 2f * PI.toFloat()) * (h * 0.18f)
            val bx = w * 0.12f + i * (blockSize + w * 0.06f)
            drawRect(
              color = if (i % 2 == 0) primaryColor else secondaryColor,
              topLeft = Offset(bx, cy - blockSize / 2f - lift),
              size = Size(blockSize, blockSize),
            )
          }
        }
        GameThemeId.FREE_FIRE, GameThemeId.BGMI -> {
          // Tactical radar sweep
          drawCircle(primaryColor.copy(alpha = 0.25f), radius = w * 0.42f, style = Stroke(2.5f))
          drawCircle(primaryColor.copy(alpha = 0.45f), radius = w * 0.24f, style = Stroke(2f))
          rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
            drawLine(
              color = secondaryColor,
              start = Offset(cx, cy),
              end = Offset(cx, h * 0.08f),
              strokeWidth = 4f,
              cap = StrokeCap.Round,
            )
          }
        }
        GameThemeId.AMONG_US -> {
          // Orbiting space blip
          drawCircle(primaryColor.copy(alpha = 0.25f), radius = w * 0.36f, style = Stroke(3f))
          val angle = phase * 2f * PI.toFloat()
          val ox = cx + cos(angle) * w * 0.36f
          val oy = cy + sin(angle) * w * 0.36f
          drawCircle(secondaryColor, radius = w * 0.11f, center = Offset(ox, oy))
        }
        else -> {
          // Neon / Battle Bus / Street Radar rotating arc segments
          rotate(degrees = phase * 360f, pivot = Offset(cx, cy)) {
            drawArc(
              color = primaryColor,
              startAngle = 0f,
              sweepAngle = 110f,
              useCenter = false,
              style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
            drawArc(
              color = secondaryColor,
              startAngle = 180f,
              sweepAngle = 110f,
              useCenter = false,
              style = Stroke(width = 5f, cap = StrokeCap.Round),
            )
          }
        }
      }
    }

    if (showCaption) {
      Text(
        text = theme.loadingCaption,
        fontFamily = theme.displayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        color = primaryColor,
      )
    }
  }
}
