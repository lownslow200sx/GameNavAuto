package com.gamenav.auto.core.geo

import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.model.GeoPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object GeoMath {
    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val METERS_PER_MILE = 1609.344
    private const val FEET_PER_METER = 3.28084

    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)

        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_METERS * atan2(sqrt(h), sqrt(1 - h))
    }

    fun bearingDegrees(from: GeoPoint, to: GeoPoint): Float {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val dLon = Math.toRadians(to.longitude - from.longitude)

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val brng = Math.toDegrees(atan2(y, x))
        return (((brng % 360.0) + 360.0) % 360.0).toFloat()
    }

    /**
     * Approximate perpendicular distance in meters from point [p] to segment [a]-[b].
     */
    fun distanceToSegmentMeters(p: GeoPoint, a: GeoPoint, b: GeoPoint): Double {
        val cosLat = cos(Math.toRadians(p.latitude))
        val metersPerDegLat = 111_132.0
        val metersPerDegLon = 111_320.0 * cosLat

        val px = (p.longitude - a.longitude) * metersPerDegLon
        val py = (p.latitude - a.latitude) * metersPerDegLat
        val bx = (b.longitude - a.longitude) * metersPerDegLon
        val by = (b.latitude - a.latitude) * metersPerDegLat

        val lenSq = bx * bx + by * by
        if (lenSq <= 1e-6) return sqrt(px * px + py * py)

        val t = max(0.0, min(1.0, (px * bx + py * by) / lenSq))
        val projX = t * bx
        val projY = t * by
        val dx = px - projX
        val dy = py - projY
        return sqrt(dx * dx + dy * dy)
    }

    data class RouteSnapResult(
        val closestSegmentIndex: Int,
        val distanceFromRouteMeters: Double,
        val remainingDistanceMeters: Double
    )

    fun snapToRoute(position: GeoPoint, polyline: List<GeoPoint>): RouteSnapResult {
        if (polyline.size < 2) {
            val d = polyline.firstOrNull()?.let { distanceMeters(position, it) } ?: 0.0
            return RouteSnapResult(0, d, d)
        }
        var bestSeg = 0
        var bestDist = Double.MAX_VALUE
        for (i in 0 until polyline.lastIndex) {
            val d = distanceToSegmentMeters(position, polyline[i], polyline[i + 1])
            if (d < bestDist) {
                bestDist = d
                bestSeg = i
            }
        }
        var remaining = distanceMeters(position, polyline[bestSeg + 1])
        for (i in (bestSeg + 1) until polyline.lastIndex) {
            remaining += distanceMeters(polyline[i], polyline[i + 1])
        }
        return RouteSnapResult(bestSeg, bestDist, remaining)
    }

    fun interpolatePoint(a: GeoPoint, b: GeoPoint, fraction: Double): GeoPoint {
        val f = max(0.0, min(1.0, fraction))
        return GeoPoint(
            latitude = a.latitude + (b.latitude - a.latitude) * f,
            longitude = a.longitude + (b.longitude - a.longitude) * f
        )
    }

    fun polylineLengthMeters(polyline: List<GeoPoint>): Double {
        if (polyline.size < 2) return 0.0
        var total = 0.0
        for (i in 0 until polyline.lastIndex) {
            total += distanceMeters(polyline[i], polyline[i + 1])
        }
        return total
    }

    fun formatDistance(meters: Double, unit: DistanceUnit): String {
        val clamped = max(0.0, meters)
        return when (unit) {
            DistanceUnit.IMPERIAL -> {
                val feet = clamped * FEET_PER_METER
                val miles = clamped / METERS_PER_MILE
                when {
                    feet < 100 -> "${((feet / 10.0).roundToInt() * 10).coerceAtLeast(10)} ft"
                    feet < 950 -> "${((feet / 50.0).roundToInt() * 50)} ft"
                    miles < 10.0 -> String.format(Locale.US, "%.1f mi", miles)
                    else -> "${miles.roundToInt()} mi"
                }
            }
            DistanceUnit.METRIC -> {
                when {
                    clamped < 100 -> "${((clamped / 10.0).roundToInt() * 10).coerceAtLeast(10)} m"
                    clamped < 950 -> "${((clamped / 50.0).roundToInt() * 50)} m"
                    clamped < 10_000 -> String.format(Locale.US, "%.1f km", clamped / 1000.0)
                    else -> "${(clamped / 1000.0).roundToInt()} km"
                }
            }
        }
    }

    fun formatSpokenDistance(meters: Double, unit: DistanceUnit): String {
        val clamped = max(0.0, meters)
        return when (unit) {
            DistanceUnit.IMPERIAL -> {
                val feet = clamped * FEET_PER_METER
                val miles = clamped / METERS_PER_MILE
                when {
                    feet < 950 -> "${((feet / 50.0).roundToInt() * 50).coerceAtLeast(50)} feet"
                    miles < 0.35 -> "a quarter mile"
                    miles < 0.65 -> "half a mile"
                    miles < 1.2 -> "one mile"
                    else -> String.format(Locale.US, "%.1f miles", miles)
                }
            }
            DistanceUnit.METRIC -> {
                when {
                    clamped < 950 -> "${((clamped / 50.0).roundToInt() * 50).coerceAtLeast(50)} meters"
                    clamped < 1200 -> "one kilometer"
                    else -> String.format(Locale.US, "%.1f kilometers", clamped / 1000.0)
                }
            }
        }
    }

    fun formatDuration(seconds: Double): String {
        val totalMinutes = max(1, (seconds / 60.0).roundToInt())
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours > 0 && mins > 0 -> "$hours hr $mins min"
            hours > 0 -> "$hours hr"
            else -> "$mins min"
        }
    }

    fun formatEtaClock(remainingSeconds: Double, nowMs: Long = System.currentTimeMillis()): String {
        val arrivalMs = nowMs + (max(0.0, remainingSeconds) * 1000.0).toLong()
        val sdf = SimpleDateFormat("h:mm a", Locale.US)
        return sdf.format(Date(arrivalMs))
    }

    fun compassCardinal(bearingDegrees: Float): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((bearingDegrees % 360f) + 360f) % 360f / 45f).roundToInt() % 8
        return dirs[idx]
    }
}
