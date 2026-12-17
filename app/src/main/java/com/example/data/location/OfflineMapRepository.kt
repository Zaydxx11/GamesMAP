package com.example.data.location

import android.content.Context
import com.example.data.local.AppDao
import com.example.data.local.OfflineRegionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import java.nio.charset.StandardCharsets

class OfflineMapRepository(
  private val context: Context,
  private val dao: AppDao,
  private val scope: CoroutineScope,
) {
  private val offlineManager: OfflineManager by lazy {
    MapLibre.getInstance(context.applicationContext)
    OfflineManager.getInstance(context.applicationContext)
  }

  fun downloadRegion(
    name: String,
    centerLat: Double,
    centerLon: Double,
    radiusDegrees: Double = 0.04,
    minZoom: Double = 10.0,
    maxZoom: Double = 15.0,
    onErrorMessage: (String) -> Unit,
  ) {
    val minLat = (centerLat - radiusDegrees).coerceIn(-85.0, 85.0)
    val maxLat = (centerLat + radiusDegrees).coerceIn(-85.0, 85.0)
    val minLon = (centerLon - radiusDegrees).coerceIn(-180.0, 180.0)
    val maxLon = (centerLon + radiusDegrees).coerceIn(-180.0, 180.0)

    scope.launch(Dispatchers.IO) {
      val localId = dao.insertOfflineRegion(
        OfflineRegionEntity(
          name = name,
          minLat = minLat,
          minLon = minLon,
          maxLat = maxLat,
          maxLon = maxLon,
          minZoom = minZoom,
          maxZoom = maxZoom,
          progressPercent = 0,
          status = "DOWNLOADING",
        )
      )

      val bounds = LatLngBounds.Builder()
        .include(LatLng(minLat, minLon))
        .include(LatLng(maxLat, maxLon))
        .build()

      val definition = OfflineTilePyramidRegionDefinition(
        "https://tiles.openfreemap.org/styles/liberty",
        bounds,
        minZoom,
        maxZoom,
        context.resources.displayMetrics.density,
      )

      val metadata = """{"name":"${name.replace("\"", "")}"}""".toByteArray(StandardCharsets.UTF_8)

      scope.launch(Dispatchers.Main) {
        offlineManager.createOfflineRegion(
          definition,
          metadata,
          object : OfflineManager.CreateOfflineRegionCallback {
            override fun onCreate(offlineRegion: OfflineRegion) {
              val mapLibreId = offlineRegion.id
              offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                override fun onStatusChanged(status: OfflineRegionStatus) {
                  val pct = if (status.requiredResourceCount > 0) {
                    ((100.0 * status.completedResourceCount) / status.requiredResourceCount)
                      .toInt()
                      .coerceIn(0, 100)
                  } else {
                    0
                  }
                  val stateText = if (status.isComplete) "READY" else "DOWNLOADING"
                  scope.launch(Dispatchers.IO) {
                    dao.updateOfflineRegionProgress(localId, mapLibreId, pct, stateText)
                  }
                  if (status.isComplete) {
                    offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                  }
                }

                override fun onError(error: OfflineRegionError) {
                  scope.launch(Dispatchers.IO) {
                    dao.updateOfflineRegionProgress(localId, mapLibreId, 0, "ERROR")
                  }
                  onErrorMessage(error.message)
                }

                override fun mapboxTileCountLimitExceeded(limit: Long) {
                  scope.launch(Dispatchers.IO) {
                    dao.updateOfflineRegionProgress(localId, mapLibreId, 0, "LIMIT")
                  }
                  onErrorMessage("Offline tile limit exceeded ($limit tiles)")
                }
              })
              offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
            }

            override fun onError(error: String) {
              scope.launch(Dispatchers.IO) {
                dao.updateOfflineRegionProgress(localId, -1L, 0, "ERROR")
              }
              onErrorMessage(error)
            }
          },
        )
      }
    }
  }

  fun deleteRegion(entity: OfflineRegionEntity) {
    scope.launch(Dispatchers.IO) {
      dao.deleteOfflineRegion(entity.id)
    }
    if (entity.regionIdOnMapLibre >= 0L) {
      offlineManager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
        override fun onList(offlineRegions: Array<OfflineRegion>?) {
          val match = offlineRegions?.firstOrNull { it.id == entity.regionIdOnMapLibre } ?: return
          match.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
            override fun onDelete() = Unit
            override fun onError(error: String) = Unit
          })
        }

        override fun onError(error: String) = Unit
      })
    }
  }
}
