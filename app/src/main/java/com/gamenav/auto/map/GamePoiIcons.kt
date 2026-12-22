package com.gamenav.auto.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.gamenav.auto.core.theme.GameMapThemes
import com.gamenav.auto.core.theme.MapTheme
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates razor-sharp, theme-authentic video-game map POI blips for real-world OpenStreetMap
 * businesses and locations:
 * - GTA 6 Leonida (Day & Night): Crisp thick-black-outlined rounded squares (white food/bars/transit/gas,
 *   blush-peach clothing/barber/electronics/ammu-nation, emerald green banks & jewelry hexagons,
 *   mint-teal garages & safehouses, yellow car silhouettes, and white hibiscus/starburst landmarks).
 * - Warzone Tactical Ops: Dark angled HUD plates with green Buy Station carts, gold loadouts, and cyan exfils.
 * - GTA V Los Santos Classic: Iconic dark circular black-outlined minimap blips.
 */
object GamePoiIcons {

    enum class BlipCategory(val imageId: String) {
        FUEL("poi_blip_fuel"),
        EV_CHARGER("poi_blip_ev"),
        GARAGE("poi_blip_garage"),
        CAR_DEALER("poi_blip_car_dealer"),
        BANK("poi_blip_bank"),
        JEWELRY("poi_blip_jewelry"),
        HOSPITAL("poi_blip_hospital"),
        POLICE("poi_blip_police"),
        FOOD("poi_blip_food"),
        FAST_FOOD("poi_blip_fast_food"),
        NIGHTLIFE("poi_blip_nightlife"),
        STORE("poi_blip_store"),
        CLOTHING("poi_blip_clothing"),
        BARBER("poi_blip_barber"),
        ELECTRONICS("poi_blip_electronics"),
        GYM("poi_blip_gym"),
        SAFEHOUSE("poi_blip_safehouse"),
        AIRPORT("poi_blip_airport"),
        ARMORY("poi_blip_armory"),
        LANDMARK("poi_blip_landmark"),
        TRANSIT("poi_blip_transit"),
        PARKING("poi_blip_parking"),
        DEFAULT("poi_blip_default")
    }

    fun registerIntoStyle(style: Style, theme: MapTheme) {
        BlipCategory.entries.forEach { category ->
            style.addImage(category.imageId, renderBlipBitmap(category, theme))
        }
    }

