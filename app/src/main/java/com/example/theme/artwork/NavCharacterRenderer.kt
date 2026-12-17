package com.example.theme.artwork

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.theme.model.NavCharacterId

@Composable
fun NavCharacterBadge(
  characterId: NavCharacterId,
  primaryColor: Color,
  secondaryColor: Color,
  modifier: Modifier = Modifier,
  badgeSize: Dp = 36.dp,
) {
  Canvas(modifier = modifier.size(badgeSize)) {
    drawNavCharacter(characterId, primaryColor, secondaryColor)
  }
}

fun DrawScope.drawNavCharacter(
  characterId: NavCharacterId,
  primaryColor: Color,
  secondaryColor: Color,
) {
  val w = size.width
  val h = size.height
  val cx = w / 2f
  val cy = h / 2f

  // Outer radar halo
  drawCircle(
    color = primaryColor.copy(alpha = 0.22f),
    radius = w * 0.46f,
    center = Offset(cx, cy),
  )

  when (characterId) {
    NavCharacterId.VOXEL_EXPLORER -> {
      // Pixel block explorer arrow
      val b = w * 0.14f
      drawRect(Color(0xFF1F2D16), Offset(cx - b * 2f, cy - b * 2f), Size(b * 4f, b * 4f))
      drawRect(primaryColor, Offset(cx - b * 1.5f, cy - b * 2.5f), Size(b * 3f, b))
      drawRect(primaryColor, Offset(cx - b * 2.2f, cy - b * 1.5f), Size(b * 4.4f, b * 2f))
      drawRect(secondaryColor, Offset(cx - b * 0.6f, cy - b * 3f), Size(b * 1.2f, b))
      // Pixel eyes
      drawRect(Color.White, Offset(cx - b * 1.1f, cy - b * 0.8f), Size(b * 0.7f, b * 0.7f))
      drawRect(Color.White, Offset(cx + b * 0.4f, cy - b * 0.8f), Size(b * 0.7f, b * 0.7f))
    }

    NavCharacterId.DROP_ARROW -> {
      // Sharp tactical chevron + parachute arc
      val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx, h * 0.10f)
        lineTo(w * 0.84f, h * 0.82f)
        lineTo(cx, h * 0.64f)
        lineTo(w * 0.16f, h * 0.82f)
        close()
      }
      drawPath(path, color = primaryColor)
      drawPath(path, color = Color.White, style = Stroke(width = w * 0.06f, join = StrokeJoin.Miter))
      drawCircle(secondaryColor, radius = w * 0.1f, center = Offset(cx, h * 0.45f))
    }

    NavCharacterId.VICTORY_GLIDER -> {
      // Bright cel-shaded jet glider
      val wings = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx, h * 0.08f)
        lineTo(w * 0.90f, h * 0.68f)
        lineTo(w * 0.62f, h * 0.68f)
        lineTo(cx, h * 0.88f)
        lineTo(w * 0.38f, h * 0.68f)
        lineTo(w * 0.10f, h * 0.68f)
        close()
      }
      drawPath(wings, color = primaryColor)
      drawPath(wings, color = secondaryColor, style = Stroke(width = w * 0.07f, join = StrokeJoin.Round))
      drawCircle(Color.White, radius = w * 0.10f, center = Offset(cx, h * 0.44f))
    }

    NavCharacterId.SPEC_OPS_CHOPPER -> {
      // Tactical recon diamond chevron
      val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx, h * 0.08f)
        lineTo(w * 0.80f, h * 0.56f)
        lineTo(cx, h * 0.90f)
        lineTo(w * 0.20f, h * 0.56f)
        close()
      }
      drawPath(path, color = primaryColor)
      drawPath(path, color = Color(0xFF121410), style = Stroke(width = w * 0.07f))
      drawLine(
        color = secondaryColor,
        start = Offset(w * 0.14f, cy),
        end = Offset(w * 0.86f, cy),
        strokeWidth = w * 0.06f,
        cap = StrokeCap.Round,
      )
    }

    NavCharacterId.SPACE_CREWMATE -> {
      // Crewmate silhouette pointing up with bright visor
      drawRoundRect(
        color = primaryColor,
        topLeft = Offset(w * 0.25f, h * 0.16f),
        size = Size(w * 0.50f, h * 0.66f),
        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
      )
      // Backpack
      drawRoundRect(
        color = primaryColor.copy(alpha = 0.85f),
        topLeft = Offset(w * 0.15f, h * 0.34f),
        size = Size(w * 0.14f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
      )
      // Cyan visor
      drawRoundRect(
        color = secondaryColor,
        topLeft = Offset(w * 0.34f, h * 0.26f),
        size = Size(w * 0.40f, h * 0.20f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
      )
      // Visor shine
      drawCircle(Color.White, radius = w * 0.045f, center = Offset(w * 0.62f, h * 0.32f))
    }

    NavCharacterId.STREET_CRUISER -> {
      // Sleek top-down sports coupe
      drawRoundRect(
        color = primaryColor,
        topLeft = Offset(w * 0.28f, h * 0.12f),
        size = Size(w * 0.44f, h * 0.76f),
        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
      )
      // Windshield & rear glass
      drawRoundRect(
        color = Color(0xFF141820),
        topLeft = Offset(w * 0.33f, h * 0.26f),
        size = Size(w * 0.34f, h * 0.22f),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
      )
      // Racing stripe & headlights
      drawLine(secondaryColor, Offset(cx, h * 0.14f), Offset(cx, h * 0.86f), strokeWidth = w * 0.07f)
      drawCircle(Color(0xFFFFF3B0), radius = w * 0.045f, center = Offset(w * 0.35f, h * 0.16f))
      drawCircle(Color(0xFFFFF3B0), radius = w * 0.045f, center = Offset(w * 0.65f, h * 0.16f))
    }

    NavCharacterId.BLOCKY_AVATAR -> {
      // Blocky yellow/accent stud head + pointer
      drawRoundRect(
        color = secondaryColor,
        topLeft = Offset(w * 0.22f, h * 0.20f),
        size = Size(w * 0.56f, h * 0.56f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
      )
      // Top stud
      drawRect(primaryColor, Offset(w * 0.36f, h * 0.10f), Size(w * 0.28f, h * 0.11f))
      // Smile & eyes
      drawCircle(Color(0xFF1B1F2B), radius = w * 0.05f, center = Offset(w * 0.39f, h * 0.42f))
      drawCircle(Color(0xFF1B1F2B), radius = w * 0.05f, center = Offset(w * 0.61f, h * 0.42f))
      drawArc(
        color = Color(0xFF1B1F2B),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.36f, h * 0.45f),
        size = Size(w * 0.28f, h * 0.18f),
        style = Stroke(width = w * 0.05f, cap = StrokeCap.Round),
      )
    }

    NavCharacterId.CYBER_RUNNER -> {
      // Neon holographic vector delta
      val outer = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx, h * 0.06f)
        lineTo(w * 0.86f, h * 0.84f)
        lineTo(cx, h * 0.68f)
        lineTo(w * 0.14f, h * 0.84f)
        close()
      }
      drawPath(outer, color = Color(0xFF0A0F24))
      drawPath(outer, color = primaryColor, style = Stroke(width = w * 0.08f, join = StrokeJoin.Miter))
      val inner = androidx.compose.ui.graphics.Path().apply {
        moveTo(cx, h * 0.26f)
        lineTo(w * 0.64f, h * 0.66f)
        lineTo(cx, h * 0.56f)
        lineTo(w * 0.36f, h * 0.66f)
        close()
      }
      drawPath(inner, color = secondaryColor)
    }
  }
}

