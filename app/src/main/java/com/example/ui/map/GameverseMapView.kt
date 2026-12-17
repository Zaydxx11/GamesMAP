package com.example.ui.map

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.location.LocationFix
import com.example.data.network.CalculatedRoute
import com.example.data.network.PlaceSearchResult
import com.example.data.network.RoutePoint
import com.example.theme.artwork.createDestinationPinBitmap
import com.example.theme.artwork.createNavCharacterBitmap
import com.example.theme.mapstyle.MapLibreStyleBuilder
import com.example.theme.model.GameThemeSpec
import com.example.theme.model.MapColorOverrides
import com.example.theme.model.NavCharacterId
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

private const val SRC_ALT_ROUTE = "gv_alt_route_src"
private const val SRC_MAIN_ROUTE = "gv_main_route_src"
private const val SRC_SPEED_FLOW = "gv_speed_flow_src"
private const val SRC_DEST_PIN = "gv_dest_pin_src"
private const val SRC_USER_AVATAR = "gv_user_avatar_src"

private const val LYR_ALT_ROUTE = "gv_alt_route_lyr"
private const val LYR_ROUTE_GLOW = "gv_route_glow_lyr"
private const val LYR_ROUTE_MAIN = "gv_route_main_lyr"
private const val LYR_SPEED_FLOW = "gv_speed_flow_lyr"
private const val LYR_DEST_PIN = "gv_dest_pin_lyr"
private const val LYR_USER_AVATAR = "gv_user_avatar_lyr"

private const val ICON_USER_AVATAR = "gv_user_avatar_icon"
private const val ICON_DEST_PIN = "gv_dest_pin_icon"

class MapController {
  internal var map: MapLibreMap? = null

  fun zoomIn() {
    map?.easeCamera(CameraUpdateFactory.zoomIn(), 280)
  }

  fun zoomOut() {
    map?.easeCamera(CameraUpdateFactory.zoomOut(), 280)
  }

  fun resetNorth() {
    val m = map ?: return
    val current = m.cameraPosition
    val next = CameraPosition.Builder(current).bearing(0.0).tilt(0.0).build()
    m.animateCamera(CameraUpdateFactory.newCameraPosition(next), 400)
  }

  fun animateTo(lat: Double, lon: Double, zoom: Double = 15.5, bearing: Double = 0.0, tilt: Double = 0.0) {
    val m = map ?: return
    val pos = CameraPosition.Builder()
      .target(LatLng(lat, lon))
      .zoom(zoom)
      .bearing(bearing)
      .tilt(tilt)
      .build()
    m.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 550)
  }

  fun fitRoute(points: List<RoutePoint>) {
    val m = map ?: return
    if (points.size < 2) return
    val builder = LatLngBounds.Builder()
    points.forEach { builder.include(LatLng(it.latitude, it.longitude)) }
    m.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 120), 650)
  }
}

