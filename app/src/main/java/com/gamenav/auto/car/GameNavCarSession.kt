package com.gamenav.auto.car

import android.content.Intent
import android.content.res.Configuration
import androidx.car.app.Screen
import androidx.car.app.Session
import com.gamenav.auto.GameNavApplication
import com.gamenav.auto.core.theme.GameMapThemes

class GameNavCarSession : Session() {
    private lateinit var surfaceRenderer: CarMapSurfaceRenderer

    override fun onCreateScreen(intent: Intent): Screen {
        syncGta6DarkModeWithCar()
        surfaceRenderer = CarMapSurfaceRenderer(carContext, lifecycle)
        return CarNavigationScreen(carContext, surfaceRenderer)
    }

    override fun onCarConfigurationChanged(newConfiguration: Configuration) {
        super.onCarConfigurationChanged(newConfiguration)
        syncGta6DarkModeWithCar()
    }

    private fun syncGta6DarkModeWithCar() {
        val app = carContext.applicationContext as? GameNavApplication ?: return
        val current = app.themeRepository.activeTheme.value
        if (GameMapThemes.isGta6Theme(current)) {
            val desired = if (carContext.isDarkMode) GameMapThemes.LEONIDA_NIGHT else GameMapThemes.LEONIDA_DAY
            app.themeRepository.selectTheme(desired)
        }
    }
}
