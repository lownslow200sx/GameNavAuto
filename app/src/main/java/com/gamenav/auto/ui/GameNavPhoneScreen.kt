package com.gamenav.auto.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.model.NavigationStatus
import com.gamenav.auto.core.model.SearchPlace
import com.gamenav.auto.core.model.VoiceMode
import com.gamenav.auto.core.nav.NavigationEngine
import com.gamenav.auto.core.storage.SavedPlacesRepository
import com.gamenav.auto.core.theme.GameMapThemes
import com.gamenav.auto.core.theme.ThemeRepository
import com.gamenav.auto.map.CameraMode
import com.gamenav.auto.map.MapSceneController
import com.gamenav.auto.ui.components.ActiveNavigationFooterBar
import com.gamenav.auto.ui.components.CompassActionButton
import com.gamenav.auto.ui.components.CurrentRoadNamePill
import com.gamenav.auto.ui.components.FloatingMapActionButton
import com.gamenav.auto.ui.components.NavigationManeuverBanner
import com.gamenav.auto.ui.components.RecenterPillButton
import com.gamenav.auto.ui.components.RoutePreviewPanel
import com.gamenav.auto.ui.components.SearchOverlayPanel
import com.gamenav.auto.ui.components.SearchTargetMode
import com.gamenav.auto.ui.components.SpeedLimitSign
import com.gamenav.auto.ui.components.SpeedometerBadge
import com.gamenav.auto.ui.components.ThemePreviewCard
import com.gamenav.auto.ui.components.maneuverIcon
import kotlinx.coroutines.delay
import org.maplibre.android.maps.MapView
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameNavPhoneScreen(
    themeRepository: ThemeRepository,
    savedPlacesRepository: SavedPlacesRepository,
    navigationEngine: NavigationEngine,
    startupError: String? = null,
    onRequestLocationPermission: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeTheme by themeRepository.activeTheme.collectAsState()
    val activeAvatar by themeRepository.activeAvatar.collectAsState()
    val distanceUnit by themeRepository.distanceUnit.collectAsState()
    val navState by navigationEngine.state.collectAsState()

    val homePlace by savedPlacesRepository.homePlace.collectAsState()
    val workPlace by savedPlacesRepository.workPlace.collectAsState()
    val favorites by savedPlacesRepository.favorites.collectAsState()
    val persistedRecents by savedPlacesRepository.recents.collectAsState()

    val sceneController = remember { MapSceneController(context, themeRepository) }
    val isFollowingVehicle by sceneController.isFollowingVehicle.collectAsState()
    val cameraMode by sceneController.cameraMode.collectAsState()
    val mapBearing by sceneController.mapBearingDegrees.collectAsState()

    var isSearchExpanded by remember { mutableStateOf(false) }
    var searchTargetMode by remember { mutableStateOf(SearchTargetMode.DESTINATION) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SearchPlace>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showStepsSheet by remember { mutableStateOf(false) }
    var mapError by remember { mutableStateOf(startupError) }

    // Keep screen awake during active driving navigation (just like Google Maps)
    val isActivelyNavigating = navState.status == NavigationStatus.NAVIGATING ||
        navState.status == NavigationStatus.REROUTING
    DisposableEffect(view, isActivelyNavigating) {
        view.keepScreenOn = isActivelyNavigating
        onDispose { view.keepScreenOn = false }
    }

    // Native Android voice search launcher
    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                searchQuery = spoken
                isSearchExpanded = true
            }
        }
    }

    fun launchVoiceSearch(mode: SearchTargetMode = SearchTargetMode.DESTINATION) {
        searchTargetMode = mode
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a destination, address, or business")
        }
        runCatching {
            voiceSearchLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(context, "Voice search unavailable — type to search", Toast.LENGTH_SHORT).show()
            isSearchExpanded = true
        }
    }

    // Safely instantiate MapView with balanced lifecycle hooks
    val mapView = remember {
        if (startupError != null) {
            null
        } else {
            runCatching {
                MapView(context).apply { onCreate(null) }
            }.onFailure { err ->
                mapError = err.stackTraceToString()
            }.getOrNull()
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        if (mapView == null) {
            onDispose { }
        } else {
            var started = false
            var resumed = false
            var destroyed = false

            fun syncTo(state: Lifecycle.State) {
                if (destroyed) return
                if (state.isAtLeast(Lifecycle.State.STARTED) && !started) {
                    runCatching { mapView.onStart() }
                    started = true
                }
                if (state.isAtLeast(Lifecycle.State.RESUMED) && !resumed) {
                    runCatching { mapView.onResume() }
                    resumed = true
                }
            }

            syncTo(lifecycleOwner.lifecycle.currentState)

            val observer = LifecycleEventObserver { _, event ->
                if (destroyed) return@LifecycleEventObserver
                when (event) {
                    Lifecycle.Event.ON_START -> if (!started) {
                        runCatching { mapView.onStart() }
                        started = true
                    }
                    Lifecycle.Event.ON_RESUME -> if (!resumed) {
                        if (!started) {
                            runCatching { mapView.onStart() }
                            started = true
                        }
                        runCatching { mapView.onResume() }
                        resumed = true
                    }
                    Lifecycle.Event.ON_PAUSE -> if (resumed) {
                        runCatching { mapView.onPause() }
                        resumed = false
                    }
                    Lifecycle.Event.ON_STOP -> if (started) {
                        if (resumed) {
                            runCatching { mapView.onPause() }
                            resumed = false
                        }
                        runCatching { mapView.onStop() }
                        started = false
                    }
                    Lifecycle.Event.ON_DESTROY -> {
                        destroyed = true
                        sceneController.detachMap()
                        if (resumed) runCatching { mapView.onPause() }
                        if (started) runCatching { mapView.onStop() }
                        runCatching { mapView.onDestroy() }
                    }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    LaunchedEffect(activeTheme) {
        sceneController.applyTheme(activeTheme)
    }

    LaunchedEffect(activeAvatar) {
        sceneController.applyAvatar(activeAvatar)
    }

    LaunchedEffect(navState) {
        sceneController.renderState(navState)
    }

    // Debounced live autocomplete search (Google Maps style)
    LaunchedEffect(searchQuery, isSearchExpanded) {
        if (!isSearchExpanded || searchQuery.isBlank()) {
            searchResults = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(320L)
        isSearching = true
        searchResults = navigationEngine.searchPlaces(searchQuery)
        isSearching = false
    }

    val cardColor = Color(activeTheme.hudCardHex).copy(alpha = 0.94f)
    val accentColor = Color(activeTheme.hudAccentHex)
    val secondaryColor = Color(activeTheme.hudSecondaryHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(activeTheme.hudSurfaceHex))
    ) {
        // 1. Fullscreen live MapLibre Vector Map (or diagnostic panel if MapView failed)
        if (mapView != null) {
            AndroidView(
                factory = {
                    mapView.apply {
                        runCatching {
                            getMapAsync { mapLibreMap ->
                                sceneController.attachMap(
                                    mapLibreMap = mapLibreMap,
                                    initialTheme = activeTheme,
                                    initialState = navState,
                                    onMapLongClick = { tappedPoint ->
                                        navigationEngine.selectPointOnMap(tappedPoint)
                                    },
                                    onPoiClick = { poiPlace ->
                                        navigationEngine.previewDestination(poiPlace)
                                    }
                                )
                            }
                        }.onFailure { err ->
                            mapError = err.stackTraceToString()
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (mapError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text(
                    text = "Map Engine Error",
                    color = accentColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = mapError!!.take(800),
                    color = Color.White,
                    fontSize = 11.sp
                )
            }
        }

        val glassDark = Color(0xDC22252C)

        // 2. Top UI Layer (Clean Game Maps IRL Top Pill + Day/Night Toggle OR Active Turn-by-Turn Banner)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            when (navState.status) {
                NavigationStatus.NAVIGATING, NavigationStatus.REROUTING -> {
                    val step = navState.nextStep ?: navState.currentStep
                    val afterNext = navState.activeRoute?.steps?.getOrNull(navState.currentStepIndex + 2)
                    if (step != null) {
                        NavigationManeuverBanner(
                            currentStep = step,
                            nextStep = afterNext,
                            distanceToTurnMeters = navState.distanceToNextManeuverMeters,
                            unit = navState.distanceUnit,
                            isRerouting = navState.status == NavigationStatus.REROUTING,
                            theme = activeTheme
                        )
                    }
                }

                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Top-Left compact brand + active map pill (exact Game Maps IRL style)
                        Surface(
                            onClick = { showThemeSheet = true },
                            color = glassDark,
                            shape = RoundedCornerShape(26.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            shadowElevation = 8.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF101216))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Navigation,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(9.dp))
                                Column {
                                    Text(
                                        text = "GameNav Auto",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = activeTheme.title,
                                        color = secondaryColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Top-Right: Live Rotating Compass (when rotated) + 1-tap Day/Night toggle
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (abs(mapBearing % 360.0) > 3.0) {
                                CompassActionButton(
                                    bearingDegrees = mapBearing,
                                    containerColor = glassDark,
                                    onClick = { sceneController.resetNorth() }
                                )
                            }
                            val isGta6 = GameMapThemes.isGta6Theme(activeTheme)
                            val isLeonidaDay = activeTheme.id == GameMapThemes.LEONIDA_DAY.id
                            FloatingMapActionButton(
                                icon = when {
                                    isGta6 && isLeonidaDay -> Icons.Rounded.DarkMode
                                    isGta6 && !isLeonidaDay -> Icons.Rounded.LightMode
                                    else -> Icons.Rounded.Explore
                                },
                                contentDescription = if (isGta6) "Toggle Day / Night map" else "Reset North",
                                containerColor = glassDark,
                                iconTint = Color.White,
                                borderColor = Color.White.copy(alpha = 0.16f),
                                onClick = {
                                    if (isGta6) {
                                        themeRepository.selectTheme(
                                            if (isLeonidaDay) GameMapThemes.LEONIDA_NIGHT else GameMapThemes.LEONIDA_DAY
                                        )
                                    } else {
                                        sceneController.resetNorth()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Right-Side Google Maps Floating Control Stack
        val rightControlsBottomPad = when (navState.status) {
            NavigationStatus.IDLE -> 150.dp
            NavigationStatus.ROUTE_PREVIEW -> 252.dp
            NavigationStatus.NAVIGATING, NavigationStatus.REROUTING -> 118.dp
            NavigationStatus.ARRIVED -> 126.dp
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = rightControlsBottomPad)
        ) {
            // Active Navigation Google Maps Tools: 3-state Voice, Search Along Route, Route Overview, Share ETA
            if (isActivelyNavigating) {
                if (abs(mapBearing % 360.0) > 3.0) {
                    CompassActionButton(
                        bearingDegrees = mapBearing,
                        containerColor = glassDark,
                        onClick = { sceneController.resetNorth() }
                    )
                }

                FloatingMapActionButton(
                    icon = when (navState.voiceMode) {
                        VoiceMode.FULL -> Icons.AutoMirrored.Rounded.VolumeUp
                        VoiceMode.ALERTS_ONLY -> Icons.Rounded.NotificationsActive
                        VoiceMode.MUTED -> Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = "Cycle voice mode",
                    containerColor = glassDark,
                    iconTint = if (navState.voiceMode == VoiceMode.MUTED) Color.White.copy(alpha = 0.45f) else Color.White,
                    onClick = {
                        val next = navigationEngine.cycleVoiceMode()
                        Toast.makeText(context, next.label, Toast.LENGTH_SHORT).show()
                    }
                )

                FloatingMapActionButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search along route / Add stop",
                    containerColor = glassDark,
                    iconTint = Color.White,
                    onClick = {
                        searchTargetMode = SearchTargetMode.ADD_STOP
                        searchQuery = ""
                        isSearchExpanded = true
                    }
                )

                val inOverview = cameraMode == CameraMode.ROUTE_OVERVIEW
                FloatingMapActionButton(
                    icon = Icons.Rounded.Route,
                    contentDescription = "Route overview",
                    containerColor = if (inOverview) accentColor else glassDark,
                    iconTint = Color.White,
                    onClick = { sceneController.toggleRouteOverview() }
                )

                FloatingMapActionButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = "Share live ETA",
                    containerColor = glassDark,
                    iconTint = Color.White,
                    onClick = {
                        val dest = navState.selectedPlace
                        val eta = GeoMath.formatEtaClock(navState.remainingDurationSeconds)
                        val dur = GeoMath.formatDuration(navState.remainingDurationSeconds)
                        val msg = if (dest != null) {
                            "Heading to ${dest.name} via GameNav Auto — $dur away (ETA $eta). " +
                                "https://www.openstreetmap.org/?mlat=${dest.point.latitude}&mlon=${dest.point.longitude}"
                        } else {
                            "Sharing my trip ETA: $dur (ETA $eta)"
                        }
                        shareTextViaChooser(context, "Share Trip ETA", msg)
                    }
                )
            }

            // Google Maps 3D / 2D Perspective Toggle Button
            val is3D = cameraMode == CameraMode.DRIVE_3D
            Surface(
                onClick = { sceneController.toggle3DMode() },
                color = if (is3D) accentColor.copy(alpha = 0.90f) else glassDark,
                shape = CircleShape,
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = if (is3D) 0.45f else 0.16f)),
                shadowElevation = 6.dp,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (is3D) "3D" else "2D",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Stacked dark glass pill: Theme Swatch Orb + Layers button (hide while navigating to save screen space)
            if (!isActivelyNavigating) {
                Surface(
                    color = glassDark,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    shadowElevation = 8.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(activeTheme.previewSwatches[0]))
                                .clickable { showThemeSheet = true }
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(activeTheme.previewSwatches[1]))
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(activeTheme.previewSwatches[3]))
                            )
                        }

                        IconButton(
                            onClick = { showThemeSheet = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = "Map Themes & Garage",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Vehicle GPS Lock / Recenter FAB (lights up when actively locked on vehicle)
            FloatingMapActionButton(
                icon = Icons.Rounded.MyLocation,
                contentDescription = "Recenter on vehicle",
                containerColor = if (isFollowingVehicle) accentColor.copy(alpha = 0.90f) else glassDark,
                iconTint = Color.White,
                borderColor = Color.White.copy(alpha = if (isFollowingVehicle) 0.45f else 0.16f),
                onClick = {
                    onRequestLocationPermission()
                    sceneController.recenter()
                }
            )
        }

        // 4. Bottom-Left Google Maps Driving Cluster: Re-center Pill + Road Speed Limit Sign + Live Speedometer
        val leftHudBottomPad = when (navState.status) {
            NavigationStatus.IDLE -> 150.dp
            NavigationStatus.ROUTE_PREVIEW -> 252.dp
            NavigationStatus.NAVIGATING, NavigationStatus.REROUTING -> 114.dp
            NavigationStatus.ARRIVED -> 124.dp
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 14.dp, bottom = leftHudBottomPad)
        ) {
            // Google Maps "Re-center" pill automatically appears whenever user pans away from vehicle
            if (!isFollowingVehicle && navState.status != NavigationStatus.ROUTE_PREVIEW) {
                RecenterPillButton(
                    accentColor = accentColor,
                    onClick = {
                        onRequestLocationPermission()
                        sceneController.recenter()
                    }
                )
            }

            // Road Speed Limit Sign + Live Speedometer (shown while navigating OR driving/speed limit detected)
            val limitVal = navState.currentSpeedLimitDisplay
            val showDrivingGauges = isActivelyNavigating ||
                (navState.status == NavigationStatus.IDLE && (limitVal != null || navState.speedDisplayValue > 0))

            if (showDrivingGauges) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (limitVal != null) {
                        SpeedLimitSign(
                            limitValue = limitVal,
                            unit = navState.distanceUnit,
                            isEstimated = navState.currentRoadInfo.isEstimated
                        )
                    }
                    SpeedometerBadge(
                        speedValue = navState.speedDisplayValue,
                        unitLabel = navState.speedUnitLabel,
                        bearingDegrees = navState.currentLocation.bearing,
                        theme = activeTheme,
                        isSpeeding = navState.isSpeeding
                    )
                    if (navState.isSimulating) {
                        Surface(
                            onClick = { navigationEngine.cycleSimulationSpeed() },
                            color = accentColor.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(14.dp),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = "Sim speed",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "SIM ${navState.simulationSpeedMultiplier.toInt()}x",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4b. Current Road Name Pill centered right above the bottom panel (Google Maps style)
        if ((isActivelyNavigating || navState.status == NavigationStatus.IDLE) &&
            navState.currentRoadName.isNotBlank() &&
            isFollowingVehicle
        ) {
            CurrentRoadNamePill(
                roadName = navState.currentRoadName,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (isActivelyNavigating) 100.dp else 142.dp)
            )
        }

        // 5. Loading indicator while calculating route
        if (navState.isLoadingRoute) {
            Surface(
                color = glassDark,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, accentColor),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    CircularProgressIndicator(
                        color = secondaryColor,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Calculating route...", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 6. Bottom Panel: Docked Search Sheet (IDLE) / Route Preview / Active Nav Footer / Arrival
        when (navState.status) {
            NavigationStatus.IDLE -> {
                Surface(
                    color = Color(0xF522252A),
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.30f))
                        )
                        Spacer(Modifier.height(9.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Search bar pill with Voice Search Mic + quick Demo Drive
                            Surface(
                                onClick = {
                                    searchTargetMode = SearchTargetMode.DESTINATION
                                    isSearchExpanded = true
                                },
                                color = Color(0xFF343840),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search",
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "Search here",
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { launchVoiceSearch(SearchTargetMode.DESTINATION) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = "Voice search",
                                            tint = secondaryColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Surface(
                                        onClick = { navigationEngine.startQuickDemoDrive() },
                                        color = accentColor.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Demo Drive",
                                                tint = secondaryColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Demo",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Circular Garage & Themes button
                            Surface(
                                onClick = { showThemeSheet = true },
                                color = Color(0xFF343840),
                                shape = CircleShape,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsCar,
                                        contentDescription = "Garage & Themes",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Compact Google Maps Quick Shortcut Row: Home, Work, Saved, Gas, Food
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            QuickShortcutChip(
                                icon = Icons.Rounded.Home,
                                label = if (homePlace != null) "Home" else "Set Home",
                                iconTint = secondaryColor,
                                onClick = {
                                    val h = homePlace
                                    if (h != null) {
                                        navigationEngine.previewDestination(h)
                                    } else {
                                        searchTargetMode = SearchTargetMode.SET_HOME
                                        searchQuery = ""
                                        isSearchExpanded = true
                                    }
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.Work,
                                label = if (workPlace != null) "Work" else "Set Work",
                                iconTint = accentColor,
                                onClick = {
                                    val w = workPlace
                                    if (w != null) {
                                        navigationEngine.previewDestination(w)
                                    } else {
                                        searchTargetMode = SearchTargetMode.SET_WORK
                                        searchQuery = ""
                                        isSearchExpanded = true
                                    }
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.Star,
                                label = if (favorites.isNotEmpty()) "Saved (${favorites.size})" else "Saved",
                                iconTint = Color(0xFFFFD54F),
                                onClick = {
                                    searchTargetMode = SearchTargetMode.DESTINATION
                                    searchQuery = ""
                                    isSearchExpanded = true
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.Search,
                                label = "Gas",
                                iconTint = Color(0xFF80E0F8),
                                onClick = {
                                    searchTargetMode = SearchTargetMode.DESTINATION
                                    searchQuery = "gas station"
                                    isSearchExpanded = true
                                }
                            )
                            QuickShortcutChip(
                                icon = Icons.Rounded.Search,
                                label = "Food",
                                iconTint = Color(0xFFF8D8D8),
                                onClick = {
                                    searchTargetMode = SearchTargetMode.DESTINATION
                                    searchQuery = "restaurant"
                                    isSearchExpanded = true
                                }
                            )
                        }
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(14.dp)
                ) {
                    when (navState.status) {
                        NavigationStatus.ROUTE_PREVIEW -> {
                            val selectedPlace = navState.selectedPlace
                            val isFav = selectedPlace != null && favorites.any {
                                it.id == selectedPlace.id || it.name == selectedPlace.name
                            }
                            RoutePreviewPanel(
                                navState = navState,
                                theme = activeTheme,
                                isFavorite = isFav,
                                onToggleFavorite = {
                                    selectedPlace?.let {
                                        val added = savedPlacesRepository.toggleFavorite(it)
                                        Toast.makeText(
                                            context,
                                            if (added) "Saved to Favorites" else "Removed from Favorites",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onSharePlace = {
                                    selectedPlace?.let { p ->
                                        shareTextViaChooser(
                                            context,
                                            "Share Location",
                                            "${p.name} (${p.subtitle}) — https://www.openstreetmap.org/?mlat=${p.point.latitude}&mlon=${p.point.longitude}"
                                        )
                                    }
                                },
                                onAddStopClick = {
                                    searchTargetMode = SearchTargetMode.ADD_STOP
                                    searchQuery = ""
                                    isSearchExpanded = true
                                },
                                onRemoveStop = { stopId -> navigationEngine.removeStop(stopId) },
                                onToggleRouteOption = { transform -> navigationEngine.updateRouteOptions(transform) },
                                onSelectAlternative = { navigationEngine.selectRouteAlternative(it) },
                                onStartLive = { navigationEngine.startNavigation(simulate = false) },
                                onStartSimulate = { navigationEngine.startNavigation(simulate = true) },
                                onShowSteps = { showStepsSheet = true },
                                onClose = { navigationEngine.clearPreview() }
                            )
                        }

                        NavigationStatus.NAVIGATING, NavigationStatus.REROUTING -> {
                            ActiveNavigationFooterBar(
                                navState = navState,
                                theme = activeTheme,
                                onShowSteps = { showStepsSheet = true },
                                onStop = { navigationEngine.stopNavigation() }
                            )
                        }

                        NavigationStatus.ARRIVED -> {
                            Surface(
                                color = cardColor,
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(2.dp, secondaryColor),
                                shadowElevation = 10.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(18.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "MISSION COMPLETE",
                                            color = secondaryColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.2.sp
                                        )
                                        Text(
                                            text = "Arrived at ${navState.selectedPlace?.name ?: "destination"}",
                                            color = Color.White,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Button(
                                        onClick = { navigationEngine.stopNavigation() },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                                    ) {
                                        Text("Done", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        NavigationStatus.IDLE -> Unit
                    }
                }
            }
        }

        // 7. Full-screen Google Maps-style Search Overlay (Destination / Add Stop / Set Home / Set Work)
        if (isSearchExpanded) {
            SearchOverlayPanel(
                targetMode = searchTargetMode,
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onVoiceSearchClick = { launchVoiceSearch(searchTargetMode) },
                results = searchResults,
                homePlace = homePlace,
                workPlace = workPlace,
                favorites = favorites,
                recentPlaces = persistedRecents.ifEmpty { navState.recentPlaces },
                onClearRecents = { savedPlacesRepository.clearRecents() },
                isSearching = isSearching,
                origin = navState.currentLocation.point,
                unit = navState.distanceUnit,
                theme = activeTheme,
                onSelectPlace = { place ->
                    isSearchExpanded = false
                    searchQuery = ""
                    when (searchTargetMode) {
                        SearchTargetMode.DESTINATION -> navigationEngine.previewDestination(place)
                        SearchTargetMode.ADD_STOP -> navigationEngine.addStop(place)
                        SearchTargetMode.SET_HOME -> {
                            savedPlacesRepository.setHome(place)
                            Toast.makeText(context, "Home set to ${place.name}", Toast.LENGTH_SHORT).show()
                        }
                        SearchTargetMode.SET_WORK -> {
                            savedPlacesRepository.setWork(place)
                            Toast.makeText(context, "Work set to ${place.name}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    searchTargetMode = SearchTargetMode.DESTINATION
                },
                onSetHomeClick = {
                    searchTargetMode = SearchTargetMode.SET_HOME
                    searchQuery = ""
                },
                onSetWorkClick = {
                    searchTargetMode = SearchTargetMode.SET_WORK
                    searchQuery = ""
                },
                onClose = {
                    isSearchExpanded = false
                    searchTargetMode = SearchTargetMode.DESTINATION
                }
            )
        }
    }

    // 8. Game Map Themes & Settings Bottom Sheet
    if (showThemeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showThemeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(activeTheme.hudSurfaceHex)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Game Map Themes",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Changes sync live to both your phone and Android Auto display.",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )

                GameMapThemes.ALL.forEach { theme ->
                    ThemePreviewCard(
                        theme = theme,
                        isSelected = theme.id == activeTheme.id,
                        onClick = {
                            themeRepository.selectTheme(theme)
                            showThemeSheet = false
                        }
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                Text(
                    text = "Garage — Vehicle Avatar",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    com.gamenav.auto.core.theme.VehicleAvatar.entries.forEach { avatar ->
                        val selected = avatar == activeAvatar
                        Surface(
                            onClick = { themeRepository.selectAvatar(avatar) },
                            color = if (selected) accentColor.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.07f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = if (selected) accentColor else Color.White.copy(alpha = 0.14f)
                            )
                        ) {
                            Text(
                                text = avatar.label,
                                color = if (selected) secondaryColor else Color.White,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Distance Units", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (distanceUnit == DistanceUnit.IMPERIAL) "Miles, feet, MPH" else "Kilometers, meters, KM/H",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(onClick = { themeRepository.toggleDistanceUnit() }) {
                        Text(
                            if (distanceUnit == DistanceUnit.IMPERIAL) "Switch to Metric" else "Switch to Imperial",
                            color = secondaryColor
                        )
                    }
                }

                Surface(
                    color = Color.White.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Android Auto Tip",
                            color = secondaryColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Google requires Car App Library navigation apps to be installed via Google Play (such as Play Console Internal App Sharing) to appear in a real car, or tested on a PC with the Desktop Head Unit (DHU).",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = "Unofficial artistic map themes inspired by video games. Powered by OpenStreetMap, OpenFreeMap, Overpass, and OSRM.",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    // 9. Turn-by-Turn Steps Sheet
    if (showStepsSheet && navState.activeRoute != null) {
        val route = navState.activeRoute!!
        ModalBottomSheet(
            onDismissRequest = { showStepsSheet = false },
            containerColor = Color(activeTheme.hudSurfaceHex)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .padding(horizontal = 18.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Turn-by-Turn Steps (${route.steps.size})",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(route.steps) { step ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(activeTheme.hudCardHex), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = maneuverIcon(step.maneuverType),
                                contentDescription = null,
                                tint = secondaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(step.instruction, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                if (step.distanceMeters > 0) {
                                    Text(
                                        GeoMath.formatDistance(step.distanceMeters, navState.distanceUnit),
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun QuickShortcutChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color(0xFF343840),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun shareTextViaChooser(context: Context, title: String, text: String) {
    runCatching {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, title))
    }
}

