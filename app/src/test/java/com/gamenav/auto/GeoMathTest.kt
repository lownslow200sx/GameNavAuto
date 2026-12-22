package com.gamenav.auto

import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {

    @Test
    fun distanceMeters_betweenKnownMiamiPoints_isAccurate() {
        val southBeach = GeoPoint(25.7826, -80.1304)
        val bayside = GeoPoint(25.7781, -80.1867)
        val dist = GeoMath.distanceMeters(southBeach, bayside)
        // Roughly 5.6 - 5.7 km across Biscayne Bay
        assertTrue("Expected ~5650m, got $dist", dist in 5400.0..5900.0)
    }

    @Test
    fun bearingDegrees_dueEast_isNinety() {
        val a = GeoPoint(25.0, -80.0)
        val b = GeoPoint(25.0, -79.0)
        val bearing = GeoMath.bearingDegrees(a, b)
        assertEquals(90f, bearing, 1.0f)
    }

    @Test
    fun snapToRoute_detectsOnRouteAndOffRouteDistances() {
        val polyline = listOf(
            GeoPoint(25.7800, -80.1300),
            GeoPoint(25.7800, -80.1400)
        )
        val onRoute = GeoMath.snapToRoute(GeoPoint(25.7800, -80.1350), polyline)
        assertTrue("Expected on-route distance < 5m, got ${onRoute.distanceFromRouteMeters}", onRoute.distanceFromRouteMeters < 5.0)

        val offRoute = GeoMath.snapToRoute(GeoPoint(25.7810, -80.1350), polyline)
        assertTrue("Expected off-route distance ~111m, got ${offRoute.distanceFromRouteMeters}", offRoute.distanceFromRouteMeters in 95.0..125.0)
    }

    @Test
    fun formatDistance_imperialAndMetric() {
        assertEquals("500 ft", GeoMath.formatDistance(152.4, DistanceUnit.IMPERIAL))
        assertEquals("1.0 mi", GeoMath.formatDistance(1609.344, DistanceUnit.IMPERIAL))
        assertEquals("500 m", GeoMath.formatDistance(500.0, DistanceUnit.METRIC))
        assertEquals("2.5 km", GeoMath.formatDistance(2500.0, DistanceUnit.METRIC))
    }

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("1 min", GeoMath.formatDuration(20.0))
        assertEquals("14 min", GeoMath.formatDuration(840.0))
        assertEquals("1 hr 15 min", GeoMath.formatDuration(4500.0))
    }
}
