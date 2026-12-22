package com.gamenav.auto.core.nav

import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.LocationFix
import com.gamenav.auto.core.model.NavRoute
import com.gamenav.auto.core.model.NavigationState
import com.gamenav.auto.core.model.NavigationStatus
import com.gamenav.auto.core.model.RouteOptions
import com.gamenav.auto.core.model.SearchPlace
import com.gamenav.auto.core.model.VoiceMode
import com.gamenav.auto.core.network.OsrmRoutingService
import com.gamenav.auto.core.network.PlaceSearchService
import com.gamenav.auto.core.network.RoadSpeedLimitService
import com.gamenav.auto.core.storage.SavedPlacesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Shared navigation state machine powering both the Phone UI and Android Auto simultaneously.
 * Includes live road speed limit resolution, multi-stop waypoints, route options, and 3-mode voice guidance.
 */
class NavigationEngine(
    private val searchService: PlaceSearchService = PlaceSearchService(),
    private val routingService: OsrmRoutingService = OsrmRoutingService(),
    private val speedLimitService: RoadSpeedLimitService = RoadSpeedLimitService(),
    private val savedPlacesRepository: SavedPlacesRepository? = null,
    private val speakCallback: (String) -> Unit = {},
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) {
    private val _state = MutableStateFlow(
        NavigationState(
            recentPlaces = savedPlacesRepository?.recents?.value.orEmpty()
        )
    )
    val state: StateFlow<NavigationState> = _state.asStateFlow()

    private val simulator = RouteSimulator(scope) { simulatedFix ->
        onLocationUpdate(simulatedFix, isRealGps = false)
    }

    private var lastAnnouncedStepIndex = -1
    private var announcedApproachForStep = -1
    private var lastRerouteMs = 0L
    private var speedLimitJob: Job? = null

    fun setDistanceUnit(unit: DistanceUnit) {
        _state.update { it.copy(distanceUnit = unit) }
    }

    fun toggleVoiceMute(): Boolean {
        val next = if (_state.value.voiceMode == VoiceMode.MUTED) VoiceMode.FULL else VoiceMode.MUTED
        _state.update { it.copy(voiceMode = next) }
        return next == VoiceMode.MUTED
    }

    fun cycleVoiceMode(): VoiceMode {
        val next = when (_state.value.voiceMode) {
            VoiceMode.FULL -> VoiceMode.ALERTS_ONLY
            VoiceMode.ALERTS_ONLY -> VoiceMode.MUTED
            VoiceMode.MUTED -> VoiceMode.FULL
        }
        _state.update { it.copy(voiceMode = next) }
        return next
    }

    fun updateRouteOptions(transform: (RouteOptions) -> RouteOptions) {
        val updated = transform(_state.value.routeOptions)
        _state.update { it.copy(routeOptions = updated) }
        recalculateCurrentTripIfActive()
    }

    fun addStop(stop: SearchPlace) {
        val current = _state.value
        if (current.selectedPlace == null) {
            previewDestination(stop)
            return
        }
        if (current.waypoints.any { it.id == stop.id }) return
        val newStops = (current.waypoints + stop).take(4)
        _state.update { it.copy(waypoints = newStops) }
        savedPlacesRepository?.recordRecent(stop)
        announceIfAllowed("Added stop at ${stop.name}", isAlert = true)
        recalculateCurrentTripIfActive()
    }

    fun removeStop(stopId: String) {
        val newStops = _state.value.waypoints.filterNot { it.id == stopId }
        _state.update { it.copy(waypoints = newStops) }
        recalculateCurrentTripIfActive()
    }

    private fun recalculateCurrentTripIfActive() {
        val current = _state.value
        val dest = current.selectedPlace ?: return
        val wasNavigating = current.status == NavigationStatus.NAVIGATING || current.status == NavigationStatus.REROUTING
        val wasSimulating = current.isSimulating
        val stops = current.waypoints
        val opts = current.routeOptions

        scope.launch {
            _state.update { it.copy(isLoadingRoute = !wasNavigating, errorMessage = null) }
            val routes = routingService.fetchRoutes(
                origin = _state.value.currentLocation.point,
                destination = dest,
                waypoints = stops,
                options = opts
            )
            val primary = routes.firstOrNull() ?: return@launch
            lastAnnouncedStepIndex = -1
            announcedApproachForStep = -1
            _state.update {
                it.copy(
                    status = if (wasNavigating) NavigationStatus.NAVIGATING else NavigationStatus.ROUTE_PREVIEW,
                    availableRoutes = routes,
                    selectedRouteIndex = 0,
                    currentStepIndex = 0,
                    distanceToNextManeuverMeters = primary.steps.firstOrNull()?.distanceMeters ?: 0.0,
                    remainingDistanceMeters = primary.totalDistanceMeters,
                    remainingDurationSeconds = primary.totalDurationSeconds,
                    isLoadingRoute = false
                )
            }
            if (wasNavigating && wasSimulating) {
                simulator.start(primary, _state.value.simulationSpeedMultiplier)
            }
        }
    }

    suspend fun searchPlaces(query: String): List<SearchPlace> {
        return searchService.search(query, bias = _state.value.currentLocation.point)
    }

    fun selectPointOnMap(point: GeoPoint) {
        scope.launch {
            val place = searchService.reverseGeocode(point)
            previewDestination(place)
        }
    }

    fun previewDestination(place: SearchPlace) {
        simulator.stop()
        savedPlacesRepository?.recordRecent(place)
        _state.update { current ->
            val updatedRecents = savedPlacesRepository?.recents?.value
                ?: (listOf(place) + current.recentPlaces.filterNot { it.id == place.id }).take(10)
            current.copy(
                selectedPlace = place,
                waypoints = emptyList(),
                isLoadingRoute = true,
                isSimulating = false,
                errorMessage = null,
                recentPlaces = updatedRecents
            )
        }

        scope.launch {
            val current = _state.value
            val routes = routingService.fetchRoutes(
                origin = current.currentLocation.point,
                destination = place,
                waypoints = emptyList(),
                options = current.routeOptions
            )
            val primary = routes.firstOrNull()
            _state.update { s ->
                s.copy(
                    status = if (primary != null) NavigationStatus.ROUTE_PREVIEW else NavigationStatus.IDLE,
                    availableRoutes = routes,
                    selectedRouteIndex = 0,
                    currentStepIndex = 0,
                    distanceToNextManeuverMeters = primary?.steps?.firstOrNull()?.distanceMeters ?: 0.0,
                    remainingDistanceMeters = primary?.totalDistanceMeters ?: 0.0,
                    remainingDurationSeconds = primary?.totalDurationSeconds ?: 0.0,
                    isLoadingRoute = false,
                    errorMessage = if (primary == null) "Unable to calculate route" else null
                )
            }
        }
    }

    fun selectRouteAlternative(index: Int) {
        _state.update { current ->
            val route = current.availableRoutes.getOrNull(index) ?: return@update current
            current.copy(
                selectedRouteIndex = index,
                currentStepIndex = 0,
                distanceToNextManeuverMeters = route.steps.firstOrNull()?.distanceMeters ?: 0.0,
                remainingDistanceMeters = route.totalDistanceMeters,
                remainingDurationSeconds = route.totalDurationSeconds
            )
        }
    }

    fun startNavigation(simulate: Boolean = false) {
        val route = _state.value.activeRoute ?: return
        lastAnnouncedStepIndex = -1
        announcedApproachForStep = -1
        _state.update {
            it.copy(
                status = NavigationStatus.NAVIGATING,
                currentStepIndex = 0,
                isSimulating = simulate,
                simulationSpeedMultiplier = if (simulate) it.simulationSpeedMultiplier else 1f,
                remainingDistanceMeters = route.totalDistanceMeters,
                remainingDurationSeconds = route.totalDurationSeconds,
                distanceToNextManeuverMeters = route.steps.firstOrNull()?.distanceMeters ?: 0.0
            )
        }

        refreshSpeedLimitAsync(_state.value.currentLocation.point, force = true)

        val firstStep = route.steps.firstOrNull()
        if (firstStep != null) {
            announceIfAllowed(firstStep.instruction, isAlert = true)
            lastAnnouncedStepIndex = 0
        }

        if (simulate) {
            simulator.start(route, _state.value.simulationSpeedMultiplier)
        } else {
            simulator.stop()
        }
    }

    fun startQuickDemoDrive() {
        val origin = _state.value.currentLocation.point
        val target = if (GeoMath.distanceMeters(origin, GeoPoint(25.7826, -80.1304)) < 15_000) {
            PlaceSearchService.DEMO_DESTINATIONS[1]
        } else {
            SearchPlace(
                id = "demo_nearby",
                name = "Nearby Demo Destination",
                subtitle = "Simulated turn-by-turn mission",
                point = GeoPoint(origin.latitude + 0.018, origin.longitude + 0.022),
                category = "Demo"
            )
        }
        scope.launch {
            _state.update {
                it.copy(
                    selectedPlace = target,
                    waypoints = emptyList(),
                    isLoadingRoute = true,
                    errorMessage = null
                )
            }
            val routes = routingService.fetchRoutes(origin, target, options = _state.value.routeOptions)
            val primary = routes.firstOrNull() ?: return@launch
            _state.update {
                it.copy(
                    availableRoutes = routes,
                    selectedRouteIndex = 0,
                    isLoadingRoute = false,
                    remainingDistanceMeters = primary.totalDistanceMeters,
                    remainingDurationSeconds = primary.totalDurationSeconds
                )
            }
            startNavigation(simulate = true)
        }
    }

    fun cycleSimulationSpeed(): Float {
        val next = when (_state.value.simulationSpeedMultiplier) {
            1f -> 2f
            2f -> 4f
            else -> 1f
        }
        simulator.speedMultiplier = next
        _state.update { it.copy(simulationSpeedMultiplier = next) }
        return next
    }

    fun stopNavigation() {
        simulator.stop()
        lastAnnouncedStepIndex = -1
        announcedApproachForStep = -1
        _state.update {
            it.copy(
                status = NavigationStatus.IDLE,
                selectedPlace = null,
                waypoints = emptyList(),
                availableRoutes = emptyList(),
                selectedRouteIndex = 0,
                currentStepIndex = 0,
                distanceToNextManeuverMeters = 0.0,
                remainingDistanceMeters = 0.0,
                remainingDurationSeconds = 0.0,
                isSimulating = false,
                errorMessage = null
            )
        }
    }

    fun clearPreview() {
        if (_state.value.status == NavigationStatus.ROUTE_PREVIEW || _state.value.status == NavigationStatus.ARRIVED) {
            stopNavigation()
        }
    }

    fun onLocationUpdate(fix: LocationFix, isRealGps: Boolean = true) {
        val current = _state.value
        if (isRealGps && current.isSimulating) return

        val firstRealFix = isRealGps && !current.hasRealGpsFix
        val updatedFix = if (fix.bearing == 0f && current.currentLocation.point != fix.point &&
            GeoMath.distanceMeters(current.currentLocation.point, fix.point) > 2.0
        ) {
            fix.copy(bearing = GeoMath.bearingDegrees(current.currentLocation.point, fix.point))
        } else {
            fix
        }

        // Continuously keep current road name & posted speed limit up to date (throttled internally)
        refreshSpeedLimitAsync(updatedFix.point, force = firstRealFix)

        if (current.status != NavigationStatus.NAVIGATING) {
            _state.update {
                it.copy(
                    currentLocation = updatedFix,
                    hasRealGpsFix = it.hasRealGpsFix || isRealGps
                )
            }
            return
        }

        val route = current.activeRoute ?: return
        processActiveNavigationFix(updatedFix, route, isRealGps)
    }

    private fun refreshSpeedLimitAsync(point: GeoPoint, force: Boolean = false) {
        if (speedLimitJob?.isActive == true && !force) return
        speedLimitJob = scope.launch {
            val info = speedLimitService.fetchRoadSpeedInfo(point, forceRefresh = force)
            if (info != null) {
                _state.update { it.copy(currentRoadInfo = info) }
            }
        }
    }

    private fun processActiveNavigationFix(fix: LocationFix, route: NavRoute, isRealGps: Boolean) {
        val snap = GeoMath.snapToRoute(fix.point, route.geometry)
        val distToDest = GeoMath.distanceMeters(fix.point, route.destination.point)

        // Check arrival within 35 meters of destination
        if (distToDest <= ARRIVAL_RADIUS_METERS || snap.remainingDistanceMeters <= ARRIVAL_RADIUS_METERS) {
            simulator.stop()
            announceIfAllowed("You have arrived at ${route.destination.name}", isAlert = true)
            _state.update {
                it.copy(
                    status = NavigationStatus.ARRIVED,
                    currentLocation = fix,
                    currentStepIndex = route.steps.lastIndex.coerceAtLeast(0),
                    distanceToNextManeuverMeters = 0.0,
                    remainingDistanceMeters = 0.0,
                    remainingDurationSeconds = 0.0,
                    isSimulating = false
                )
            }
            return
        }

        // Auto-reroute when driving in real GPS mode and > 55m off the polyline
        val now = System.currentTimeMillis()
        if (isRealGps && snap.distanceFromRouteMeters > OFF_ROUTE_THRESHOLD_METERS &&
            (now - lastRerouteMs) > REROUTE_COOLDOWN_MS
        ) {
            triggerAutoReroute(fix, route.destination)
            return
        }

        // Advance active step index based on progress along route geometry
        var stepIdx = _state.value.currentStepIndex.coerceIn(0, route.steps.lastIndex.coerceAtLeast(0))
        while (stepIdx < route.steps.lastIndex) {
            val nextStep = route.steps[stepIdx + 1]
            val distToNextManeuver = GeoMath.distanceMeters(fix.point, nextStep.maneuverLocation)
            val passedByIndex = snap.closestSegmentIndex >= nextStep.geometryStartIndex && nextStep.geometryStartIndex > 0
            if (passedByIndex || distToNextManeuver < STEP_ADVANCE_RADIUS_METERS) {
                stepIdx++
            } else {
                break
            }
        }

        val upcomingStep = route.steps.getOrNull(stepIdx + 1) ?: route.steps.last()
        val distToUpcoming = GeoMath.distanceMeters(fix.point, upcomingStep.maneuverLocation)

        // Voice guidance: approach alert at ~350m and immediate turn alert at ~95m
        val unit = _state.value.distanceUnit
        if (stepIdx != lastAnnouncedStepIndex && distToUpcoming < 95.0) {
            announceIfAllowed(upcomingStep.instruction, isAlert = true)
            lastAnnouncedStepIndex = stepIdx
        } else if (announcedApproachForStep != stepIdx && distToUpcoming in 180.0..420.0) {
            val spokenDist = GeoMath.formatSpokenDistance(distToUpcoming, unit)
            announceIfAllowed("In $spokenDist, ${upcomingStep.instruction}", isAlert = false)
            announcedApproachForStep = stepIdx
        }

        val fractionRemaining = (snap.remainingDistanceMeters / route.totalDistanceMeters.coerceAtLeast(1.0))
            .coerceIn(0.0, 1.0)
        val remainingSec = route.totalDurationSeconds * fractionRemaining

        _state.update {
            it.copy(
                currentLocation = fix,
                hasRealGpsFix = it.hasRealGpsFix || isRealGps,
                currentStepIndex = stepIdx,
                distanceToNextManeuverMeters = distToUpcoming,
                remainingDistanceMeters = snap.remainingDistanceMeters,
                remainingDurationSeconds = remainingSec
            )
        }
    }

    private fun triggerAutoReroute(fix: LocationFix, destination: SearchPlace) {
        lastRerouteMs = System.currentTimeMillis()
        announceIfAllowed("Rerouting", isAlert = true)
        _state.update { it.copy(status = NavigationStatus.REROUTING, currentLocation = fix) }
        scope.launch {
            val current = _state.value
            val routes = routingService.fetchRoutes(
                origin = fix.point,
                destination = destination,
                waypoints = current.waypoints,
                options = current.routeOptions
            )
            val primary = routes.firstOrNull()
            if (primary != null) {
                lastAnnouncedStepIndex = -1
                announcedApproachForStep = -1
                _state.update {
                    it.copy(
                        status = NavigationStatus.NAVIGATING,
                        availableRoutes = routes,
                        selectedRouteIndex = 0,
                        currentStepIndex = 0,
                        distanceToNextManeuverMeters = primary.steps.firstOrNull()?.distanceMeters ?: 0.0,
                        remainingDistanceMeters = primary.totalDistanceMeters,
                        remainingDurationSeconds = primary.totalDurationSeconds
                    )
                }
            } else {
                _state.update { it.copy(status = NavigationStatus.NAVIGATING) }
            }
        }
    }

    private fun announceIfAllowed(text: String, isAlert: Boolean) {
        when (_state.value.voiceMode) {
            VoiceMode.FULL -> speakCallback(text)
            VoiceMode.ALERTS_ONLY -> if (isAlert) speakCallback(text)
            VoiceMode.MUTED -> Unit
        }
    }

    companion object {
        private const val ARRIVAL_RADIUS_METERS = 35.0
        private const val STEP_ADVANCE_RADIUS_METERS = 28.0
        private const val OFF_ROUTE_THRESHOLD_METERS = 55.0
        private const val REROUTE_COOLDOWN_MS = 10_000L
    }
}
