package com.gamenav.auto.core.nav

import com.gamenav.auto.core.geo.GeoMath
import com.gamenav.auto.core.model.LocationFix
import com.gamenav.auto.core.model.NavRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Smoothly simulates driving along a [NavRoute] at realistic city/highway speeds
 * so the user can preview game themes, voice guidance, and Android Auto right away.
 */
class RouteSimulator(
    private val scope: CoroutineScope,
    private val onSimulatedLocation: (LocationFix) -> Unit
) {
    private var job: Job? = null

    @Volatile
    var speedMultiplier: Float = 1f

    val isRunning: Boolean
        get() = job?.isActive == true

    fun start(route: NavRoute, initialSpeedMultiplier: Float = 1f) {
        stop()
        speedMultiplier = initialSpeedMultiplier
        val points = route.geometry
        if (points.size < 2) return

        // Precompute cumulative distances along polyline
        val segLengths = DoubleArray(points.lastIndex) { i ->
            GeoMath.distanceMeters(points[i], points[i + 1]).coerceAtLeast(0.5)
        }
        val totalLength = segLengths.sum().coerceAtLeast(1.0)
        // Base cruising speed: derived from route average, clamped to 11..28 m/s (25..62 mph)
        val baseSpeedMps = (route.totalDistanceMeters / route.totalDurationSeconds.coerceAtLeast(1.0))
            .coerceIn(11.0, 28.0)

        job = scope.launch {
            var traveled = 0.0
            val tickMs = 50L // 20 Hz smooth animation
            while (isActive && traveled <= totalLength) {
                val effectiveSpeed = baseSpeedMps * speedMultiplier.coerceIn(0.5f, 6f)
                val (pos, bearing) = samplePolyline(points, segLengths, traveled)
                onSimulatedLocation(
                    LocationFix(
                        point = pos,
                        bearing = bearing,
                        speedMps = baseSpeedMps.toFloat(),
                        accuracyMeters = 3f,
                        timestampMs = System.currentTimeMillis()
                    )
                )
                if (traveled >= totalLength) break
                delay(tickMs)
                traveled = (traveled + effectiveSpeed * (tickMs / 1000.0)).coerceAtMost(totalLength)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private fun samplePolyline(
        points: List<com.gamenav.auto.core.model.GeoPoint>,
        segLengths: DoubleArray,
        distance: Double
    ): Pair<com.gamenav.auto.core.model.GeoPoint, Float> {
        var remaining = distance
        for (i in segLengths.indices) {
            val len = segLengths[i]
            if (remaining <= len || i == segLengths.lastIndex) {
                val frac = (remaining / len).coerceIn(0.0, 1.0)
                val pt = GeoMath.interpolatePoint(points[i], points[i + 1], frac)
                val bearing = GeoMath.bearingDegrees(points[i], points[i + 1])
                return pt to bearing
            }
            remaining -= len
        }
        val last = points.last()
        val prev = points[points.lastIndex - 1]
        return last to GeoMath.bearingDegrees(prev, last)
    }
}
