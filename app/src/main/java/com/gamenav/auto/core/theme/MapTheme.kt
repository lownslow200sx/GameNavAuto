package com.gamenav.auto.core.theme

import android.content.Context
import com.gamenav.auto.core.model.DistanceUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class MapTheme(
    val id: String,
    val title: String,
    val gameTag: String,
    val description: String,
    val styleAssetPath: String,
    val routePrimaryHex: String,
    val routeCasingHex: String,
    val routeAltHex: String,
    val hudSurfaceHex: Long,
    val hudCardHex: Long,
    val hudAccentHex: Long,
    val hudSecondaryHex: Long,
    val puckFillHex: String,
    val puckRingHex: String,
    val previewSwatches: List<Long>
)

object GameMapThemes {
    val LEONIDA_DAY = MapTheme(
        id = "gta6_leonida_day",
        title = "Leonida Day",
        gameTag = "GTA 6 Style",
        description = "Bright blue-gray blocks, periwinkle 3D buildings, mint parks, cream highways & GTA 6 business pins",
        styleAssetPath = "styles/gta6_leonida_day.json",
        routePrimaryHex = "#7C4DFF",
        routeCasingHex = "#FFFFFF",
        routeAltHex = "#8E96A4",
        hudSurfaceHex = 0xFF1F2227,
        hudCardHex = 0xFF2B2F36,
        hudAccentHex = 0xFF3A82F6,
        hudSecondaryHex = 0xFF4DD4B4,
        puckFillHex = "#FFFFFF",
        puckRingHex = "#1A1D24",
        previewSwatches = listOf(0xFF50B9DD, 0xFF7FBC93, 0xFFABC2E8, 0xFFEAE1BB)
    )

    val LEONIDA_NIGHT = MapTheme(
        id = "gta6_leonida_night",
        title = "Leonida Night",
        gameTag = "GTA 6 Night",
        description = "Midnight navy city blocks, deep teal forests, indigo rivers & bright slate-blue 3D buildings",
        styleAssetPath = "styles/gta6_leonida_night.json",
        routePrimaryHex = "#FF4FA3",
        routeCasingHex = "#181B3D",
        routeAltHex = "#5A627D",
        hudSurfaceHex = 0xFF171A26,
        hudCardHex = 0xFF232738,
        hudAccentHex = 0xFFFF4FA3,
        hudSecondaryHex = 0xFF4DD4B4,
        puckFillHex = "#FFFFFF",
        puckRingHex = "#FF4FA3",
        previewSwatches = listOf(0xFF3C4184, 0xFF0C534F, 0xFF1A1D44, 0xFF5D76A9)
    )

    val WARZONE_TACTICAL = MapTheme(
        id = "warzone_tactical",
        title = "Tactical Ops",
        gameTag = "Warzone Style",
        description = "Dark military topo grid, olive terrain, amber supply routes & Buy Station HUD",
        styleAssetPath = "styles/warzone_tactical.json",
        routePrimaryHex = "#00E5FF",
        routeCasingHex = "#0B2C33",
        routeAltHex = "#5A6B5D",
        hudSurfaceHex = 0xFF141915,
        hudCardHex = 0xFF1E2620,
        hudAccentHex = 0xFFF5A623,
        hudSecondaryHex = 0xFF69F0AE,
        puckFillHex = "#69F0AE",
        puckRingHex = "#F5A623",
        previewSwatches = listOf(0xFF161B17, 0xFF232924, 0xFFF5A623, 0xFF69F0AE)
    )

    val GTA5_CLASSIC = MapTheme(
        id = "gta5_classic",
        title = "Los Santos Classic",
        gameTag = "GTA V Style",
        description = "Iconic flat-slate radar minimap, crisp white roads & purple GPS waypoint",
        styleAssetPath = "styles/gta5_classic.json",
        routePrimaryHex = "#A349FF",
        routeCasingHex = "#240B42",
        routeAltHex = "#6A6F78",
        hudSurfaceHex = 0xFF1B1D21,
        hudCardHex = 0xFF282B30,
        hudAccentHex = 0xFFA349FF,
        hudSecondaryHex = 0xFF4ADE80,
        puckFillHex = "#FFFFFF",
        puckRingHex = "#A349FF",
        previewSwatches = listOf(0xFF26292E, 0xFF1A3752, 0xFFE2E6EC, 0xFFA349FF)
    )

