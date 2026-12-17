package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class PhotonResponse(
  val features: List<PhotonFeature> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class PhotonFeature(
  val geometry: PhotonGeometry? = null,
  val properties: PhotonProperties? = null,
)

@JsonClass(generateAdapter = true)
data class PhotonGeometry(
  val coordinates: List<Double> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class PhotonProperties(
  val name: String? = null,
  val street: String? = null,
  val housenumber: String? = null,
  val city: String? = null,
  val state: String? = null,
  val country: String? = null,
  @Json(name = "osm_key") val osmKey: String? = null,
  @Json(name = "osm_value") val osmValue: String? = null,
)

@JsonClass(generateAdapter = true)
data class NominatimReverseResponse(
  @Json(name = "display_name") val displayName: String? = null,
  val name: String? = null,
)

interface PhotonApi {
  @GET("api/")
  suspend fun searchPlaces(
    @Query("q") query: String,
    @Query("limit") limit: Int = 10,
    @Query("lat") lat: Double? = null,
    @Query("lon") lon: Double? = null,
  ): PhotonResponse
}

interface NominatimApi {
  @GET("reverse")
  suspend fun reverseGeocode(
    @Query("lat") lat: Double,
    @Query("lon") lon: Double,
    @Query("format") format: String = "json",
  ): NominatimReverseResponse
}

data class PlaceSearchResult(
  val id: String,
  val name: String,
  val subtitle: String,
  val latitude: Double,
  val longitude: Double,
  val category: String,
)

class GeocodingRepository(
  private val photonApi: PhotonApi = NetworkClient.photonApi,
  private val nominatimApi: NominatimApi = NetworkClient.nominatimApi,
) {
  suspend fun search(query: String, biasLat: Double?, biasLon: Double?): Result<List<PlaceSearchResult>> =
    runCatching {
      val trimmed = query.trim()
      if (trimmed.isBlank()) return@runCatching emptyList()
      val response = photonApi.searchPlaces(
        query = trimmed,
        limit = 10,
        lat = biasLat,
        lon = biasLon,
      )
      response.features.mapNotNull { feature ->
        val coords = feature.geometry?.coordinates ?: return@mapNotNull null
        if (coords.size < 2) return@mapNotNull null
        val lon = coords[0]
        val lat = coords[1]
        val props = feature.properties
        val primary = props?.name?.takeIf { it.isNotBlank() }
          ?: listOfNotNull(props?.housenumber, props?.street).joinToString(" ").takeIf { it.isNotBlank() }
          ?: "${"%.4f".format(lat)}, ${"%.4f".format(lon)}"
        val subtitleParts = listOfNotNull(
          props?.street?.takeIf { it != primary },
          props?.city,
          props?.state,
          props?.country,
        ).distinct()
        PlaceSearchResult(
          id = "${lat}_${lon}_${primary}",
          name = primary,
          subtitle = subtitleParts.joinToString(", ").ifBlank { "Coordinates: ${"%.4f".format(lat)}, ${"%.4f".format(lon)}" },
          latitude = lat,
          longitude = lon,
          category = props?.osmValue ?: props?.osmKey ?: "place",
        )
      }
    }

  suspend fun reverseGeocode(lat: Double, lon: Double): Result<PlaceSearchResult> =
    runCatching {
      val resp = nominatimApi.reverseGeocode(lat = lat, lon = lon)
      val display = resp.displayName ?: "${"%.5f".format(lat)}, ${"%.5f".format(lon)}"
      val shortName = resp.name?.takeIf { it.isNotBlank() } ?: display.substringBefore(",").trim()
      PlaceSearchResult(
        id = "pin_${lat}_${lon}",
        name = shortName,
        subtitle = display,
        latitude = lat,
        longitude = lon,
        category = "pin",
      )
    }
}