@Composable
fun GameverseMapView(
  theme: GameThemeSpec,
  isNightMode: Boolean,
  colorOverrides: MapColorOverrides,
  characterId: NavCharacterId,
  currentLocation: LocationFix?,
  destination: PlaceSearchResult?,
  routes: List<CalculatedRoute>,
  selectedRouteIndex: Int,
  isNavigating: Boolean,
  followUserLocation: Boolean,
  showSpeedOverlay: Boolean,
  mapController: MapController,
  onUserPan: () -> Unit,
  onCameraIdleCenter: (Double, Double) -> Unit,
  onMapLongClick: (Double, Double) -> Unit,
  onStyleLoadingChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current

  val currentOnUserPan by rememberUpdatedState(onUserPan)
  val currentOnCameraIdle by rememberUpdatedState(onCameraIdleCenter)
  val currentOnLongClick by rememberUpdatedState(onMapLongClick)
  val currentOnStyleLoading by rememberUpdatedState(onStyleLoadingChange)

  val mapView = remember {
    MapLibre.getInstance(context.applicationContext)
    MapView(context).apply { onCreate(Bundle()) }
  }

  var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
  var activeStyle by remember { mutableStateOf<Style?>(null) }
  var hasCenteredInitialGps by remember { mutableStateOf(false) }

  val styleJson = remember(theme.id, isNightMode, colorOverrides) {
    MapLibreStyleBuilder.buildStyleJson(theme, isNightMode, colorOverrides)
  }

  // Forward lifecycle events properly
  DisposableEffect(lifecycleOwner, mapView) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> mapView.onStart()
        Lifecycle.Event.ON_RESUME -> mapView.onResume()
        Lifecycle.Event.ON_PAUSE -> mapView.onPause()
        Lifecycle.Event.ON_STOP -> mapView.onStop()
        Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      mapView.onDestroy()
    }
  }

  // Initialize map instance once
  LaunchedEffect(mapView) {
    mapView.getMapAsync { map ->
      mapInstance = map
      mapController.map = map
      map.uiSettings.isCompassEnabled = false
      map.uiSettings.isAttributionEnabled = false
      map.uiSettings.isLogoEnabled = false

      map.cameraPosition = CameraPosition.Builder()
        .target(LatLng(37.7749, -122.4194))
        .zoom(12.5)
        .build()

      map.addOnCameraMoveStartedListener { reason ->
        if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
          currentOnUserPan()
        }
      }

      map.addOnCameraIdleListener {
        val target = map.cameraPosition.target ?: return@addOnCameraIdleListener
        currentOnCameraIdle(target.latitude, target.longitude)
      }

      map.addOnMapLongClickListener { latLng ->
        currentOnLongClick(latLng.latitude, latLng.longitude)
        true
      }
    }
  }

  // Apply theme Style JSON dynamically whenever theme/day-night/colors change without interrupting navigation
  LaunchedEffect(mapInstance, styleJson) {
    val map = mapInstance ?: return@LaunchedEffect
    currentOnStyleLoading(true)
    map.setStyle(Style.Builder().fromJson(styleJson)) { loadedStyle ->
      ensureOverlayLayers(
        style = loadedStyle,
        theme = theme,
        isNightMode = isNightMode,
        overrides = colorOverrides,
        characterId = characterId,
      )
      activeStyle = loadedStyle
      updateOverlayGeoJson(
        style = loadedStyle,
        currentLocation = currentLocation,
        destination = destination,
        routes = routes,
        selectedRouteIndex = selectedRouteIndex,
        showSpeedOverlay = showSpeedOverlay,
      )
      currentOnStyleLoading(false)
    }
  }

  // Update character icon bitmap if user changes character without needing a full style reload
  LaunchedEffect(activeStyle, characterId, theme.id, isNightMode, colorOverrides) {
    val style = activeStyle ?: return@LaunchedEffect
    if (!style.isFullyLoaded) return@LaunchedEffect
    val uiPalette = theme.effectiveUiPalette(isNightMode, colorOverrides)
    style.addImage(
      ICON_USER_AVATAR,
      createNavCharacterBitmap(characterId, uiPalette.primary, uiPalette.secondary),
    )
    style.addImage(
      ICON_DEST_PIN,
      createDestinationPinBitmap(uiPalette.secondary, uiPalette.primary),
    )
  }

  // Update live GPS cursor, route GeoJSON, speed overlay, and destination pin
  LaunchedEffect(activeStyle, currentLocation, destination, routes, selectedRouteIndex, showSpeedOverlay) {
    val style = activeStyle ?: return@LaunchedEffect
    if (!style.isFullyLoaded) return@LaunchedEffect
    updateOverlayGeoJson(
      style = style,
      currentLocation = currentLocation,
      destination = destination,
      routes = routes,
      selectedRouteIndex = selectedRouteIndex,
      showSpeedOverlay = showSpeedOverlay,
    )
  }

  // Follow user GPS smoothly
  LaunchedEffect(mapInstance, currentLocation, followUserLocation, isNavigating) {
    val map = mapInstance ?: return@LaunchedEffect
    val loc = currentLocation ?: return@LaunchedEffect
    if (followUserLocation || !hasCenteredInitialGps) {
      hasCenteredInitialGps = true
      val targetZoom = if (isNavigating) 17.2 else maxOf(map.cameraPosition.zoom, 15.0)
      val tilt = if (isNavigating) 48.0 else if (theme.use3dBuildings) 32.0 else 0.0
      val bearing = if (isNavigating) loc.bearing.toDouble() else map.cameraPosition.bearing
      map.animateCamera(
        CameraUpdateFactory.newCameraPosition(
          CameraPosition.Builder()
            .target(LatLng(loc.latitude, loc.longitude))
            .zoom(targetZoom)
            .tilt(tilt)
            .bearing(bearing)
            .build()
        ),
        600,
      )
    }
  }

  // Fit route bounds when a new route is calculated (pre-navigation preview)
  LaunchedEffect(mapInstance, routes, selectedRouteIndex, isNavigating) {
    if (!isNavigating && routes.isNotEmpty()) {
      val pts = routes.getOrNull(selectedRouteIndex)?.coordinates ?: return@LaunchedEffect
      if (pts.size >= 2) {
        mapController.fitRoute(pts)
      }
    } else if (!isNavigating && routes.isEmpty() && destination != null) {
      mapController.animateTo(destination.latitude, destination.longitude, zoom = 14.5)
    }
  }

  AndroidView(
    factory = { mapView },
    modifier = modifier,
  )
}

