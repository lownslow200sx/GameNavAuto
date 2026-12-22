package com.gamenav.auto.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.model.NavigationState
import com.gamenav.auto.core.model.NavigationStatus
import com.gamenav.auto.core.model.SearchPlace
import com.gamenav.auto.core.nav.NavigationEngine
import com.gamenav.auto.core.network.PlaceSearchService
import com.gamenav.auto.core.theme.GameMapThemes
import com.gamenav.auto.core.theme.MapTheme
import com.gamenav.auto.core.theme.ThemeRepository
import com.gamenav.auto.map.MapSceneController
import com.gamenav.auto.ui.components.FloatingMapActionButton
import com.gamenav.auto.ui.components.NavigationManeuverBanner
import com.gamenav.auto.ui.components.SpeedometerBadge
import com.gamenav.auto.ui.components.ThemePreviewCard
import com.gamenav.auto.ui.components.maneuverIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.maps.MapView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameNavPhoneScreen(
    themeRepository: ThemeRepository,
    navigationEngine: NavigationEngine,
    startupError: String? = null,
    onRequestLocationPermission: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeTheme by themeRepository.activeTheme.collectAsState()
    val activeAvatar by themeRepository.activeAvatar.collectAsState()
    val distanceUnit by themeRepository.distanceUnit.collectAsState()
    val navState by navigationEngine.state.collectAsState()

    val sceneController = remember { MapSceneController(context, themeRepository) }

    var isSearchExpanded by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<SearchPlace>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showStepsSheet by remember { mutableStateOf(false) }
    var mapError by remember { mutableStateOf(startupError) }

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

                        // Top-Right circular glass button: 1-tap Day/Night for GTA 6 or Compass North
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

        // 3. Bottom-Right Stacked Floating Controls (exact Game Maps IRL pill + separate Recenter arrow)
        val rightControlsBottomPad = when (navState.status) {
            NavigationStatus.IDLE -> 112.dp
            NavigationStatus.ROUTE_PREVIEW -> 196.dp
            NavigationStatus.NAVIGATING, NavigationStatus.REROUTING -> 116.dp
            NavigationStatus.ARRIVED -> 124.dp
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = rightControlsBottomPad)
        ) {
            // Voice toggle during navigation
            if (navState.status == NavigationStatus.NAVIGATING || navState.status == NavigationStatus.REROUTING) {
                FloatingMapActionButton(
                    icon = if (navState.isVoiceMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Toggle voice guidance",
                    containerColor = glassDark,
                    iconTint = if (navState.isVoiceMuted) Color.White.copy(alpha = 0.5f) else Color.White,
                    onClick = { navigationEngine.toggleVoiceMute() }
                )
            }

            // Stacked dark glass pill: Theme Swatch Orb + Layers button (just like Game Maps IRL!)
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
                    // Mini map theme preview orb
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

                    // Layers / Themes icon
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

            // Separate GPS Recenter arrow FAB (exact Game Maps IRL paper-plane icon)
            FloatingMapActionButton(
                icon = Icons.Rounded.NearMe,
                contentDescription = "Recenter on my location",
                containerColor = glassDark,
                iconTint = Color.White,
                borderColor = Color.White.copy(alpha = 0.14f),
                onClick = {
                    onRequestLocationPermission()
                    sceneController.recenter()
                }
            )
        }

        // 4. Bottom-Left Speedometer & Simulator Speed Control during active nav
        if (navState.status == NavigationStatus.NAVIGATING || navState.status == NavigationStatus.REROUTING) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(start = 14.dp, bottom = 104.dp)
            ) {
                SpeedometerBadge(
                    speedValue = navState.speedDisplayValue,
                    unitLabel = navState.speedUnitLabel,
                    bearingDegrees = navState.currentLocation.bearing,
                    theme = activeTheme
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
                // Docked rounded dark-glass bottom search sheet (exact Game Maps IRL layout!)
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
                            .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp)
                    ) {
                        // Subtle centered pill grab handle
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.White.copy(alpha = 0.30f))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Search bar pill
                            Surface(
                                onClick = { isSearchExpanded = true },
                                color = Color(0xFF343840),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search",
                                        tint = Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Search places or tap a business",
                                        color = Color.White.copy(alpha = 0.62f),
                                        fontSize = 15.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    // Quick 1-tap Demo Drive trigger inside search bar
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

                            // Circular Garage & Themes button on right (mirrors Game Maps IRL profile button)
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
                            RoutePreviewCard(
                                navState = navState,
                                theme = activeTheme,
                                onSelectAlternative = { navigationEngine.selectRouteAlternative(it) },
                                onStartLive = { navigationEngine.startNavigation(simulate = false) },
                                onStartSimulate = { navigationEngine.startNavigation(simulate = true) },
                                onShowSteps = { showStepsSheet = true },
                                onClose = { navigationEngine.clearPreview() }
                            )
                        }

                        NavigationStatus.NAVIGATING, NavigationStatus.REROUTING -> {
                            ActiveNavigationFooter(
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

        // 7. Full-screen Google Maps-style Search Overlay
        if (isSearchExpanded) {
            SearchOverlayScreen(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                results = searchResults,
                recentPlaces = navState.recentPlaces,
                isSearching = isSearching,
                origin = navState.currentLocation.point,
                unit = navState.distanceUnit,
                theme = activeTheme,
                onSelectPlace = { place ->
                    isSearchExpanded = false
                    searchQuery = ""
                    navigationEngine.previewDestination(place)
                },
                onClose = {
                    isSearchExpanded = false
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
                            text = "Android Auto Sideload Tip",
                            color = secondaryColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "To see a sideloaded APK in Android Auto: open Phone Settings → Android Auto → tap Version 10 times to enable Developer Settings → enable Unknown Sources.",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = "Unofficial artistic map themes inspired by video games. Powered by OpenStreetMap, OpenFreeMap, and OSRM.",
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
private fun RoutePreviewCard(
    navState: NavigationState,
    theme: MapTheme,
    onSelectAlternative: (Int) -> Unit,
    onStartLive: () -> Unit,
    onStartSimulate: () -> Unit,
    onShowSteps: () -> Unit,
    onClose: () -> Unit
) {
    val route = navState.activeRoute ?: return
    val accent = Color(theme.hudAccentHex)
    val secondary = Color(theme.hudSecondaryHex)

    Surface(
        color = Color(theme.hudCardHex).copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = route.destination.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${GeoMath.formatDuration(route.totalDurationSeconds)} (${GeoMath.formatDistance(route.totalDistanceMeters, navState.distanceUnit)}) • ETA ${GeoMath.formatEtaClock(route.totalDurationSeconds)}",
                        color = secondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            if (navState.availableRoutes.size > 1) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    navState.availableRoutes.forEachIndexed { idx, alt ->
                        val selected = idx == navState.selectedRouteIndex
                        Surface(
                            onClick = { onSelectAlternative(idx) },
                            color = if (selected) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) accent else Color.White.copy(alpha = 0.14f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = GeoMath.formatDuration(alt.totalDurationSeconds),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${GeoMath.formatDistance(alt.totalDistanceMeters, navState.distanceUnit)} • ${alt.summary}",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onStartLive,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }

                OutlinedButton(
                    onClick = onStartSimulate,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, secondary),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Simulate", color = secondary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                Surface(
                    onClick = onShowSteps,
                    color = Color.White.copy(alpha = 0.08f),
                    shape = CircleShape,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "Steps", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveNavigationFooter(
    navState: NavigationState,
    theme: MapTheme,
    onShowSteps: () -> Unit,
    onStop: () -> Unit
) {
    val accent = Color(theme.hudAccentHex)
    val secondary = Color(theme.hudSecondaryHex)

    Surface(
        color = Color(theme.hudCardHex).copy(alpha = 0.96f),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
        shadowElevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                onClick = onStop,
                color = Color(0xFFE53935),
                shape = CircleShape,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, contentDescription = "End navigation", tint = Color.White)
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = GeoMath.formatDuration(navState.remainingDurationSeconds),
                    color = secondary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${GeoMath.formatDistance(navState.remainingDistanceMeters, navState.distanceUnit)} • ${GeoMath.formatEtaClock(navState.remainingDurationSeconds)}",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            IconButton(onClick = onShowSteps) {
                Icon(Icons.AutoMirrored.Rounded.List, contentDescription = "All steps", tint = Color.White)
            }
        }
    }
}

@Composable
private fun SearchOverlayScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<SearchPlace>,
    recentPlaces: List<SearchPlace>,
    isSearching: Boolean,
    origin: com.gamenav.auto.core.model.GeoPoint,
    unit: DistanceUnit,
    theme: MapTheme,
    onSelectPlace: (SearchPlace) -> Unit,
    onClose: () -> Unit
) {
    val bg = Color(theme.hudSurfaceHex)
    val accent = Color(theme.hudAccentHex)
    val secondary = Color(theme.hudSecondaryHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search destination, address, or POI...", color = Color.White.copy(alpha = 0.5f)) },
                singleLine = true,
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.White)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    cursorColor = secondary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        // Quick nearby category chips (Gas, Food, Coffee, Parking, Groceries)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            PlaceSearchService.QUICK_CATEGORIES.forEach { (label, queryTerm) ->
                Surface(
                    onClick = { onQueryChange(queryTerm) },
                    color = Color(theme.hudCardHex),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = label,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (isSearching) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                CircularProgressIndicator(color = secondary)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            if (query.isNotBlank()) {
                items(results) { place ->
                    PlaceResultRow(place = place, origin = origin, unit = unit, isRecent = false, theme = theme) {
                        onSelectPlace(place)
                    }
                }
            } else {
                if (recentPlaces.isNotEmpty()) {
                    item {
                        Text(
                            text = "RECENT",
                            color = secondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                    items(recentPlaces) { place ->
                        PlaceResultRow(place = place, origin = origin, unit = unit, isRecent = true, theme = theme) {
                            onSelectPlace(place)
                        }
                    }
                }

                item {
                    Text(
                        text = "QUICK DEMO DRIVES",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                    )
                }
                items(PlaceSearchService.DEMO_DESTINATIONS) { demo ->
                    PlaceResultRow(place = demo, origin = origin, unit = unit, isRecent = false, theme = theme) {
                        onSelectPlace(demo)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceResultRow(
    place: SearchPlace,
    origin: com.gamenav.auto.core.model.GeoPoint,
    unit: DistanceUnit,
    isRecent: Boolean,
    theme: MapTheme,
    onClick: () -> Unit
) {
    val dist = GeoMath.formatDistance(GeoMath.distanceMeters(origin, place.point), unit)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(theme.hudCardHex), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(
            imageVector = if (isRecent) Icons.Rounded.History else Icons.Rounded.Place,
            contentDescription = null,
            tint = Color(theme.hudSecondaryHex),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = place.name,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = place.subtitle,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = dist,
            color = Color(theme.hudAccentHex),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