    val ALL: List<MapTheme> = listOf(LEONIDA_DAY, LEONIDA_NIGHT, WARZONE_TACTICAL, GTA5_CLASSIC)

    fun isGta6Theme(theme: MapTheme): Boolean =
        theme.id == LEONIDA_DAY.id || theme.id == LEONIDA_NIGHT.id

    fun findById(id: String?): MapTheme = when (id) {
        "gta6_vice_neon" -> LEONIDA_DAY // Migrate v1.0.x users seamlessly to Leonida Day
        else -> ALL.firstOrNull { it.id == id } ?: LEONIDA_DAY
    }
}

enum class VehicleAvatar(val id: String, val label: String) {
    SUPERCAR("supercar", "Vice Supercar"),
    TACTICAL_SUV("tactical_suv", "Armored SUV"),
    FIGHTER_JET("fighter_jet", "Fighter Jet"),
    CLASSIC_ARROW("arrow", "Classic Arrow");

    companion object {
        fun findById(id: String?): VehicleAvatar =
            entries.firstOrNull { it.id == id } ?: SUPERCAR
    }
}

class ThemeRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _activeTheme = MutableStateFlow(
        GameMapThemes.findById(prefs.getString(KEY_THEME_ID, GameMapThemes.LEONIDA_DAY.id))
    )
    val activeTheme: StateFlow<MapTheme> = _activeTheme.asStateFlow()

    private val _activeAvatar = MutableStateFlow(
        VehicleAvatar.findById(prefs.getString(KEY_AVATAR_ID, VehicleAvatar.SUPERCAR.id))
    )
    val activeAvatar: StateFlow<VehicleAvatar> = _activeAvatar.asStateFlow()

    private val _distanceUnit = MutableStateFlow(
        if (prefs.getString(KEY_UNIT, DistanceUnit.IMPERIAL.name) == DistanceUnit.METRIC.name) {
            DistanceUnit.METRIC
        } else {
            DistanceUnit.IMPERIAL
        }
    )
    val distanceUnit: StateFlow<DistanceUnit> = _distanceUnit.asStateFlow()

    fun selectTheme(theme: MapTheme) {
        if (_activeTheme.value.id == theme.id) return
        _activeTheme.value = theme
        prefs.edit().putString(KEY_THEME_ID, theme.id).apply()
    }

    fun selectAvatar(avatar: VehicleAvatar) {
        if (_activeAvatar.value == avatar) return
        _activeAvatar.value = avatar
        prefs.edit().putString(KEY_AVATAR_ID, avatar.id).apply()
    }

    fun cycleTheme(): MapTheme {
        val all = GameMapThemes.ALL
        val nextIndex = (all.indexOfFirst { it.id == _activeTheme.value.id } + 1) % all.size
        val next = all[nextIndex]
        selectTheme(next)
        return next
    }

    fun toggleDistanceUnit(): DistanceUnit {
        val next = if (_distanceUnit.value == DistanceUnit.IMPERIAL) {
            DistanceUnit.METRIC
        } else {
            DistanceUnit.IMPERIAL
        }
        _distanceUnit.value = next
        prefs.edit().putString(KEY_UNIT, next.name).apply()
        return next
    }

    fun loadStyleJson(context: Context, theme: MapTheme): String {
        return context.assets.open(theme.styleAssetPath).bufferedReader().use { it.readText() }
    }

    companion object {
        private const val PREFS_NAME = "gamenav_prefs"
        private const val KEY_THEME_ID = "active_theme_id"
        private const val KEY_AVATAR_ID = "active_avatar_id"
        private const val KEY_UNIT = "distance_unit"
    }
}
