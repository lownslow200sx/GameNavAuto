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
 * Generates large, high-DPI (128x128) authentic video-game map POI blips for real-world
 * OpenStreetMap businesses and locations:
 * - GTA 6 Leonida (Day & Night): Authentic GTA 6 Map Icons (clean pastel squircles with bold
 *   black outlines + crisp white/colored unbadged outlined silhouettes matching official GTA 6
 *   Safehouse, Gym, Grocery, Ammu-Nation, Clothing, Electronics, Pay 'n' Spray, Car/Bike Mod Shop,
 *   Specialty Mod Shop star, Gas Station, EV Charger, Barber, ATM, Golf, Pool 8-Ball, Fishing, CCTV,
 *   and Discovery Diamond).
 * - Warzone Tactical Ops: Dark angled HUD plates with green Buy Stations, gold loadouts, cyan exfils.
 * - GTA V Los Santos Classic: Iconic dark circular black-outlined minimap blips.
 */
object GamePoiIcons {

    enum class BlipCategory(val imageId: String) {
        FUEL("poi_blip_fuel"),
        EV_CHARGER("poi_blip_ev"),
        GARAGE("poi_blip_garage"),
        PAY_N_SPRAY("poi_blip_pay_n_spray"),
        BIKE_SHOP("poi_blip_bike_shop"),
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
        GOLF("poi_blip_golf"),
        FISHING("poi_blip_fishing"),
        SAFEHOUSE("poi_blip_safehouse"),
        AIRPORT("poi_blip_airport"),
        ARMORY("poi_blip_armory"),
        LANDMARK("poi_blip_landmark"),
        TRANSIT("poi_blip_transit"),
        PARKING("poi_blip_parking"),
        DEFAULT("poi_blip_default")
    }

