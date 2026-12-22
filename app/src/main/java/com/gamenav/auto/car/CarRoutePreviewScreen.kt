package com.gamenav.auto.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapWithContentTemplate
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.gamenav.auto.GameNavApplication
import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.SearchPlace
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Android Auto route preview over the live themed map (like Google Maps' route overview)
 * letting the driver choose primary/alternate routes and start GPS or simulated navigation.
 */
class CarRoutePreviewScreen(
    carContext: CarContext,
    private val destination: SearchPlace
) : Screen(carContext), DefaultLifecycleObserver {

    private val app = carContext.applicationContext as GameNavApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        scope.launch {
            app.navigationEngine.state.collect {
                invalidate()
            }
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        scope.cancel()
    }

    override fun onGetTemplate(): Template {
        val navState = app.navigationEngine.state.value
        val routes = navState.availableRoutes

        val listTemplateBuilder = ListTemplate.Builder()
            .setHeader(
                Header.Builder()
                    .setTitle(destination.name)
                    .setStartHeaderAction(Action.BACK)
                    .build()
            )

        if (navState.isLoadingRoute) {
            listTemplateBuilder.setLoading(true)
        } else {
            val itemList = ItemList.Builder()
            routes.take(3).forEachIndexed { idx, route ->
                val duration = GeoMath.formatDuration(route.totalDurationSeconds)
                val dist = GeoMath.formatDistance(route.totalDistanceMeters, navState.distanceUnit)
                val eta = GeoMath.formatEtaClock(route.totalDurationSeconds)
                val badge = if (idx == navState.selectedRouteIndex) "Selected • " else ""

                itemList.addItem(
                    Row.Builder()
                        .setTitle("$duration ($dist)")
                        .addText("${badge}via ${route.summary} • ETA $eta")
                        .setOnClickListener {
                            app.navigationEngine.selectRouteAlternative(idx)
                            app.navigationEngine.startNavigation(simulate = false)
                            screenManager.popToRoot()
                        }
                        .build()
                )
            }

            if (routes.isNotEmpty()) {
                itemList.addItem(
                    Row.Builder()
                        .setTitle("Start Simulated Demo Drive")
                        .addText("Preview turn-by-turn & voice guidance on this route")
                        .setOnClickListener {
                            app.navigationEngine.startNavigation(simulate = true)
                            screenManager.popToRoot()
                        }
                        .build()
                )
            }

            itemList.setNoItemsMessage("Calculating route...")
            listTemplateBuilder.setSingleList(itemList.build())
        }

        return MapWithContentTemplate.Builder()
            .setContentTemplate(listTemplateBuilder.build())
            .build()
    }
}
