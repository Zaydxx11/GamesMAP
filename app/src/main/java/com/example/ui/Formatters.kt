package com.example.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {
  fun formatDistance(meters: Double): String {
    return if (meters >= 1000.0) {
      val km = meters / 1000.0
      if (km >= 10.0) "${km.roundToInt()} km" else String.format(Locale.US, "%.1f km", km)
    } else {
      "${meters.roundToInt()} m"
    }
  }

  fun formatDuration(seconds: Double): String {
    val totalMinutes = (seconds / 60.0).roundToInt().coerceAtLeast(1)
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60
    return if (hours > 0) "${hours}h ${mins}m" else "$mins min"
  }

  fun formatEtaClock(durationSeconds: Double): String {
    val arrivalMillis = System.currentTimeMillis() + (durationSeconds * 1000.0).toLong()
    val fmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    return fmt.format(Date(arrivalMillis))
  }
}
