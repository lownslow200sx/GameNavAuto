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
 * - GTA 6 Leonida (Day & Night): Crisp speech-pin rounded-square badges matching Game Maps IRL
 *   (cool ice-blue food/burger/coffee/ice-cream/grocery/gas/transit, blush-peach retail bags/auto
 *   wrench/cars/phones/schools/churches/salons, mint-teal hotel beds, pink theater clapperboards,
 *   emerald green banks & jewelry hexagons, and crisp white/red medical).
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
        CAFE("poi_blip_cafe"),
        ICE_CREAM("poi_blip_ice_cream"),
        NIGHTLIFE("poi_blip_nightlife"),
        GROCERY("poi_blip_grocery"),
        STORE("poi_blip_store"),
        CLOTHING("poi_blip_clothing"),
        BARBER("poi_blip_barber"),
        ELECTRONICS("poi_blip_electronics"),
        SCHOOL("poi_blip_school"),
        CHURCH("poi_blip_church"),
        CINEMA("poi_blip_cinema"),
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
            // Garages / Auto Repair / Car Dealerships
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
            Expression.stop("clinic", BlipCategory.HOSPITAL.imageId),
            Expression.stop("doctors", BlipCategory.HOSPITAL.imageId),
            Expression.stop("dentist", BlipCategory.HOSPITAL.imageId),
            // Police / Emergency
            Expression.stop("police", BlipCategory.POLICE.imageId),
            Expression.stop("courthouse", BlipCategory.POLICE.imageId),
            Expression.stop("fire_station", BlipCategory.POLICE.imageId),
            // Food, Fast Food, Coffee, Ice Cream
            Expression.stop("restaurant", BlipCategory.FOOD.imageId),
            Expression.stop("fast_food", BlipCategory.FAST_FOOD.imageId),
            Expression.stop("food_court", BlipCategory.FAST_FOOD.imageId),
            Expression.stop("cafe", BlipCategory.CAFE.imageId),
            Expression.stop("coffee", BlipCategory.CAFE.imageId),
            Expression.stop("ice_cream", BlipCategory.ICE_CREAM.imageId),
            Expression.stop("bakery", BlipCategory.ICE_CREAM.imageId),
            // Bars / Clubs / Nightlife
            Expression.stop("bar", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("pub", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("nightclub", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("biergarten", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("casino", BlipCategory.NIGHTLIFE.imageId),
            // Grocery / Supermarkets (Shopping Cart)
            Expression.stop("supermarket", BlipCategory.GROCERY.imageId),
            Expression.stop("grocery", BlipCategory.GROCERY.imageId),
            Expression.stop("greengrocer", BlipCategory.GROCERY.imageId),
            // Retail / General Stores / Drugstores / Florist (Shopping Bag)
            Expression.stop("convenience", BlipCategory.STORE.imageId),
            Expression.stop("variety_store", BlipCategory.STORE.imageId),
            Expression.stop("department_store", BlipCategory.STORE.imageId),
            Expression.stop("mall", BlipCategory.STORE.imageId),
            Expression.stop("shop", BlipCategory.STORE.imageId),
            Expression.stop("pharmacy", BlipCategory.STORE.imageId),
            Expression.stop("chemist", BlipCategory.STORE.imageId),
            Expression.stop("florist", BlipCategory.STORE.imageId),
            Expression.stop("hardware", BlipCategory.STORE.imageId),
            Expression.stop("alcohol", BlipCategory.STORE.imageId),
            Expression.stop("beverages", BlipCategory.STORE.imageId),
            Expression.stop("furniture", BlipCategory.STORE.imageId),
            Expression.stop("gift", BlipCategory.STORE.imageId),
            Expression.stop("books", BlipCategory.STORE.imageId),
            // Style: Clothing, Barber, Mobile/Electronics
            Expression.stop("clothes", BlipCategory.CLOTHING.imageId),
            Expression.stop("clothing_store", BlipCategory.CLOTHING.imageId),
            Expression.stop("shoes", BlipCategory.CLOTHING.imageId),
            Expression.stop("boutique", BlipCategory.CLOTHING.imageId),
            Expression.stop("hairdresser", BlipCategory.BARBER.imageId),
            Expression.stop("beauty", BlipCategory.BARBER.imageId),
            Expression.stop("electronics", BlipCategory.ELECTRONICS.imageId),
            Expression.stop("mobile_phone", BlipCategory.ELECTRONICS.imageId),
            Expression.stop("computer", BlipCategory.ELECTRONICS.imageId),
            // Schools & Churches
            Expression.stop("school", BlipCategory.SCHOOL.imageId),
            Expression.stop("college", BlipCategory.SCHOOL.imageId),
            Expression.stop("university", BlipCategory.SCHOOL.imageId),
            Expression.stop("library", BlipCategory.SCHOOL.imageId),
            Expression.stop("place_of_worship", BlipCategory.CHURCH.imageId),
            Expression.stop("church", BlipCategory.CHURCH.imageId),
            // Cinema / Theater
            Expression.stop("cinema", BlipCategory.CINEMA.imageId),
            Expression.stop("theatre", BlipCategory.CINEMA.imageId),
            // Gym & Sports
            Expression.stop("fitness_centre", BlipCategory.GYM.imageId),
            Expression.stop("sports_centre", BlipCategory.GYM.imageId),
            Expression.stop("stadium", BlipCategory.GYM.imageId),
            Expression.stop("pitch", BlipCategory.GYM.imageId),
            Expression.stop("golf_course", BlipCategory.GYM.imageId),
            Expression.stop("swimming_pool", BlipCategory.GYM.imageId),
            // Hotels / Motels / Safehouse (Mint-Teal Bed)
            Expression.stop("lodging", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("hotel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("motel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("hostel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("guest_house", BlipCategory.SAFEHOUSE.imageId),
            // Airport
            Expression.stop("airport", BlipCategory.AIRPORT.imageId),
            Expression.stop("aerodrome", BlipCategory.AIRPORT.imageId),
            Expression.stop("helipad", BlipCategory.AIRPORT.imageId),
            // Ammu-Nation / Armory / Sporting
            Expression.stop("weapons", BlipCategory.ARMORY.imageId),
            Expression.stop("hunting", BlipCategory.ARMORY.imageId),
            Expression.stop("outdoor", BlipCategory.ARMORY.imageId),
            Expression.stop("sports", BlipCategory.ARMORY.imageId),
            Expression.stop("bicycle", BlipCategory.ARMORY.imageId),
            // Landmarks / Parks / Museums
            Expression.stop("park", BlipCategory.LANDMARK.imageId),
            Expression.stop("museum", BlipCategory.LANDMARK.imageId),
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
            "hospital", "clinic", "doctors", "dentist" -> BlipCategory.HOSPITAL
            "police", "courthouse", "fire_station" -> BlipCategory.POLICE
            "restaurant" -> BlipCategory.FOOD
            "fast_food", "food_court" -> BlipCategory.FAST_FOOD
            "cafe", "coffee" -> BlipCategory.CAFE
            "ice_cream", "bakery" -> BlipCategory.ICE_CREAM
            "bar", "pub", "nightclub", "biergarten", "casino" -> BlipCategory.NIGHTLIFE
            "supermarket", "grocery", "greengrocer" -> BlipCategory.GROCERY
            "convenience", "variety_store", "department_store", "mall", "shop", "pharmacy", "chemist",
            "florist", "hardware", "alcohol", "beverages", "furniture", "gift", "books" -> BlipCategory.STORE
            "clothes", "clothing_store", "shoes", "boutique" -> BlipCategory.CLOTHING
            "hairdresser", "beauty" -> BlipCategory.BARBER
            "electronics", "mobile_phone", "computer" -> BlipCategory.ELECTRONICS
            "school", "college", "university", "library" -> BlipCategory.SCHOOL
            "place_of_worship", "church" -> BlipCategory.CHURCH
            "cinema", "theatre" -> BlipCategory.CINEMA
            "fitness_centre", "sports_centre", "stadium", "pitch", "golf_course", "swimming_pool" -> BlipCategory.GYM
            "lodging", "hotel", "motel", "hostel", "guest_house" -> BlipCategory.SAFEHOUSE
            "airport", "aerodrome", "helipad" -> BlipCategory.AIRPORT
            "weapons", "hunting", "outdoor", "sports", "bicycle" -> BlipCategory.ARMORY
            "park", "museum", "attraction", "monument", "viewpoint", "artwork", "theme_park", "zoo" -> BlipCategory.LANDMARK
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
                drawGta6SpeechPinBlip(canvas, cx, cy, category)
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
     * Exact Game Maps IRL / GTA 6 Leonida speech-pin badge style:
     * Compact rounded-square badge with a subtle bottom triangular pointer nub, crisp dark outline,
     * pastel/vibrant category fill, and bold flat dark glyph.
     */
    private fun drawGta6SpeechPinBlip(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val outlineColor = Color.parseColor("#1D222D")
        val glyphColor = if (category == BlipCategory.HOSPITAL) {
            Color.parseColor("#E53935")
        } else {
            Color.parseColor("#12151C")
        }

        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 3.6f
            strokeJoin = Paint.Join.ROUND
        }

        // Special circular pink pin for Movie Theater / Cinema (exact match to Destination Theater!)
        if (category == BlipCategory.CINEMA) {
            val pinCy = cy - 4f
            val pointer = Path().apply {
                moveTo(cx - 8f, pinCy + 20f)
                lineTo(cx, pinCy + 32f)
                lineTo(cx + 8f, pinCy + 20f)
                close()
            }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F279A6") }
            canvas.drawPath(pointer, fill)
            canvas.drawPath(pointer, outlinePaint)
            canvas.drawCircle(cx, pinCy, 25f, fill)
            canvas.drawCircle(cx, pinCy, 25f, outlinePaint)
            drawGlyph(canvas, cx, pinCy, category, glyphColor, isWarzone = false)
            return
        }

        // Special Emerald Green Hexagon for Jewelry / Pawn (signature GTA 6 Leonida icon)
        if (category == BlipCategory.JEWELRY) {
            val hex = regularPolygon(cx, cy - 2f, 28f, 6, -90.0)
            canvas.drawPath(hex, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4FC86E") })
            canvas.drawPath(hex, outlinePaint)
            drawGlyph(canvas, cx, cy - 2f, category, glyphColor, isWarzone = false)
            return
        }

        // Exact Game Maps IRL category fill palette
        val badgeColor = when (category) {
            // Cool Ice-Blue-White (Dining, Fast Food, Coffee, Ice Cream, Grocery, Gas, EV, Bars, Transit)
            BlipCategory.FOOD, BlipCategory.FAST_FOOD, BlipCategory.CAFE, BlipCategory.ICE_CREAM,
            BlipCategory.GROCERY, BlipCategory.FUEL, BlipCategory.EV_CHARGER,
            BlipCategory.NIGHTLIFE, BlipCategory.TRANSIT, BlipCategory.PARKING, BlipCategory.AIRPORT ->
                Color.parseColor("#DCE6F5")

            // Mint-Teal (Hotels, Motels, Inns / Safehouses — exact Hampton Inn / Motel 6 color!)
            BlipCategory.SAFEHOUSE ->
                Color.parseColor("#4DD4B4")

            // Emerald Green (Banks / ATMs)
            BlipCategory.BANK ->
                Color.parseColor("#4FC86E")

            // Crisp White (Hospitals & Landmarks)
            BlipCategory.HOSPITAL, BlipCategory.LANDMARK ->
                Color.WHITE

            // Sky Blue (Police / Fire)
            BlipCategory.POLICE ->
                Color.parseColor("#5BB0EE")

            // Soft Periwinkle (Gym / Sports)
            BlipCategory.GYM ->
                Color.parseColor("#DDE2FA")

            // Blush Peach (Stores, Auto Repair, Car Dealers, Electronics, Schools, Churches, Salons, Clothing, Armory, Default)
            else ->
                Color.parseColor("#F6DDD5")
        }

        val boxTop = cy - 30f
        val boxBottom = cy + 20f
        val boxLeft = cx - 25f
        val boxRight = cx + 25f
        val glyphCenterY = (boxTop + boxBottom) / 2f

        // Unified speech-pin path (rounded square + small centered bottom pointer tip)
        val badgePath = Path().apply {
            val r = 9f
            moveTo(boxLeft + r, boxTop)
            lineTo(boxRight - r, boxTop)
            quadTo(boxRight, boxTop, boxRight, boxTop + r)
            lineTo(boxRight, boxBottom - r)
            quadTo(boxRight, boxBottom, boxRight - r, boxBottom)
            lineTo(cx + 6.5f, boxBottom)
            lineTo(cx, boxBottom + 8.5f)
            lineTo(cx - 6.5f, boxBottom)
            lineTo(boxLeft + r, boxBottom)
            quadTo(boxLeft, boxBottom, boxLeft, boxBottom - r)
            lineTo(boxLeft, boxTop + r)
            quadTo(boxLeft, boxTop, boxLeft + r, boxTop)
            close()
        }

        // Subtle drop shadow for crisp lift off the map
        canvas.drawPath(
            Path(badgePath).apply { offset(0f, 2f) },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 0, 0, 0) }
        )
        canvas.drawPath(badgePath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor })
        canvas.drawPath(badgePath, outlinePaint)

        drawGlyph(canvas, cx, glyphCenterY, category, glyphColor, isWarzone = false)
    }

    private fun drawWarzoneTacticalBlip(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val glyphColor = when (category) {
            BlipCategory.GROCERY, BlipCategory.STORE, BlipCategory.BANK, BlipCategory.JEWELRY -> Color.parseColor("#69F0AE")
            BlipCategory.HOSPITAL -> Color.parseColor("#FF5252")
            BlipCategory.POLICE, BlipCategory.ARMORY -> Color.parseColor("#F5A623")
            BlipCategory.AIRPORT, BlipCategory.TRANSIT, BlipCategory.PARKING -> Color.parseColor("#00E5FF")
            BlipCategory.FUEL, BlipCategory.EV_CHARGER, BlipCategory.GARAGE, BlipCategory.CAR_DEALER -> Color.parseColor("#FFD54F")
            else -> Color.parseColor("#E6F2E5")
        }

        val plate = Path().apply {
            val r = 28f
            val cut = 9f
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
            strokeWidth = 3.8f
        })
        drawGlyph(canvas, cx, cy, category, glyphColor, isWarzone = true)
    }

    private fun drawGta5ClassicBlip(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val glyphColor = when (category) {
            BlipCategory.HOSPITAL -> Color.parseColor("#FF4B4B")
            BlipCategory.BANK, BlipCategory.JEWELRY, BlipCategory.SAFEHOUSE -> Color.parseColor("#4ADE80")
            BlipCategory.POLICE -> Color.parseColor("#60A5FA")
            BlipCategory.GARAGE, BlipCategory.FUEL, BlipCategory.EV_CHARGER, BlipCategory.CAR_DEALER -> Color.parseColor("#FACC15")
            BlipCategory.NIGHTLIFE, BlipCategory.CINEMA -> Color.parseColor("#E879F9")
            BlipCategory.FOOD, BlipCategory.FAST_FOOD, BlipCategory.CAFE, BlipCategory.ICE_CREAM -> Color.parseColor("#FB923C")
            BlipCategory.ARMORY -> Color.parseColor("#F87171")
            else -> Color.WHITE
        }

        canvas.drawCircle(cx, cy, 30f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
        canvas.drawCircle(cx, cy, 26.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(245, 20, 22, 27) })
        canvas.drawCircle(cx, cy, 26.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
        })
        drawGlyph(canvas, cx, cy, category, glyphColor, isWarzone = false)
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
            strokeWidth = 3.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val cutout = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.parseColor("#DCE6F5")
            style = Paint.Style.FILL
        }

        when (category) {
            BlipCategory.FUEL -> {
                canvas.drawRoundRect(RectF(cx - 11f, cy - 13f, cx + 4f, cy + 13f), 3f, 3f, fill)
                canvas.drawRect(cx - 8f, cy - 10f, cx + 1f, cy - 2f, cutout)
                val hose = Path().apply {
                    moveTo(cx + 4f, cy - 6f)
                    lineTo(cx + 10f, cy - 6f)
                    lineTo(cx + 10f, cy + 7f)
                    lineTo(cx + 13f, cy + 7f)
                    lineTo(cx + 13f, cy - 10f)
                }
                canvas.drawPath(hose, stroke)
            }

            BlipCategory.EV_CHARGER -> {
                val bolt = Path().apply {
                    moveTo(cx + 2f, cy - 14f)
                    lineTo(cx - 9f, cy + 1f)
                    lineTo(cx - 1f, cy + 1f)
                    lineTo(cx - 4f, cy + 14f)
                    lineTo(cx + 10f, cy - 2f)
                    lineTo(cx + 2f, cy - 2f)
                    close()
                }
                canvas.drawPath(bolt, fill)
            }

            BlipCategory.GARAGE -> {
                // Crossed Wrench & Screwdriver (exact match to Lowry Tire / All Tune & Lube!)
                stroke.strokeWidth = 3.8f
                canvas.drawLine(cx - 11f, cy + 11f, cx + 11f, cy - 11f, stroke)
                canvas.drawLine(cx - 11f, cy - 11f, cx + 11f, cy + 11f, stroke)
                canvas.drawCircle(cx - 11f, cy - 11f, 4.2f, fill)
                canvas.drawCircle(cx + 11f, cy + 11f, 4.2f, fill)
                canvas.drawCircle(cx + 11f, cy - 11f, 3.8f, fill)
            }

            BlipCategory.CAR_DEALER -> {
                // Front-facing Car (exact match to Stronsnider Chevrolet!)
                val roof = Path().apply {
                    moveTo(cx - 11f, cy - 2f)
                    lineTo(cx - 8f, cy - 10f)
                    lineTo(cx + 8f, cy - 10f)
                    lineTo(cx + 11f, cy - 2f)
                    close()
                }
                canvas.drawPath(roof, fill)
                canvas.drawRoundRect(RectF(cx - 15f, cy - 3f, cx + 15f, cy + 7f), 3.5f, 3.5f, fill)
                canvas.drawRect(cx - 12f, cy + 7f, cx - 6f, cy + 12f, fill)
                canvas.drawRect(cx + 6f, cy + 7f, cx + 12f, cy + 12f, fill)
                val hl = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.parseColor("#F6DDD5") }
                canvas.drawCircle(cx - 9f, cy + 2f, 2.3f, hl)
                canvas.drawCircle(cx + 9f, cy + 2f, 2.3f, hl)
            }

            BlipCategory.BANK -> {
                drawCenteredLetter(canvas, cx, cy, "$", color, 30f)
            }

            BlipCategory.JEWELRY -> {
                val diamond = Path().apply {
                    moveTo(cx - 9f, cy - 11f)
                    lineTo(cx + 9f, cy - 11f)
                    lineTo(cx + 15f, cy - 2f)
                    lineTo(cx, cy + 14f)
                    lineTo(cx - 15f, cy - 2f)
                    close()
                }
                canvas.drawPath(diamond, fill)
                canvas.drawLine(cx - 12f, cy - 2f, cx + 12f, cy - 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.parseColor("#4FC86E")
                    strokeWidth = 2.2f
                })
            }

            BlipCategory.HOSPITAL -> {
                canvas.drawRoundRect(RectF(cx - 4.5f, cy - 13f, cx + 4.5f, cy + 13f), 2f, 2f, fill)
                canvas.drawRoundRect(RectF(cx - 13f, cy - 4.5f, cx + 13f, cy + 4.5f), 2f, 2f, fill)
            }

            BlipCategory.POLICE -> {
                val shield = Path().apply {
                    moveTo(cx, cy - 14f)
                    lineTo(cx + 11f, cy - 9f)
                    lineTo(cx + 10f, cy + 3f)
                    lineTo(cx, cy + 14f)
                    lineTo(cx - 10f, cy + 3f)
                    lineTo(cx - 11f, cy - 9f)
                    close()
                }
                canvas.drawPath(shield, fill)
                canvas.drawCircle(cx, cy - 1f, 3.6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.WHITE })
            }

            BlipCategory.FOOD -> {
                // Fork + Plate + Knife (exact match to Denny's, Kanpai, Dragon Express, Kacha Thai, Liason!)
                stroke.strokeWidth = 2.8f
                canvas.drawCircle(cx, cy + 1f, 7.2f, stroke)
                canvas.drawCircle(cx, cy + 1f, 3.5f, fill)
                // Fork left
                canvas.drawLine(cx - 13f, cy - 12f, cx - 13f, cy + 12f, stroke)
                canvas.drawLine(cx - 15.5f, cy - 12f, cx - 15.5f, cy - 4f, stroke)
                canvas.drawLine(cx - 10.5f, cy - 12f, cx - 10.5f, cy - 4f, stroke)
                // Knife right
                canvas.drawLine(cx + 13f, cy - 12f, cx + 13f, cy + 12f, stroke)
                canvas.drawRect(cx + 12f, cy - 12f, cx + 15.5f, cy - 1f, fill)
            }

            BlipCategory.FAST_FOOD -> {
                // Burger (exact match to Burger King, Subway, Taco Bell, Phat Phillies!)
                canvas.drawArc(RectF(cx - 13f, cy - 13f, cx + 13f, cy + 2f), 180f, 180f, true, fill)
                canvas.drawRoundRect(RectF(cx - 14f, cy - 1.5f, cx + 14f, cy + 3.5f), 2f, 2f, fill)
                canvas.drawRoundRect(RectF(cx - 12f, cy + 5.5f, cx + 12f, cy + 11.5f), 3f, 3f, fill)
            }

            BlipCategory.CAFE -> {
                // To-Go Coffee Cup (exact match to Starbucks!)
                canvas.drawRoundRect(RectF(cx - 11f, cy - 12f, cx + 11f, cy - 7.5f), 2f, 2f, fill)
                canvas.drawRect(cx - 8f, cy - 15f, cx + 8f, cy - 12f, fill)
                val cup = Path().apply {
                    moveTo(cx - 9.5f, cy - 6.5f)
                    lineTo(cx + 9.5f, cy - 6.5f)
                    lineTo(cx + 7f, cy + 13f)
                    lineTo(cx - 7f, cy + 13f)
                    close()
                }
                canvas.drawPath(cup, fill)
                canvas.drawRect(cx - 8f, cy - 1f, cx + 8f, cy + 4.5f, cutout)
            }

            BlipCategory.ICE_CREAM -> {
                // Soft-Serve Ice Cream Cone (exact match to DQ Grill & Chill!)
                canvas.drawCircle(cx, cy - 7f, 6.5f, fill)
                canvas.drawCircle(cx - 4.5f, cy - 3.5f, 4.5f, fill)
                canvas.drawCircle(cx + 4.5f, cy - 3.5f, 4.5f, fill)
                val cone = Path().apply {
                    moveTo(cx - 6.5f, cy + 1f)
                    lineTo(cx + 6.5f, cy + 1f)
                    lineTo(cx, cy + 15f)
                    close()
                }
                canvas.drawPath(cone, fill)
            }

            BlipCategory.NIGHTLIFE -> {
                val glass = Path().apply {
                    moveTo(cx - 12f, cy - 11f)
                    lineTo(cx + 12f, cy - 11f)
                    lineTo(cx, cy + 2f)
                    close()
                }
                canvas.drawPath(glass, fill)
                canvas.drawLine(cx, cy + 1f, cx, cy + 12f, stroke)
                canvas.drawLine(cx - 7f, cy + 12f, cx + 7f, cy + 12f, stroke)
            }

            BlipCategory.GROCERY -> {
                // Shopping Cart (exact match to Food Lion & Warzone Buy Station!)
                val cart = Path().apply {
                    moveTo(cx - 14f, cy - 10f)
                    lineTo(cx - 9f, cy - 10f)
                    lineTo(cx - 5f, cy + 4f)
                    lineTo(cx + 11f, cy + 4f)
                    lineTo(cx + 14f, cy - 6f)
                    lineTo(cx - 7f, cy - 6f)
                }
                canvas.drawPath(cart, stroke)
                canvas.drawCircle(cx - 3.5f, cy + 10.5f, 3.2f, fill)
                canvas.drawCircle(cx + 8.5f, cy + 10.5f, 3.2f, fill)
            }

            BlipCategory.STORE -> {
                if (isWarzone) {
                    val cart = Path().apply {
                        moveTo(cx - 14f, cy - 10f)
                        lineTo(cx - 9f, cy - 10f)
                        lineTo(cx - 5f, cy + 4f)
                        lineTo(cx + 11f, cy + 4f)
                        lineTo(cx + 14f, cy - 6f)
                        lineTo(cx - 7f, cy - 6f)
                    }
                    canvas.drawPath(cart, stroke)
                    canvas.drawCircle(cx - 3.5f, cy + 10.5f, 3.2f, fill)
                    canvas.drawCircle(cx + 8.5f, cy + 10.5f, 3.2f, fill)
                } else {
                    // Shopping Bag (exact match to Family Dollar, Big Lots, Rite Aid, Dollar Tree, Bland's Florist!)
                    canvas.drawRoundRect(RectF(cx - 12f, cy - 5f, cx + 12f, cy + 13f), 3f, 3f, fill)
                    canvas.drawArc(RectF(cx - 6.5f, cy - 14f, cx + 6.5f, cy - 1f), 180f, 180f, false, stroke)
                }
            }

            BlipCategory.CLOTHING -> {
                val shirt = Path().apply {
                    moveTo(cx - 5f, cy - 12f)
                    lineTo(cx + 5f, cy - 12f)
                    lineTo(cx + 14f, cy - 5f)
                    lineTo(cx + 11f, cy + 2f)
                    lineTo(cx + 7.5f, cy - 1f)
                    lineTo(cx + 7.5f, cy + 12f)
                    lineTo(cx - 7.5f, cy + 12f)
                    lineTo(cx - 7.5f, cy - 1f)
                    lineTo(cx - 11f, cy + 2f)
                    lineTo(cx - 14f, cy - 5f)
                    close()
                }
                canvas.drawPath(shirt, fill)
            }

            BlipCategory.BARBER -> {
                stroke.strokeWidth = 3.2f
                canvas.drawLine(cx - 8f, cy + 8f, cx + 11f, cy - 11f, stroke)
                canvas.drawLine(cx + 8f, cy + 8f, cx - 11f, cy - 11f, stroke)
                canvas.drawCircle(cx - 9f, cy + 10f, 4.5f, stroke)
                canvas.drawCircle(cx + 9f, cy + 10f, 4.5f, stroke)
            }

            BlipCategory.ELECTRONICS -> {
                // Smartphone (exact match to Boost Mobile!)
                canvas.drawRoundRect(RectF(cx - 8.5f, cy - 14f, cx + 8.5f, cy + 14f), 3f, 3f, fill)
                canvas.drawRect(cx - 6f, cy - 10f, cx + 6f, cy + 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.parseColor("#F6DDD5")
                })
                canvas.drawCircle(cx, cy + 11f, 1.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.parseColor("#F6DDD5")
                })
            }

            BlipCategory.SCHOOL -> {
                // Graduation Cap (exact match to Blandford Elementary School!)
                val cap = Path().apply {
                    moveTo(cx, cy - 11f)
                    lineTo(cx + 15f, cy - 3f)
                    lineTo(cx, cy + 4f)
                    lineTo(cx - 15f, cy - 3f)
                    close()
                }
                canvas.drawPath(cap, fill)
                canvas.drawRoundRect(RectF(cx - 8f, cy + 1f, cx + 8f, cy + 10f), 2.5f, 2.5f, fill)
                canvas.drawLine(cx + 13f, cy - 2f, cx + 13f, cy + 8f, stroke)
            }

            BlipCategory.CHURCH -> {
                // Bold Cross (exact match to Bethany Baptist Church!)
                canvas.drawRect(cx - 3f, cy - 13f, cx + 3f, cy + 13f, fill)
                canvas.drawRect(cx - 10f, cy - 7f, cx + 10f, cy - 1.5f, fill)
            }

            BlipCategory.CINEMA -> {
                // Movie Clapperboard (exact match to Destination Theater!)
                canvas.drawRoundRect(RectF(cx - 12f, cy - 5f, cx + 12f, cy + 11f), 2.5f, 2.5f, fill)
                canvas.drawRoundRect(RectF(cx - 12f, cy - 12f, cx + 12f, cy - 6f), 2f, 2f, fill)
                val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.parseColor("#F279A6")
                    strokeWidth = 2.6f
                }
                canvas.drawLine(cx - 5f, cy - 12f, cx - 2f, cy - 6f, stripe)
                canvas.drawLine(cx + 3f, cy - 12f, cx + 6f, cy - 6f, stripe)
            }

            BlipCategory.GYM -> {
                stroke.strokeWidth = 3.8f
                canvas.drawLine(cx - 12f, cy, cx + 12f, cy, stroke)
                canvas.drawRoundRect(RectF(cx - 15f, cy - 8f, cx - 8f, cy + 8f), 2.5f, 2.5f, fill)
                canvas.drawRoundRect(RectF(cx + 8f, cy - 8f, cx + 15f, cy + 8f), 2.5f, 2.5f, fill)
            }

            BlipCategory.SAFEHOUSE -> {
                // Hotel Bed (exact match to Hampton Inn, Rodeway Inn, Motel 6, Travel Inn!)
                stroke.strokeWidth = 3.2f
                canvas.drawLine(cx - 14f, cy - 8f, cx - 14f, cy + 10f, stroke) // Headboard
                canvas.drawLine(cx - 14f, cy + 5f, cx + 14f, cy + 5f, stroke)  // Bed frame
                canvas.drawLine(cx + 14f, cy + 1f, cx + 14f, cy + 10f, stroke) // Footboard
                canvas.drawCircle(cx - 8f, cy - 1f, 3.2f, fill)                 // Pillow
                canvas.drawRoundRect(RectF(cx - 3f, cy - 4f, cx + 13f, cy + 4f), 3f, 3f, fill) // Blanket
            }

            BlipCategory.AIRPORT -> {
                val jet = Path().apply {
                    moveTo(cx, cy - 14f)
                    lineTo(cx + 3.5f, cy - 4f)
                    lineTo(cx + 14f, cy + 2f)
                    lineTo(cx + 14f, cy + 5f)
                    lineTo(cx + 3.5f, cy + 3.5f)
                    lineTo(cx + 3.5f, cy + 10f)
                    lineTo(cx + 7.5f, cy + 13f)
                    lineTo(cx + 7.5f, cy + 15f)
                    lineTo(cx, cy + 13f)
                    lineTo(cx - 7.5f, cy + 15f)
                    lineTo(cx - 7.5f, cy + 13f)
                    lineTo(cx - 3.5f, cy + 10f)
                    lineTo(cx - 3.5f, cy + 3.5f)
                    lineTo(cx - 14f, cy + 5f)
                    lineTo(cx - 14f, cy + 2f)
                    lineTo(cx - 3.5f, cy - 4f)
                    close()
                }
                canvas.drawPath(jet, fill)
            }

            BlipCategory.ARMORY -> {
                if (isWarzone) {
                    canvas.drawCircle(cx, cy, 9.5f, stroke)
                    canvas.drawLine(cx, cy - 14f, cx, cy - 5f, stroke)
                    canvas.drawLine(cx, cy + 5f, cx, cy + 14f, stroke)
                    canvas.drawLine(cx - 14f, cy, cx - 5f, cy, stroke)
                    canvas.drawLine(cx + 5f, cy, cx + 14f, cy, stroke)
                    canvas.drawCircle(cx, cy, 2.5f, fill)
                } else {
                    val gun = Path().apply {
                        moveTo(cx - 13f, cy - 8f)
                        lineTo(cx + 13f, cy - 8f)
                        lineTo(cx + 13f, cy - 1.5f)
                        lineTo(cx - 1.5f, cy - 1.5f)
                        lineTo(cx - 5f, cy + 12f)
                        lineTo(cx - 12f, cy + 12f)
                        lineTo(cx - 9.5f, cy - 1.5f)
                        lineTo(cx - 13f, cy - 1.5f)
                        close()
                    }
                    canvas.drawPath(gun, fill)
                }
            }

            BlipCategory.TRANSIT -> {
                canvas.drawRoundRect(RectF(cx - 11f, cy - 12f, cx + 11f, cy + 9f), 3.5f, 3.5f, fill)
                canvas.drawRect(cx - 7.5f, cy - 8f, cx + 7.5f, cy - 1f, cutout)
                canvas.drawCircle(cx - 5.5f, cy + 4f, 2f, cutout)
                canvas.drawCircle(cx + 5.5f, cy + 4f, 2f, cutout)
                canvas.drawRect(cx - 9f, cy + 9f, cx - 5f, cy + 13f, fill)
                canvas.drawRect(cx + 5f, cy + 9f, cx + 9f, cy + 13f, fill)
            }

            BlipCategory.LANDMARK -> {
                val star = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 13f else 5.5f
                    val angle = Math.toRadians((i * 36 - 90).toDouble())
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                canvas.drawPath(star, fill)
            }

            BlipCategory.PARKING -> {
                drawCenteredLetter(canvas, cx, cy, "P", color, 26f)
            }

            BlipCategory.DEFAULT -> {
                // Crisp Map Pin inside badge (exact match to Tobacco Zone, Fort Lee, Salons!)
                val pin = Path().apply {
                    moveTo(cx, cy + 13f)
                    cubicTo(cx - 11f, cy + 2f, cx - 11f, cy - 11f, cx, cy - 12f)
                    cubicTo(cx + 11f, cy - 11f, cx + 11f, cy + 2f, cx, cy + 13f)
                    close()
                }
                canvas.drawPath(pin, fill)
                canvas.drawCircle(cx, cy - 3f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.parseColor("#F6DDD5")
                })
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
