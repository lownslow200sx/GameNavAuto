package com.gamenav.auto.core.model

import kotlin.math.roundToInt

data class GeoPoint(
    val latitude: Double,
    val longitude: Double
)

data class LocationFix(
    val point: GeoPoint,
    val bearing: Float = 0f,
    val speedMps: Float = 0f,
    val accuracyMeters: Float = 5f,
    val timestampMs: Long = System.currentTimeMillis()
)

data class SearchPlace(
    val id: String,
    val name: String,
    val subtitle: String,
    val point: GeoPoint,
    val category: String = ""
)

enum class ManeuverType {
    DEPART,
    STRAIGHT,
    SLIGHT_LEFT,
    LEFT,
    SHARP_LEFT,
    SLIGHT_RIGHT,
    RIGHT,
    SHARP_RIGHT,
    UTURN,
    MERGE_LEFT,
    MERGE_RIGHT,
    RAMP_LEFT,
    RAMP_RIGHT,
    FORK_LEFT,
    FORK_RIGHT,
    ROUNDABOUT,
    ARRIVE
}

enum class LaneDirection {
    SHARP_LEFT,
    LEFT,
    SLIGHT_LEFT,
    STRAIGHT,
    SLIGHT_RIGHT,
    RIGHT,
    SHARP_RIGHT,
    UTURN
}

data class LaneInfo(
    val directions: List<LaneDirection>,
    val isValid: Boolean
)

data class RouteOptions(
    val avoidTolls: Boolean = false,
    val avoidHighways: Boolean = false,
    val avoidFerries: Boolean = false
) {
    val hasAnyAvoidance: Boolean
        get() = avoidTolls || avoidHighways || avoidFerries
}

data class RoadSpeedInfo(
    val speedLimitMph: Int? = null,
    val speedLimitKmh: Int? = null,
    val roadName: String = "",
    val highwayClass: String = "",
    val isEstimated: Boolean = false
) {
    fun displayLimit(unit: DistanceUnit): Int? = when (unit) {
        DistanceUnit.IMPERIAL -> speedLimitMph ?: speedLimitKmh?.let { kmh ->
            (((kmh * 0.621371) / 5.0).roundToInt() * 5).coerceAtLeast(10)
        }
        DistanceUnit.METRIC -> speedLimitKmh ?: speedLimitMph?.let { mph ->
            (((mph * 1.60934) / 5.0).roundToInt() * 5).coerceAtLeast(15)
        }
    }
}

enum class VoiceMode(val label: String) {
    FULL("Voice On"),
    ALERTS_ONLY("Alerts Only"),
    MUTED("Muted")
}

data class RouteStep(
    val instruction: String,
    val roadName: String,
    val maneuverType: ManeuverType,
    val maneuverLocation: GeoPoint,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val geometryStartIndex: Int = 0,
    val lanes: List<LaneInfo> = emptyList()
)

data class NavRoute(
    val id: String,
    val summary: String,
    val destination: SearchPlace,
    val geometry: List<GeoPoint>,
    val steps: List<RouteStep>,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val waypoints: List<SearchPlace> = emptyList()
)

enum class DistanceUnit {
    IMPERIAL,
    METRIC
}

enum class NavigationStatus {
    IDLE,
    ROUTE_PREVIEW,
    NAVIGATING,
    REROUTING,
    ARRIVED
}

data class NavigationState(
    val status: NavigationStatus = NavigationStatus.IDLE,
    val currentLocation: LocationFix = LocationFix(
        // Default to Miami Beach (Vice City vibe) until GPS lock arrives
        point = GeoPoint(25.7826, -80.1304),
        bearing = 0f,
        speedMps = 0f
    ),
    val hasRealGpsFix: Boolean = false,
    val selectedPlace: SearchPlace? = null,
    val waypoints: List<SearchPlace> = emptyList(),
    val routeOptions: RouteOptions = RouteOptions(),
    val availableRoutes: List<NavRoute> = emptyList(),
    val selectedRouteIndex: Int = 0,
    val currentStepIndex: Int = 0,
    val distanceToNextManeuverMeters: Double = 0.0,
    val remainingDistanceMeters: Double = 0.0,
    val remainingDurationSeconds: Double = 0.0,
    val isSimulating: Boolean = false,
    val simulationSpeedMultiplier: Float = 1f,
    val voiceMode: VoiceMode = VoiceMode.FULL,
    val isLoadingRoute: Boolean = false,
    val errorMessage: String? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.IMPERIAL,
    val recentPlaces: List<SearchPlace> = emptyList(),
    val currentRoadInfo: RoadSpeedInfo = RoadSpeedInfo()
) {
    val isVoiceMuted: Boolean
        get() = voiceMode == VoiceMode.MUTED

    val activeRoute: NavRoute?
        get() = availableRoutes.getOrNull(selectedRouteIndex)

    val currentStep: RouteStep?
        get() = activeRoute?.steps?.getOrNull(currentStepIndex)

    val nextStep: RouteStep?
        get() = activeRoute?.steps?.getOrNull(currentStepIndex + 1)

    val speedDisplayValue: Int
        get() = when (distanceUnit) {
            DistanceUnit.IMPERIAL -> (currentLocation.speedMps * 2.23694).roundToInt()
            DistanceUnit.METRIC -> (currentLocation.speedMps * 3.6).roundToInt()
        }

    val speedUnitLabel: String
        get() = if (distanceUnit == DistanceUnit.IMPERIAL) "MPH" else "KM/H"

    val currentSpeedLimitDisplay: Int?
        get() = currentRoadInfo.displayLimit(distanceUnit)

    val isSpeeding: Boolean
        get() {
            val limit = currentSpeedLimitDisplay ?: return false
            val grace = if (distanceUnit == DistanceUnit.IMPERIAL) 5 else 8
            return speedDisplayValue >= limit + grace
        }

    val currentRoadName: String
        get() = currentRoadInfo.roadName.ifBlank {
            currentStep?.roadName.orEmpty()
        }

    val tripProgressFraction: Float
        get() {
            val total = activeRoute?.totalDistanceMeters ?: return 0f
            if (total <= 1.0) return 0f
            return (1.0 - (remainingDistanceMeters / total)).coerceIn(0.0, 1.0).toFloat()
        }
}
