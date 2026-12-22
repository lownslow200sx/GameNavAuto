package com.gamenav.auto.core.network

import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.LaneDirection
import com.gamenav.auto.core.model.LaneInfo
import com.gamenav.auto.core.model.ManeuverType
import com.gamenav.auto.core.model.NavRoute
import com.gamenav.auto.core.model.RouteOptions
import com.gamenav.auto.core.model.RouteStep
import com.gamenav.auto.core.model.SearchPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class OsrmRoutingService(
    private val httpClient: OkHttpClient = PlaceSearchService.defaultHttpClient()
) {
    /**
     * Fetches driving routes (primary + alternatives, optional intermediate stops & route options)
     * from the public OSRM routing server. Falls back gracefully if exclusions fail or offline.
     */
    suspend fun fetchRoutes(
        origin: GeoPoint,
        destination: SearchPlace,
        waypoints: List<SearchPlace> = emptyList(),
        options: RouteOptions = RouteOptions()
    ): List<NavRoute> = withContext(Dispatchers.IO) {
        val allPoints = buildList {
            add(origin)
            waypoints.forEach { add(it.point) }
            add(destination.point)
        }
        val coordsParam = allPoints.joinToString(";") { pt ->
            String.format(Locale.US, "%.6f,%.6f", pt.longitude, pt.latitude)
        }
        val alternativesParam = if (waypoints.isEmpty()) "true" else "false"
        val excludes = buildList {
            if (options.avoidTolls) add("toll")
            if (options.avoidHighways) add("motorway")
            if (options.avoidFerries) add("ferry")
        }

        val parsed = if (excludes.isNotEmpty()) {
            // Try with exclude filter first; if public OSRM server doesn't support a flag, retry cleanly
            queryOsrm(coordsParam, alternativesParam, excludes.joinToString(","), destination, waypoints)
                .ifEmpty {
                    queryOsrm(coordsParam, alternativesParam, null, destination, waypoints)
                }
        } else {
            queryOsrm(coordsParam, alternativesParam, null, destination, waypoints)
        }

        if (parsed.isNotEmpty()) {
            parsed
        } else {
            listOf(buildFallbackRoute(origin, destination, waypoints))
        }
    }

    private fun queryOsrm(
        coordsParam: String,
        alternativesParam: String,
        excludeParam: String?,
        destination: SearchPlace,
        waypoints: List<SearchPlace>
    ): List<NavRoute> {
        val excludeQuery = if (!excludeParam.isNullOrBlank()) "&exclude=$excludeParam" else ""
        val url = "https://router.project-osrm.org/route/v1/driving/$coordsParam" +
            "?overview=full&geometries=geojson&steps=true&alternatives=$alternativesParam$excludeQuery"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "GameNavAuto/1.4 (Android Auto Navigation App)")
            .build()

        return runCatching {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val body = response.body?.string().orEmpty()
                parseOsrmResponse(body, destination, waypoints)
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseOsrmResponse(
        json: String,
        destination: SearchPlace,
        waypoints: List<SearchPlace> = emptyList()
    ): List<NavRoute> {
        if (json.isBlank()) return emptyList()
        val root = JSONObject(json)
        if (root.optString("code") != "Ok") return emptyList()
        val routesJson = root.optJSONArray("routes") ?: return emptyList()

        val routes = mutableListOf<NavRoute>()
        for (rIdx in 0 until routesJson.length()) {
            val routeObj = routesJson.optJSONObject(rIdx) ?: continue
            val geometryCoords = routeObj
                .optJSONObject("geometry")
                ?.optJSONArray("coordinates")
                ?: continue

            val geometry = mutableListOf<GeoPoint>()
            for (i in 0 until geometryCoords.length()) {
                val pair = geometryCoords.optJSONArray(i) ?: continue
                if (pair.length() < 2) continue
                geometry += GeoPoint(latitude = pair.optDouble(1), longitude = pair.optDouble(0))
            }
            if (geometry.size < 2) continue

            val legs = routeObj.optJSONArray("legs")
            val summaryParts = mutableListOf<String>()
            val steps = mutableListOf<RouteStep>()

            if (legs != null) {
                for (legIdx in 0 until legs.length()) {
                    val legObj = legs.optJSONObject(legIdx) ?: continue
                    val legSummary = legObj.optString("summary", "")
                    if (legSummary.isNotBlank() && legSummary !in summaryParts) {
                        summaryParts += legSummary
                    }
                    val legDestName = if (legIdx < waypoints.size) {
                        waypoints[legIdx].name
                    } else {
                        destination.name
                    }

                    val stepsJson = legObj.optJSONArray("steps") ?: continue
                    for (sIdx in 0 until stepsJson.length()) {
                        val stepObj = stepsJson.optJSONObject(sIdx) ?: continue
                        val maneuver = stepObj.optJSONObject("maneuver") ?: JSONObject()
                        val mType = maneuver.optString("type", "")
                        val mMod = maneuver.optString("modifier", "")
                        val exitNum = maneuver.optInt("exit", 0)
                        val mLocArr = maneuver.optJSONArray("location")
                        val maneuverPoint = if (mLocArr != null && mLocArr.length() >= 2) {
                            GeoPoint(mLocArr.optDouble(1), mLocArr.optDouble(0))
                        } else {
                            geometry.first()
                        }
                        val roadName = stepObj.optString("name", "").ifBlank {
                            stepObj.optString("ref", "")
                        }
                        val mappedType = mapOsrmManeuver(mType, mMod)
                        val instruction = buildHumanInstruction(
                            osrmType = mType,
                            modifier = mMod,
                            roadName = roadName,
                            exitNumber = exitNum,
                            destinationName = legDestName,
                            isIntermediateStop = (legIdx < waypoints.size)
                        )
                        val lanes = parseStepLanes(stepObj.optJSONArray("intersections"))
                        val nearestIndex = findClosestPointIndex(geometry, maneuverPoint)
                        steps += RouteStep(
                            instruction = instruction,
                            roadName = roadName.ifBlank { legDestName },
                            maneuverType = mappedType,
                            maneuverLocation = maneuverPoint,
                            distanceMeters = stepObj.optDouble("distance", 0.0),
                            durationSeconds = stepObj.optDouble("duration", 0.0),
                            geometryStartIndex = nearestIndex,
                            lanes = lanes
                        )
                    }
                }
            }

            if (steps.isEmpty()) {
                steps += RouteStep(
                    instruction = "Drive toward ${destination.name}",
                    roadName = destination.name,
                    maneuverType = ManeuverType.STRAIGHT,
                    maneuverLocation = geometry.first(),
                    distanceMeters = routeObj.optDouble("distance", 0.0),
                    durationSeconds = routeObj.optDouble("duration", 0.0),
                    geometryStartIndex = 0
                )
            }

            val summary = summaryParts.joinToString(" → ")
                .ifBlank { if (rIdx == 0) "Fastest route" else "Alternate route" }

            routes += NavRoute(
                id = "osrm_${rIdx}_${destination.id}_${waypoints.size}",
                summary = summary,
                destination = destination,
                geometry = geometry,
                steps = steps,
                totalDistanceMeters = routeObj.optDouble("distance", GeoMath.polylineLengthMeters(geometry)),
                totalDurationSeconds = routeObj.optDouble("duration", 60.0),
                waypoints = waypoints
            )
        }
        return routes
    }

    internal fun parseStepLanes(intersections: JSONArray?): List<LaneInfo> {
        if (intersections == null) return emptyList()
        // Prefer the last intersection in the step (closest to the upcoming turn) that has lane metadata
        for (i in intersections.length() - 1 downTo 0) {
            val inter = intersections.optJSONObject(i) ?: continue
            val lanesArr = inter.optJSONArray("lanes") ?: continue
            if (lanesArr.length() == 0) continue

            val parsed = mutableListOf<LaneInfo>()
            for (j in 0 until lanesArr.length()) {
                val laneObj = lanesArr.optJSONObject(j) ?: continue
                val valid = laneObj.optBoolean("valid", false)
                val indications = laneObj.optJSONArray("indications") ?: continue
                val dirs = mutableListOf<LaneDirection>()
                for (k in 0 until indications.length()) {
                    mapLaneIndication(indications.optString(k, ""))?.let { dirs += it }
                }
                if (dirs.isNotEmpty()) {
                    parsed += LaneInfo(directions = dirs, isValid = valid)
                }
            }
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyList()
    }

    private fun mapLaneIndication(raw: String): LaneDirection? = when (raw.lowercase(Locale.US)) {
        "sharp left" -> LaneDirection.SHARP_LEFT
        "left" -> LaneDirection.LEFT
        "slight left" -> LaneDirection.SLIGHT_LEFT
        "straight", "none" -> LaneDirection.STRAIGHT
        "slight right" -> LaneDirection.SLIGHT_RIGHT
        "right" -> LaneDirection.RIGHT
        "sharp right" -> LaneDirection.SHARP_RIGHT
        "uturn" -> LaneDirection.UTURN
        else -> null
    }

    internal fun mapOsrmManeuver(type: String, modifier: String): ManeuverType {
        val t = type.lowercase(Locale.US)
        val m = modifier.lowercase(Locale.US)
        return when (t) {
            "depart" -> ManeuverType.DEPART
            "arrive" -> ManeuverType.ARRIVE
            "roundabout", "rotary", "roundabout turn" -> ManeuverType.ROUNDABOUT
            "merge" -> if (m.contains("left")) ManeuverType.MERGE_LEFT else ManeuverType.MERGE_RIGHT
            "on ramp", "off ramp" -> if (m.contains("left")) ManeuverType.RAMP_LEFT else ManeuverType.RAMP_RIGHT
            "fork" -> if (m.contains("left")) ManeuverType.FORK_LEFT else ManeuverType.FORK_RIGHT
            else -> when (m) {
                "uturn" -> ManeuverType.UTURN
                "sharp left" -> ManeuverType.SHARP_LEFT
                "left" -> ManeuverType.LEFT
                "slight left" -> ManeuverType.SLIGHT_LEFT
                "sharp right" -> ManeuverType.SHARP_RIGHT
                "right" -> ManeuverType.RIGHT
                "slight right" -> ManeuverType.SLIGHT_RIGHT
                else -> ManeuverType.STRAIGHT
            }
        }
    }

    internal fun buildHumanInstruction(
        osrmType: String,
        modifier: String,
        roadName: String,
        exitNumber: Int,
        destinationName: String,
        isIntermediateStop: Boolean = false
    ): String {
        val t = osrmType.lowercase(Locale.US)
        val m = modifier.lowercase(Locale.US)
        val onto = if (roadName.isNotBlank()) " onto $roadName" else ""
        val on = if (roadName.isNotBlank()) " on $roadName" else ""

        return when (t) {
            "depart" -> "Head out$on"
            "arrive" -> if (isIntermediateStop) "Stop at $destinationName" else "Arrive at $destinationName"
            "roundabout", "rotary" -> {
                val exitText = if (exitNumber > 0) "exit $exitNumber" else "the exit"
                "At the roundabout, take $exitText$onto"
            }
            "on ramp" -> "Take the ramp$onto"
            "off ramp" -> "Take the exit$onto"
            "merge" -> "Merge${if (m.isNotBlank()) " $m" else ""}$onto"
            "fork" -> "Keep ${if (m.contains("left")) "left" else "right"} at the fork$onto"
            "new name", "continue" -> "Continue$on"
            else -> when (m) {
                "uturn" -> "Make a U-turn$onto"
                "sharp left" -> "Make a sharp left$onto"
                "left" -> "Turn left$onto"
                "slight left" -> "Keep slight left$onto"
                "sharp right" -> "Make a sharp right$onto"
                "right" -> "Turn right$onto"
                "slight right" -> "Keep slight right$onto"
                else -> "Continue straight$on"
            }
        }
    }

    private fun buildFallbackRoute(
        origin: GeoPoint,
        destination: SearchPlace,
        waypoints: List<SearchPlace> = emptyList()
    ): NavRoute {
        val chain = buildList {
            add(origin)
            waypoints.forEach { add(it.point) }
            add(destination.point)
        }
        val points = mutableListOf<GeoPoint>()
        for (seg in 0 until chain.lastIndex) {
            val start = chain[seg]
            val end = chain[seg + 1]
            for (i in 0..15) {
                if (seg > 0 && i == 0) continue
                points += GeoMath.interpolatePoint(start, end, i / 15.0)
            }
        }
        val dist = GeoMath.polylineLengthMeters(points).coerceAtLeast(100.0)
        val duration = (dist / 13.4).coerceAtLeast(30.0)
        return NavRoute(
            id = "fallback_${destination.id}_${waypoints.size}",
            summary = "Direct route (offline)",
            destination = destination,
            geometry = points,
            steps = listOf(
                RouteStep(
                    instruction = "Head toward ${destination.name}",
                    roadName = destination.name,
                    maneuverType = ManeuverType.DEPART,
                    maneuverLocation = origin,
                    distanceMeters = dist,
                    durationSeconds = duration,
                    geometryStartIndex = 0
                ),
                RouteStep(
                    instruction = "Arrive at ${destination.name}",
                    roadName = destination.name,
                    maneuverType = ManeuverType.ARRIVE,
                    maneuverLocation = destination.point,
                    distanceMeters = 0.0,
                    durationSeconds = 0.0,
                    geometryStartIndex = points.lastIndex
                )
            ),
            totalDistanceMeters = dist,
            totalDurationSeconds = duration,
            waypoints = waypoints
        )
    }

    private fun findClosestPointIndex(geometry: List<GeoPoint>, target: GeoPoint): Int {
        var bestIdx = 0
        var bestDist = Double.MAX_VALUE
        for (i in geometry.indices) {
            val d = GeoMath.distanceMeters(geometry[i], target)
            if (d < bestDist) {
                bestDist = d
                bestIdx = i
            }
        }
        return bestIdx
    }
}