private fun ensureOverlayLayers(
  style: Style,
  theme: GameThemeSpec,
  isNightMode: Boolean,
  overrides: MapColorOverrides,
  characterId: NavCharacterId,
) {
  val mapPalette = theme.effectiveMapPalette(isNightMode, overrides)
  val uiPalette = theme.effectiveUiPalette(isNightMode, overrides)

  style.addImage(
    ICON_USER_AVATAR,
    createNavCharacterBitmap(characterId, uiPalette.primary, uiPalette.secondary),
  )
  style.addImage(
    ICON_DEST_PIN,
    createDestinationPinBitmap(uiPalette.secondary, uiPalette.primary),
  )

  val emptyFc = """{"type":"FeatureCollection","features":[]}"""
  if (style.getSource(SRC_ALT_ROUTE) == null) style.addSource(GeoJsonSource(SRC_ALT_ROUTE, emptyFc))
  if (style.getSource(SRC_MAIN_ROUTE) == null) style.addSource(GeoJsonSource(SRC_MAIN_ROUTE, emptyFc))
  if (style.getSource(SRC_SPEED_FLOW) == null) style.addSource(GeoJsonSource(SRC_SPEED_FLOW, emptyFc))
  if (style.getSource(SRC_DEST_PIN) == null) style.addSource(GeoJsonSource(SRC_DEST_PIN, emptyFc))
  if (style.getSource(SRC_USER_AVATAR) == null) style.addSource(GeoJsonSource(SRC_USER_AVATAR, emptyFc))

  if (style.getLayer(LYR_ALT_ROUTE) == null) {
    style.addLayer(
      LineLayer(LYR_ALT_ROUTE, SRC_ALT_ROUTE).withProperties(
        PropertyFactory.lineColor(android.graphics.Color.parseColor(mapPalette.routeAltHex)),
        PropertyFactory.lineWidth(theme.routeLineWidth * 0.72f),
        PropertyFactory.lineOpacity(0.65f),
        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
      )
    )
  }

  if (style.getLayer(LYR_ROUTE_GLOW) == null) {
    style.addLayer(
      LineLayer(LYR_ROUTE_GLOW, SRC_MAIN_ROUTE).withProperties(
        PropertyFactory.lineColor(android.graphics.Color.parseColor(mapPalette.routeGlowHex)),
        PropertyFactory.lineWidth(theme.routeLineWidth * 1.75f),
        PropertyFactory.lineOpacity(0.45f),
        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
      )
    )
  }

  if (style.getLayer(LYR_ROUTE_MAIN) == null) {
    style.addLayer(
      LineLayer(LYR_ROUTE_MAIN, SRC_MAIN_ROUTE).withProperties(
        PropertyFactory.lineColor(android.graphics.Color.parseColor(mapPalette.routeLineHex)),
        PropertyFactory.lineWidth(theme.routeLineWidth),
        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
      )
    )
  }

  if (style.getLayer(LYR_SPEED_FLOW) == null) {
    style.addLayer(
      LineLayer(LYR_SPEED_FLOW, SRC_SPEED_FLOW).withProperties(
        PropertyFactory.lineColor(Expression.get("color")),
        PropertyFactory.lineWidth(theme.routeLineWidth * 0.55f),
        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
      )
    )
  }

  if (style.getLayer(LYR_DEST_PIN) == null) {
    style.addLayer(
      SymbolLayer(LYR_DEST_PIN, SRC_DEST_PIN).withProperties(
        PropertyFactory.iconImage(ICON_DEST_PIN),
        PropertyFactory.iconAllowOverlap(true),
        PropertyFactory.iconIgnorePlacement(true),
        PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
        PropertyFactory.iconSize(0.75f),
      )
    )
  }

  if (style.getLayer(LYR_USER_AVATAR) == null) {
    style.addLayer(
      SymbolLayer(LYR_USER_AVATAR, SRC_USER_AVATAR).withProperties(
        PropertyFactory.iconImage(ICON_USER_AVATAR),
        PropertyFactory.iconAllowOverlap(true),
        PropertyFactory.iconIgnorePlacement(true),
        PropertyFactory.iconRotate(Expression.get("bearing")),
        PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
        PropertyFactory.iconSize(0.85f),
      )
    )
  }
}

