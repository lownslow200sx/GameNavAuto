package com.gamenav.auto

import android.app.Application
import android.util.Log
import com.gamenav.auto.core.diagnostics.CrashGuard
import com.gamenav.auto.core.location.LiveLocationTracker
import com.gamenav.auto.core.nav.NavigationEngine
import com.gamenav.auto.core.network.OsrmRoutingService
import com.gamenav.auto.core.network.PlaceSearchService
import com.gamenav.auto.core.network.RoadSpeedLimitService
import com.gamenav.auto.core.storage.SavedPlacesRepository
import com.gamenav.auto.core.theme.ThemeRepository
import com.gamenav.auto.core.voice.VoiceGuidanceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre

class GameNavApplication : Application() {

    lateinit var themeRepository: ThemeRepository
        private set
    lateinit var savedPlacesRepository: SavedPlacesRepository
        private set
    lateinit var voiceGuidance: VoiceGuidanceManager
        private set
    lateinit var navigationEngine: NavigationEngine
        private set
    lateinit var locationTracker: LiveLocationTracker
        private set

    var mapLibreInitError: String? = null
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        if (!isCrashProcess()) {
            CrashGuard.install(this)
        }

        runCatching {
            MapLibre.getInstance(this)
        }.onFailure { err ->
            Log.e("GameNavApp", "MapLibre init failed", err)
            mapLibreInitError = err.stackTraceToString()
        }

        themeRepository = ThemeRepository(this)
        savedPlacesRepository = SavedPlacesRepository(this)
        voiceGuidance = VoiceGuidanceManager(this)
        navigationEngine = NavigationEngine(
            searchService = PlaceSearchService(),
            routingService = OsrmRoutingService(),
            speedLimitService = RoadSpeedLimitService(),
            savedPlacesRepository = savedPlacesRepository,
            speakCallback = { text -> voiceGuidance.speak(text) },
            scope = appScope
        )
        locationTracker = LiveLocationTracker(this) { fix ->
            navigationEngine.onLocationUpdate(fix, isRealGps = true)
        }

        appScope.launch {
            themeRepository.distanceUnit.collect { unit ->
                navigationEngine.setDistanceUnit(unit)
            }
        }
        appScope.launch {
            navigationEngine.state.collect { navState ->
                voiceGuidance.isMuted = navState.isVoiceMuted
            }
        }
    }

    fun startLocationTrackingIfPermitted() {
        runCatching { locationTracker.start() }
    }

    private fun isCrashProcess(): Boolean {
        return runCatching {
            getProcessName().endsWith(":crash")
        }.getOrDefault(false)
    }

    override fun onTerminate() {
        runCatching { locationTracker.stop() }
        runCatching { voiceGuidance.shutdown() }
        super.onTerminate()
    }
}
