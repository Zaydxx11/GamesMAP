package com.example.data.network

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

enum class TravelMode(val osrmProfile: String, val label: String) {
  DRIVING("driving", "Drive"),
  WALKING("walking", "Walk"),
  CYCLING("cycling", "Cycle"),
}

@JsonClass(generateAdapter = true)
data class OsrmRouteResponse(
  val code: String = "",
  val routes: List<OsrmRouteDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OsrmRouteDto(
  val distance: Double = 0.0,
  val duration: Double = 0.0,
  val geometry: OsrmGeometryDto? = null,
  val legs: List<OsrmLegDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OsrmGeometryDto(
  val coordinates: List<List<Double>> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OsrmLegDto(
  val summary: String? = null,
  val distance: Double = 0.0,
  val duration: Double = 0.0,
  val steps: List<OsrmStepDto> = emptyList(),
  val annotation: OsrmAnnotationDto? = null,
)

@JsonClass(generateAdapter = true)
data class OsrmAnnotationDto(
  val speed: List<Double>? = null,
)

@JsonClass(generateAdapter = true)
data class OsrmStepDto(
  val distance: Double = 0.0,
  val duration: Double = 0.0,
  val name: String? = null,
  val maneuver: OsrmManeuverDto? = null,
)

@JsonClass(generateAdapter = true)
data class OsrmManeuverDto(
  val type: String? = null,
  val modifier: String? = null,
  val location: List<Double> = emptyList(),
)

interface OsrmApi {
  @GET("route/v1/{profile}/{coordinates}")
  suspend fun calculateRoutes(
    @Path("profile") profile: String,
    @Path("coordinates") coordinates: String,
    @Query("alternatives") alternatives: Boolean = true,
    @Query("steps") steps: Boolean = true,
    @Query("geometries") geometries: String = "geojson",
    @Query("overview") overview: String = "full",
    @Query("annotations") annotations: Boolean = true,
  ): OsrmRouteResponse
}

data class RoutePoint(val latitude: Double, val longitude: Double)

data class RouteStep(
  val instruction: String,
  val streetName: String,
  val distanceMeters: Double,
  val durationSeconds: Double,
  val maneuverType: String,
  val maneuverModifier: String?,
  val location: RoutePoint,
)

data class SpeedSegment(
  val start: RoutePoint,
  val end: RoutePoint,
  val speedKmh: Double,
)

data class CalculatedRoute(
  val id: String,
  val summary: String,
  val distanceMeters: Double,
  val durationSeconds: Double,
  val coordinates: List<RoutePoint>,
  val steps: List<RouteStep>,
  val speedSegments: List<SpeedSegment>,
)

class RoutingRepository(
  private val osrmApi: OsrmApi = NetworkClient.osrmApi,
) {
  suspend fun getRoutes(
    originLat: Double,
    originLon: Double,
    destLat: Double,
    destLon: Double,
    mode: TravelMode,
  ): Result<List<CalculatedRoute>> =
    runCatching {
      val coords = "$originLon,$originLat;$destLon,$destLat"
      val response = osrmApi.calculateRoutes(
        profile = mode.osrmProfile,
        coordinates = coords,
      )
      if (response.code != "Ok" || response.routes.isEmpty()) {
        error("No route found between these coordinates (${response.code}).")
      }
      response.routes.mapIndexed { idx, dto ->
        val points = dto.geometry?.coordinates
          ?.filter { it.size >= 2 }
          ?.map { RoutePoint(latitude = it[1], longitude = it[0]) }
          ?: emptyList()
        val firstLeg = dto.legs.firstOrNull()
        val steps = firstLeg?.steps?.map { stepDto ->
          val loc = stepDto.maneuver?.location
          val pt = if (loc != null && loc.size >= 2) {
            RoutePoint(latitude = loc[1], longitude = loc[0])
          } else {
            points.firstOrNull() ?: RoutePoint(originLat, originLon)
          }
          val mType = stepDto.maneuver?.type ?: "continue"
          val mMod = stepDto.maneuver?.modifier
          val street = stepDto.name?.takeIf { it.isNotBlank() } ?: "the road"
          RouteStep(
            instruction = formatInstruction(mType, mMod, street),
            streetName = street,
            distanceMeters = stepDto.distance,
            durationSeconds = stepDto.duration,
            maneuverType = mType,
            maneuverModifier = mMod,
            location = pt,
          )
        } ?: emptyList()

        val speeds = firstLeg?.annotation?.speed ?: emptyList()
        val speedSegments = buildList {
          for (i in 0 until minOf(points.size - 1, speeds.size)) {
            add(
              SpeedSegment(
                start = points[i],
                end = points[i + 1],
                speedKmh = speeds[i] * 3.6,
              )
            )
          }
        }

        // OSRM public demo sometimes returns car-duration for walking/cycling; adjust realistic pace if needed?
        // Actually keep OSRM's real duration when walking/cycling differs, or use OSRM directly without faking!
        val summary = firstLeg?.summary?.takeIf { it.isNotBlank() }
          ?: if (idx == 0) "Fastest Route" else "Alternative ${idx + 1}"

        CalculatedRoute(
          id = "route_$idx",
          summary = summary,
          distanceMeters = dto.distance,
          durationSeconds = dto.duration,
          coordinates = points,
          steps = steps,
          speedSegments = speedSegments,
        )
      }
    }

  private fun formatInstruction(type: String, modifier: String?, street: String): String {
    val mod = modifier?.replace("_", " ") ?: ""
    return when (type) {
      "depart" -> "Head ${mod.ifBlank { "forward" }} on $street"
      "arrive" -> "Arrive at your destination"
      "turn" -> "Turn $mod onto $street"
      "new name" -> "Continue onto $street"
      "merge" -> "Merge $mod onto $street"
      "on ramp" -> "Take ramp $mod onto $street"
      "off ramp" -> "Take exit $mod toward $street"
      "fork" -> "Keep $mod onto $street"
      "end of road" -> "At end of road, turn $mod onto $street"
      "roundabout", "rotary" -> "Enter roundabout and exit onto $street"
      "continue" -> "Continue ${mod.ifBlank { "straight" }} on $street"
      else -> "${type.replaceFirstChar { it.uppercase() }} $mod on $street".trim()
    }
  }
}