    // Exact pixel-sampled GTA 6 icon colors from GTABase's GTA 6 Map Icons guide
    private const val GTA6_OUTLINE = "#18141B"
    private const val GTA6_GLYPH = "#1A161E"
    private const val GTA6_MINT = "#60F5E0"
    private const val GTA6_BLUSH = "#F8D8D8"
    private const val GTA6_PERIWINKLE = "#B4C0F8"
    private const val GTA6_LAVENDER_WHITE = "#E5E9FA"
    private const val GTA6_ICE_BLUE = "#DDE4F5"
    private const val GTA6_SKY_CYAN = "#80E0F8"
    private const val GTA6_GOLD_PEACH = "#F8D878"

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
            // Mod Shops, Pay 'n' Spray, Bike Shops, Specialty Auto
            Expression.stop("car_repair", BlipCategory.GARAGE.imageId),
            Expression.stop("car_parts", BlipCategory.GARAGE.imageId),
            Expression.stop("tyres", BlipCategory.GARAGE.imageId),
            Expression.stop("car_wash", BlipCategory.PAY_N_SPRAY.imageId),
            Expression.stop("bicycle", BlipCategory.BIKE_SHOP.imageId),
            Expression.stop("motorcycle", BlipCategory.BIKE_SHOP.imageId),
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
            // Police / Emergency / CCTV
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
            // Bars / Pool / Nightlife
            Expression.stop("bar", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("pub", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("nightclub", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("biergarten", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("casino", BlipCategory.NIGHTLIFE.imageId),
            // Grocery / Supermarkets
            Expression.stop("supermarket", BlipCategory.GROCERY.imageId),
            Expression.stop("grocery", BlipCategory.GROCERY.imageId),
            Expression.stop("greengrocer", BlipCategory.GROCERY.imageId),
            // General Stores / Retail / Pharmacy / Florist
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
            // Clothing, Salon/Barber, Electronics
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
            // Gym, Golf, Fishing / Parks / Waterfront
            Expression.stop("fitness_centre", BlipCategory.GYM.imageId),
            Expression.stop("sports_centre", BlipCategory.GYM.imageId),
            Expression.stop("stadium", BlipCategory.GYM.imageId),
            Expression.stop("pitch", BlipCategory.GYM.imageId),
            Expression.stop("swimming_pool", BlipCategory.GYM.imageId),
            Expression.stop("golf_course", BlipCategory.GOLF.imageId),
            Expression.stop("park", BlipCategory.FISHING.imageId),
            Expression.stop("marina", BlipCategory.FISHING.imageId),
            Expression.stop("dock", BlipCategory.FISHING.imageId),
            Expression.stop("camp_site", BlipCategory.FISHING.imageId),
            Expression.stop("garden", BlipCategory.FISHING.imageId),
            // Safehouse / Hotels / Motels
            Expression.stop("lodging", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("hotel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("motel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("hostel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("guest_house", BlipCategory.SAFEHOUSE.imageId),
            // Airport
            Expression.stop("airport", BlipCategory.AIRPORT.imageId),
            Expression.stop("aerodrome", BlipCategory.AIRPORT.imageId),
            Expression.stop("helipad", BlipCategory.AIRPORT.imageId),
            // Ammu-Nation / Armory
            Expression.stop("weapons", BlipCategory.ARMORY.imageId),
            Expression.stop("hunting", BlipCategory.ARMORY.imageId),
            Expression.stop("outdoor", BlipCategory.ARMORY.imageId),
            Expression.stop("sports", BlipCategory.ARMORY.imageId),
            // Landmarks / Discovery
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
            "car_repair", "car_parts", "tyres" -> BlipCategory.GARAGE
            "car_wash" -> BlipCategory.PAY_N_SPRAY
            "bicycle", "motorcycle" -> BlipCategory.BIKE_SHOP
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
            "fitness_centre", "sports_centre", "stadium", "pitch", "swimming_pool" -> BlipCategory.GYM
            "golf_course" -> BlipCategory.GOLF
            "park", "marina", "dock", "camp_site", "garden" -> BlipCategory.FISHING
            "lodging", "hotel", "motel", "hostel", "guest_house" -> BlipCategory.SAFEHOUSE
            "airport", "aerodrome", "helipad" -> BlipCategory.AIRPORT
            "weapons", "hunting", "outdoor", "sports" -> BlipCategory.ARMORY
            "museum", "attraction", "monument", "viewpoint", "artwork", "theme_park", "zoo" -> BlipCategory.LANDMARK
            "bus", "bus_stop", "rail", "station", "railway", "ferry_terminal" -> BlipCategory.TRANSIT
            "parking" -> BlipCategory.PARKING
            else -> BlipCategory.DEFAULT
        }
    }

    private fun renderBlipBitmap(category: BlipCategory, theme: MapTheme): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            density = 320
        }
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        return when {
            GameMapThemes.isGta6Theme(theme) -> {
                drawGta6OfficialIcon(canvas, cx, cy, category)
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
     * Renders authentic GTA 6 in-game Map Icons at bold 128x128 resolution:
     * - Unbadged thick-outlined crisp white/colored icons for EV Charger, Barber, ATM/Bank,
     *   Golf, Pool 8-Ball, Fishing, CCTV/Police, Specialty Mod Shop Star, and Discovery Diamond.
     * - Clean rounded-square squircle badges with thick black outlines for Safehouse, Gym, Grocery,
     *   Ammu-Nation, Clothing, Electronics, Pay 'n' Spray, Car Mod Shop, Bike Mod Shop, Gas Station,
     *   Food/Dining, Medical, Transit, and Retail.
     */
    private fun drawGta6OfficialIcon(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val outlineColor = Color.parseColor(GTA6_OUTLINE)
        val glyphColor = if (category == BlipCategory.HOSPITAL) {
            Color.parseColor("#E53935")
        } else {
            Color.parseColor(GTA6_GLYPH)
        }

        // Unbadged / Special-Shape Authentic GTA 6 Map Icons
        when (category) {
            BlipCategory.CAR_DEALER -> {
                drawGta6SpecialtyModStar(canvas, cx, cy, outlineColor, glyphColor)
                return
            }
            BlipCategory.LANDMARK -> {
                drawGta6DiscoveryDiamond(canvas, cx, cy, outlineColor)
                return
            }
            BlipCategory.EV_CHARGER -> {
                drawGta6UnbadgedEvCharger(canvas, cx, cy, outlineColor, glyphColor)
                return
            }
            BlipCategory.BARBER -> {
                drawGta6UnbadgedBarberScissors(canvas, cx, cy, outlineColor, glyphColor)
                return
            }
            BlipCategory.BANK -> {
                drawGta6UnbadgedAtm(canvas, cx, cy, outlineColor, glyphColor)
                return
            }
            BlipCategory.GOLF -> {
                drawGta6UnbadgedGolf(canvas, cx, cy, outlineColor, glyphColor)
                return
            }
            BlipCategory.NIGHTLIFE -> {
                drawGta6UnbadgedPool8Ball(canvas, cx, cy, outlineColor, glyphColor)
                return
            }
            BlipCategory.FISHING -> {
                drawGta6UnbadgedFish(canvas, cx, cy, outlineColor, glyphColor)
                return
            }
            BlipCategory.POLICE -> {
                drawGta6UnbadgedCctv(canvas, cx, cy, outlineColor, glyphColor)
                return
            }
            else -> Unit
        }

        // Squircle Badge Fill Color (exact GTA 6 Map Icon palette)
        val badgeColor = when (category) {
            BlipCategory.SAFEHOUSE -> Color.parseColor(GTA6_MINT)
            BlipCategory.GYM -> Color.parseColor(GTA6_PERIWINKLE)
            BlipCategory.GROCERY -> Color.parseColor(GTA6_LAVENDER_WHITE)
            BlipCategory.FUEL, BlipCategory.FOOD, BlipCategory.FAST_FOOD, BlipCategory.CAFE,
            BlipCategory.ICE_CREAM, BlipCategory.TRANSIT, BlipCategory.PARKING, BlipCategory.AIRPORT ->
                Color.parseColor(GTA6_ICE_BLUE)
            BlipCategory.HOSPITAL -> Color.WHITE
            BlipCategory.JEWELRY -> Color.parseColor("#5CE094")
            BlipCategory.CINEMA -> Color.parseColor("#F5B8D0")
            else -> Color.parseColor(GTA6_BLUSH) // Ammu-Nation, Clothing, Electronics, Pay 'n' Spray, Mod Shops, Store, School, Church, Default
        }

        // Clean GTA 6 Squircle Badge (100x100 inside 128x128 canvas — big, chunky, readable!)
        val rect = RectF(cx - 50f, cy - 50f, cx + 50f, cy + 50f)
        val cornerRadius = 24f

        // Subtle lift shadow
        canvas.drawRoundRect(
            RectF(rect.left, rect.top + 4f, rect.right, rect.bottom + 4f),
            cornerRadius,
            cornerRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 0, 0, 0) }
        )

        // Pastel Fill
        canvas.drawRoundRect(
            rect,
            cornerRadius,
            cornerRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = badgeColor
                style = Paint.Style.FILL
            }
        )

        // Crisp Thick Black Outline
        canvas.drawRoundRect(
            rect,
            cornerRadius,
            cornerRadius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = outlineColor
                style = Paint.Style.STROKE
                strokeWidth = 6.2f
                strokeJoin = Paint.Join.ROUND
            }
        )

        drawGlyph(canvas, cx, cy, category, glyphColor, badgeColor, isWarzone = false)
    }

    // =========================================================================
    // Authentic GTA 6 Unbadged & Special-Shape Map Icons (128x128)
    // =========================================================================

    /** GTA 6 Specialty Mod Shop: Sky-cyan 5-point rounded star + bold black outline + upright wrench */
    private fun drawGta6SpecialtyModStar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outlineColor: Int,
        glyphColor: Int
    ) {
        val star = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) 56f else 28f
            val angle = Math.toRadians((i * 36 - 90).toDouble())
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + 3f + (r * sin(angle)).toFloat()
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()

        canvas.drawPath(
            Path(star).apply { offset(0f, 3f) },
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 0, 0, 0) }
        )
        canvas.drawPath(star, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(GTA6_SKY_CYAN) })
        canvas.drawPath(star, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 6.4f
            strokeJoin = Paint.Join.ROUND
        })

        // Upright solid black wrench inside the star
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor }
        val cutout = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(GTA6_SKY_CYAN) }
        canvas.drawRoundRect(RectF(cx - 7.5f, cy - 4f, cx + 7.5f, cy + 31f), 5f, 5f, fill)
        canvas.drawCircle(cx, cy - 11f, 15.5f, fill)
        canvas.drawRect(cx - 6.5f, cy - 28f, cx + 6.5f, cy - 9f, cutout)
        canvas.drawCircle(cx, cy - 9f, 6.5f, cutout)
    }

    /** GTA 6 "New" / Landmark Discovery Diamond: Pinkish glow aura + warm gold rotated diamond */
    private fun drawGta6DiscoveryDiamond(canvas: Canvas, cx: Float, cy: Float, outlineColor: Int) {
        // Soft pinkish-lavender outer aura rings
        canvas.drawCircle(cx, cy, 56f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 224, 148, 178)
        })
        canvas.drawCircle(cx, cy, 46f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 218, 134, 168)
        })

        val diamond = Path().apply {
            moveTo(cx, cy - 42f)
            lineTo(cx + 42f, cy)
            lineTo(cx, cy + 42f)
            lineTo(cx - 42f, cy)
            close()
        }
        canvas.drawPath(diamond, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(GTA6_GOLD_PEACH) })
        canvas.drawPath(diamond, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 7.5f
            strokeJoin = Paint.Join.ROUND
        })
    }

    /** GTA 6 Electric Charging Station: Crisp white vertical pillar + black bolt + curved cable & EV plug */
    private fun drawGta6UnbadgedEvCharger(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outlineColor: Int,
        glyphColor: Int
    ) {
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val thickOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 6.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Cable curving from pillar right side up to plug (draw black casing then white core)
        val cable = Path().apply {
            moveTo(cx + 10f, cy + 28f)
            lineTo(cx + 26f, cy + 28f)
            quadTo(cx + 38f, cy + 28f, cx + 38f, cy + 16f)
            lineTo(cx + 38f, cy - 6f)
        }
        canvas.drawPath(cable, Paint(thickOutline).apply { strokeWidth = 14f })
        canvas.drawPath(cable, Paint(thickOutline).apply {
            color = Color.WHITE
            strokeWidth = 5.5f
        })

        // Two-prong EV plug on top-right
        val plugRect = RectF(cx + 26f, cy - 34f, cx + 50f, cy - 6f)
        canvas.drawRoundRect(plugRect, 6f, 6f, whiteFill)
        canvas.drawRoundRect(plugRect, 6f, 6f, thickOutline)
        canvas.drawLine(cx + 32f, cy - 42f, cx + 32f, cy - 34f, thickOutline)
        canvas.drawLine(cx + 44f, cy - 42f, cx + 44f, cy - 34f, thickOutline)

        // Main white charging pillar
        val pillar = RectF(cx - 46f, cy - 42f, cx + 14f, cy + 44f)
        canvas.drawRoundRect(pillar, 11f, 11f, whiteFill)
        canvas.drawRoundRect(pillar, 11f, 11f, thickOutline)

        // Solid black lightning bolt inside pillar
        val bx = cx - 16f
        val bolt = Path().apply {
            moveTo(bx + 5f, cy - 26f)
            lineTo(bx - 16f, cy + 4f)
            lineTo(bx - 2f, cy + 4f)
            lineTo(bx - 7f, cy + 28f)
            lineTo(bx + 17f, cy - 4f)
            lineTo(bx + 3f, cy - 4f)
            close()
        }
        canvas.drawPath(bolt, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor })
    }

    /** GTA 6 Salon / Barber: Crisp white upward-pointing barber scissors with black outline */
    private fun drawGta6UnbadgedBarberScissors(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outlineColor: Int,
        glyphColor: Int
    ) {
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 6.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Left & right blades pointing up in an open V
        val leftBlade = Path().apply {
            moveTo(cx - 32f, cy - 46f)
            lineTo(cx + 22f, cy + 16f)
            lineTo(cx + 8f, cy + 24f)
            lineTo(cx - 38f, cy - 34f)
            close()
        }
        val rightBlade = Path().apply {
            moveTo(cx + 32f, cy - 46f)
            lineTo(cx - 22f, cy + 16f)
            lineTo(cx - 8f, cy + 24f)
            lineTo(cx + 38f, cy - 34f)
            close()
        }
        canvas.drawPath(leftBlade, whiteFill)
        canvas.drawPath(leftBlade, outline)
        canvas.drawPath(rightBlade, whiteFill)
        canvas.drawPath(rightBlade, outline)

        // Two circular white finger rings at bottom
        val ringR = 17f
        val leftRingX = cx - 22f
        val rightRingX = cx + 22f
        val ringY = cy + 30f
        canvas.drawCircle(leftRingX, ringY, ringR, whiteFill)
        canvas.drawCircle(leftRingX, ringY, ringR, outline)
        canvas.drawCircle(leftRingX, ringY, 6.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outlineColor })

        canvas.drawCircle(rightRingX, ringY, ringR, whiteFill)
        canvas.drawCircle(rightRingX, ringY, ringR, outline)
        canvas.drawCircle(rightRingX, ringY, 6.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = outlineColor })

        // Center pivot dot
        canvas.drawCircle(cx, cy - 4f, 5.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor })
    }

    /** GTA 6 ATM / Bank: Crisp white ATM card terminal + tapping hand silhouette with black outline */
    private fun drawGta6UnbadgedAtm(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outlineColor: Int,
        glyphColor: Int
    ) {
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 6.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Upright ATM card / terminal body on left
        val card = RectF(cx - 42f, cy - 44f, cx + 16f, cy + 22f)
        canvas.drawRoundRect(card, 10f, 10f, whiteFill)
        canvas.drawRoundRect(card, 10f, 10f, outline)

        // Magnetic stripe / slot lines inside card
        canvas.drawLine(cx - 24f, cy - 40f, cx - 24f, cy + 18f, outline)
        canvas.drawRect(cx - 10f, cy - 26f, cx + 4f, cy - 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor })

        // White hand with extended index finger tapping from lower-right
        val hand = Path().apply {
            moveTo(cx - 4f, cy - 10f)
            lineTo(cx + 8f, cy - 10f)
            lineTo(cx + 12f, cy + 8f)
            lineTo(cx + 36f, cy + 10f)
            quadTo(cx + 46f, cy + 14f, cx + 44f, cy + 32f)
            quadTo(cx + 42f, cy + 48f, cx + 22f, cy + 48f)
            lineTo(cx + 2f, cy + 48f)
            quadTo(cx - 12f, cy + 44f, cx - 16f, cy + 28f)
            lineTo(cx - 12f, cy + 14f)
            lineTo(cx - 4f, cy + 16f)
            close()
        }
        canvas.drawPath(hand, whiteFill)
        canvas.drawPath(hand, outline)
    }

    /** GTA 6 Golf: Crisp white putting green oval + black cup hole + flagpole + waving triangular flag */
    private fun drawGta6UnbadgedGolf(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outlineColor: Int,
        glyphColor: Int
    ) {
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 6.4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Putting green oval base
        val green = RectF(cx - 46f, cy + 12f, cx + 46f, cy + 48f)
        canvas.drawOval(green, whiteFill)
        canvas.drawOval(green, outline)

        // Small black hole cup on the right side of the green
        canvas.drawOval(
            RectF(cx + 10f, cy + 26f, cx + 26f, cy + 35f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor }
        )

        // Flagpole rising from green + white triangular flag waving right
        val flag = Path().apply {
            moveTo(cx - 12f, cy - 48f)
            lineTo(cx + 36f, cy - 26f)
            lineTo(cx - 12f, cy - 4f)
            close()
        }
        canvas.drawPath(flag, whiteFill)
        canvas.drawPath(flag, outline)
        canvas.drawLine(cx - 12f, cy - 48f, cx - 12f, cy + 30f, outline)
    }

    /** GTA 6 Pool (Bars / Nightlife): Crisp white circular 8-ball with thick black ring & bold "8" */
    private fun drawGta6UnbadgedPool8Ball(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outlineColor: Int,
        glyphColor: Int
    ) {
        canvas.drawCircle(cx, cy + 3f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 0, 0, 0) })
        canvas.drawCircle(cx, cy, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawCircle(cx, cy, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 7.2f
        })
        canvas.drawCircle(cx, cy, 32f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 4.6f
        })
        drawCenteredLetter(canvas, cx, cy, "8", glyphColor, 48f)
    }

    /** GTA 6 Fishing / Parks / Waterfront: Periwinkle-blue angled fish with bold black outline */
    private fun drawGta6UnbadgedFish(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outlineColor: Int,
        glyphColor: Int
    ) {
        canvas.save()
        canvas.rotate(40f, cx, cy)

        val fishFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(GTA6_PERIWINKLE) }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 6.4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Body + forked tail facing left (which rotates to diagonally up-left!)
        val fish = Path().apply {
            moveTo(cx - 48f, cy)
            cubicTo(cx - 30f, cy - 30f, cx + 8f, cy - 28f, cx + 24f, cy - 6f)
            lineTo(cx + 48f, cy - 22f)
            lineTo(cx + 38f, cy)
            lineTo(cx + 48f, cy + 22f)
            lineTo(cx + 24f, cy + 6f)
            cubicTo(cx + 8f, cy + 28f, cx - 30f, cy + 30f, cx - 48f, cy)
            close()
        }
        canvas.drawPath(fish, fishFill)
        canvas.drawPath(fish, outline)

        // Small dorsal fin notch & eye dot
        canvas.drawCircle(cx - 24f, cy - 5f, 5.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor })
        canvas.restore()
    }

    /** GTA 6 CCTV / Police: Crisp white angled security camera with front hood & L-bracket */
    private fun drawGta6UnbadgedCctv(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outlineColor: Int,
        glyphColor: Int
    ) {
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outlineColor
            style = Paint.Style.STROKE
            strokeWidth = 6.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Mounting L-bracket on bottom-left
        val bracket = Path().apply {
            moveTo(cx - 34f, cy + 44f)
            lineTo(cx - 34f, cy + 16f)
            lineTo(cx - 20f, cy + 16f)
            lineTo(cx - 20f, cy + 30f)
            lineTo(cx + 4f, cy + 18f)
            lineTo(cx + 4f, cy + 34f)
            lineTo(cx - 20f, cy + 44f)
            close()
        }
        canvas.drawPath(bracket, whiteFill)
        canvas.drawPath(bracket, outline)

        // Angled CCTV camera body pointing down-right / up-left (matching GTABase icon)
        canvas.save()
        canvas.rotate(18f, cx, cy - 8f)
        val body = Path().apply {
            moveTo(cx - 42f, cy - 30f)
            lineTo(cx + 44f, cy - 30f)
            lineTo(cx + 34f, cy + 8f)
            lineTo(cx - 42f, cy + 8f)
            close()
        }
        canvas.drawPath(body, whiteFill)
        canvas.drawPath(body, outline)
        // Dark lens recess on front
        canvas.drawLine(cx + 24f, cy - 26f, cx + 18f, cy + 4f, outline)
        canvas.drawCircle(cx - 22f, cy - 11f, 4.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glyphColor })
        canvas.restore()
    }

    // =========================================================================
    // Warzone & GTA V Classic Blip Renderers (Scaled cleanly to 128x128)
    // =========================================================================

    private fun drawWarzoneTacticalBlip(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val glyphColor = when (category) {
            BlipCategory.GROCERY, BlipCategory.STORE, BlipCategory.BANK, BlipCategory.JEWELRY -> Color.parseColor("#69F0AE")
            BlipCategory.HOSPITAL -> Color.parseColor("#FF5252")
            BlipCategory.POLICE, BlipCategory.ARMORY -> Color.parseColor("#F5A623")
            BlipCategory.AIRPORT, BlipCategory.TRANSIT, BlipCategory.PARKING -> Color.parseColor("#00E5FF")
            BlipCategory.FUEL, BlipCategory.EV_CHARGER, BlipCategory.GARAGE, BlipCategory.PAY_N_SPRAY,
            BlipCategory.BIKE_SHOP, BlipCategory.CAR_DEALER -> Color.parseColor("#FFD54F")
            else -> Color.parseColor("#E6F2E5")
        }

        val bg = Color.argb(242, 18, 24, 19)
        val plate = Path().apply {
            val r = 46f
            val cut = 14f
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
        canvas.drawPath(plate, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
        canvas.drawPath(plate, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = glyphColor
            style = Paint.Style.STROKE
            strokeWidth = 5.6f
        })
        drawGlyph(canvas, cx, cy, category, glyphColor, bg, isWarzone = true)
    }

    private fun drawGta5ClassicBlip(canvas: Canvas, cx: Float, cy: Float, category: BlipCategory) {
        val glyphColor = when (category) {
            BlipCategory.HOSPITAL -> Color.parseColor("#FF4B4B")
            BlipCategory.BANK, BlipCategory.JEWELRY, BlipCategory.SAFEHOUSE -> Color.parseColor("#4ADE80")
            BlipCategory.POLICE -> Color.parseColor("#60A5FA")
            BlipCategory.GARAGE, BlipCategory.PAY_N_SPRAY, BlipCategory.BIKE_SHOP,
            BlipCategory.FUEL, BlipCategory.EV_CHARGER, BlipCategory.CAR_DEALER -> Color.parseColor("#FACC15")
            BlipCategory.NIGHTLIFE, BlipCategory.CINEMA -> Color.parseColor("#E879F9")
            BlipCategory.FOOD, BlipCategory.FAST_FOOD, BlipCategory.CAFE, BlipCategory.ICE_CREAM -> Color.parseColor("#FB923C")
            BlipCategory.ARMORY -> Color.parseColor("#F87171")
            else -> Color.WHITE
        }

        val bg = Color.argb(245, 20, 22, 27)
        canvas.drawCircle(cx, cy, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
        canvas.drawCircle(cx, cy, 42.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
        canvas.drawCircle(cx, cy, 42.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3.8f
        })
        drawGlyph(canvas, cx, cy, category, glyphColor, bg, isWarzone = false)
    }

    // =========================================================================
    // Bold Interior Glyphs (Designed at 128x128 scale for maximum clarity)
    // =========================================================================

    private fun drawGlyph(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        category: BlipCategory,
        color: Int,
        cutoutColor: Int,
        isWarzone: Boolean
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 5.4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val cutout = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = cutoutColor
            style = Paint.Style.FILL
        }

        when (category) {
            BlipCategory.SAFEHOUSE -> {
                // Authentic GTA 6 Safehouse: Solid house with pitched roof & doorway cutout
                val house = Path().apply {
                    moveTo(cx, cy - 30f)
                    lineTo(cx + 31f, cy - 2f)
                    lineTo(cx + 24f, cy - 2f)
                    lineTo(cx + 24f, cy + 28f)
                    lineTo(cx - 24f, cy + 28f)
                    lineTo(cx - 24f, cy - 2f)
                    lineTo(cx - 31f, cy - 2f)
                    close()
                }
                canvas.drawPath(house, fill)
                canvas.drawRoundRect(RectF(cx - 8.5f, cy + 5f, cx + 8.5f, cy + 29f), 3f, 3f, cutout)
            }

            BlipCategory.GYM -> {
                // Authentic GTA 6 Gym: Horizontal barbell with double weight plates on each end
                canvas.drawRoundRect(RectF(cx - 32f, cy - 5.5f, cx + 32f, cy + 5.5f), 4f, 4f, fill)
                // Inner taller weight plates
                canvas.drawRoundRect(RectF(cx - 25f, cy - 23f, cx - 13f, cy + 23f), 4.5f, 4.5f, fill)
                canvas.drawRoundRect(RectF(cx + 13f, cy - 23f, cx + 25f, cy + 23f), 4.5f, 4.5f, fill)
                // Outer slightly shorter weight plates
                canvas.drawRoundRect(RectF(cx - 35f, cy - 16f, cx - 26.5f, cy + 16f), 4f, 4f, fill)
                canvas.drawRoundRect(RectF(cx + 26.5f, cy - 16f, cx + 35f, cy + 16f), 4f, 4f, fill)
            }

            BlipCategory.GROCERY -> {
                if (isWarzone) {
                    drawShoppingCart(canvas, cx, cy, fill, stroke)
                } else {
                    // Authentic GTA 6 Grocery Store: Shopping basket with 3 vertical cutouts & arched top handle
                    stroke.strokeWidth = 5.5f
                    canvas.drawArc(RectF(cx - 17f, cy - 32f, cx + 17f, cy + 2f), 180f, 180f, false, stroke)
                    val basket = Path().apply {
                        moveTo(cx - 30f, cy - 10f)
                        lineTo(cx + 30f, cy - 10f)
                        lineTo(cx + 23f, cy + 26f)
                        lineTo(cx - 23f, cy + 26f)
                        close()
                    }
                    canvas.drawPath(basket, fill)
                    // 3 clean vertical basket cutouts
                    canvas.drawRoundRect(RectF(cx - 15f, cy - 2f, cx - 9f, cy + 19f), 2.5f, 2.5f, cutout)
                    canvas.drawRoundRect(RectF(cx - 3f, cy - 2f, cx + 3f, cy + 19f), 2.5f, 2.5f, cutout)
                    canvas.drawRoundRect(RectF(cx + 9f, cy - 2f, cx + 15f, cy + 19f), 2.5f, 2.5f, cutout)
                }
            }

            BlipCategory.FUEL -> {
                // Authentic GTA 6 Gas Station: Upright gas pump with screen cutout & curved right hose
                canvas.drawRoundRect(RectF(cx - 26f, cy - 27f, cx + 8f, cy + 28f), 6f, 6f, fill)
                canvas.drawRoundRect(RectF(cx - 29f, cy + 22f, cx + 11f, cy + 29f), 3f, 3f, fill)
                canvas.drawRoundRect(RectF(cx - 19f, cy - 20f, cx + 1f, cy - 4f), 3f, 3f, cutout)
                stroke.strokeWidth = 5.2f
                val hose = Path().apply {
                    moveTo(cx + 8f, cy - 10f)
                    lineTo(cx + 18f, cy - 10f)
                    lineTo(cx + 18f, cy + 14f)
                    quadTo(cx + 18f, cy + 21f, cx + 24f, cy + 21f)
                    quadTo(cx + 30f, cy + 21f, cx + 30f, cy + 13f)
                    lineTo(cx + 30f, cy - 16f)
                    lineTo(cx + 22f, cy - 24f)
                }
                canvas.drawPath(hose, stroke)
            }

            BlipCategory.ARMORY -> {
                if (isWarzone) {
                    stroke.strokeWidth = 4.8f
                    canvas.drawCircle(cx, cy, 16f, stroke)
                    canvas.drawLine(cx, cy - 26f, cx, cy - 9f, stroke)
                    canvas.drawLine(cx, cy + 9f, cx, cy + 26f, stroke)
                    canvas.drawLine(cx - 26f, cy, cx - 9f, cy, stroke)
                    canvas.drawLine(cx + 9f, cy, cx + 26f, cy, stroke)
                    canvas.drawCircle(cx, cy, 4.5f, fill)
                } else {
                    // Authentic GTA 6 Ammu-Nation: Bold right-facing semi-auto pistol
                    val gun = Path().apply {
                        moveTo(cx - 27f, cy - 19f)
                        lineTo(cx + 29f, cy - 19f)
                        lineTo(cx + 29f, cy - 4f)
                        lineTo(cx + 4f, cy - 4f)
                        lineTo(cx + 1f, cy + 6f)
                        lineTo(cx - 9f, cy + 6f)
                        lineTo(cx - 14f, cy + 24f)
                        lineTo(cx - 28f, cy + 24f)
                        lineTo(cx - 21f, cy - 4f)
                        lineTo(cx - 27f, cy - 4f)
                        close()
                    }
                    canvas.drawPath(gun, fill)
                    // Trigger guard cutout
                    canvas.drawRect(cx - 9f, cy - 4f, cx - 1f, cy + 2f, cutout)
                }
            }

            BlipCategory.CLOTHING -> {
                // Authentic GTA 6 Clothing Store: Bold short-sleeve T-shirt with crew-neck collar cutout
                val shirt = Path().apply {
                    moveTo(cx - 12f, cy - 26f)
                    lineTo(cx + 12f, cy - 26f)
                    lineTo(cx + 32f, cy - 12f)
                    lineTo(cx + 24f, cy + 4f)
                    lineTo(cx + 17f, cy - 1f)
                    lineTo(cx + 17f, cy + 27f)
                    lineTo(cx - 17f, cy + 27f)
                    lineTo(cx - 17f, cy - 1f)
                    lineTo(cx - 24f, cy + 4f)
                    lineTo(cx - 32f, cy - 12f)
                    close()
                }
                canvas.drawPath(shirt, fill)
                canvas.drawCircle(cx, cy - 28f, 9f, cutout)
            }

            BlipCategory.ELECTRONICS -> {
                // Authentic GTA 6 Electronics Store: Over-ear headphones silhouette
                stroke.strokeWidth = 7.2f
                canvas.drawArc(RectF(cx - 24f, cy - 26f, cx + 24f, cy + 22f), 180f, 180f, false, stroke)
                canvas.drawRoundRect(RectF(cx - 30f, cy - 4f, cx - 15f, cy + 25f), 7f, 7f, fill)
                canvas.drawRoundRect(RectF(cx + 15f, cy - 4f, cx + 30f, cy + 25f), 7f, 7f, fill)
            }

            BlipCategory.PAY_N_SPRAY -> {
                // Authentic GTA 6 Pay 'n' Spray: Spray can on left + solid triangular paint mist cone right
                canvas.drawRoundRect(RectF(cx - 29f, cy - 4f, cx - 5f, cy + 28f), 5f, 5f, fill)
                val dome = Path().apply {
                    moveTo(cx - 27f, cy - 4f)
                    quadTo(cx - 17f, cy - 20f, cx - 7f, cy - 4f)
                    close()
                }
                canvas.drawPath(dome, fill)
                canvas.drawRect(cx - 21f, cy - 22f, cx - 13f, cy - 12f, fill)
                // Paint spray mist cone spraying to the right
                val mist = Path().apply {
                    moveTo(cx - 11f, cy - 17f)
                    lineTo(cx + 30f, cy - 30f)
                    lineTo(cx + 30f, cy - 3f)
                    close()
                }
                canvas.drawPath(mist, fill)
            }

            BlipCategory.GARAGE -> {
                // Authentic GTA 6 Mod Shop (Cars): Thick black cog/gear frame enclosing a front-facing car
                drawCogRing(canvas, cx, cy, outerR = 34f, innerR = 26f, teeth = 8, fill = fill)
                canvas.drawCircle(cx, cy, 24.5f, fill)
                // Front-facing car silhouette cut out cleanly inside the gear
                val windshield = Path().apply {
                    moveTo(cx - 14f, cy - 2f)
                    lineTo(cx - 10f, cy - 14f)
                    lineTo(cx + 10f, cy - 14f)
                    lineTo(cx + 14f, cy - 2f)
                    close()
                }
                canvas.drawPath(windshield, cutout)
                canvas.drawRoundRect(RectF(cx - 19f, cy - 2f, cx + 19f, cy + 12f), 5f, 5f, cutout)
                canvas.drawRect(cx - 15f, cy + 11f, cx - 8f, cy + 18f, cutout)
                canvas.drawRect(cx + 8f, cy + 11f, cx + 15f, cy + 18f, cutout)
                // Dark cabin + headlights dots inside the cutout car
                canvas.drawRect(cx - 9f, cy - 11f, cx + 9f, cy - 4f, fill)
                canvas.drawCircle(cx - 11f, cy + 5f, 3.6f, fill)
                canvas.drawCircle(cx + 11f, cy + 5f, 3.6f, fill)
            }

            BlipCategory.BIKE_SHOP -> {
                // Authentic GTA 6 Mod Shop (Bikes): Thick black cog/gear enclosing a front-facing motorcycle
                drawCogRing(canvas, cx, cy, outerR = 34f, innerR = 26f, teeth = 8, fill = fill)
                canvas.drawCircle(cx, cy, 24.5f, fill)
                // Front motorcycle handlebars, round headlight, and front wheel cut out in blush
                val cutStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = cutoutColor
                    style = Paint.Style.STROKE
                    strokeWidth = 5f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx - 19f, cy - 13f, cx + 19f, cy - 13f, cutStroke)
                canvas.drawCircle(cx, cy - 6f, 7f, cutout)
                canvas.drawRoundRect(RectF(cx - 5f, cy + 3f, cx + 5f, cy + 21f), 4f, 4f, cutout)
                canvas.drawLine(cx - 11f, cy - 9f, cx - 5f, cy + 9f, cutStroke)
                canvas.drawLine(cx + 11f, cy - 9f, cx + 5f, cy + 9f, cutStroke)
            }

            BlipCategory.EV_CHARGER -> {
                // Fallback glyph for Warzone/GTA5 themes
                val bolt = Path().apply {
                    moveTo(cx + 4f, cy - 26f)
                    lineTo(cx - 16f, cy + 2f)
                    lineTo(cx - 2f, cy + 2f)
                    lineTo(cx - 6f, cy + 26f)
                    lineTo(cx + 18f, cy - 4f)
                    lineTo(cx + 4f, cy - 4f)
                    close()
                }
                canvas.drawPath(bolt, fill)
            }

            BlipCategory.CAR_DEALER -> {
                // Fallback for Warzone/GTA5 themes
                val roof = Path().apply {
                    moveTo(cx - 18f, cy - 3f)
                    lineTo(cx - 13f, cy - 18f)
                    lineTo(cx + 13f, cy - 18f)
                    lineTo(cx + 18f, cy - 3f)
                    close()
                }
                canvas.drawPath(roof, fill)
                canvas.drawRoundRect(RectF(cx - 25f, cy - 5f, cx + 25f, cy + 12f), 6f, 6f, fill)
                canvas.drawRect(cx - 20f, cy + 12f, cx - 10f, cy + 20f, fill)
                canvas.drawRect(cx + 10f, cy + 12f, cx + 20f, cy + 20f, fill)
                canvas.drawCircle(cx - 14f, cy + 3f, 3.8f, cutout)
                canvas.drawCircle(cx + 14f, cy + 3f, 3.8f, cutout)
            }

            BlipCategory.BANK -> {
                drawCenteredLetter(canvas, cx, cy, "$", color, 48f)
            }

            BlipCategory.JEWELRY -> {
                val diamond = Path().apply {
                    moveTo(cx - 16f, cy - 20f)
                    lineTo(cx + 16f, cy - 20f)
                    lineTo(cx + 27f, cy - 4f)
                    lineTo(cx, cy + 26f)
                    lineTo(cx - 27f, cy - 4f)
                    close()
                }
                canvas.drawPath(diamond, fill)
                canvas.drawLine(cx - 22f, cy - 4f, cx + 22f, cy - 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = cutoutColor
                    strokeWidth = 3.8f
                })
            }

            BlipCategory.HOSPITAL -> {
                canvas.drawRoundRect(RectF(cx - 9f, cy - 26f, cx + 9f, cy + 26f), 4f, 4f, fill)
                canvas.drawRoundRect(RectF(cx - 26f, cy - 9f, cx + 26f, cy + 9f), 4f, 4f, fill)
            }

            BlipCategory.POLICE -> {
                val shield = Path().apply {
                    moveTo(cx, cy - 25f)
                    lineTo(cx + 20f, cy - 16f)
                    lineTo(cx + 18f, cy + 6f)
                    lineTo(cx, cy + 25f)
                    lineTo(cx - 18f, cy + 6f)
                    lineTo(cx - 20f, cy - 16f)
                    close()
                }
                canvas.drawPath(shield, fill)
                canvas.drawCircle(cx, cy - 2f, 6.5f, cutout)
            }

            BlipCategory.FOOD -> {
                stroke.strokeWidth = 4.6f
                canvas.drawCircle(cx, cy + 1f, 12.5f, stroke)
                canvas.drawCircle(cx, cy + 1f, 6f, fill)
                // Fork left
                canvas.drawLine(cx - 23f, cy - 22f, cx - 23f, cy + 22f, stroke)
                canvas.drawLine(cx - 28f, cy - 22f, cx - 28f, cy - 7f, stroke)
                canvas.drawLine(cx - 18f, cy - 22f, cx - 18f, cy - 7f, stroke)
                // Knife right
                canvas.drawLine(cx + 23f, cy - 22f, cx + 23f, cy + 22f, stroke)
                canvas.drawRect(cx + 21f, cy - 22f, cx + 28f, cy - 2f, fill)
            }

            BlipCategory.FAST_FOOD -> {
                canvas.drawArc(RectF(cx - 24f, cy - 24f, cx + 24f, cy + 4f), 180f, 180f, true, fill)
                canvas.drawRoundRect(RectF(cx - 26f, cy - 2f, cx + 26f, cy + 7f), 4f, 4f, fill)
                canvas.drawRoundRect(RectF(cx - 22f, cy + 11f, cx + 22f, cy + 22f), 5f, 5f, fill)
            }

            BlipCategory.CAFE -> {
                canvas.drawRoundRect(RectF(cx - 20f, cy - 21f, cx + 20f, cy - 13f), 3.5f, 3.5f, fill)
                canvas.drawRect(cx - 14f, cy - 27f, cx + 14f, cy - 21f, fill)
                val cup = Path().apply {
                    moveTo(cx - 17f, cy - 11f)
                    lineTo(cx + 17f, cy - 11f)
                    lineTo(cx + 12f, cy + 24f)
                    lineTo(cx - 12f, cy + 24f)
                    close()
                }
                canvas.drawPath(cup, fill)
                canvas.drawRect(cx - 14f, cy - 1f, cx + 14f, cy + 9f, cutout)
            }

            BlipCategory.ICE_CREAM -> {
                canvas.drawCircle(cx, cy - 13f, 12f, fill)
                canvas.drawCircle(cx - 9f, cy - 6f, 8.5f, fill)
                canvas.drawCircle(cx + 9f, cy - 6f, 8.5f, fill)
                val cone = Path().apply {
                    moveTo(cx - 12f, cy + 2f)
                    lineTo(cx + 12f, cy + 2f)
                    lineTo(cx, cy + 28f)
                    close()
                }
                canvas.drawPath(cone, fill)
            }

            BlipCategory.NIGHTLIFE -> {
                val glass = Path().apply {
                    moveTo(cx - 21f, cy - 20f)
                    lineTo(cx + 21f, cy - 20f)
                    lineTo(cx, cy + 4f)
                    close()
                }
                canvas.drawPath(glass, fill)
                canvas.drawLine(cx, cy + 2f, cx, cy + 22f, stroke)
                canvas.drawLine(cx - 13f, cy + 22f, cx + 13f, cy + 22f, stroke)
            }

            BlipCategory.STORE -> {
                if (isWarzone) {
                    drawShoppingCart(canvas, cx, cy, fill, stroke)
                } else {
                    canvas.drawRoundRect(RectF(cx - 22f, cy - 9f, cx + 22f, cy + 24f), 6f, 6f, fill)
                    canvas.drawArc(RectF(cx - 12f, cy - 26f, cx + 12f, cy - 2f), 180f, 180f, false, stroke)
                }
            }

            BlipCategory.BARBER -> {
                canvas.drawLine(cx - 14f, cy + 14f, cx + 20f, cy - 20f, stroke)
                canvas.drawLine(cx + 14f, cy + 14f, cx - 20f, cy - 20f, stroke)
                canvas.drawCircle(cx - 16f, cy + 18f, 8f, stroke)
                canvas.drawCircle(cx + 16f, cy + 18f, 8f, stroke)
            }

            BlipCategory.SCHOOL -> {
                val cap = Path().apply {
                    moveTo(cx, cy - 20f)
                    lineTo(cx + 28f, cy - 5f)
                    lineTo(cx, cy + 8f)
                    lineTo(cx - 28f, cy - 5f)
                    close()
                }
                canvas.drawPath(cap, fill)
                canvas.drawRoundRect(RectF(cx - 15f, cy + 2f, cx + 15f, cy + 19f), 4f, 4f, fill)
                canvas.drawLine(cx + 24f, cy - 3f, cx + 24f, cy + 16f, stroke)
            }

            BlipCategory.CHURCH -> {
                canvas.drawRect(cx - 6f, cy - 25f, cx + 6f, cy + 25f, fill)
                canvas.drawRect(cx - 19f, cy - 13f, cx + 19f, cy - 2f, fill)
            }

            BlipCategory.CINEMA -> {
                canvas.drawRoundRect(RectF(cx - 22f, cy - 9f, cx + 22f, cy + 21f), 5f, 5f, fill)
                canvas.drawRoundRect(RectF(cx - 22f, cy - 22f, cx + 22f, cy - 11f), 4f, 4f, fill)
                val stripe = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = cutoutColor
                    strokeWidth = 4.6f
                }
                canvas.drawLine(cx - 9f, cy - 22f, cx - 4f, cy - 11f, stripe)
                canvas.drawLine(cx + 6f, cy - 22f, cx + 11f, cy - 11f, stripe)
            }

            BlipCategory.GOLF -> {
                canvas.drawLine(cx - 6f, cy - 24f, cx - 6f, cy + 20f, stroke)
                val flag = Path().apply {
                    moveTo(cx - 6f, cy - 24f)
                    lineTo(cx + 20f, cy - 14f)
                    lineTo(cx - 6f, cy - 4f)
                    close()
                }
                canvas.drawPath(flag, fill)
                canvas.drawOval(RectF(cx - 22f, cy + 12f, cx + 22f, cy + 26f), stroke)
            }

            BlipCategory.FISHING, BlipCategory.LANDMARK -> {
                val star = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 24f else 10f
                    val angle = Math.toRadians((i * 36 - 90).toDouble())
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                canvas.drawPath(star, fill)
            }

            BlipCategory.AIRPORT -> {
                val jet = Path().apply {
                    moveTo(cx, cy - 26f)
                    lineTo(cx + 6.5f, cy - 7f)
                    lineTo(cx + 26f, cy + 4f)
                    lineTo(cx + 26f, cy + 10f)
                    lineTo(cx + 6.5f, cy + 6.5f)
                    lineTo(cx + 6.5f, cy + 18f)
                    lineTo(cx + 14f, cy + 24f)
                    lineTo(cx + 14f, cy + 28f)
                    lineTo(cx, cy + 24f)
                    lineTo(cx - 14f, cy + 28f)
                    lineTo(cx - 14f, cy + 24f)
                    lineTo(cx - 6.5f, cy + 18f)
                    lineTo(cx - 6.5f, cy + 6.5f)
                    lineTo(cx - 26f, cy + 10f)
                    lineTo(cx - 26f, cy + 4f)
                    lineTo(cx - 6.5f, cy - 7f)
                    close()
                }
                canvas.drawPath(jet, fill)
            }

            BlipCategory.TRANSIT -> {
                canvas.drawRoundRect(RectF(cx - 20f, cy - 22f, cx + 20f, cy + 17f), 6f, 6f, fill)
                canvas.drawRect(cx - 14f, cy - 15f, cx + 14f, cy - 2f, cutout)
                canvas.drawCircle(cx - 10f, cy + 7f, 3.8f, cutout)
                canvas.drawCircle(cx + 10f, cy + 7f, 3.8f, cutout)
                canvas.drawRect(cx - 16f, cy + 17f, cx - 9f, cy + 24f, fill)
                canvas.drawRect(cx + 9f, cy + 17f, cx + 16f, cy + 24f, fill)
            }

            BlipCategory.PARKING -> {
                drawCenteredLetter(canvas, cx, cy, "P", color, 48f)
            }

            BlipCategory.DEFAULT -> {
                val pin = Path().apply {
                    moveTo(cx, cy + 24f)
                    cubicTo(cx - 20f, cy + 4f, cx - 20f, cy - 20f, cx, cy - 22f)
                    cubicTo(cx + 20f, cy - 20f, cx + 20f, cy + 4f, cx, cy + 24f)
                    close()
                }
                canvas.drawPath(pin, fill)
                canvas.drawCircle(cx, cy - 5f, 7.5f, cutout)
            }
        }
    }

    private fun drawShoppingCart(canvas: Canvas, cx: Float, cy: Float, fill: Paint, stroke: Paint) {
        val cart = Path().apply {
            moveTo(cx - 25f, cy - 18f)
            lineTo(cx - 16f, cy - 18f)
            lineTo(cx - 9f, cy + 8f)
            lineTo(cx + 20f, cy + 8f)
            lineTo(cx + 25f, cy - 10f)
            lineTo(cx - 13f, cy - 10f)
        }
        canvas.drawPath(cart, stroke)
        canvas.drawCircle(cx - 6f, cy + 19f, 5.5f, fill)
        canvas.drawCircle(cx + 15f, cy + 19f, 5.5f, fill)
    }

    private fun drawCogRing(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        innerR: Float,
        teeth: Int,
        fill: Paint
    ) {
        val path = Path()
        val steps = teeth * 4
        for (i in 0 until steps) {
            val angle = Math.toRadians(i * (360.0 / steps) - 90.0)
            val r = if (i % 4 == 0 || i % 4 == 1) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        canvas.drawPath(path, fill)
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
