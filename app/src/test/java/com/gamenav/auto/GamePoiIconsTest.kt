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
        assertEquals(BlipCategory.PAY_N_SPRAY, GamePoiIcons.classifyOsmCategory("amenity", "car_wash"))
        assertEquals(BlipCategory.BIKE_SHOP, GamePoiIcons.classifyOsmCategory("shop", "bicycle"))
        assertEquals(BlipCategory.CAR_DEALER, GamePoiIcons.classifyOsmCategory("shop", "car"))
        assertEquals(BlipCategory.BANK, GamePoiIcons.classifyOsmCategory("amenity", "bank"))
        assertEquals(BlipCategory.JEWELRY, GamePoiIcons.classifyOsmCategory("shop", "jewelry"))
        assertEquals(BlipCategory.HOSPITAL, GamePoiIcons.classifyOsmCategory("amenity", "hospital"))
        assertEquals(BlipCategory.POLICE, GamePoiIcons.classifyOsmCategory("amenity", "police"))
        assertEquals(BlipCategory.FOOD, GamePoiIcons.classifyOsmCategory("amenity", "restaurant"))
        assertEquals(BlipCategory.FAST_FOOD, GamePoiIcons.classifyOsmCategory("amenity", "fast_food"))
        assertEquals(BlipCategory.CAFE, GamePoiIcons.classifyOsmCategory("amenity", "cafe"))
        assertEquals(BlipCategory.ICE_CREAM, GamePoiIcons.classifyOsmCategory("amenity", "ice_cream"))
        assertEquals(BlipCategory.NIGHTLIFE, GamePoiIcons.classifyOsmCategory("amenity", "nightclub"))
        assertEquals(BlipCategory.GROCERY, GamePoiIcons.classifyOsmCategory("shop", "supermarket"))
        assertEquals(BlipCategory.STORE, GamePoiIcons.classifyOsmCategory("shop", "variety_store"))
        assertEquals(BlipCategory.CLOTHING, GamePoiIcons.classifyOsmCategory("shop", "clothes"))
        assertEquals(BlipCategory.BARBER, GamePoiIcons.classifyOsmCategory("shop", "hairdresser"))
        assertEquals(BlipCategory.ELECTRONICS, GamePoiIcons.classifyOsmCategory("shop", "mobile_phone"))
        assertEquals(BlipCategory.SCHOOL, GamePoiIcons.classifyOsmCategory("amenity", "school"))
        assertEquals(BlipCategory.CHURCH, GamePoiIcons.classifyOsmCategory("amenity", "place_of_worship"))
        assertEquals(BlipCategory.CINEMA, GamePoiIcons.classifyOsmCategory("amenity", "cinema"))
        assertEquals(BlipCategory.GYM, GamePoiIcons.classifyOsmCategory("leisure", "fitness_centre"))
        assertEquals(BlipCategory.GOLF, GamePoiIcons.classifyOsmCategory("leisure", "golf_course"))
        assertEquals(BlipCategory.FISHING, GamePoiIcons.classifyOsmCategory("leisure", "park"))
        assertEquals(BlipCategory.SAFEHOUSE, GamePoiIcons.classifyOsmCategory("tourism", "hotel"))
        assertEquals(BlipCategory.AIRPORT, GamePoiIcons.classifyOsmCategory("aeroway", "airport"))
        assertEquals(BlipCategory.ARMORY, GamePoiIcons.classifyOsmCategory("shop", "outdoor"))
        assertEquals(BlipCategory.LANDMARK, GamePoiIcons.classifyOsmCategory("tourism", "museum"))
        assertEquals(BlipCategory.TRANSIT, GamePoiIcons.classifyOsmCategory("highway", "bus_stop"))
        assertEquals(BlipCategory.PARKING, GamePoiIcons.classifyOsmCategory("amenity", "parking"))
        assertEquals(BlipCategory.DEFAULT, GamePoiIcons.classifyOsmCategory("unknown", "other"))
    }
}
