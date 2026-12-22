package com.gamenav.auto

import android.app.Application
import com.gamenav.auto.core.location.LiveLocationTracker
import com.gamenav.auto.core.nav.NavigationEngine
import com.gamenav.auto.core.network.OsrmRoutingService
import com.gamenav.auto.core.network.PlaceSearchService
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
    lateinit var voiceGuidance: VoiceGuidanceManager
        private set
    lateinit var navigationEngine: NavigationEngine
        private set
    lateinit var locationTracker: LiveLocationTracker
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)

        themeRepository = ThemeRepository(this)
        voiceGuidance = VoiceGuidanceManager(this)
        navigationEngine = NavigationEngine(
            searchService = PlaceSearchService(),
            routingService = OsrmRoutingService(),
            speakCallback = { text -> voiceGuidance.speak(text) },
            scope = appScope
        )
        locationTracker = LiveLocationTracker(this) { fix ->
            navigationEngine.onLocationUpdate(fix, isRealGps = true)
        }

        // Sync persisted distance unit into NavigationEngine
        appScope.launch {
            themeRepository.distanceUnit.collect { unit ->
                navigationEngine.setDistanceUnit(unit)
            }
        }
        // Sync mute flag into VoiceGuidanceManager
        appScope.launch {
            navigationEngine.state.collect { navState ->
                voiceGuidance.isMuted = navState.isVoiceMuted
            }
        }
    }

    fun startLocationTrackingIfPermitted() {
        locationTracker.start()
    }

    override fun onTerminate() {
        locationTracker.stop()
        voiceGuidance.shutdown()
        super.onTerminate()
    }
}
