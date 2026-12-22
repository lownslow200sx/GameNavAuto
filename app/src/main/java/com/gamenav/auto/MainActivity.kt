package com.gamenav.auto

import android.Manifest
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.ui.GameNavPhoneScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val app: GameNavApplication
        get() = application as GameNavApplication

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            app.startLocationTrackingIfPermitted()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching { enableEdgeToEdge() }

        handleGeoIntent(intent)

        setContent {
            val activeTheme by app.themeRepository.activeTheme.collectAsState()
            val colorScheme = darkColorScheme(
                primary = Color(activeTheme.hudAccentHex),
                secondary = Color(activeTheme.hudSecondaryHex),
                background = Color(activeTheme.hudSurfaceHex),
                surface = Color(activeTheme.hudCardHex),
                onPrimary = Color.White,
                onSecondary = Color(0xFF0A0D12),
                onBackground = Color.White,
                onSurface = Color.White
            )

            // Defer location permission dialog until after the first UI frame settles
            LaunchedEffect(Unit) {
                delay(400L)
                requestLocationPermissionIfNeeded()
            }

            MaterialTheme(colorScheme = colorScheme) {
                GameNavPhoneScreen(
                    themeRepository = app.themeRepository,
                    savedPlacesRepository = app.savedPlacesRepository,
                    navigationEngine = app.navigationEngine,
                    startupError = app.mapLibreInitError,
                    onRequestLocationPermission = { requestLocationPermissionIfNeeded() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleGeoIntent(intent)
    }

    private fun requestLocationPermissionIfNeeded() {
        runCatching {
            if (app.locationTracker.hasLocationPermission()) {
                app.startLocationTrackingIfPermitted()
            } else {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    private fun handleGeoIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "geo") return
        val coordsPart = data.schemeSpecificPart.substringBefore("?")
        val parts = coordsPart.split(",")
        if (parts.size >= 2) {
            val lat = parts[0].toDoubleOrNull()
            val lon = parts[1].toDoubleOrNull()
            if (lat != null && lon != null && (lat != 0.0 || lon != 0.0)) {
                app.navigationEngine.selectPointOnMap(GeoPoint(lat, lon))
            }
        }
    }
}
