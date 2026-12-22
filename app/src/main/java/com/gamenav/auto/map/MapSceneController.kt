package com.gamenav.auto.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.NavigationState
import com.gamenav.auto.core.model.NavigationStatus
import com.gamenav.auto.core.model.SearchPlace
import com.gamenav.auto.core.theme.GameMapThemes
import com.gamenav.auto.core.theme.MapTheme
import com.gamenav.auto.core.theme.ThemeRepository
import com.gamenav.auto.core.theme.VehicleAvatar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

enum class CameraMode {
    DRIVE_3D,
    NORTH_2D,
    ROUTE_OVERVIEW
}

/**
 * Shared MapLibre rendering controller used by both the Phone MapView and the Android Auto Presentation MapView.
 * Provides Google Maps-style 60-degree 3D driving view with lower-third vehicle placement, speed-adaptive zoom,
 * reactive vehicle-follow / Re-center state, live compass bearing, route overview, multi-stop markers,
 * and custom game-themed POI blips.
 */
class MapSceneController(
    private val context: Context,
    private val themeRepository: ThemeRepository
) {
    private var map: MapLibreMap? = null
    private var appliedThemeId: String? = null
    private var activeAvatar: VehicleAvatar = themeRepository.activeAvatar.value
    private var latestState: NavigationState? = null
    private var latestTheme: MapTheme? = null
    private var isStyleReady: Boolean = false
    private var lastPreviewRouteId: String? = null
    private var cameraPadding: IntArray = intArrayOf(64, 160, 64, 240)
    private var preferredDrivingMode: CameraMode = CameraMode.DRIVE_3D

    private val _isFollowingVehicle = MutableStateFlow(true)
    val isFollowingVehicle: StateFlow<Boolean> = _isFollowingVehicle.asStateFlow()

    private val _cameraMode = MutableStateFlow(CameraMode.DRIVE_3D)
    val cameraMode: StateFlow<CameraMode> = _cameraMode.asStateFlow()

    private val _mapBearingDegrees = MutableStateFlow(0.0)
    val mapBearingDegrees: StateFlow<Double> = _mapBearingDegrees.asStateFlow()

    var followUser: Boolean
        get() = _isFollowingVehicle.value
        set(value) {
            _isFollowingVehicle.value = value
        }

    fun attachMap(
        mapLibreMap: MapLibreMap,
        initialTheme: MapTheme,
        initialState: NavigationState,
        onMapLongClick: ((GeoPoint) -> Unit)? = null,
        onPoiClick: ((SearchPlace) -> Unit)? = null,
        onCameraMovedByUser: (() -> Unit)? = null
    ) {
        map = mapLibreMap
        latestTheme = initialTheme
        latestState = initialState
        isStyleReady = false
        appliedThemeId = null

        runCatching { mapLibreMap.setMaxPitchPreference(65.0) }

        mapLibreMap.uiSettings.apply {
            isCompassEnabled = false
            isLogoEnabled = false
            isAttributionEnabled = false
            isTiltGesturesEnabled = true
            isRotateGesturesEnabled = true
        }

        if (onPoiClick != null) {
            mapLibreMap.addOnMapClickListener { latLng ->
                val screenPt = mapLibreMap.projection.toScreenLocation(latLng)
                val tapBox = RectF(
                    screenPt.x - 44f,
                    screenPt.y - 44f,
                    screenPt.x + 44f,
                    screenPt.y + 44f
                )
                val features = mapLibreMap.queryRenderedFeatures(
                    tapBox,
                    LAYER_POI_BLIPS,
                    LAYER_AIRPORT_BLIPS
                )
                val hit = features.firstOrNull() ?: return@addOnMapClickListener false
                val name = hit.getStringProperty("name:latin")?.takeIf { it.isNotBlank() }
                    ?: hit.getStringProperty("name")?.takeIf { it.isNotBlank() }
                    ?: return@addOnMapClickListener false
                val osmSub = hit.getStringProperty("subclass") ?: ""
                val osmClass = hit.getStringProperty("class") ?: ""
                val categoryLabel = osmSub.ifBlank { osmClass }
                    .replace('_', ' ')
                    .replaceFirstChar { it.uppercase() }
                    .ifBlank { "Business" }
                val geomPt = hit.geometry() as? Point
                val targetPoint = if (geomPt != null) {
                    GeoPoint(geomPt.latitude(), geomPt.longitude())
                } else {
                    GeoPoint(latLng.latitude, latLng.longitude)
                }
                onPoiClick(
                    SearchPlace(
                        id = "poi_${name}_${targetPoint.latitude}_${targetPoint.longitude}",
                        name = name,
                        subtitle = "$categoryLabel • Map location",
                        point = targetPoint,
                        category = categoryLabel
                    )
                )
                true
            }
        }

        if (onMapLongClick != null) {
            mapLibreMap.addOnMapLongClickListener { latLng ->
                onMapLongClick(GeoPoint(latLng.latitude, latLng.longitude))
                true
            }
        }

        mapLibreMap.addOnCameraMoveStartedListener { reason ->
            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                _isFollowingVehicle.value = false
                onCameraMovedByUser?.invoke()
            }
        }

        mapLibreMap.addOnCameraMoveListener {
            _mapBearingDegrees.value = mapLibreMap.cameraPosition.bearing
        }

        applyTheme(initialTheme)
    }

    fun detachMap() {
        map = null
        isStyleReady = false
        appliedThemeId = null
    }

    fun setVisiblePadding(left: Int, top: Int, right: Int, bottom: Int) {
        cameraPadding = intArrayOf(left, top, right, bottom)
    }

    fun setVisibleAreaRect(surfaceWidth: Int, surfaceHeight: Int, stableArea: Rect) {
        if (surfaceWidth <= 0 || surfaceHeight <= 0) return
        val left = stableArea.left.coerceAtLeast(24)
        val top = stableArea.top.coerceAtLeast(24)
        val right = (surfaceWidth - stableArea.right).coerceAtLeast(24)
        val bottom = (surfaceHeight - stableArea.bottom).coerceAtLeast(24)
        cameraPadding = intArrayOf(left, top, right, bottom)
    }

    fun applyTheme(theme: MapTheme) {
        latestTheme = theme
        val mapLibreMap = map ?: return
        if (appliedThemeId == theme.id && isStyleReady) return

        appliedThemeId = theme.id
        isStyleReady = false
        runCatching {
            val styleJson = themeRepository.loadStyleJson(context, theme)
            mapLibreMap.setStyle(Style.Builder().fromJson(styleJson)) { style ->
                runCatching {
                    setupDynamicOverlayLayers(style, theme)
                }.onFailure { err ->
                    android.util.Log.e("MapSceneController", "Overlay setup failed", err)
                }
                isStyleReady = true
                latestState?.let { renderState(it, forceCamera = true) }
            }
        }.onFailure { err ->
            android.util.Log.e("MapSceneController", "Failed to load theme style ${theme.id}", err)
        }
    }

    fun renderState(state: NavigationState, forceCamera: Boolean = false) {
        val prevStatus = latestState?.status
        latestState = state
        val mapLibreMap = map ?: return
        val style = mapLibreMap.style ?: return
        if (!isStyleReady || !style.isFullyLoaded) return

        // Automatically snap back into preferred 3D driving follow when navigation starts
        if (prevStatus != NavigationStatus.NAVIGATING && state.status == NavigationStatus.NAVIGATING) {
            _cameraMode.value = preferredDrivingMode
            _isFollowingVehicle.value = true
        }
        if (state.status == NavigationStatus.IDLE && _cameraMode.value == CameraMode.ROUTE_OVERVIEW) {
            _cameraMode.value = preferredDrivingMode
        }

        runCatching {
            updateRouteLayers(style, state)
            updateWaypointsLayer(style, state)
            updateDestinationPin(style, state)
            updateVehiclePuck(style, state)
        }.onFailure { err ->
            android.util.Log.e("MapSceneController", "Layer update failed", err)
        }

        runCatching {
            when (state.status) {
                NavigationStatus.ROUTE_PREVIEW -> {
                    val route = state.activeRoute
                    if (route != null && (forceCamera || lastPreviewRouteId != route.id)) {
                        lastPreviewRouteId = route.id
                        fitRouteBounds(mapLibreMap, route.geometry)
                    }
                }
                NavigationStatus.NAVIGATING, NavigationStatus.REROUTING -> {
                    lastPreviewRouteId = null
                    if (_cameraMode.value == CameraMode.ROUTE_OVERVIEW) {
                        if (forceCamera) {
                            state.activeRoute?.let { fitRouteBounds(mapLibreMap, it.geometry) }
                        }
                    } else if (_isFollowingVehicle.value || forceCamera) {
                        animateToVehicle(mapLibreMap, state, isNavigating = true, durationMs = if (forceCamera) 550 else 350)
                    }
                }
                NavigationStatus.IDLE, NavigationStatus.ARRIVED -> {
                    lastPreviewRouteId = null
                    if (_isFollowingVehicle.value || forceCamera) {
                        animateToVehicle(mapLibreMap, state, isNavigating = false, durationMs = if (forceCamera) 550 else 450)
                    }
                }
            }
        }.onFailure { err ->
            android.util.Log.e("MapSceneController", "Camera update failed", err)
        }
    }

    private fun animateToVehicle(
        mapLibreMap: MapLibreMap,
        state: NavigationState,
        isNavigating: Boolean,
        durationMs: Int
    ) {
        val fix = state.currentLocation
        val is3D = _cameraMode.value == CameraMode.DRIVE_3D
        val viewHeight = mapLibreMap.height

        // Speed-adaptive Google Maps driving zoom (tighter in city, wider on highways)
        val targetZoom = when {
            isNavigating && is3D -> when {
                fix.speedMps > 24f -> 15.5 // Highway (55+ mph)
                fix.speedMps > 13f -> 16.4 // Arterial (30-55 mph)
                else -> 17.1               // City streets / turns
            }
            isNavigating -> 15.8
            is3D -> 16.0
            else -> 15.0
        }

        val targetTilt = when {
            is3D && isNavigating -> 60.0 // Steep Google Maps 3D driving perspective
            is3D -> 52.0                 // Crisp 3D skyline perspective in free-drive
            else -> 0.0
        }

        val targetBearing = when {
            !is3D -> 0.0 // North-up in 2D mode
            isNavigating -> fix.bearing.toDouble()
            fix.speedMps > 1.8f -> fix.bearing.toDouble()
            else -> mapLibreMap.cameraPosition.bearing
        }

        val builder = CameraPosition.Builder()
            .target(LatLng(fix.point.latitude, fix.point.longitude))
            .zoom(targetZoom)
            .tilt(targetTilt)
            .bearing(targetBearing)

        // Lower-third vehicle offset in 3D view (only when MapView has valid layout bounds)
        if (viewHeight > 200f) {
            val topPad = when {
                is3D && isNavigating -> (viewHeight * 0.42).toDouble()
                is3D -> (viewHeight * 0.14).toDouble()
                else -> 0.0
            }
            builder.padding(0.0, topPad, 0.0, 0.0)
        }

        mapLibreMap.animateCamera(CameraUpdateFactory.newCameraPosition(builder.build()), durationMs)
    }

    /**
     * Google Maps-style Re-center on vehicle: locks follow mode back on, exits Route Overview if active,
     * and smoothly flies straight to your vehicle in your preferred 3D/2D view.
     */
    fun recenter() {
        if (_cameraMode.value == CameraMode.ROUTE_OVERVIEW) {
            _cameraMode.value = preferredDrivingMode
        }
        _isFollowingVehicle.value = true
        val state = latestState ?: return
        val mapLibreMap = map ?: return
        val isNav = state.status == NavigationStatus.NAVIGATING || state.status == NavigationStatus.REROUTING
        runCatching {
            animateToVehicle(mapLibreMap, state, isNavigating = isNav, durationMs = 550)
        }
    }

    /**
     * Toggles between Google Maps 3D driving view (60° tilt, heading-up) and 2D North-Up flat view.
     */
    fun toggle3DMode(): CameraMode {
        val next = if (_cameraMode.value == CameraMode.DRIVE_3D) {
            CameraMode.NORTH_2D
        } else {
            CameraMode.DRIVE_3D
        }
        preferredDrivingMode = next
        _cameraMode.value = next

        val mapLibreMap = map ?: return next
        val state = latestState
        if (_isFollowingVehicle.value && state != null) {
            val isNav = state.status == NavigationStatus.NAVIGATING || state.status == NavigationStatus.REROUTING
            runCatching { animateToVehicle(mapLibreMap, state, isNavigating = isNav, durationMs = 500) }
        } else {
            // Tilt/flatten right where the user is currently looking
            val cur = mapLibreMap.cameraPosition
            val updated = CameraPosition.Builder(cur)
                .tilt(if (next == CameraMode.DRIVE_3D) 52.0 else 0.0)
                .bearing(if (next == CameraMode.NORTH_2D) 0.0 else cur.bearing)
                .padding(0.0, 0.0, 0.0, 0.0)
                .build()
            runCatching { mapLibreMap.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 450) }
        }
        return next
    }

    /**
     * Google Maps Route Overview toggle during active navigation: zooms out to show the entire route,
     * or taps back into 3D turn-by-turn vehicle follow.
     */
    fun toggleRouteOverview(): Boolean {
        val state = latestState ?: return false
        val route = state.activeRoute ?: return false
        val mapLibreMap = map ?: return false

        return if (_cameraMode.value == CameraMode.ROUTE_OVERVIEW) {
            _cameraMode.value = preferredDrivingMode
            _isFollowingVehicle.value = true
            runCatching { animateToVehicle(mapLibreMap, state, isNavigating = true, durationMs = 550) }
            false
        } else {
            _cameraMode.value = CameraMode.ROUTE_OVERVIEW
            _isFollowingVehicle.value = false
            fitRouteBounds(mapLibreMap, route.geometry)
            true
        }
    }

    fun resetNorth() {
        val mapLibreMap = map ?: return
        val current = mapLibreMap.cameraPosition
        val updated = CameraPosition.Builder(current)
            .bearing(0.0)
            .build()
        runCatching { mapLibreMap.animateCamera(CameraUpdateFactory.newCameraPosition(updated), 350) }
    }

    fun zoomBy(delta: Double) {
        val mapLibreMap = map ?: return
        val current = mapLibreMap.cameraPosition
        val nextZoom = (current.zoom + delta).coerceIn(3.0, 20.0)
        runCatching { mapLibreMap.animateCamera(CameraUpdateFactory.zoomTo(nextZoom), 250) }
    }

    fun scrollBy(distanceX: Float, distanceY: Float) {
        val mapLibreMap = map ?: return
        _isFollowingVehicle.value = false
        mapLibreMap.scrollBy(-distanceX, -distanceY)
    }

    fun scaleBy(scaleFactor: Float) {
        val mapLibreMap = map ?: return
        if (scaleFactor <= 0f) return
        val zoomDelta = kotlin.math.ln(scaleFactor.toDouble()) / kotlin.math.ln(2.0)
        zoomBy(zoomDelta)
    }

    private fun fitRouteBounds(mapLibreMap: MapLibreMap, geometry: List<GeoPoint>) {
        if (geometry.size < 2) return
        val builder = LatLngBounds.Builder()
        geometry.forEach { builder.include(LatLng(it.latitude, it.longitude)) }
        runCatching {
            // Reset any 3D tilt/offset first so overview frames cleanly
            val cur = mapLibreMap.cameraPosition
            if (cur.tilt > 1.0) {
                mapLibreMap.moveCamera(
                    CameraUpdateFactory.newCameraPosition(
                        CameraPosition.Builder(cur).tilt(0.0).bearing(0.0).padding(0.0, 0.0, 0.0, 0.0).build()
                    )
                )
            }
            mapLibreMap.animateCamera(
                CameraUpdateFactory.newLatLngBounds(
                    builder.build(),
                    cameraPadding[0] + 40,
                    cameraPadding[1] + 60,
                    cameraPadding[2] + 40,
                    cameraPadding[3] + 60
                ),
                600
            )
        }
    }

    private fun setupDynamicOverlayLayers(style: Style, theme: MapTheme) {
        GamePoiIcons.registerIntoStyle(style, theme)
        style.addImage(IMAGE_PUCK, createVehiclePuckBitmap(theme))
        style.addImage(IMAGE_PIN, createDestinationPinBitmap(theme))
        for (idx in 1..4) {
            style.addImage("$IMAGE_STOP_PREFIX$idx", createStopMarkerBitmap(idx, theme))
        }

        val labelHaloColor = if (GameMapThemes.isGta6Theme(theme)) {
            Color.parseColor("#111111")
        } else {
            theme.hudSurfaceHex.toInt()
        }

        if (style.getSource(SOURCE_ALT_ROUTES) == null) style.addSource(GeoJsonSource(SOURCE_ALT_ROUTES))
        if (style.getSource(SOURCE_ACTIVE_ROUTE) == null) style.addSource(GeoJsonSource(SOURCE_ACTIVE_ROUTE))
        if (style.getSource(SOURCE_WAYPOINTS) == null) style.addSource(GeoJsonSource(SOURCE_WAYPOINTS))
        if (style.getSource(SOURCE_DESTINATION) == null) style.addSource(GeoJsonSource(SOURCE_DESTINATION))
        if (style.getSource(SOURCE_VEHICLE) == null) style.addSource(GeoJsonSource(SOURCE_VEHICLE))

        // Route lines added before POI blips so business icons & pins stay crisp above the road line
        style.addLayer(
            LineLayer(LAYER_ALT_ROUTES, SOURCE_ALT_ROUTES).withProperties(
                PropertyFactory.lineColor(Color.parseColor(theme.routeAltHex)),
                PropertyFactory.lineWidth(6.5f),
                PropertyFactory.lineOpacity(0.65f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )

        style.addLayer(
            LineLayer(LAYER_ROUTE_CASING, SOURCE_ACTIVE_ROUTE).withProperties(
                PropertyFactory.lineColor(Color.parseColor(theme.routeCasingHex)),
                PropertyFactory.lineWidth(
                    Expression.interpolate(
                        Expression.exponential(1.4f),
                        Expression.zoom(),
                        Expression.stop(10, 8.5f),
                        Expression.stop(16, 16.5f),
                        Expression.stop(19, 24f)
                    )
                ),
                PropertyFactory.lineBlur(1.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )

        style.addLayer(
            LineLayer(LAYER_ROUTE_PRIMARY, SOURCE_ACTIVE_ROUTE).withProperties(
                PropertyFactory.lineColor(Color.parseColor(theme.routePrimaryHex)),
                PropertyFactory.lineWidth(
                    Expression.interpolate(
                        Expression.exponential(1.4f),
                        Expression.zoom(),
                        Expression.stop(10, 5.0f),
                        Expression.stop(16, 10.5f),
                        Expression.stop(19, 15.5f)
                    )
                ),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )

        // Real-world businesses & locations styled as large authentic GTA 6 / Warzone / GTA V blips
        val poiLayer = SymbolLayer(LAYER_POI_BLIPS, SOURCE_OPENMAPTILES).apply {
            setSourceLayer("poi")
            setMinZoom(12.2f)
            setFilter(
                Expression.any(
                    Expression.has("subclass"),
                    Expression.has("class")
                )
            )
            setProperties(
                PropertyFactory.iconImage(GamePoiIcons.buildPoiIconExpression()),
                PropertyFactory.iconSize(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(12.2f, 0.58f),
                        Expression.stop(14.0f, 0.72f),
                        Expression.stop(16.0f, 0.86f),
                        Expression.stop(18.0f, 0.98f)
                    )
                ),
                PropertyFactory.iconPadding(4f),
                PropertyFactory.iconAllowOverlap(false),
                PropertyFactory.symbolSortKey(
                    Expression.coalesce(Expression.get("rank"), Expression.literal(100))
                ),
                PropertyFactory.textField(
                    Expression.upcase(
                        Expression.coalesce(Expression.get("name:latin"), Expression.get("name"))
                    )
                ),
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                PropertyFactory.textSize(
                    Expression.interpolate(
                        Expression.linear(),
                        Expression.zoom(),
                        Expression.stop(13.2f, 0f),
                        Expression.stop(13.6f, 10.8f),
                        Expression.stop(16.5f, 12.8f)
                    )
                ),
                PropertyFactory.textOffset(arrayOf(0f, 2.45f)),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                PropertyFactory.textMaxWidth(9.5f),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textHaloColor(labelHaloColor),
                PropertyFactory.textHaloWidth(2.6f),
                PropertyFactory.textOptional(true)
            )
        }
        if (style.getSource(SOURCE_OPENMAPTILES) != null && style.getLayer(LAYER_POI_BLIPS) == null) {
            runCatching { style.addLayer(poiLayer) }
        }

        // Airports / airfields
        val airportLayer = SymbolLayer(LAYER_AIRPORT_BLIPS, SOURCE_OPENMAPTILES).apply {
            setSourceLayer("aerodrome_label")
            setMinZoom(9.5f)
            setProperties(
                PropertyFactory.iconImage(GamePoiIcons.BlipCategory.AIRPORT.imageId),
                PropertyFactory.iconSize(0.84f),
                PropertyFactory.textField(
                    Expression.upcase(
                        Expression.coalesce(Expression.get("name:latin"), Expression.get("name"))
                    )
                ),
                PropertyFactory.textFont(arrayOf("Noto Sans Bold")),
                PropertyFactory.textSize(12.5f),
                PropertyFactory.textOffset(arrayOf(0f, 2.5f)),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                PropertyFactory.textColor(Color.WHITE),
                PropertyFactory.textHaloColor(labelHaloColor),
                PropertyFactory.textHaloWidth(2.6f),
                PropertyFactory.textOptional(true)
            )
        }
        if (style.getSource(SOURCE_OPENMAPTILES) != null && style.getLayer(LAYER_AIRPORT_BLIPS) == null) {
            runCatching { style.addLayer(airportLayer) }
        }

        // Intermediate stop markers (numbered 1..4)
        style.addLayer(
            SymbolLayer(LAYER_WAYPOINTS, SOURCE_WAYPOINTS).withProperties(
                PropertyFactory.iconImage(Expression.get("icon")),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )

        // Destination marker
        style.addLayer(
            SymbolLayer(LAYER_DESTINATION, SOURCE_DESTINATION).withProperties(
                PropertyFactory.iconImage(IMAGE_PIN),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )

        // Player / vehicle directional arrow puck (pitched flat onto road in 3D view like Google Maps!)
        style.addLayer(
            SymbolLayer(LAYER_VEHICLE, SOURCE_VEHICLE).withProperties(
                PropertyFactory.iconImage(IMAGE_PUCK),
                PropertyFactory.iconRotate(Expression.get("bearing")),
                PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_MAP),
                PropertyFactory.iconPitchAlignment(Property.ICON_PITCH_ALIGNMENT_MAP),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
        )
    }

    private fun updateRouteLayers(style: Style, state: NavigationState) {
        val activeSource = style.getSourceAs<GeoJsonSource>(SOURCE_ACTIVE_ROUTE) ?: return
        val altSource = style.getSourceAs<GeoJsonSource>(SOURCE_ALT_ROUTES) ?: return

        val activeRoute = state.activeRoute
        if (activeRoute != null && activeRoute.geometry.size >= 2) {
            val pts = activeRoute.geometry.map { Point.fromLngLat(it.longitude, it.latitude) }
            activeSource.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(pts)))
        } else {
            activeSource.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        }

        val altFeatures = state.availableRoutes
            .filterIndexed { idx, _ -> idx != state.selectedRouteIndex }
            .mapNotNull { route ->
                if (route.geometry.size < 2) null
                else Feature.fromGeometry(
                    LineString.fromLngLats(route.geometry.map { Point.fromLngLat(it.longitude, it.latitude) })
                )
            }
        altSource.setGeoJson(FeatureCollection.fromFeatures(altFeatures))
    }

    private fun updateWaypointsLayer(style: Style, state: NavigationState) {
        val wpSource = style.getSourceAs<GeoJsonSource>(SOURCE_WAYPOINTS) ?: return
        val features = state.waypoints.take(4).mapIndexed { idx, stop ->
            Feature.fromGeometry(Point.fromLngLat(stop.point.longitude, stop.point.latitude)).apply {
                addStringProperty("icon", "$IMAGE_STOP_PREFIX${idx + 1}")
            }
        }
        wpSource.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    private fun updateDestinationPin(style: Style, state: NavigationState) {
        val destSource = style.getSourceAs<GeoJsonSource>(SOURCE_DESTINATION) ?: return
        val place = state.selectedPlace ?: state.activeRoute?.destination
        if (place != null) {
            destSource.setGeoJson(
                Feature.fromGeometry(Point.fromLngLat(place.point.longitude, place.point.latitude))
            )
        } else {
            destSource.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        }
    }

    private fun updateVehiclePuck(style: Style, state: NavigationState) {
        val vehicleSource = style.getSourceAs<GeoJsonSource>(SOURCE_VEHICLE) ?: return
        val fix = state.currentLocation
        val feature = Feature.fromGeometry(Point.fromLngLat(fix.point.longitude, fix.point.latitude))
        feature.addNumberProperty("bearing", fix.bearing)
        vehicleSource.setGeoJson(feature)
    }

    fun applyAvatar(avatar: VehicleAvatar) {
        activeAvatar = avatar
        val style = map?.style ?: return
        val theme = latestTheme ?: return
        if (!isStyleReady || !style.isFullyLoaded) return
        style.addImage(IMAGE_PUCK, createVehiclePuckBitmap(theme, avatar))
    }

    private fun createStopMarkerBitmap(number: Int, theme: MapTheme): Bitmap {
        val size = 76
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            density = 320
        }
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        canvas.drawCircle(cx, cy + 2f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 0, 0, 0) })
        canvas.drawCircle(cx, cy, 27f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawCircle(cx, cy, 27f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18141B")
            style = Paint.Style.STROKE
            strokeWidth = 5f
        })
        canvas.drawCircle(cx, cy, 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.hudAccentHex.toInt()
        })

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val fm = textPaint.fontMetrics
        canvas.drawText(number.toString(), cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
        return bmp
    }

    private fun createVehiclePuckBitmap(theme: MapTheme, avatar: VehicleAvatar = activeAvatar): Bitmap {
        val size = 112
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            density = 320
        }
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val ringColor = Color.parseColor(theme.puckRingHex)
        val fillColor = Color.parseColor(theme.puckFillHex)

        // Authentic GTA 6 Player Arrow (white circle + thick dark charcoal ring + rounded arrowhead)
        if (avatar == VehicleAvatar.CLASSIC_ARROW && GameMapThemes.isGta6Theme(theme)) {
            val charcoal = Color.parseColor("#3B333E")
            canvas.drawCircle(cx, cy + 2f, 42f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 0, 0, 0) })
            canvas.drawCircle(cx, cy, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
            canvas.drawCircle(cx, cy, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = charcoal
                style = Paint.Style.STROKE
                strokeWidth = 8.5f
            })
            val arrowPath = Path().apply {
                moveTo(cx, cy - 24f)
                quadTo(cx + 3f, cy - 24f, cx + 20f, cy + 17f)
                quadTo(cx + 19f, cy + 21f, cx + 15f, cy + 19f)
                lineTo(cx, cy + 12f)
                lineTo(cx - 15f, cy + 19f)
                quadTo(cx - 19f, cy + 21f, cx - 20f, cy + 17f)
                quadTo(cx - 3f, cy - 24f, cx, cy - 24f)
                close()
            }
            canvas.drawPath(arrowPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = charcoal })
            return bmp
        }

        // Subtle navigation radar halo
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            alpha = 80
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, 48f, haloPaint)

        when (avatar) {
            VehicleAvatar.SUPERCAR -> {
                val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(170, 0, 0, 0) }
                canvas.drawRoundRect(RectF(cx - 20f, cy - 35f, cx + 22f, cy + 37f), 14f, 14f, shadow)

                val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
                canvas.drawRoundRect(RectF(cx - 18f, cy - 34f, cx + 18f, cy + 34f), 12f, 12f, body)

                val trim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = 2.8f
                }
                canvas.drawRoundRect(RectF(cx - 18f, cy - 34f, cx + 18f, cy + 34f), 12f, 12f, trim)

                val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 16, 20, 32) }
                canvas.drawRoundRect(RectF(cx - 13f, cy - 17f, cx + 13f, cy + 13f), 6f, 6f, glass)

                val headlight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFDE7") }
                canvas.drawRoundRect(RectF(cx - 14f, cy - 35f, cx - 5f, cy - 30f), 2f, 2f, headlight)
                canvas.drawRoundRect(RectF(cx + 5f, cy - 35f, cx + 14f, cy - 30f), 2f, 2f, headlight)

                val taillight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ringColor }
                canvas.drawRoundRect(RectF(cx - 14f, cy + 30f, cx + 14f, cy + 34f), 2f, 2f, taillight)
            }

            VehicleAvatar.TACTICAL_SUV -> {
                val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3E4A3D") }
                canvas.drawRoundRect(RectF(cx - 21f, cy - 35f, cx + 21f, cy + 35f), 7f, 7f, body)

                val armorTrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ringColor
                    style = Paint.Style.STROKE
                    strokeWidth = 3.2f
                }
                canvas.drawRoundRect(RectF(cx - 21f, cy - 35f, cx + 21f, cy + 35f), 7f, 7f, armorTrim)

                val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 12, 16, 14) }
                canvas.drawRect(cx - 15f, cy - 20f, cx + 15f, cy - 7f, glass)
                canvas.drawRect(cx - 14f, cy + 13f, cx + 14f, cy + 24f, glass)

                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fillColor
                    strokeWidth = 3f
                }
                canvas.drawLine(cx - 12f, cy - 2f, cx + 12f, cy - 2f, bar)
                canvas.drawLine(cx - 12f, cy + 6f, cx + 12f, cy + 6f, bar)

                val headlight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFE082") }
                canvas.drawRect(cx - 15f, cy - 36f, cx - 7f, cy - 32f, headlight)
                canvas.drawRect(cx + 7f, cy - 36f, cx + 15f, cy - 32f, headlight)
            }

            VehicleAvatar.FIGHTER_JET -> {
                val jetPath = Path().apply {
                    moveTo(cx, cy - 40f)
                    lineTo(cx + 8f, cy - 10f)
                    lineTo(cx + 36f, cy + 10f)
                    lineTo(cx + 36f, cy + 18f)
                    lineTo(cx + 8f, cy + 12f)
                    lineTo(cx + 7f, cy + 29f)
                    lineTo(cx + 19f, cy + 35f)
                    lineTo(cx + 19f, cy + 40f)
                    lineTo(cx, cy + 34f)
                    lineTo(cx - 19f, cy + 40f)
                    lineTo(cx - 19f, cy + 35f)
                    lineTo(cx - 7f, cy + 29f)
                    lineTo(cx - 8f, cy + 12f)
                    lineTo(cx - 36f, cy + 18f)
                    lineTo(cx - 36f, cy + 10f)
                    lineTo(cx - 8f, cy - 10f)
                    close()
                }
                canvas.drawPath(jetPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor })
                canvas.drawPath(jetPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = 2.6f
                })
                canvas.drawOval(RectF(cx - 5f, cy - 23f, cx + 5f, cy - 4f), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ringColor
                })
            }

            VehicleAvatar.CLASSIC_ARROW -> {
                val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(235, 16, 18, 24)
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, cy, 36f, basePaint)

                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ringColor
                    style = Paint.Style.STROKE
                    strokeWidth = 5.5f
                }
                canvas.drawCircle(cx, cy, 35f, strokePaint)

                val arrowPath = Path().apply {
                    moveTo(cx, cy - 24f)
                    lineTo(cx + 18f, cy + 18f)
                    lineTo(cx, cy + 9f)
                    lineTo(cx - 18f, cy + 18f)
                    close()
                }
                canvas.drawPath(arrowPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor })
            }
        }
        return bmp
    }

    private fun createDestinationPinBitmap(theme: MapTheme): Bitmap {
        val w = 96
        val h = 116
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            density = 320
        }
        val canvas = Canvas(bmp)
        val cx = w / 2f

        val isGta6 = GameMapThemes.isGta6Theme(theme)
        val fillColor = if (isGta6) Color.parseColor("#60F5E0") else theme.hudAccentHex.toInt()
        val outlineColor = if (isGta6) Color.parseColor("#18141B") else Color.WHITE
        val dotColor = if (isGta6) Color.parseColor("#18141B") else theme.hudSecondaryHex.toInt()

        val pinPath = Path().apply {
            moveTo(cx, h - 6f)
            cubicTo(cx - 38f, h - 42f, cx - 42f, 22f, cx, 10f)
            cubicTo(cx + 42f, 22f, cx + 38f, h - 42f, cx, h - 6f)
            close()
        }
        canvas.drawPath(
            Path(pinPath).apply { offset(0f, 3f) },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 0, 0, 0) }
        )
        canvas.drawPath(pinPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        })
        canvas.drawPath(pinPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeJoin = Paint.Join.ROUND
        })

        canvas.drawCircle(cx, 44f, 11.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = dotColor
            style = Paint.Style.FILL
        })
        return bmp
    }

    companion object {
        private const val IMAGE_PUCK = "gamenav-vehicle-puck"
        private const val IMAGE_PIN = "gamenav-destination-pin"
        private const val IMAGE_STOP_PREFIX = "gamenav-stop-"

        private const val SOURCE_OPENMAPTILES = "openmaptiles"
        private const val SOURCE_ALT_ROUTES = "gamenav-alt-routes-source"
        private const val SOURCE_ACTIVE_ROUTE = "gamenav-active-route-source"
        private const val SOURCE_WAYPOINTS = "gamenav-waypoints-source"
        private const val SOURCE_DESTINATION = "gamenav-destination-source"
        private const val SOURCE_VEHICLE = "gamenav-vehicle-source"

        private const val LAYER_POI_BLIPS = "gamenav-poi-blips-layer"
        private const val LAYER_AIRPORT_BLIPS = "gamenav-airport-blips-layer"
        private const val LAYER_ALT_ROUTES = "gamenav-alt-routes-layer"
        private const val LAYER_ROUTE_CASING = "gamenav-route-casing-layer"
        private const val LAYER_ROUTE_PRIMARY = "gamenav-route-primary-layer"
        private const val LAYER_WAYPOINTS = "gamenav-waypoints-layer"
        private const val LAYER_DESTINATION = "gamenav-destination-layer"
        private const val LAYER_VEHICLE = "gamenav-vehicle-layer"
    }
}
