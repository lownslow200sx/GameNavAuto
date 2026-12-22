package com.gamenav.auto

import com.gamenav.auto.map.GamePoiIcons
import com.gamenav.auto.map.GamePoiIcons.BlipCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class GamePoiIconsTest {

    @Test
    fun classifyOsmCategory_mapsRealBusinessesToGameBlips() {
        assertEquals(BlipCategory.FUEL, GamePoiIcons.classifyOsmCategory("amenity", "fuel"))
        assertEquals(BlipCategory.EV_CHARGER, GamePoiIcons.classifyOsmCategory("amenity", "charging_station"))
        assertEquals(BlipCategory.GARAGE, GamePoiIcons.classifyOsmCategory("shop", "car_repair"))
        assertEquals(BlipCategory.CAR_DEALER, GamePoiIcons.classifyOsmCategory("shop", "car"))
        assertEquals(BlipCategory.BANK, GamePoiIcons.classifyOsmCategory("amenity", "bank"))
        assertEquals(BlipCategory.JEWELRY, GamePoiIcons.classifyOsmCategory("shop", "jewelry"))
        assertEquals(BlipCategory.HOSPITAL, GamePoiIcons.classifyOsmCategory("amenity", "hospital"))
        assertEquals(BlipCategory.POLICE, GamePoiIcons.classifyOsmCategory("amenity", "police"))
        assertEquals(BlipCategory.FOOD, GamePoiIcons.classifyOsmCategory("amenity", "restaurant"))
        assertEquals(BlipCategory.FAST_FOOD, GamePoiIcons.classifyOsmCategory("amenity", "fast_food"))
        assertEquals(BlipCategory.NIGHTLIFE, GamePoiIcons.classifyOsmCategory("amenity", "nightclub"))
        assertEquals(BlipCategory.STORE, GamePoiIcons.classifyOsmCategory("shop", "supermarket"))
        assertEquals(BlipCategory.CLOTHING, GamePoiIcons.classifyOsmCategory("shop", "clothes"))
        assertEquals(BlipCategory.BARBER, GamePoiIcons.classifyOsmCategory("shop", "hairdresser"))
        assertEquals(BlipCategory.ELECTRONICS, GamePoiIcons.classifyOsmCategory("shop", "electronics"))
        assertEquals(BlipCategory.SAFEHOUSE, GamePoiIcons.classifyOsmCategory("tourism", "hotel"))
        assertEquals(BlipCategory.AIRPORT, GamePoiIcons.classifyOsmCategory("aeroway", "airport"))
        assertEquals(BlipCategory.ARMORY, GamePoiIcons.classifyOsmCategory("shop", "outdoor"))
        assertEquals(BlipCategory.LANDMARK, GamePoiIcons.classifyOsmCategory("leisure", "park"))
        assertEquals(BlipCategory.TRANSIT, GamePoiIcons.classifyOsmCategory("highway", "bus_stop"))
        assertEquals(BlipCategory.PARKING, GamePoiIcons.classifyOsmCategory("amenity", "parking"))
        assertEquals(BlipCategory.DEFAULT, GamePoiIcons.classifyOsmCategory("unknown", "other"))
    }
}
