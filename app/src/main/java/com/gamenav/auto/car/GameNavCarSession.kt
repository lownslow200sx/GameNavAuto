package com.gamenav.auto.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session

class GameNavCarSession : Session() {
    private lateinit var surfaceRenderer: CarMapSurfaceRenderer

    override fun onCreateScreen(intent: Intent): Screen {
        surfaceRenderer = CarMapSurfaceRenderer(carContext, lifecycle)
        return CarNavigationScreen(carContext, surfaceRenderer)
    }
}
