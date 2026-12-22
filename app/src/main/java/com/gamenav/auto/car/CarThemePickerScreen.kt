package com.gamenav.auto.car

import androidx.car.app.CarContext
import androidx.car.app.CarToast
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.Header
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.MapWithContentTemplate
import com.gamenav.auto.GameNavApplication
import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.theme.GameMapThemes

/**
 * Android Auto Game Map Theme switcher displayed right over the live map so drivers
 * can switch between GTA 6 Vice Neon, Warzone Tactical Ops, and GTA V Classic in one tap.
 */
class CarThemePickerScreen(carContext: CarContext) : Screen(carContext) {

    private val app = carContext.applicationContext as GameNavApplication

    override fun onGetTemplate(): Template {
        val activeTheme = app.themeRepository.activeTheme.value
        val activeUnit = app.themeRepository.distanceUnit.value
        val itemList = ItemList.Builder()

        GameMapThemes.ALL.forEach { theme ->
            val selectedTag = if (theme.id == activeTheme.id) " (Active)" else ""
            itemList.addItem(
                Row.Builder()
                    .setTitle("${theme.title}$selectedTag")
                    .addText("${theme.gameTag} • ${theme.description}")
                    .setOnClickListener {
                        app.themeRepository.selectTheme(theme)
                        CarToast.makeText(
                            carContext,
                            "Theme: ${theme.title}",
                            CarToast.LENGTH_SHORT
                        ).show()
                        screenManager.pop()
                    }
                    .build()
            )
        }

        val activeAvatar = app.themeRepository.activeAvatar.value
        itemList.addItem(
            Row.Builder()
                .setTitle("Garage Avatar: ${activeAvatar.label}")
                .addText("Tap to switch vehicle (Supercar, SUV, Jet, Arrow)")
                .setOnClickListener {
                    val entries = com.gamenav.auto.core.theme.VehicleAvatar.entries
                    val next = entries[(entries.indexOf(activeAvatar) + 1) % entries.size]
                    app.themeRepository.selectAvatar(next)
                    CarToast.makeText(carContext, "Avatar: ${next.label}", CarToast.LENGTH_SHORT).show()
                    invalidate()
                }
                .build()
        )

        val unitLabel = if (activeUnit == DistanceUnit.IMPERIAL) "Miles / Feet (US)" else "Kilometers / Meters"
        itemList.addItem(
            Row.Builder()
                .setTitle("Distance Units: $unitLabel")
                .addText("Tap to switch between Imperial and Metric")
                .setOnClickListener {
                    app.themeRepository.toggleDistanceUnit()
                    invalidate()
                }
                .build()
        )

        val listTemplate = ListTemplate.Builder()
            .setHeader(
                Header.Builder()
                    .setTitle("Game Map Themes")
                    .setStartHeaderAction(Action.BACK)
                    .build()
            )
            .setSingleList(itemList.build())
            .build()

        return MapWithContentTemplate.Builder()
            .setContentTemplate(listTemplate)
            .build()
    }
}
