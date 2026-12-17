package com.example.theme.mapstyle

import com.example.theme.model.GameThemeId
import com.example.theme.model.GameThemeSpec
import com.example.theme.model.MapColorOverrides
import org.json.JSONArray
import org.json.JSONObject

object MapLibreStyleBuilder {

  fun buildStyleJson(
    theme: GameThemeSpec,
    isNightMode: Boolean,
    overrides: MapColorOverrides = MapColorOverrides(),
  ): String {
    val p = theme.effectiveMapPalette(isNightMode, overrides)
    val lineCap =
      when (theme.id) {
        GameThemeId.MINECRAFT,
        GameThemeId.ROBLOX,
        GameThemeId.CYBERPUNK -> "square"
        else -> "round"
      }
    val lineJoin =
      when (theme.id) {
        GameThemeId.MINECRAFT,
        GameThemeId.CYBERPUNK -> "miter"
        else -> "round"
      }

    val root = JSONObject()
    root.put("version", 8)
    root.put("name", "gameverse_${theme.id.storageKey}_${if (isNightMode) "night" else "day"}")

    val sources = JSONObject()
    val openMapTiles = JSONObject().apply {
      put("type", "vector")
      put("url", "https://tiles.openfreemap.org/planet")
    }
    sources.put("openmaptiles", openMapTiles)
    root.put("sources", sources)
    root.put("glyphs", "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf")

    val layers = JSONArray()

    // 1. Background terrain
    layers.put(
      JSONObject().apply {
        put("id", "background")
        put("type", "background")
        put("paint", JSONObject().apply { put("background-color", p.backgroundHex) })
      }
    )

    // 2. Landcover grass & wood
    layers.put(
      fillLayer(
        id = "landcover_grass",
        sourceLayer = "landcover",
        filter = jsonArray("==", "class", "grass"),
        color = p.landcoverGrassHex,
        opacity = 0.85,
      )
    )
    layers.put(
      fillLayer(
        id = "landcover_wood",
        sourceLayer = "landcover",
        filter = jsonArray("==", "class", "wood"),
        color = p.landcoverWoodHex,
        opacity = 0.9,
      )
    )

    // 3. Parks
    layers.put(
      fillLayer(
        id = "park_fill",
        sourceLayer = "park",
        filter = null,
        color = p.parkHex,
        opacity = 0.78,
      )
    )

    // 4. Water & Waterways
    layers.put(
      fillLayer(
        id = "water_fill",
        sourceLayer = "water",
        filter = null,
        color = p.waterHex,
        opacity = 1.0,
      )
    )
    layers.put(
      JSONObject().apply {
        put("id", "waterway_line")
        put("type", "line")
        put("source", "openmaptiles")
        put("source-layer", "waterway")
        put("paint", JSONObject().apply {
          put("line-color", p.waterwayHex)
          put("line-width", zoomLineWidth(1.2, 4.5))
        })
      }
    )

    // 5. Aeroway
    layers.put(
      fillLayer(
        id = "aeroway_fill",
        sourceLayer = "aeroway",
        filter = null,
        color = p.primaryCasingHex,
        opacity = 0.65,
      )
    )

    // 6. Rail
    layers.put(
      JSONObject().apply {
        put("id", "road_rail")
        put("type", "line")
        put("source", "openmaptiles")
        put("source-layer", "transportation")
        put("filter", jsonArray("==", "class", "rail"))
        put("paint", JSONObject().apply {
          put("line-color", p.railHex)
          put("line-width", 1.8)
          put("line-dasharray", JSONArray(listOf(3.0, 2.0)))
        })
      }
    )

    // 7. Paths & Cycleways
    layers.put(
      JSONObject().apply {
        put("id", "road_path")
        put("type", "line")
        put("source", "openmaptiles")
        put("source-layer", "transportation")
        put("filter", jsonArray("in", "class", "path", "track", "footway", "cycleway"))
        put("layout", JSONObject().apply {
          put("line-cap", lineCap)
          put("line-join", lineJoin)
        })
        put("paint", JSONObject().apply {
          put("line-color", p.pathHex)
          put("line-width", zoomLineWidth(0.8, 3.0))
          if (theme.dashedMinorRoads) {
            put("line-dasharray", JSONArray(listOf(2.0, 1.5)))
          }
        })
      }
    )

    // 8. Minor roads (casing + fill)
    val minorFilter = jsonArray("in", "class", "tertiary", "minor", "service")
    layers.put(
      roadLineLayer(
        id = "road_minor_casing",
        filter = minorFilter,
        color = p.primaryCasingHex,
        widthStops = zoomLineWidth(1.5, 11.0),
        lineCap = lineCap,
        lineJoin = lineJoin,
        dashed = false,
      )
    )
    layers.put(
      roadLineLayer(
        id = "road_minor",
        filter = minorFilter,
        color = p.minorRoadHex,
        widthStops = zoomLineWidth(0.9, 8.0),
        lineCap = lineCap,
        lineJoin = lineJoin,
        dashed = theme.id == GameThemeId.MINECRAFT,
      )
    )

    // 9. Primary & Secondary roads
    val primaryFilter = jsonArray("in", "class", "primary", "secondary")
    layers.put(
      roadLineLayer(
        id = "road_primary_casing",
        filter = primaryFilter,
        color = p.primaryCasingHex,
        widthStops = zoomLineWidth(2.6, 15.0),
        lineCap = lineCap,
        lineJoin = lineJoin,
        dashed = false,
      )
    )
    layers.put(
      roadLineLayer(
        id = "road_primary",
        filter = primaryFilter,
        color = p.primaryRoadHex,
        widthStops = zoomLineWidth(1.6, 11.5),
        lineCap = lineCap,
        lineJoin = lineJoin,
        dashed = false,
      )
    )

    // 10. Motorways & Trunks
    val motorwayFilter = jsonArray("in", "class", "motorway", "trunk")
    layers.put(
      roadLineLayer(
        id = "road_motorway_casing",
        filter = motorwayFilter,
        color = p.motorwayCasingHex,
        widthStops = zoomLineWidth(3.6, 19.0),
        lineCap = lineCap,
        lineJoin = lineJoin,
        dashed = false,
      )
    )
    layers.put(
      roadLineLayer(
        id = "road_motorway",
        filter = motorwayFilter,
        color = p.motorwayHex,
        widthStops = zoomLineWidth(2.2, 14.5),
        lineCap = lineCap,
        lineJoin = lineJoin,
        dashed = false,
      )
    )

    // 11. Buildings (2D footprint + optional 3D extrusion for block/cyber/urban themes)
    layers.put(
      JSONObject().apply {
        put("id", "building_flat")
        put("type", "fill")
        put("source", "openmaptiles")
        put("source-layer", "building")
        put("minzoom", 13)
        put("paint", JSONObject().apply {
          put("fill-color", p.buildingHex)
          put("fill-outline-color", p.buildingOutlineHex)
          put("fill-opacity", if (theme.use3dBuildings) 0.55 else 0.88)
        })
      }
    )

    if (theme.use3dBuildings) {
      layers.put(
        JSONObject().apply {
          put("id", "building_3d")
          put("type", "fill-extrusion")
          put("source", "openmaptiles")
          put("source-layer", "building")
          put("minzoom", 14.5)
          put("paint", JSONObject().apply {
            put("fill-extrusion-color", p.buildingHex)
            put("fill-extrusion-opacity", 0.82)
            put(
              "fill-extrusion-height",
              JSONArray().apply {
                put("*")
                put(JSONArray().apply {
                  put("coalesce")
                  put(JSONArray().apply { put("get"); put("render_height") })
                  put(12)
                })
                put(theme.buildingHeightScale.toDouble())
              },
            )
            put(
              "fill-extrusion-base",
              JSONArray().apply {
                put("coalesce")
                put(JSONArray().apply { put("get"); put("render_min_height") })
                put(0)
              },
            )
          })
        }
      )
    }

    // 12. Road labels
    layers.put(
      JSONObject().apply {
        put("id", "road_labels")
        put("type", "symbol")
        put("source", "openmaptiles")
        put("source-layer", "transportation_name")
        put("minzoom", 13)
        put("layout", JSONObject().apply {
          put("symbol-placement", "line")
          put("text-field", "{name}")
          put("text-font", JSONArray(listOf("Noto Sans Bold")))
          put("text-size", 11)
          put("text-letter-spacing", if (theme.id == GameThemeId.CYBERPUNK) 0.14 else 0.05)
          if (theme.uppercaseMapLabels) {
            put("text-transform", "uppercase")
          }
        })
        put("paint", JSONObject().apply {
          put("text-color", p.labelTextHex)
          put("text-halo-color", p.labelHaloHex)
          put("text-halo-width", 2.0)
        })
      }
    )

    // 13. Place labels (cities, towns, neighborhoods)
    layers.put(
      JSONObject().apply {
        put("id", "place_labels")
        put("type", "symbol")
        put("source", "openmaptiles")
        put("source-layer", "place")
        put("layout", JSONObject().apply {
          put("text-field", "{name}")
          put("text-font", JSONArray(listOf("Noto Sans Bold")))
          put("text-size", JSONObject().apply {
            put("stops", JSONArray().apply {
              put(JSONArray(listOf(4, 11)))
              put(JSONArray(listOf(10, 15)))
              put(JSONArray(listOf(14, 18)))
            })
          })
          put("text-letter-spacing", if (theme.id == GameThemeId.CYBERPUNK || theme.id == GameThemeId.AMONG_US) 0.12 else 0.03)
          if (theme.uppercaseMapLabels) {
            put("text-transform", "uppercase")
          }
        })
        put("paint", JSONObject().apply {
          put("text-color", p.labelTextHex)
          put("text-halo-color", p.labelHaloHex)
          put("text-halo-width", 2.4)
        })
      }
    )

    // 14. POI labels
    layers.put(
      JSONObject().apply {
        put("id", "poi_labels")
        put("type", "symbol")
        put("source", "openmaptiles")
        put("source-layer", "poi")
        put("minzoom", 15)
        put("layout", JSONObject().apply {
          put("text-field", "{name}")
          put("text-font", JSONArray(listOf("Noto Sans Regular")))
          put("text-size", 10.5)
          put("text-max-width", 8)
        })
        put("paint", JSONObject().apply {
          put("text-color", p.labelTextHex)
          put("text-halo-color", p.labelHaloHex)
          put("text-halo-width", 1.8)
        })
      }
    )

    root.put("layers", layers)
    return root.toString()
  }

