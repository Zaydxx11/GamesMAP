package com.example.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class LocationFix(
  val latitude: Double,
  val longitude: Double,
  val bearing: Float,
  val speedMps: Float,
  val accuracyMeters: Float,
)

class LocationTracker(private val context: Context) {

  private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

  fun hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(
      context,
      android.Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
      context,
      android.Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  fun observeLocationUpdates(): Flow<LocationFix> = callbackFlow {
    if (!hasLocationPermission()) {
      close()
      return@callbackFlow
    }

    fusedClient.lastLocation.addOnSuccessListener { loc ->
      if (loc != null) {
        trySend(
          LocationFix(
            latitude = loc.latitude,
            longitude = loc.longitude,
            bearing = if (loc.hasBearing()) loc.bearing else 0f,
            speedMps = if (loc.hasSpeed()) loc.speed else 0f,
            accuracyMeters = loc.accuracy,
          )
        )
      }
    }

    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2500L)
      .setMinUpdateIntervalMillis(1200L)
      .setMinUpdateDistanceMeters(3f)
      .build()

    val callback = object : LocationCallback() {
      override fun onLocationResult(result: LocationResult) {
        val loc = result.lastLocation ?: return
        trySend(
          LocationFix(
            latitude = loc.latitude,
            longitude = loc.longitude,
            bearing = if (loc.hasBearing()) loc.bearing else 0f,
            speedMps = if (loc.hasSpeed()) loc.speed else 0f,
            accuracyMeters = loc.accuracy,
          )
        )
      }
    }

    fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    awaitClose { fusedClient.removeLocationUpdates(callback) }
  }
}

object GeoMath {
  fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return r * c
  }
}
