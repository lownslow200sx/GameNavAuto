package com.gamenav.auto.car

import android.graphics.Color
import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.CarIcon
import androidx.car.app.model.DateTimeWithZone
import androidx.car.app.model.Distance
import androidx.car.app.model.Template
import androidx.car.app.navigation.NavigationManager
import androidx.car.app.navigation.NavigationManagerCallback
import androidx.car.app.navigation.model.Destination
import androidx.car.app.navigation.model.Maneuver
import androidx.car.app.navigation.model.MessageInfo
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.navigation.model.RoutingInfo
import androidx.car.app.navigation.model.Step
import androidx.car.app.navigation.model.TravelEstimate
import androidx.car.app.navigation.model.Trip
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.gamenav.auto.GameNavApplication
import com.gamenav.auto.R
import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.model.ManeuverType
import com.gamenav.auto.core.model.NavigationState
import com.gamenav.auto.core.model.NavigationStatus
import com.gamenav.auto.core.model.RouteStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.TimeZone
import kotlin.math.max

/**
 * Primary Android Auto screen mirroring Google Maps' NavigationTemplate experience
 * over the live game-themed MapLibre map.
 */
class CarNavigationScreen(
    carContext: CarContext,
    private val surfaceRenderer: CarMapSurfaceRenderer
) : Screen(carContext), DefaultLifecycleObserver {

    private val app = carContext.applicationContext as GameNavApplication
    private val navManager = carContext.getCarService(NavigationManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var isNavSessionStarted = false
    private var lastInvalidateMs = 0L
    private var lastRenderedStatus: NavigationStatus? = null
    private var lastRenderedStepIdx: Int = -1
    private var lastThemeId: String? = null

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        navManager.setNavigationManagerCallback(object : NavigationManagerCallback {
            override fun onStopNavigation() {
                app.navigationEngine.stopNavigation()
            }

            override fun onAutoDriveEnabled() {
                app.navigationEngine.startQuickDemoDrive()
            }
        })

        scope.launch {
            app.themeRepository.activeTheme.collect { theme ->
                if (theme.id != lastThemeId) {
                    lastThemeId = theme.id
                    invalidate()
                }
            }
        }

        scope.launch {
            app.navigationEngine.state.collect { navState ->
                syncNavigationManager(navState)
                val now = System.currentTimeMillis()
                val importantChange = navState.status != lastRenderedStatus ||
                    navState.currentStepIndex != lastRenderedStepIdx
                if (importantChange || (now - lastInvalidateMs) > 1000L) {
                    lastRenderedStatus = navState.status
                    lastRenderedStepIdx = navState.currentStepIndex
                    lastInvalidateMs = now
                    invalidate()
                }
            }
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        if (isNavSessionStarted) {
            navManager.navigationEnded()
            isNavSessionStarted = false
        }
        navManager.clearNavigationManagerCallback()
        scope.cancel()
    }

    override fun onGetTemplate(): Template {
        val navState = app.navigationEngine.state.value
        val theme = app.themeRepository.activeTheme.value
        val accentCarColor = createCarColor(theme.hudAccentHex)
        val cardBgColor = createCarColor(theme.hudCardHex)

        val builder = NavigationTemplate.Builder()
            .setBackgroundColor(cardBgColor)
            .setActionStrip(buildMainActionStrip(navState))
            .setMapActionStrip(buildMapActionStrip())

        when (navState.status) {
            NavigationStatus.NAVIGATING -> {
                val activeRoute = navState.activeRoute
                val upcomingStep = navState.nextStep ?: navState.currentStep
                if (activeRoute != null && upcomingStep != null) {
                    val routingBuilder = RoutingInfo.Builder()
                        .setCurrentStep(
                            buildCarStep(upcomingStep),
                            toCarDistance(navState.distanceToNextManeuverMeters, navState.distanceUnit)
                        )
                    val afterNext = activeRoute.steps.getOrNull(navState.currentStepIndex + 2)
                    if (afterNext != null) {
                        routingBuilder.setNextStep(buildCarStep(afterNext))
                    }
                    builder.setNavigationInfo(routingBuilder.build())
                    builder.setDestinationTravelEstimate(
                        buildTravelEstimate(
                            remainingMeters = navState.remainingDistanceMeters,
                            remainingSeconds = navState.remainingDurationSeconds,
                            unit = navState.distanceUnit,
                            accentColor = accentCarColor
                        )
                    )
                }
            }

            NavigationStatus.REROUTING -> {
                builder.setNavigationInfo(
                    RoutingInfo.Builder()
                        .setLoading(true)
                        .build()
                )
            }

            NavigationStatus.ARRIVED -> {
                val destName = navState.selectedPlace?.name ?: "Destination"
                builder.setNavigationInfo(
                    MessageInfo.Builder("Arrived at $destName")
                        .setText("Mission complete • Tap X to clear")
                        .build()
                )
            }

            NavigationStatus.ROUTE_PREVIEW -> {
                val route = navState.activeRoute
                if (route != null) {
                    builder.setNavigationInfo(
                        MessageInfo.Builder(route.destination.name)
                            .setText("Tap Start to begin • ${route.summary}")
                            .build()
                    )
                    builder.setDestinationTravelEstimate(
                        buildTravelEstimate(
                            remainingMeters = route.totalDistanceMeters,
                            remainingSeconds = route.totalDurationSeconds,
                            unit = navState.distanceUnit,
                            accentColor = accentCarColor
                        )
                    )
                }
            }

            NavigationStatus.IDLE -> {
                // Full-screen free-drive game minimap (no turn card obstruction)
            }
        }

        return builder.build()
    }

    private fun buildMainActionStrip(navState: NavigationState): ActionStrip {
        val builder = ActionStrip.Builder()

        // 1. Search button (like Google Maps)
        builder.addAction(
            Action.Builder()
                .setIcon(carIcon(R.drawable.ic_car_search))
                .setOnClickListener {
                    screenManager.push(CarSearchScreen(carContext, surfaceRenderer))
                }
                .build()
        )

        // 2. Game Map Theme Picker button
        builder.addAction(
            Action.Builder()
                .setIcon(carIcon(R.drawable.ic_car_palette))
                .setOnClickListener {
                    screenManager.push(CarThemePickerScreen(carContext))
                }
                .build()
        )

        // 3. Voice guidance mute/unmute
        builder.addAction(
            Action.Builder()
                .setIcon(
                    carIcon(
                        if (navState.isVoiceMuted) R.drawable.ic_car_volume_off
                        else R.drawable.ic_car_volume_on
                    )
                )
                .setOnClickListener {
                    val muted = app.navigationEngine.toggleVoiceMute()
                    CarToast.makeText(
                        carContext,
                        if (muted) "Voice muted" else "Voice guidance on",
                        CarToast.LENGTH_SHORT
                    ).show()
                    invalidate()
                }
                .build()
        )

        // 4. Context action: End Nav / Start Preview / Demo Drive
        when (navState.status) {
            NavigationStatus.NAVIGATING, NavigationStatus.REROUTING, NavigationStatus.ARRIVED -> {
                builder.addAction(
                    Action.Builder()
                        .setTitle("Exit")
                        .setIcon(carIcon(R.drawable.ic_car_stop))
                        .setOnClickListener {
                            app.navigationEngine.stopNavigation()
                            invalidate()
                        }
                        .build()
                )
            }
            NavigationStatus.ROUTE_PREVIEW -> {
                builder.addAction(
                    Action.Builder()
                        .setTitle("Start")
                        .setIcon(carIcon(R.drawable.ic_car_play))
                        .setOnClickListener {
                            app.navigationEngine.startNavigation(simulate = false)
                            invalidate()
                        }
                        .build()
                )
            }
            NavigationStatus.IDLE -> {
                builder.addAction(
                    Action.Builder()
                        .setTitle("Demo")
                        .setIcon(carIcon(R.drawable.ic_car_play))
                        .setOnClickListener {
                            CarToast.makeText(carContext, "Starting simulated drive", CarToast.LENGTH_SHORT).show()
                            app.navigationEngine.startQuickDemoDrive()
                        }
                        .build()
                )
            }
        }

        return builder.build()
    }

    private fun buildMapActionStrip(): ActionStrip {
        return ActionStrip.Builder()
            .addAction(Action.PAN)
            .addAction(
                Action.Builder()
                    .setIcon(carIcon(R.drawable.ic_car_recenter))
                    .setOnClickListener {
                        surfaceRenderer.sceneController.recenter()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setIcon(carIcon(R.drawable.ic_car_zoom_in))
                    .setOnClickListener {
                        surfaceRenderer.sceneController.zoomBy(1.0)
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setIcon(carIcon(R.drawable.ic_car_zoom_out))
                    .setOnClickListener {
                        surfaceRenderer.sceneController.zoomBy(-1.0)
                    }
                    .build()
            )
            .build()
    }

    private fun syncNavigationManager(navState: NavigationState) {
        when (navState.status) {
            NavigationStatus.NAVIGATING -> {
                if (!isNavSessionStarted) {
                    navManager.navigationStarted()
                    isNavSessionStarted = true
                }
                val route = navState.activeRoute ?: return
                val upcomingStep = navState.nextStep ?: navState.currentStep ?: return
                val accent = createCarColor(app.themeRepository.activeTheme.value.hudAccentHex)

                val dest = Destination.Builder()
                    .setName(route.destination.name)
                    .setAddress(route.destination.subtitle)
                    .build()

                val destEstimate = buildTravelEstimate(
                    remainingMeters = navState.remainingDistanceMeters,
                    remainingSeconds = navState.remainingDurationSeconds,
                    unit = navState.distanceUnit,
                    accentColor = accent
                )
                val stepEstimate = buildTravelEstimate(
                    remainingMeters = navState.distanceToNextManeuverMeters,
                    remainingSeconds = (navState.distanceToNextManeuverMeters / 13.4).coerceAtLeast(5.0),
                    unit = navState.distanceUnit,
                    accentColor = accent
                )

                val roadBanner = buildString {
                    val road = navState.currentRoadName.ifBlank { navState.currentStep?.roadName.orEmpty() }
                    if (road.isNotBlank()) append(road)
                    val limit = navState.currentSpeedLimitDisplay
                    if (limit != null) {
                        if (isNotEmpty()) append(" • ")
                        append("Limit $limit ${navState.speedUnitLabel}")
                    }
                }
                val trip = Trip.Builder()
                    .addDestination(dest, destEstimate)
                    .addStep(buildCarStep(upcomingStep), stepEstimate)
                    .setCurrentRoad(roadBanner)
                    .build()

                runCatching { navManager.updateTrip(trip) }
            }
            NavigationStatus.REROUTING -> {
                if (isNavSessionStarted) {
                    runCatching {
                        navManager.updateTrip(Trip.Builder().setLoading(true).build())
                    }
                }
            }
            NavigationStatus.IDLE, NavigationStatus.ROUTE_PREVIEW, NavigationStatus.ARRIVED -> {
                if (isNavSessionStarted) {
                    navManager.navigationEnded()
                    isNavSessionStarted = false
                }
            }
        }
    }

    private fun buildCarStep(step: RouteStep): Step {
        val maneuver = Maneuver.Builder(mapToCarManeuverType(step.maneuverType)).build()
        return Step.Builder(step.instruction)
            .setManeuver(maneuver)
            .setRoad(step.roadName)
            .build()
    }

    private fun buildTravelEstimate(
        remainingMeters: Double,
        remainingSeconds: Double,
        unit: DistanceUnit,
        accentColor: CarColor
    ): TravelEstimate {
        val secs = max(1L, remainingSeconds.toLong())
        val arrivalEpochMs = System.currentTimeMillis() + secs * 1000L
        val tz = TimeZone.getDefault()
        val arrivalDateTime = DateTimeWithZone.create(
            arrivalEpochMs,
            tz.getOffset(arrivalEpochMs) / 1000,
            tz.getDisplayName(false, TimeZone.SHORT)
        )
        return TravelEstimate.Builder(toCarDistance(remainingMeters, unit), arrivalDateTime)
            .setRemainingTimeSeconds(secs)
            .setRemainingTimeColor(accentColor)
            .build()
    }

    private fun toCarDistance(meters: Double, unit: DistanceUnit): Distance {
        val clamped = max(0.0, meters)
        return when (unit) {
            DistanceUnit.IMPERIAL -> {
                val feet = clamped * 3.28084
                val miles = clamped / 1609.344
                when {
                    feet < 950 -> Distance.create(feet.coerceAtLeast(10.0), Distance.UNIT_FEET)
                    miles < 10.0 -> Distance.create(miles, Distance.UNIT_MILES_P1)
                    else -> Distance.create(miles, Distance.UNIT_MILES)
                }
            }
            DistanceUnit.METRIC -> {
                when {
                    clamped < 950 -> Distance.create(clamped.coerceAtLeast(10.0), Distance.UNIT_METERS)
                    clamped < 10_000 -> Distance.create(clamped / 1000.0, Distance.UNIT_KILOMETERS_P1)
                    else -> Distance.create(clamped / 1000.0, Distance.UNIT_KILOMETERS)
                }
            }
        }
    }

    private fun mapToCarManeuverType(type: ManeuverType): Int = when (type) {
        ManeuverType.DEPART -> Maneuver.TYPE_DEPART
        ManeuverType.STRAIGHT -> Maneuver.TYPE_STRAIGHT
        ManeuverType.SLIGHT_LEFT -> Maneuver.TYPE_TURN_SLIGHT_LEFT
        ManeuverType.LEFT -> Maneuver.TYPE_TURN_NORMAL_LEFT
        ManeuverType.SHARP_LEFT -> Maneuver.TYPE_TURN_SHARP_LEFT
        ManeuverType.SLIGHT_RIGHT -> Maneuver.TYPE_TURN_SLIGHT_RIGHT
        ManeuverType.RIGHT -> Maneuver.TYPE_TURN_NORMAL_RIGHT
        ManeuverType.SHARP_RIGHT -> Maneuver.TYPE_TURN_SHARP_RIGHT
        ManeuverType.UTURN -> Maneuver.TYPE_U_TURN_LEFT
        ManeuverType.MERGE_LEFT -> Maneuver.TYPE_MERGE_LEFT
        ManeuverType.MERGE_RIGHT -> Maneuver.TYPE_MERGE_RIGHT
        ManeuverType.RAMP_LEFT -> Maneuver.TYPE_OFF_RAMP_NORMAL_LEFT
        ManeuverType.RAMP_RIGHT -> Maneuver.TYPE_OFF_RAMP_NORMAL_RIGHT
        ManeuverType.FORK_LEFT -> Maneuver.TYPE_FORK_LEFT
        ManeuverType.FORK_RIGHT -> Maneuver.TYPE_FORK_RIGHT
        ManeuverType.ROUNDABOUT -> Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW
        ManeuverType.ARRIVE -> Maneuver.TYPE_DESTINATION
    }

    private fun carIcon(resId: Int): CarIcon =
        CarIcon.Builder(IconCompat.createWithResource(carContext, resId)).build()

    private fun createCarColor(argb: Long): CarColor {
        val c = argb.toInt()
        val opaque = Color.rgb(Color.red(c), Color.green(c), Color.blue(c))
        return CarColor.createCustom(opaque, opaque)
    }
}