    fun buildPoiIconExpression(): Expression {
        val key = Expression.coalesce(
            Expression.get("subclass"),
            Expression.get("class"),
            Expression.literal("default")
        )
        return Expression.match(
            key,
            Expression.literal(BlipCategory.DEFAULT.imageId),
            // Fuel & EV
            Expression.stop("fuel", BlipCategory.FUEL.imageId),
            Expression.stop("charging_station", BlipCategory.EV_CHARGER.imageId),
            // Garages / Auto Repair / Car Wash / Dealerships
            Expression.stop("car_repair", BlipCategory.GARAGE.imageId),
            Expression.stop("car_wash", BlipCategory.GARAGE.imageId),
            Expression.stop("car_parts", BlipCategory.GARAGE.imageId),
            Expression.stop("tyres", BlipCategory.GARAGE.imageId),
            Expression.stop("car", BlipCategory.CAR_DEALER.imageId),
            Expression.stop("car_rental", BlipCategory.CAR_DEALER.imageId),
            // Banks, ATMs, Jewelry & Pawn
            Expression.stop("bank", BlipCategory.BANK.imageId),
            Expression.stop("atm", BlipCategory.BANK.imageId),
            Expression.stop("jewelry", BlipCategory.JEWELRY.imageId),
            Expression.stop("pawnbroker", BlipCategory.JEWELRY.imageId),
            Expression.stop("watches", BlipCategory.JEWELRY.imageId),
            // Medical
            Expression.stop("hospital", BlipCategory.HOSPITAL.imageId),
            Expression.stop("pharmacy", BlipCategory.HOSPITAL.imageId),
            Expression.stop("clinic", BlipCategory.HOSPITAL.imageId),
            Expression.stop("doctors", BlipCategory.HOSPITAL.imageId),
            Expression.stop("dentist", BlipCategory.HOSPITAL.imageId),
            // Police / Emergency
            Expression.stop("police", BlipCategory.POLICE.imageId),
            Expression.stop("courthouse", BlipCategory.POLICE.imageId),
            Expression.stop("fire_station", BlipCategory.POLICE.imageId),
            // Restaurants / Cafes / Fast Food
            Expression.stop("restaurant", BlipCategory.FOOD.imageId),
            Expression.stop("cafe", BlipCategory.FOOD.imageId),
            Expression.stop("bakery", BlipCategory.FOOD.imageId),
            Expression.stop("ice_cream", BlipCategory.FOOD.imageId),
            Expression.stop("fast_food", BlipCategory.FAST_FOOD.imageId),
            Expression.stop("food_court", BlipCategory.FAST_FOOD.imageId),
            // Bars / Clubs / Nightlife
            Expression.stop("bar", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("pub", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("nightclub", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("biergarten", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("casino", BlipCategory.NIGHTLIFE.imageId),
            // Convenience / Supermarkets / Liquor
            Expression.stop("supermarket", BlipCategory.STORE.imageId),
            Expression.stop("grocery", BlipCategory.STORE.imageId),
            Expression.stop("convenience", BlipCategory.STORE.imageId),
            Expression.stop("alcohol", BlipCategory.STORE.imageId),
            Expression.stop("beverages", BlipCategory.STORE.imageId),
            Expression.stop("hardware", BlipCategory.STORE.imageId),
            // Style: Clothing, Barber, Electronics / Retail
            Expression.stop("clothes", BlipCategory.CLOTHING.imageId),
            Expression.stop("clothing_store", BlipCategory.CLOTHING.imageId),
            Expression.stop("shoes", BlipCategory.CLOTHING.imageId),
            Expression.stop("boutique", BlipCategory.CLOTHING.imageId),
            Expression.stop("hairdresser", BlipCategory.BARBER.imageId),
            Expression.stop("beauty", BlipCategory.BARBER.imageId),
            Expression.stop("electronics", BlipCategory.ELECTRONICS.imageId),
            Expression.stop("mobile_phone", BlipCategory.ELECTRONICS.imageId),
            Expression.stop("department_store", BlipCategory.ELECTRONICS.imageId),
            Expression.stop("mall", BlipCategory.ELECTRONICS.imageId),
            Expression.stop("shop", BlipCategory.ELECTRONICS.imageId),
            // Gym & Sports
            Expression.stop("fitness_centre", BlipCategory.GYM.imageId),
            Expression.stop("sports_centre", BlipCategory.GYM.imageId),
            Expression.stop("stadium", BlipCategory.GYM.imageId),
            Expression.stop("pitch", BlipCategory.GYM.imageId),
            Expression.stop("golf_course", BlipCategory.GYM.imageId),
            Expression.stop("swimming_pool", BlipCategory.GYM.imageId),
            // Safehouse / Hotels
            Expression.stop("lodging", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("hotel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("motel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("hostel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("guest_house", BlipCategory.SAFEHOUSE.imageId),
            // Airport
            Expression.stop("airport", BlipCategory.AIRPORT.imageId),
            Expression.stop("aerodrome", BlipCategory.AIRPORT.imageId),
            Expression.stop("helipad", BlipCategory.AIRPORT.imageId),
            // Ammu-Nation / Armory / Outdoor / Tactical
            Expression.stop("weapons", BlipCategory.ARMORY.imageId),
            Expression.stop("hunting", BlipCategory.ARMORY.imageId),
            Expression.stop("outdoor", BlipCategory.ARMORY.imageId),
            Expression.stop("sports", BlipCategory.ARMORY.imageId),
            Expression.stop("bicycle", BlipCategory.ARMORY.imageId),
            // Landmarks / Parks / Attractions
            Expression.stop("park", BlipCategory.LANDMARK.imageId),
            Expression.stop("museum", BlipCategory.LANDMARK.imageId),
            Expression.stop("cinema", BlipCategory.LANDMARK.imageId),
            Expression.stop("theatre", BlipCategory.LANDMARK.imageId),
            Expression.stop("attraction", BlipCategory.LANDMARK.imageId),
            Expression.stop("monument", BlipCategory.LANDMARK.imageId),
            Expression.stop("viewpoint", BlipCategory.LANDMARK.imageId),
            Expression.stop("artwork", BlipCategory.LANDMARK.imageId),
            Expression.stop("theme_park", BlipCategory.LANDMARK.imageId),
            Expression.stop("zoo", BlipCategory.LANDMARK.imageId),
            // Transit & Parking
            Expression.stop("bus", BlipCategory.TRANSIT.imageId),
            Expression.stop("bus_stop", BlipCategory.TRANSIT.imageId),
            Expression.stop("rail", BlipCategory.TRANSIT.imageId),
            Expression.stop("station", BlipCategory.TRANSIT.imageId),
            Expression.stop("railway", BlipCategory.TRANSIT.imageId),
            Expression.stop("ferry_terminal", BlipCategory.TRANSIT.imageId),
            Expression.stop("parking", BlipCategory.PARKING.imageId)
        )
    }

    fun classifyOsmCategory(osmClass: String?, osmSubclass: String?): BlipCategory {
        val token = (osmSubclass?.takeIf { it.isNotBlank() } ?: osmClass ?: "").lowercase()
        return when (token) {
            "fuel" -> BlipCategory.FUEL
            "charging_station" -> BlipCategory.EV_CHARGER
            "car_repair", "car_wash", "car_parts", "tyres" -> BlipCategory.GARAGE
            "car", "car_rental" -> BlipCategory.CAR_DEALER
            "bank", "atm" -> BlipCategory.BANK
            "jewelry", "pawnbroker", "watches" -> BlipCategory.JEWELRY
            "hospital", "pharmacy", "clinic", "doctors", "dentist" -> BlipCategory.HOSPITAL
            "police", "courthouse", "fire_station" -> BlipCategory.POLICE
            "restaurant", "cafe", "bakery", "ice_cream" -> BlipCategory.FOOD
            "fast_food", "food_court" -> BlipCategory.FAST_FOOD
            "bar", "pub", "nightclub", "biergarten", "casino" -> BlipCategory.NIGHTLIFE
            "supermarket", "grocery", "convenience", "alcohol", "beverages", "hardware" -> BlipCategory.STORE
            "clothes", "clothing_store", "shoes", "boutique" -> BlipCategory.CLOTHING
            "hairdresser", "beauty" -> BlipCategory.BARBER
            "electronics", "mobile_phone", "department_store", "mall", "shop" -> BlipCategory.ELECTRONICS
            "fitness_centre", "sports_centre", "stadium", "pitch", "golf_course", "swimming_pool" -> BlipCategory.GYM
            "lodging", "hotel", "motel", "hostel", "guest_house" -> BlipCategory.SAFEHOUSE
            "airport", "aerodrome", "helipad" -> BlipCategory.AIRPORT
            "weapons", "hunting", "outdoor", "sports", "bicycle" -> BlipCategory.ARMORY
            "park", "museum", "cinema", "theatre", "attraction", "monument", "viewpoint", "artwork", "theme_park", "zoo" -> BlipCategory.LANDMARK
            "bus", "bus_stop", "rail", "station", "railway", "ferry_terminal" -> BlipCategory.TRANSIT
            "parking" -> BlipCategory.PARKING
            else -> BlipCategory.DEFAULT
        }
    }

    private fun renderBlipBitmap(category: BlipCategory, theme: MapTheme): Bitmap {
        val size = 84
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        return when {
            GameMapThemes.isGta6Theme(theme) -> {
                drawGta6LeonidaBlip(canvas, cx, cy, category)
                bmp
            }
            theme.id == GameMapThemes.WARZONE_TACTICAL.id -> {
                drawWarzoneTacticalBlip(canvas, cx, cy, category)
                bmp
            }
            else -> {
                drawGta5ClassicBlip(canvas, cx, cy, category)
                bmp
            }
        }
    }

    /**
     * Exact GTA 6 Leonida / MapGenie icon style:
     * Flat color-coded rounded squares (or hexagons / standalone silhouettes) with thick #111111 borders
     * and crisp solid black flat glyphs inside.
     */
    private fun drawGta6LeonidaBlip(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val outlineColor = Color.parseColor("#111111")
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeJoin = Paint.Join.ROUND
        }

        // Special standalone silhouettes (exact match to MapGenie yellow cars & white landmark flowers)
        if (category == BlipCategory.CAR_DEALER) {
            drawYellowCarSilhouette(canvas, cx, cy)
            return
        }
        if (category == BlipCategory.LANDMARK) {
            drawWhiteHibiscusLandmark(canvas, cx, cy)
            return
        }

        // Special emerald green Hexagon for Jewelry / Pawn (exact match to MapGenie green hexagons)
        if (category == BlipCategory.JEWELRY) {
            val hex = regularPolygon(cx, cy, 31f, 6, -90.0)
            canvas.drawPath(hex, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4FC86E") })
            canvas.drawPath(hex, outlinePaint)
            drawGlyph(canvas, cx, cy, category, outlineColor, isWarzone = false)
            return
        }

        // Standard GTA 6 rounded-square badge with color-coded fill
        val badgeColor = when (category) {
            BlipCategory.CLOTHING, BlipCategory.BARBER, BlipCategory.ELECTRONICS, BlipCategory.ARMORY ->
                Color.parseColor("#F4CFC4") // Blush Peach (Style & Ammu-Nation)
            BlipCategory.BANK ->
                Color.parseColor("#4FC86E") // Emerald Green (Banks / Money)
            BlipCategory.GARAGE, BlipCategory.SAFEHOUSE ->
                Color.parseColor("#32C9BA") // Mint-Teal (Garages & Properties)
            BlipCategory.GYM ->
                Color.parseColor("#DFE3FA") // Soft Periwinkle-White
            BlipCategory.POLICE ->
                Color.parseColor("#54ACE8") // Law Blue
            else ->
                Color.WHITE                 // Crisp White (Food, Bars, Gas, EV, Stores, Transit, Medical)
        }

        val rect = RectF(cx - 28f, cy - 28f, cx + 28f, cy + 28f)
        canvas.drawRoundRect(rect, 11f, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor })
        canvas.drawRoundRect(rect, 11f, 11f, outlinePaint)

        val glyphColor = if (category == BlipCategory.HOSPITAL) {
            Color.parseColor("#E53935") // Crisp Red Cross on White GTA 6 badge
        } else {
            outlineColor
        }
        drawGlyph(canvas, cx, cy, category, glyphColor, isWarzone = false)

        // Purchasable Garage mini green "$" corner badge (signature GTA 6 icon detail!)
        if (category == BlipCategory.GARAGE) {
            val bx = cx + 24f
            val by = cy - 23f
            canvas.drawCircle(bx, by, 10.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4FC86E") })
            canvas.drawCircle(bx, by, 10.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = outlineColor
                style = Paint.Style.STROKE
                strokeWidth = 3f
            })
            drawCenteredLetter(canvas, bx, by, "$", outlineColor, 14f)
        }
    }

    private fun drawWarzoneTacticalBlip(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val glyphColor = when (category) {
            BlipCategory.STORE, BlipCategory.BANK, BlipCategory.JEWELRY -> Color.parseColor("#69F0AE")
            BlipCategory.HOSPITAL -> Color.parseColor("#FF5252")
            BlipCategory.POLICE, BlipCategory.ARMORY -> Color.parseColor("#F5A623")
            BlipCategory.AIRPORT, BlipCategory.TRANSIT, BlipCategory.PARKING -> Color.parseColor("#00E5FF")
            BlipCategory.FUEL, BlipCategory.EV_CHARGER, BlipCategory.GARAGE, BlipCategory.CAR_DEALER -> Color.parseColor("#FFD54F")
            else -> Color.parseColor("#E6F2E5")
        }

        val plate = Path().apply {
            val r = 30f
            val cut = 10f
            moveTo(cx - r + cut, cy - r)
            lineTo(cx + r - cut, cy - r)
            lineTo(cx + r, cy - r + cut)
            lineTo(cx + r, cy + r - cut)
            lineTo(cx + r - cut, cy + r)
            lineTo(cx - r + cut, cy + r)
            lineTo(cx - r, cy + r - cut)
            lineTo(cx - r, cy - r + cut)
            close()
        }
        canvas.drawPath(plate, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(242, 18, 24, 19) })
        canvas.drawPath(plate, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glyphColor
            style = Paint.Style.STROKE
            strokeWidth = 4.2f
        })
        drawGlyph(canvas, cx, cy, category, glyphColor, isWarzone = true)
    }

    private fun drawGta5ClassicBlip(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val glyphColor = when (category) {
            BlipCategory.HOSPITAL -> Color.parseColor("#FF4B4B")
            BlipCategory.BANK, BlipCategory.JEWELRY, BlipCategory.SAFEHOUSE -> Color.parseColor("#4ADE80")
            BlipCategory.POLICE -> Color.parseColor("#60A5FA")
            BlipCategory.GARAGE, BlipCategory.FUEL, BlipCategory.EV_CHARGER, BlipCategory.CAR_DEALER -> Color.parseColor("#FACC15")
            BlipCategory.NIGHTLIFE -> Color.parseColor("#E879F9")
            BlipCategory.FOOD, BlipCategory.FAST_FOOD -> Color.parseColor("#FB923C")
            BlipCategory.ARMORY -> Color.parseColor("#F87171")
            else -> Color.WHITE
        }

        canvas.drawCircle(cx, cy, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
        canvas.drawCircle(cx, cy, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(245, 20, 22, 27) })
        canvas.drawCircle(cx, cy, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        })
        drawGlyph(canvas, cx, cy, category, glyphColor, isWarzone = false)
    }

    private fun drawYellowCarSilhouette(canvas: Canvas, cx: Float, cy: Float) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAD146") }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111111")
            style = Paint.Style.STROKE
            strokeWidth = 5f
            strokeJoin = Paint.Join.ROUND
        }
        // Compact front-facing car silhouette with roof, windshield, and wheels
        val carBody = Path().apply {
            moveTo(cx - 24f, cy - 2f)
            lineTo(cx - 17f, cy - 19f)
            lineTo(cx + 17f, cy - 19f)
            lineTo(cx + 24f, cy - 2f)
            lineTo(cx + 28f, cy + 2f)
            lineTo(cx + 28f, cy + 16f)
            lineTo(cx - 28f, cy + 16f)
            lineTo(cx - 28f, cy + 2f)
            close()
        }
        // Tires
        val tire = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111111") }
        canvas.drawRoundRect(RectF(cx - 25f, cy + 10f, cx - 12f, cy + 24f), 4f, 4f, tire)
        canvas.drawRoundRect(RectF(cx + 12f, cy + 10f, cx + 25f, cy + 24f), 4f, 4f, tire)
        canvas.drawPath(carBody, fill)
        canvas.drawPath(carBody, stroke)
        // Windshield & headlights
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111111") }
        canvas.drawRoundRect(RectF(cx - 14f, cy - 13f, cx + 14f, cy - 2f), 3f, 3f, dark)
        canvas.drawCircle(cx - 16f, cy + 7f, 3.8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawCircle(cx + 16f, cy + 7f, 3.8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
    }

    private fun drawWhiteHibiscusLandmark(canvas: Canvas, cx: Float, cy: Float) {
        val black = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111111") }
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        // 6-petal crisp landmark flower matching MapGenie's Ocean Beach markers
        for (i in 0 until 6) {
            val angle = Math.toRadians(i * 60.0)
            val px = cx + (15f * cos(angle)).toFloat()
            val py = cy + (15f * sin(angle)).toFloat()
            canvas.drawCircle(px, py, 12.5f, black)
        }
        for (i in 0 until 6) {
            val angle = Math.toRadians(i * 60.0)
            val px = cx + (15f * cos(angle)).toFloat()
            val py = cy + (15f * sin(angle)).toFloat()
            canvas.drawCircle(px, py, 8.2f, white)
        }
        canvas.drawCircle(cx, cy, 6.5f, black)
        canvas.drawCircle(cx, cy, 3f, white)
    }

    private fun regularPolygon(cx: Float, cy: Float, radius: Float, sides: Int, startDeg: Double): Path {
        val path = Path()
        for (i in 0 until sides) {
            val angle = Math.toRadians(startDeg + i * (360.0 / sides))
            val x = cx + (radius * cos(angle)).toFloat()
            val y = cy + (radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun drawGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        category: BlipCategory,
        color: Int,
        isWarzone: Boolean
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 4.0f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val cutout = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.WHITE
            style = Paint.Style.FILL
        }

        when (category) {
            BlipCategory.FUEL -> {
                canvas.drawRoundRect(RectF(cx - 13f, cy - 16f, cx + 5f, cy + 16f), 3.5f, 3.5f, fill)
                canvas.drawRect(cx - 9f, cy - 12f, cx + 1f, cy - 3f, cutout)
                val hose = Path().apply {
                    moveTo(cx + 5f, cy - 7f)
                    lineTo(cx + 12f, cy - 7f)
                    lineTo(cx + 12f, cy + 9f)
                    lineTo(cx + 16f, cy + 9f)
                    lineTo(cx + 16f, cy - 12f)
                }
                canvas.drawPath(hose, stroke)
            }

            BlipCategory.EV_CHARGER -> {
                // Crisp Lightning Bolt (Electric Charger)
                val bolt = Path().apply {
                    moveTo(cx + 3f, cy - 18f)
                    lineTo(cx - 11f, cy + 2f)
                    lineTo(cx - 1f, cy + 2f)
                    lineTo(cx - 5f, cy + 18f)
                    lineTo(cx + 12f, cy - 3f)
                    lineTo(cx + 2f, cy - 3f)
                    close()
                }
                canvas.drawPath(bolt, fill)
            }

            BlipCategory.GARAGE -> {
                // Garage roof arch + car bay (exact GTA 6 Purchasable Garage look!)
                val arch = Path().apply {
                    moveTo(cx - 16f, cy - 5f)
                    lineTo(cx, cy - 16f)
                    lineTo(cx + 16f, cy - 5f)
                }
                canvas.drawPath(arch, stroke)
                canvas.drawRoundRect(RectF(cx - 13f, cy - 1f, cx + 13f, cy + 13f), 4f, 4f, fill)
                canvas.drawRect(cx - 9f, cy + 3f, cx + 9f, cy + 6.5f, cutout)
            }

            BlipCategory.CAR_DEALER -> {
                // Car icon inside Warzone/GTA V frame
                canvas.drawRoundRect(RectF(cx - 14f, cy - 6f, cx + 14f, cy + 9f), 4f, 4f, fill)
                canvas.drawCircle(cx - 8f, cy + 12f, 4f, fill)
                canvas.drawCircle(cx + 8f, cy + 12f, 4f, fill)
            }

            BlipCategory.BANK -> {
                drawCenteredLetter(canvas, cx, cy, "$", color, 36f)
            }

            BlipCategory.JEWELRY -> {
                // Faceted Diamond (exact MapGenie High-End Jewelry emblem!)
                val diamond = Path().apply {
                    moveTo(cx - 10f, cy - 13f)
                    lineTo(cx + 10f, cy - 13f)
                    lineTo(cx + 17f, cy - 3f)
                    lineTo(cx, cy + 16f)
                    lineTo(cx - 17f, cy - 3f)
                    close()
                }
                canvas.drawPath(diamond, fill)
                val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.parseColor("#4FC86E")
                    strokeWidth = 2.4f
                }
                canvas.drawLine(cx - 14f, cy - 3f, cx + 14f, cy - 3f, line)
            }

            BlipCategory.HOSPITAL -> {
                canvas.drawRoundRect(RectF(cx - 5.5f, cy - 16f, cx + 5.5f, cy + 16f), 2.5f, 2.5f, fill)
                canvas.drawRoundRect(RectF(cx - 16f, cy - 5.5f, cx + 16f, cy + 5.5f), 2.5f, 2.5f, fill)
            }

            BlipCategory.POLICE -> {
                val shield = Path().apply {
                    moveTo(cx, cy - 17f)
                    lineTo(cx + 14f, cy - 11f)
                    lineTo(cx + 12f, cy + 4f)
                    lineTo(cx, cy + 17f)
                    lineTo(cx - 12f, cy + 4f)
                    lineTo(cx - 14f, cy - 11f)
                    close()
                }
                canvas.drawPath(shield, fill)
                canvas.drawCircle(cx, cy - 1f, 4.5f, cutout)
            }

            BlipCategory.FOOD -> {
                // Crisp Fork (left) + Knife (right) — exact match to MapGenie Street Food / Cafes!
                stroke.strokeWidth = 3.6f
                // Fork tines + handle
                canvas.drawLine(cx - 11f, cy - 15f, cx - 11f, cy - 3f, stroke)
                canvas.drawLine(cx - 7f, cy - 15f, cx - 7f, cy - 3f, stroke)
                canvas.drawLine(cx - 3f, cy - 15f, cx - 3f, cy - 3f, stroke)
                canvas.drawLine(cx - 11f, cy - 3f, cx - 3f, cy - 3f, stroke)
                canvas.drawLine(cx - 7f, cy - 3f, cx - 7f, cy + 16f, stroke)
                // Knife blade + handle
                val knife = Path().apply {
                    moveTo(cx + 6f, cy - 16f)
                    lineTo(cx + 12f, cy - 10f)
                    lineTo(cx + 12f, cy + 2f)
                    lineTo(cx + 6f, cy + 2f)
                    close()
                }
                canvas.drawPath(knife, fill)
                canvas.drawLine(cx + 8.5f, cy + 1f, cx + 8.5f, cy + 16f, stroke)
            }

            BlipCategory.FAST_FOOD -> {
                // Stylized Burger
                canvas.drawArc(RectF(cx - 15f, cy - 15f, cx + 15f, cy + 3f), 180f, 180f, true, fill)
                canvas.drawRoundRect(RectF(cx - 16f, cy - 2f, cx + 16f, cy + 4.5f), 2.5f, 2.5f, fill)
                canvas.drawRoundRect(RectF(cx - 14f, cy + 7f, cx + 14f, cy + 14f), 3.5f, 3.5f, fill)
            }

            BlipCategory.NIGHTLIFE -> {
                // Crisp Martini Cocktail Glass (exact match to MapGenie Bar / Club icons!)
                val glass = Path().apply {
                    moveTo(cx - 15f, cy - 14f)
                    lineTo(cx + 15f, cy - 14f)
                    lineTo(cx, cy + 2f)
                    close()
                }
                canvas.drawPath(glass, fill)
                canvas.drawLine(cx, cy + 1f, cx, cy + 15f, stroke)
                canvas.drawLine(cx - 9f, cy + 15f, cx + 9f, cy + 15f, stroke)
            }

            BlipCategory.STORE -> {
                if (isWarzone) {
                    // Iconic Warzone Buy Station Shopping Cart!
                    val cart = Path().apply {
                        moveTo(cx - 16f, cy - 11f)
                        lineTo(cx - 10f, cy - 11f)
                        lineTo(cx - 6f, cy + 5f)
                        lineTo(cx + 13f, cy + 5f)
                        lineTo(cx + 16f, cy - 6f)
                        lineTo(cx - 8f, cy - 6f)
                    }
                    canvas.drawPath(cart, stroke)
                    canvas.drawCircle(cx - 4f, cy + 13f, 3.8f, fill)
                    canvas.drawCircle(cx + 10f, cy + 13f, 3.8f, fill)
                } else {
                    // GTA 6 Convenience Storefront awning + door
                    canvas.drawRoundRect(RectF(cx - 15f, cy - 14f, cx + 15f, cy - 5f), 3f, 3f, fill)
                    canvas.drawRect(cx - 13f, cy - 3f, cx + 13f, cy + 14f, fill)
                    canvas.drawRect(cx - 4f, cy + 3f, cx + 4f, cy + 14f, cutout)
                }
            }

            BlipCategory.CLOTHING -> {
                // Crisp T-Shirt (exact match to MapGenie Casual & Street!)
                val shirt = Path().apply {
                    moveTo(cx - 6f, cy - 14f)
                    lineTo(cx + 6f, cy - 14f)
                    lineTo(cx + 17f, cy - 6f)
                    lineTo(cx + 13f, cy + 2f)
                    lineTo(cx + 9f, cy - 1f)
                    lineTo(cx + 9f, cy + 15f)
                    lineTo(cx - 9f, cy + 15f)
                    lineTo(cx - 9f, cy - 1f)
                    lineTo(cx - 13f, cy + 2f)
                    lineTo(cx - 17f, cy - 6f)
                    close()
                }
                canvas.drawPath(shirt, fill)
            }

            BlipCategory.BARBER -> {
                // Crisp Scissors (exact match to MapGenie Hair & Beauty!)
                stroke.strokeWidth = 3.8f
                canvas.drawLine(cx - 10f, cy + 10f, cx + 13f, cy - 13f, stroke)
                canvas.drawLine(cx + 10f, cy + 10f, cx - 13f, cy - 13f, stroke)
                canvas.drawCircle(cx - 11f, cy + 12f, 5.5f, stroke)
                canvas.drawCircle(cx + 11f, cy + 12f, 5.5f, stroke)
            }

            BlipCategory.ELECTRONICS -> {
                // Crisp Headphones (exact match to MapGenie Electronics!)
                stroke.strokeWidth = 4.2f
                canvas.drawArc(RectF(cx - 14f, cy - 14f, cx + 14f, cy + 14f), 180f, 180f, false, stroke)
                canvas.drawRoundRect(RectF(cx - 16f, cy - 1f, cx - 8f, cy + 14f), 4f, 4f, fill)
                canvas.drawRoundRect(RectF(cx + 8f, cy - 1f, cx + 16f, cy + 14f), 4f, 4f, fill)
            }

            BlipCategory.GYM -> {
                // Crisp Dumbbell (exact match to MapGenie Gym!)
                stroke.strokeWidth = 4.5f
                canvas.drawLine(cx - 14f, cy, cx + 14f, cy, stroke)
                canvas.drawRoundRect(RectF(cx - 17f, cy - 10f, cx - 9f, cy + 10f), 3f, 3f, fill)
                canvas.drawRoundRect(RectF(cx + 9f, cy - 10f, cx + 17f, cy + 10f), 3f, 3f, fill)
            }

            BlipCategory.SAFEHOUSE -> {
                val roof = Path().apply {
                    moveTo(cx, cy - 16f)
                    lineTo(cx + 16f, cy - 1f)
                    lineTo(cx - 16f, cy - 1f)
                    close()
                }
                canvas.drawPath(roof, fill)
                canvas.drawRect(cx - 11f, cy - 1f, cx + 11f, cy + 15f, fill)
                canvas.drawRect(cx - 3.5f, cy + 5f, cx + 3.5f, cy + 15f, cutout)
            }

            BlipCategory.AIRPORT -> {
                val jet = Path().apply {
                    moveTo(cx, cy - 17f)
                    lineTo(cx + 4f, cy - 5f)
                    lineTo(cx + 17f, cy + 2f)
                    lineTo(cx + 17f, cy + 6f)
                    lineTo(cx + 4f, cy + 4f)
                    lineTo(cx + 4f, cy + 12f)
                    lineTo(cx + 9f, cy + 16f)
                    lineTo(cx + 9f, cy + 18f)
                    lineTo(cx, cy + 16f)
                    lineTo(cx - 9f, cy + 18f)
                    lineTo(cx - 9f, cy + 16f)
                    lineTo(cx - 4f, cy + 12f)
                    lineTo(cx - 4f, cy + 4f)
                    lineTo(cx - 17f, cy + 6f)
                    lineTo(cx - 17f, cy + 2f)
                    lineTo(cx - 4f, cy - 5f)
                    close()
                }
                canvas.drawPath(jet, fill)
            }

            BlipCategory.ARMORY -> {
                // Crisp Ammu-Nation Pistol / Crosshair
                if (isWarzone) {
                    canvas.drawCircle(cx, cy, 11f, stroke)
                    canvas.drawLine(cx, cy - 17f, cx, cy - 6f, stroke)
                    canvas.drawLine(cx, cy + 6f, cx, cy + 17f, stroke)
                    canvas.drawLine(cx - 17f, cy, cx - 6f, cy, stroke)
                    canvas.drawLine(cx + 6f, cy, cx + 17f, cy, stroke)
                    canvas.drawCircle(cx, cy, 3f, fill)
                } else {
                    // Iconic GTA Ammu-Nation side-profile handgun silhouette
                    val gun = Path().apply {
                        moveTo(cx - 16f, cy - 10f)
                        lineTo(cx + 16f, cy - 10f)
                        lineTo(cx + 16f, cy - 2f)
                        lineTo(cx - 2f, cy - 2f)
                        lineTo(cx - 6f, cy + 15f)
                        lineTo(cx - 15f, cy + 15f)
                        lineTo(cx - 12f, cy - 2f)
                        lineTo(cx - 16f, cy - 2f)
                        close()
                    }
                    canvas.drawPath(gun, fill)
                }
            }

            BlipCategory.TRANSIT -> {
                // Crisp Front-Facing Bus (exact match to MapGenie Bus Stop icons!)
                canvas.drawRoundRect(RectF(cx - 13f, cy - 15f, cx + 13f, cy + 11f), 4f, 4f, fill)
                canvas.drawRect(cx - 9f, cy - 10f, cx + 9f, cy - 1f, cutout)
                canvas.drawCircle(cx - 7f, cy + 5f, 2.5f, cutout)
                canvas.drawCircle(cx + 7f, cy + 5f, 2.5f, cutout)
                canvas.drawRect(cx - 11f, cy + 11f, cx - 6f, cy + 16f, fill)
                canvas.drawRect(cx + 6f, cy + 11f, cx + 11f, cy + 16f, fill)
            }

            BlipCategory.LANDMARK -> {
                val star = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 16f else 7f
                    val angle = Math.toRadians((i * 36 - 90).toDouble())
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                canvas.drawPath(star, fill)
            }

            BlipCategory.PARKING -> {
                drawCenteredLetter(canvas, cx, cy, "P", color, 32f)
            }

            BlipCategory.DEFAULT -> {
                val diamond = regularPolygon(cx, cy, 11f, 4, -90.0)
                canvas.drawPath(diamond, fill)
            }
        }
    }

    private fun drawCenteredLetter(canvas: Canvas, cx: Float, cy: Float, text: String, color: Int, textSizePx: Float) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = textSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val fm = textPaint.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, cx, baseline, textPaint)
    }
}