fun createNavCharacterBitmap(
  characterId: NavCharacterId,
  primaryColor: Color,
  secondaryColor: Color,
  sizePx: Int = 128,
): Bitmap {
  val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  val w = sizePx.toFloat()
  val h = sizePx.toFloat()
  val cx = w / 2f
  val cy = h / 2f

  val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeCap = Paint.Cap.ROUND
    strokeJoin = Paint.Join.ROUND
  }

  // Soft outer glow ring
  fillPaint.color = primaryColor.copy(alpha = 0.25f).toArgb()
  canvas.drawCircle(cx, cy, w * 0.45f, fillPaint)

  when (characterId) {
    NavCharacterId.VOXEL_EXPLORER -> {
      val b = w * 0.14f
      fillPaint.color = android.graphics.Color.parseColor("#1B2814")
      canvas.drawRect(cx - b * 2f, cy - b * 2f, cx + b * 2f, cy + b * 2f, fillPaint)
      fillPaint.color = primaryColor.toArgb()
      canvas.drawRect(cx - b * 1.5f, cy - b * 2.7f, cx + b * 1.5f, cy - b * 1.6f, fillPaint)
      canvas.drawRect(cx - b * 2.2f, cy - b * 1.5f, cx + b * 2.2f, cy + b * 0.6f, fillPaint)
      fillPaint.color = secondaryColor.toArgb()
      canvas.drawRect(cx - b * 0.6f, cy - b * 3.1f, cx + b * 0.6f, cy - b * 2.1f, fillPaint)
      fillPaint.color = android.graphics.Color.WHITE
      canvas.drawRect(cx - b * 1.1f, cy - b * 0.8f, cx - b * 0.4f, cy - b * 0.1f, fillPaint)
      canvas.drawRect(cx + b * 0.4f, cy - b * 0.8f, cx + b * 1.1f, cy - b * 0.1f, fillPaint)
    }

    NavCharacterId.DROP_ARROW,
    NavCharacterId.VICTORY_GLIDER,
    NavCharacterId.SPEC_OPS_CHOPPER,
    NavCharacterId.CYBER_RUNNER -> {
      val path = Path().apply {
        moveTo(cx, h * 0.09f)
        lineTo(w * 0.84f, h * 0.83f)
        lineTo(cx, h * 0.65f)
        lineTo(w * 0.16f, h * 0.83f)
        close()
      }
      fillPaint.color = primaryColor.toArgb()
      canvas.drawPath(path, fillPaint)
      strokePaint.color = secondaryColor.toArgb()
      strokePaint.strokeWidth = w * 0.065f
      canvas.drawPath(path, strokePaint)
      fillPaint.color = android.graphics.Color.WHITE
      canvas.drawCircle(cx, h * 0.44f, w * 0.085f, fillPaint)
    }

    NavCharacterId.SPACE_CREWMATE -> {
      fillPaint.color = primaryColor.toArgb()
      canvas.drawRoundRect(
        RectF(w * 0.25f, h * 0.16f, w * 0.75f, h * 0.82f),
        w * 0.22f,
        w * 0.22f,
        fillPaint,
      )
      canvas.drawRoundRect(
        RectF(w * 0.14f, h * 0.34f, w * 0.29f, h * 0.68f),
        w * 0.07f,
        w * 0.07f,
        fillPaint,
      )
      fillPaint.color = secondaryColor.toArgb()
      canvas.drawRoundRect(
        RectF(w * 0.34f, h * 0.26f, w * 0.74f, h * 0.46f),
        w * 0.10f,
        w * 0.10f,
        fillPaint,
      )
      fillPaint.color = android.graphics.Color.WHITE
      canvas.drawCircle(w * 0.62f, h * 0.32f, w * 0.045f, fillPaint)
    }

    NavCharacterId.STREET_CRUISER -> {
      fillPaint.color = primaryColor.toArgb()
      canvas.drawRoundRect(
        RectF(w * 0.28f, h * 0.12f, w * 0.72f, h * 0.88f),
        w * 0.14f,
        w * 0.14f,
        fillPaint,
      )
      fillPaint.color = android.graphics.Color.parseColor("#141820")
      canvas.drawRoundRect(
        RectF(w * 0.33f, h * 0.26f, w * 0.67f, h * 0.48f),
        w * 0.06f,
        w * 0.06f,
        fillPaint,
      )
      strokePaint.color = secondaryColor.toArgb()
      strokePaint.strokeWidth = w * 0.07f
      canvas.drawLine(cx, h * 0.14f, cx, h * 0.86f, strokePaint)
    }

    NavCharacterId.BLOCKY_AVATAR -> {
      fillPaint.color = secondaryColor.toArgb()
      canvas.drawRoundRect(
        RectF(w * 0.22f, h * 0.20f, w * 0.78f, h * 0.76f),
        w * 0.10f,
        w * 0.10f,
        fillPaint,
      )
      fillPaint.color = primaryColor.toArgb()
      canvas.drawRect(w * 0.36f, h * 0.10f, w * 0.64f, h * 0.21f, fillPaint)
      fillPaint.color = android.graphics.Color.parseColor("#1B1F2B")
      canvas.drawCircle(w * 0.39f, h * 0.42f, w * 0.05f, fillPaint)
      canvas.drawCircle(w * 0.61f, h * 0.42f, w * 0.05f, fillPaint)
    }
  }
  return bmp
}

fun createDestinationPinBitmap(
  primaryColor: Color,
  accentColor: Color,
  sizePx: Int = 112,
): Bitmap {
  val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  val w = sizePx.toFloat()
  val h = sizePx.toFloat()
  val cx = w / 2f

  val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
  val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = w * 0.06f
    color = android.graphics.Color.WHITE
  }

  val pinPath = Path().apply {
    moveTo(cx, h * 0.92f)
    quadTo(w * 0.16f, h * 0.56f, w * 0.18f, h * 0.36f)
    arcTo(RectF(w * 0.18f, h * 0.08f, w * 0.82f, h * 0.64f), 180f, 180f, false)
    quadTo(w * 0.84f, h * 0.56f, cx, h * 0.92f)
    close()
  }

  fillPaint.color = primaryColor.toArgb()
  canvas.drawPath(pinPath, fillPaint)
  canvas.drawPath(pinPath, strokePaint)
  fillPaint.color = accentColor.toArgb()
  canvas.drawCircle(cx, h * 0.36f, w * 0.14f, fillPaint)
  return bmp
}
