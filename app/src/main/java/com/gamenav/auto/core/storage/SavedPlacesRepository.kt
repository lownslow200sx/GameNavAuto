package com.gamenav.auto.core.storage

import android.content.Context
import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.SearchPlace
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists Google Maps-style Home, Work, Starred Favorites, and Recent Searches locally on device.
 */
class SavedPlacesRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _homePlace = MutableStateFlow(readPlace(KEY_HOME))
    val homePlace: StateFlow<SearchPlace?> = _homePlace.asStateFlow()

    private val _workPlace = MutableStateFlow(readPlace(KEY_WORK))
    val workPlace: StateFlow<SearchPlace?> = _workPlace.asStateFlow()

    private val _favorites = MutableStateFlow(readPlaceList(KEY_FAVORITES))
    val favorites: StateFlow<List<SearchPlace>> = _favorites.asStateFlow()

    private val _recents = MutableStateFlow(readPlaceList(KEY_RECENTS))
    val recents: StateFlow<List<SearchPlace>> = _recents.asStateFlow()

    fun setHome(place: SearchPlace?) {
        _homePlace.value = place
        writePlace(KEY_HOME, place)
    }

    fun setWork(place: SearchPlace?) {
        _workPlace.value = place
        writePlace(KEY_WORK, place)
    }

    fun isFavorite(place: SearchPlace): Boolean {
        return _favorites.value.any { it.id == place.id || (it.name == place.name && it.subtitle == place.subtitle) }
    }

    fun toggleFavorite(place: SearchPlace): Boolean {
        val current = _favorites.value
        val exists = isFavorite(place)
        val updated = if (exists) {
            current.filterNot { it.id == place.id || (it.name == place.name && it.subtitle == place.subtitle) }
        } else {
            (listOf(place) + current).take(25)
        }
        _favorites.value = updated
        writePlaceList(KEY_FAVORITES, updated)
        return !exists
    }

    fun recordRecent(place: SearchPlace) {
        val updated = (listOf(place) + _recents.value.filterNot {
            it.id == place.id || it.name == place.name
        }).take(10)
        _recents.value = updated
        writePlaceList(KEY_RECENTS, updated)
    }

    fun clearRecents() {
        _recents.value = emptyList()
        prefs.edit().remove(KEY_RECENTS).apply()
    }

    private fun readPlace(key: String): SearchPlace? {
        val raw = prefs.getString(key, null) ?: return null
        return runCatching { decodePlace(JSONObject(raw)) }.getOrNull()
    }

    private fun writePlace(key: String, place: SearchPlace?) {
        if (place == null) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, encodePlace(place).toString()).apply()
        }
    }

    private fun readPlaceList(key: String): List<SearchPlace> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let { decodePlace(it) }
            }
        }.getOrDefault(emptyList())
    }

    private fun writePlaceList(key: String, places: List<SearchPlace>) {
        val arr = JSONArray()
        places.forEach { arr.put(encodePlace(it)) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun encodePlace(place: SearchPlace): JSONObject = JSONObject().apply {
        put("id", place.id)
        put("name", place.name)
        put("subtitle", place.subtitle)
        put("lat", place.point.latitude)
        put("lon", place.point.longitude)
        put("category", place.category)
    }

    private fun decodePlace(obj: JSONObject): SearchPlace = SearchPlace(
        id = obj.optString("id"),
        name = obj.optString("name"),
        subtitle = obj.optString("subtitle"),
        point = GeoPoint(obj.optDouble("lat"), obj.optDouble("lon")),
        category = obj.optString("category")
    )

    companion object {
        private const val PREFS_NAME = "gamenav_saved_places"
        private const val KEY_HOME = "home_place"
        private const val KEY_WORK = "work_place"
        private const val KEY_FAVORITES = "favorite_places"
        private const val KEY_RECENTS = "recent_places"
    }
}