  private fun fillLayer(
    id: String,
    sourceLayer: String,
    filter: JSONArray?,
    color: String,
    opacity: Double,
  ): JSONObject =
    JSONObject().apply {
      put("id", id)
      put("type", "fill")
      put("source", "openmaptiles")
      put("source-layer", sourceLayer)
      if (filter != null) put("filter", filter)
      put("paint", JSONObject().apply {
        put("fill-color", color)
        put("fill-opacity", opacity)
      })
    }

  private fun roadLineLayer(
    id: String,
    filter: JSONArray,
    color: String,
    widthStops: JSONObject,
    lineCap: String,
    lineJoin: String,
    dashed: Boolean,
  ): JSONObject =
    JSONObject().apply {
      put("id", id)
      put("type", "line")
      put("source", "openmaptiles")
      put("source-layer", "transportation")
      put("filter", filter)
      put("layout", JSONObject().apply {
        put("line-cap", lineCap)
        put("line-join", lineJoin)
      })
      put("paint", JSONObject().apply {
        put("line-color", color)
        put("line-width", widthStops)
        if (dashed) {
          put("line-dasharray", JSONArray(listOf(1.5, 1.0)))
        }
      })
    }

  private fun zoomLineWidth(minWidth: Double, maxWidth: Double): JSONObject =
    JSONObject().apply {
      put("base", 1.45)
      put("stops", JSONArray().apply {
        put(JSONArray(listOf(9, minWidth)))
        put(JSONArray(listOf(17, maxWidth)))
      })
    }

  private fun jsonArray(vararg items: Any): JSONArray =
    JSONArray().apply { items.forEach { put(it) } }
}