private fun updateOverlayGeoJson(
  style: Style,
  currentLocation: LocationFix?,
  destination: PlaceSearchResult?,
  routes: List<CalculatedRoute>,
  selectedRouteIndex: Int,
  showSpeedOverlay: Boolean,
) {
  // Alternative routes
  val altFeatures = JSONArray()
  routes.forEachIndexed { idx, route ->
    if (idx != selectedRouteIndex && route.coordinates.size >= 2) {
      altFeatures.put(lineFeature(route.coordinates))
    }
  }
  style.getSourceAs<GeoJsonSource>(SRC_ALT_ROUTE)?.setGeoJson(featureCollection(altFeatures))

  // Selected main route
  val mainRoute = routes.getOrNull(selectedRouteIndex)
  val mainFeatures = JSONArray()
  if (mainRoute != null && mainRoute.coordinates.size >= 2) {
    mainFeatures.put(lineFeature(mainRoute.coordinates))
  }
  style.getSourceAs<GeoJsonSource>(SRC_MAIN_ROUTE)?.setGeoJson(featureCollection(mainFeatures))

  // Real OSRM speed flow annotations along route
  val speedFeatures = JSONArray()
  if (showSpeedOverlay && mainRoute != null && mainRoute.speedSegments.isNotEmpty()) {
    mainRoute.speedSegments.forEach { seg ->
      val colorHex = when {
        seg.speedKmh >= 45.0 -> "#22C55E"
        seg.speedKmh >= 20.0 -> "#F59E0B"
        else -> "#EF4444"
      }
      speedFeatures.put(
        lineFeature(
          points = listOf(seg.start, seg.end),
          properties = JSONObject().apply { put("color", colorHex) },
        )
      )
    }
  }
  style.getSourceAs<GeoJsonSource>(SRC_SPEED_FLOW)?.setGeoJson(featureCollection(speedFeatures))

  // Destination marker
  val destFeatures = JSONArray()
  if (destination != null) {
    destFeatures.put(pointFeature(destination.latitude, destination.longitude, bearing = 0f))
  }
  style.getSourceAs<GeoJsonSource>(SRC_DEST_PIN)?.setGeoJson(featureCollection(destFeatures))

  // User navigation character marker
  val userFeatures = JSONArray()
  if (currentLocation != null) {
    userFeatures.put(pointFeature(currentLocation.latitude, currentLocation.longitude, currentLocation.bearing))
  }
  style.getSourceAs<GeoJsonSource>(SRC_USER_AVATAR)?.setGeoJson(featureCollection(userFeatures))
}

private fun featureCollection(features: JSONArray): String =
  JSONObject().apply {
    put("type", "FeatureCollection")
    put("features", features)
  }.toString()

private fun lineFeature(points: List<RoutePoint>, properties: JSONObject = JSONObject()): JSONObject {
  val coords = JSONArray()
  points.forEach { pt ->
    coords.put(JSONArray().apply {
      put(pt.longitude)
      put(pt.latitude)
    })
  }
  return JSONObject().apply {
    put("type", "Feature")
    put("properties", properties)
    put("geometry", JSONObject().apply {
      put("type", "LineString")
      put("coordinates", coords)
    })
  }
}

private fun pointFeature(lat: Double, lon: Double, bearing: Float): JSONObject =
  JSONObject().apply {
    put("type", "Feature")
    put("properties", JSONObject().apply {
      put("bearing", bearing.toDouble())
    })
    put("geometry", JSONObject().apply {
      put("type", "Point")
      put("coordinates", JSONArray().apply {
        put(lon)
        put(lat)
      })
    })
  }
