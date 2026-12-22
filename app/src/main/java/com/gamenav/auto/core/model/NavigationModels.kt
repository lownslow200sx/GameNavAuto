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

data class RouteStep(
    val instruction: String,
    val roadName: String,
    val maneuverType: ManeuverType,
    val maneuverLocation: GeoPoint,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val geometryStartIndex: Int = 0
)

data class NavRoute(
    val id: String,
    val summary: String,
    val destination: SearchPlace,
    val geometry: List<GeoPoint>,
    val steps: List<RouteStep>,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double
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
    val availableRoutes: List<NavRoute> = emptyList(),
    val selectedRouteIndex: Int = 0,
    val currentStepIndex: Int = 0,
    val distanceToNextManeuverMeters: Double = 0.0,
    val remainingDistanceMeters: Double = 0.0,
    val remainingDurationSeconds: Double = 0.0,
    val isSimulating: Boolean = false,
    val simulationSpeedMultiplier: Float = 1f,
    val isVoiceMuted: Boolean = false,
    val isLoadingRoute: Boolean = false,
    val errorMessage: String? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.IMPERIAL,
    val recentPlaces: List<SearchPlace> = emptyList()
) {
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
}
