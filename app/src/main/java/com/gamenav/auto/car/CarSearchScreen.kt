package com.gamenav.auto.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarIcon
import androidx.car.app.model.ItemList
import androidx.car.app.model.Row
import androidx.car.app.model.SearchTemplate
import androidx.car.app.model.Template
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.gamenav.auto.GameNavApplication
import com.gamenav.auto.R
import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.SearchPlace
import com.gamenav.auto.core.network.PlaceSearchService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Android Auto SearchTemplate allowing drivers to search addresses, POIs, or pick quick categories.
 */
class CarSearchScreen(
    carContext: CarContext,
    private val surfaceRenderer: CarMapSurfaceRenderer
) : Screen(carContext), DefaultLifecycleObserver {

    private val app = carContext.applicationContext as GameNavApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentQuery: String = ""
    private var results: List<SearchPlace> = emptyList()
    private var isLoading: Boolean = false
    private var searchJob: Job? = null

    init {
        lifecycle.addObserver(this)
    }

    override fun onDestroy(owner: LifecycleOwner) {
        scope.cancel()
    }

    override fun onGetTemplate(): Template {
        val navState = app.navigationEngine.state.value
        val origin = navState.currentLocation.point
        val pinIcon = CarIcon.Builder(IconCompat.createWithResource(carContext, R.drawable.ic_car_pin)).build()

        val listBuilder = ItemList.Builder()

        if (currentQuery.isBlank()) {
            // Show recent places first, then quick Google Maps-style category shortcuts & demo drives
            val recents = navState.recentPlaces.take(3)
            recents.forEach { place ->
                val dist = GeoMath.formatDistance(
                    GeoMath.distanceMeters(origin, place.point),
                    navState.distanceUnit
                )
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(place.name)
                        .addText("$dist • ${place.subtitle}")
                        .setImage(pinIcon)
                        .setOnClickListener { openRoutePreview(place) }
                        .build()
                )
            }

            PlaceSearchService.QUICK_CATEGORIES.take(3).forEach { (label, queryTerm) ->
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("Nearby $label")
                        .addText("Search $queryTerm near your location")
                        .setOnClickListener { triggerSearch(queryTerm, immediate = true) }
                        .build()
                )
            }

            PlaceSearchService.DEMO_DESTINATIONS.take(2).forEach { demo ->
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(demo.name)
                        .addText(demo.subtitle)
                        .setImage(pinIcon)
                        .setOnClickListener { openRoutePreview(demo) }
                        .build()
                )
            }
        } else {
            results.take(6).forEach { place ->
                val dist = GeoMath.formatDistance(
                    GeoMath.distanceMeters(origin, place.point),
                    navState.distanceUnit
                )
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle(place.name)
                        .addText("$dist • ${place.subtitle}")
                        .setImage(pinIcon)
                        .setOnClickListener { openRoutePreview(place) }
                        .build()
                )
            }
            listBuilder.setNoItemsMessage("No places found for \"$currentQuery\"")
        }

        val callback = object : SearchTemplate.SearchCallback {
            override fun onSearchTextChanged(searchText: String) {
                triggerSearch(searchText, immediate = false)
            }

            override fun onSearchSubmitted(searchText: String) {
                triggerSearch(searchText, immediate = true)
            }
        }

        val builder = SearchTemplate.Builder(callback)
            .setHeaderAction(Action.BACK)
            .setSearchHint("Search destination, gas, food...")
            .setInitialSearchText(currentQuery)
            .setShowKeyboardByDefault(false)
            .setLoading(isLoading)

        if (!isLoading) {
            builder.setItemList(listBuilder.build())
        }
        return builder.build()
    }

    private fun triggerSearch(text: String, immediate: Boolean) {
        currentQuery = text
        searchJob?.cancel()
        if (text.isBlank()) {
            results = emptyList()
            isLoading = false
            invalidate()
            return
        }
        searchJob = scope.launch {
            if (!immediate) delay(350L)
            isLoading = true
            invalidate()
            results = app.navigationEngine.searchPlaces(text)
            isLoading = false
            invalidate()
        }
    }

    private fun openRoutePreview(place: SearchPlace) {
        app.navigationEngine.previewDestination(place)
        screenManager.push(CarRoutePreviewScreen(carContext, place))
    }
}
