package com.gamenav.auto

import com.gamenav.auto.map.GamePoiIcons
import com.gamenav.auto.map.GamePoiIcons.BlipCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class GamePoiIconsTest {

    @Test
    fun classifyOsmCategory_mapsRealBusinessesToGameBlips() {
        assertEquals(BlipCategory.FUEL, GamePoiIcons.classifyOsmCategory("amenity", "fuel"))
        assertEquals(BlipCategory.GARAGE, GamePoiIcons.classifyOsmCategory("shop", "car_repair"))
        assertEquals(BlipCategory.BANK, GamePoiIcons.classifyOsmCategory("amenity", "bank"))
        assertEquals(BlipCategory.HOSPITAL, GamePoiIcons.classifyOsmCategory("amenity", "hospital"))
        assertEquals(BlipCategory.POLICE, GamePoiIcons.classifyOsmCategory("amenity", "police"))
        assertEquals(BlipCategory.FOOD, GamePoiIcons.classifyOsmCategory("amenity", "fast_food"))
        assertEquals(BlipCategory.NIGHTLIFE, GamePoiIcons.classifyOsmCategory("amenity", "nightclub"))
        assertEquals(BlipCategory.STORE, GamePoiIcons.classifyOsmCategory("shop", "supermarket"))
        assertEquals(BlipCategory.CLOTHING, GamePoiIcons.classifyOsmCategory("shop", "clothes"))
        assertEquals(BlipCategory.SAFEHOUSE, GamePoiIcons.classifyOsmCategory("tourism", "hotel"))
        assertEquals(BlipCategory.AIRPORT, GamePoiIcons.classifyOsmCategory("aeroway", "airport"))
        assertEquals(BlipCategory.ARMORY, GamePoiIcons.classifyOsmCategory("shop", "outdoor"))
        assertEquals(BlipCategory.LANDMARK, GamePoiIcons.classifyOsmCategory("leisure", "park"))
        assertEquals(BlipCategory.DEFAULT, GamePoiIcons.classifyOsmCategory("unknown", "other"))
    }
}
