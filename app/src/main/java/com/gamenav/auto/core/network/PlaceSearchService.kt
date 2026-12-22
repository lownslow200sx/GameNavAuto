package com.gamenav.auto.core.network

import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.SearchPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

class PlaceSearchService(
    private val httpClient: OkHttpClient = defaultHttpClient()
) {
    /**
     * Searches places with location bias using Photon (Komoot) first for fast autocomplete,
     * falling back to OpenStreetMap Nominatim if needed.
     */
    suspend fun search(
        query: String,
        bias: GeoPoint? = null,
        limit: Int = 8
    ): List<SearchPlace> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val photonResults = runCatching { searchPhoton(trimmed, bias, limit) }.getOrDefault(emptyList())
        if (photonResults.isNotEmpty()) return@withContext photonResults

        runCatching { searchNominatim(trimmed, bias, limit) }.getOrDefault(emptyList())
    }

    /**
     * Reverse-geocodes a tapped map coordinate into a Google Maps-style place card.
     */
    suspend fun reverseGeocode(point: GeoPoint): SearchPlace = withContext(Dispatchers.IO) {
        runCatching {
            val url = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=%.6f&lon=%.6f&zoom=18",
                point.latitude,
                point.longitude
            )
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful && body.isNotBlank()) {
                    val obj = JSONObject(body)
                    val displayName = obj.optString("display_name", "")
                    val name = obj.optString("name", "").ifBlank {
                        displayName.substringBefore(",").ifBlank { "Dropped pin" }
                    }
                    val subtitle = displayName.substringAfter(",", "").trim()
                        .ifBlank { formatCoords(point) }
                    return@withContext SearchPlace(
                        id = "pin_${point.latitude}_${point.longitude}",
                        name = name,
                        subtitle = subtitle,
                        point = point,
                        category = "Dropped pin"
                    )
                }
            }
        }
        SearchPlace(
            id = "pin_${point.latitude}_${point.longitude}",
            name = "Dropped pin",
            subtitle = formatCoords(point),
            point = point,
            category = "Dropped pin"
        )
    }

    private fun searchPhoton(query: String, bias: GeoPoint?, limit: Int): List<SearchPlace> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val biasParams = if (bias != null) {
            String.format(Locale.US, "&lat=%.5f&lon=%.5f", bias.latitude, bias.longitude)
        } else ""
        val url = "https://photon.komoot.io/api/?q=$encoded&limit=$limit$biasParams"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            return parsePhotonResponse(body)
        }
    }

    private fun searchNominatim(query: String, bias: GeoPoint?, limit: Int): List<SearchPlace> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val viewbox = if (bias != null) {
            val d = 0.25
            String.format(
                Locale.US,
                "&viewbox=%.4f,%.4f,%.4f,%.4f",
                bias.longitude - d,
                bias.latitude + d,
                bias.longitude + d,
                bias.latitude - d
            )
        } else ""
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&q=$encoded&limit=$limit$viewbox"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return emptyList()
            val body = response.body?.string().orEmpty()
            return parseNominatimResponse(body)
        }
    }

    internal fun parsePhotonResponse(json: String): List<SearchPlace> {
        if (json.isBlank()) return emptyList()
        val root = JSONObject(json)
        val features = root.optJSONArray("features") ?: return emptyList()
        val out = mutableListOf<SearchPlace>()
        for (i in 0 until features.length()) {
            val feat = features.optJSONObject(i) ?: continue
            val geom = feat.optJSONObject("geometry") ?: continue
            val coords = geom.optJSONArray("coordinates") ?: continue
            if (coords.length() < 2) continue
            val lon = coords.optDouble(0, Double.NaN)
            val lat = coords.optDouble(1, Double.NaN)
            if (lat.isNaN() || lon.isNaN()) continue

            val props = feat.optJSONObject("properties") ?: JSONObject()
            val name = props.optString("name", "").ifBlank {
                listOfNotNull(
                    props.optString("housenumber").takeIf { it.isNotBlank() },
                    props.optString("street").takeIf { it.isNotBlank() }
                ).joinToString(" ")
            }.ifBlank { props.optString("city", "Location") }

            val subtitleParts = listOfNotNull(
                props.optString("street").takeIf { it.isNotBlank() && it != name },
                props.optString("city").takeIf { it.isNotBlank() && it != name },
                props.optString("state").takeIf { it.isNotBlank() },
                props.optString("country").takeIf { it.isNotBlank() }
            ).distinct()

            val osmId = props.opt("osm_id")?.toString() ?: "$i"
            out += SearchPlace(
                id = "photon_$osmId",
                name = name,
                subtitle = subtitleParts.joinToString(", ").ifBlank { formatCoords(GeoPoint(lat, lon)) },
                point = GeoPoint(lat, lon),
                category = props.optString("osm_value", "")
            )
        }
        return out
    }

    internal fun parseNominatimResponse(json: String): List<SearchPlace> {
        if (json.isBlank()) return emptyList()
        val array = JSONArray(json)
        val out = mutableListOf<SearchPlace>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
            val lon = obj.optString("lon").toDoubleOrNull() ?: continue
            val display = obj.optString("display_name", "")
            val name = obj.optString("name", "").ifBlank { display.substringBefore(",") }
            val subtitle = display.substringAfter(",", "").trim()
            out += SearchPlace(
                id = "nom_${obj.optString("place_id", "$i")}",
                name = name.ifBlank { "Location" },
                subtitle = subtitle.ifBlank { formatCoords(GeoPoint(lat, lon)) },
                point = GeoPoint(lat, lon),
                category = obj.optString("type", "")
            )
        }
        return out
    }

    private fun formatCoords(point: GeoPoint): String =
        String.format(Locale.US, "%.5f, %.5f", point.latitude, point.longitude)

    companion object {
        private const val USER_AGENT = "GameNavAuto/1.0 (Android Auto Navigation App)"

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()

        val QUICK_CATEGORIES: List<Pair<String, String>> = listOf(
            "Gas" to "gas station",
            "Food" to "restaurant",
            "Coffee" to "coffee shop",
            "Parking" to "parking",
            "Groceries" to "supermarket"
        )

        val DEMO_DESTINATIONS: List<SearchPlace> = listOf(
            SearchPlace(
                id = "demo_vice_beach",
                name = "Ocean Drive & 10th St (Vice Cruise)",
                subtitle = "Miami Beach, FL • Great for Vice Neon theme",
                point = GeoPoint(25.7804, -80.1303),
                category = "Demo Drive"
            ),
            SearchPlace(
                id = "demo_downtown_miami",
                name = "Bayside Marketplace",
                subtitle = "401 Biscayne Blvd, Miami, FL",
                point = GeoPoint(25.7781, -80.1867),
                category = "Demo Drive"
            ),
            SearchPlace(
                id = "demo_los_santos",
                name = "Santa Monica Pier (Los Santos)",
                subtitle = "200 Santa Monica Pier, Santa Monica, CA",
                point = GeoPoint(34.0094, -118.4973),
                category = "Demo Drive"
            ),
            SearchPlace(
                id = "demo_tactical_base",
                name = "Downtown Los Angeles Plaza",
                subtitle = "Los Angeles, CA • Great for Warzone Tactical",
                point = GeoPoint(34.0522, -118.2437),
                category = "Demo Drive"
            )
        )
    }
}
