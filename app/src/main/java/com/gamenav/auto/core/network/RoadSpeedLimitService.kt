package com.gamenav.auto.core.network

import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.RoadSpeedInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Resolves the real posted speed limit and current road name for the road the user is driving on
 * via OpenStreetMap Overpass API (zero API keys), with smart caching and road-class fallback.
 */
class RoadSpeedLimitService(
    private val httpClient: OkHttpClient = PlaceSearchService.defaultHttpClient()
) {
    private var lastQueryPoint: GeoPoint? = null
    private var lastQueryTimeMs: Long = 0L
    private var cachedInfo: RoadSpeedInfo? = null

    suspend fun fetchRoadSpeedInfo(
        point: GeoPoint,
        forceRefresh: Boolean = false
    ): RoadSpeedInfo? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prevPt = lastQueryPoint
        if (!forceRefresh && prevPt != null && cachedInfo != null) {
            val movedMeters = GeoMath.distanceMeters(prevPt, point)
            val elapsedMs = now - lastQueryTimeMs
            if (movedMeters < MIN_MOVE_METERS || elapsedMs < MIN_INTERVAL_MS) {
                return@withContext cachedInfo
            }
        }

        lastQueryPoint = point
        lastQueryTimeMs = now

        val query = String.format(
            Locale.US,
            "[out:json][timeout:6];way(around:45,%.6f,%.6f)[\"highway\"];out tags;",
            point.latitude,
            point.longitude
        )
        val encoded = URLEncoder.encode(query, "UTF-8")

        for (endpoint in OVERPASS_ENDPOINTS) {
            val result = runCatching {
                val request = Request.Builder()
                    .url("$endpoint?data=$encoded")
                    .header("User-Agent", "GameNavAuto/1.4 (Android Auto Navigation App)")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body?.string().orEmpty()
                    parseOverpassResponse(body)
                }
            }.getOrNull()

            if (result != null) {
                cachedInfo = result
                return@withContext result
            }
        }

        cachedInfo
    }

    internal fun parseOverpassResponse(json: String): RoadSpeedInfo? {
        if (json.isBlank()) return null
        val root = JSONObject(json)
        val elements = root.optJSONArray("elements") ?: return null

        var bestInfo: RoadSpeedInfo? = null
        var bestScore = Int.MIN_VALUE

        for (i in 0 until elements.length()) {
            val el = elements.optJSONObject(i) ?: continue
            val tags = el.optJSONObject("tags") ?: continue
            val highway = tags.optString("highway", "").lowercase(Locale.US)
            if (highway.isBlank() || highway in IGNORED_HIGHWAYS) continue

            val rawMaxSpeed = tags.optString("maxspeed", "")
                .ifBlank { tags.optString("maxspeed:forward", "") }
                .ifBlank { tags.optString("maxspeed:advisory", "") }

            val (parsedMph, parsedKmh) = parseMaxSpeedTag(rawMaxSpeed)
            val roadName = tags.optString("name", "").ifBlank {
                tags.optString("ref", "")
            }

            val hasExactSpeed = parsedMph != null || parsedKmh != null
            val fallback = fallbackSpeedForHighway(highway)
            val info = RoadSpeedInfo(
                speedLimitMph = parsedMph ?: fallback?.first,
                speedLimitKmh = parsedKmh ?: fallback?.second,
                roadName = roadName,
                highwayClass = highway,
                isEstimated = !hasExactSpeed
            )

            // Prioritize major drivable roads and ways with explicit OSM maxspeed tags
            val score = highwayPriority(highway) +
                (if (hasExactSpeed) 50 else 0) +
                (if (roadName.isNotBlank()) 15 else 0)

            if (score > bestScore) {
                bestScore = score
                bestInfo = info
            }
        }

        return bestInfo
    }

    /**
     * Parses OSM maxspeed strings like "35 mph", "55 mph", "50", "80 km/h", "US:urban", etc.
     * Returns Pair(mph, kmh).
     */
    internal fun parseMaxSpeedTag(raw: String): Pair<Int?, Int?> {
        val cleaned = raw.trim().lowercase(Locale.US)
        if (cleaned.isBlank() || cleaned == "none" || cleaned == "signals" || cleaned == "variable") {
            return null to null
        }

        // Known regional implicit speed tags
        when {
            cleaned.contains("us:motorway") -> return 65 to 105
            cleaned.contains("us:rural") -> return 55 to 90
            cleaned.contains("us:urban") -> return 25 to 40
            cleaned.contains("uk:nsl_dual") -> return 70 to 112
            cleaned.contains("uk:nsl_single") -> return 60 to 96
            cleaned.contains("urban") -> return 30 to 50
            cleaned.contains("rural") -> return 50 to 80
            cleaned.contains("motorway") -> return 65 to 110
        }

        val numMatch = SPEED_NUMBER_REGEX.find(cleaned) ?: return null to null
        val number = numMatch.value.toDoubleOrNull() ?: return null to null
        if (number < 5.0 || number > 200.0) return null to null

        return if (cleaned.contains("mph")) {
            val mph = number.roundToInt()
            val kmh = (((mph * 1.60934) / 5.0).roundToInt() * 5)
            mph to kmh
        } else {
            val kmh = number.roundToInt()
            val mph = (((kmh * 0.621371) / 5.0).roundToInt() * 5).coerceAtLeast(10)
            mph to kmh
        }
    }

    internal fun fallbackSpeedForHighway(highway: String): Pair<Int, Int>? = when (highway) {
        "motorway" -> 65 to 105
        "motorway_link" -> 45 to 70
        "trunk" -> 55 to 90
        "trunk_link" -> 40 to 65
        "primary" -> 45 to 70
        "primary_link" -> 35 to 55
        "secondary" -> 35 to 60
        "secondary_link" -> 30 to 50
        "tertiary", "tertiary_link" -> 30 to 50
        "unclassified" -> 30 to 50
        "residential" -> 25 to 40
        "living_street" -> 15 to 25
        "service" -> 15 to 25
        else -> null
    }

    private fun highwayPriority(highway: String): Int = when (highway) {
        "motorway" -> 100
        "trunk" -> 90
        "primary" -> 80
        "secondary" -> 70
        "tertiary" -> 60
        "motorway_link", "trunk_link", "primary_link", "secondary_link", "tertiary_link" -> 55
        "unclassified" -> 45
        "residential" -> 40
        "living_street" -> 25
        "service" -> 10
        else -> 0
    }

    companion object {
        private const val MIN_MOVE_METERS = 75.0
        private const val MIN_INTERVAL_MS = 6_000L

        private val SPEED_NUMBER_REGEX = Regex("\\d+(?:\\.\\d+)?")

        private val IGNORED_HIGHWAYS = setOf(
            "footway", "cycleway", "path", "steps", "pedestrian", "track",
            "bridleway", "corridor", "proposed", "construction", "bus_stop"
        )

        private val OVERPASS_ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )
    }
}
