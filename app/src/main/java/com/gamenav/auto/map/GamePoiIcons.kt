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

/**
 * Generates crisp, theme-specific video-game minimap POI blips for real-world OpenStreetMap
 * businesses and locations (gas stations, auto shops, banks, hospitals, police, restaurants,
 * clubs, stores/buy stations, clothing, gyms, safehouses/hotels, airports, landmarks, transit).
 */
object GamePoiIcons {

    enum class BlipCategory(val imageId: String) {
        FUEL("poi_blip_fuel"),
        GARAGE("poi_blip_garage"),
        BANK("poi_blip_bank"),
        HOSPITAL("poi_blip_hospital"),
        POLICE("poi_blip_police"),
        FOOD("poi_blip_food"),
        NIGHTLIFE("poi_blip_nightlife"),
        STORE("poi_blip_store"),
        CLOTHING("poi_blip_clothing"),
        GYM("poi_blip_gym"),
        SAFEHOUSE("poi_blip_safehouse"),
        AIRPORT("poi_blip_airport"),
        ARMORY("poi_blip_armory"),
        LANDMARK("poi_blip_landmark"),
        PARKING("poi_blip_parking"),
        DEFAULT("poi_blip_default")
    }

    /**
     * Registers all theme-styled POI blip bitmaps into the active MapLibre [Style].
     */
    fun registerIntoStyle(style: Style, theme: MapTheme) {
        BlipCategory.entries.forEach { category ->
            style.addImage(category.imageId, renderBlipBitmap(category, theme))
        }
    }

    /**
     * Maps OpenMapTiles `poi` vector tile `subclass` / `class` properties directly to
     * our game-style POI blip image IDs inside MapLibre's GPU style expression engine.
     */
    fun buildPoiIconExpression(): Expression {
        val key = Expression.coalesce(
            Expression.get("subclass"),
            Expression.get("class"),
            Expression.literal("default")
        )
        return Expression.match(
            key,
            Expression.literal(BlipCategory.DEFAULT.imageId),
            // Gas / EV / Fuel
            Expression.stop("fuel", BlipCategory.FUEL.imageId),
            Expression.stop("charging_station", BlipCategory.FUEL.imageId),
            // Auto Repair / Car / Pay 'n' Spray / Los Santos Customs
            Expression.stop("car_repair", BlipCategory.GARAGE.imageId),
            Expression.stop("car", BlipCategory.GARAGE.imageId),
            Expression.stop("car_wash", BlipCategory.GARAGE.imageId),
            Expression.stop("car_parts", BlipCategory.GARAGE.imageId),
            Expression.stop("tyres", BlipCategory.GARAGE.imageId),
            // Bank / ATM / Cash Vault / Warzone Cash
            Expression.stop("bank", BlipCategory.BANK.imageId),
            Expression.stop("atm", BlipCategory.BANK.imageId),
            // Hospital / Pharmacy / Clinic / Med Bay
            Expression.stop("hospital", BlipCategory.HOSPITAL.imageId),
            Expression.stop("pharmacy", BlipCategory.HOSPITAL.imageId),
            Expression.stop("clinic", BlipCategory.HOSPITAL.imageId),
            Expression.stop("doctors", BlipCategory.HOSPITAL.imageId),
            Expression.stop("dentist", BlipCategory.HOSPITAL.imageId),
            // Police / Stronghold
            Expression.stop("police", BlipCategory.POLICE.imageId),
            Expression.stop("courthouse", BlipCategory.POLICE.imageId),
            Expression.stop("fire_station", BlipCategory.POLICE.imageId),
            // Food / Restaurant / Fast Food / Burger Shot
            Expression.stop("restaurant", BlipCategory.FOOD.imageId),
            Expression.stop("fast_food", BlipCategory.FOOD.imageId),
            Expression.stop("food_court", BlipCategory.FOOD.imageId),
            Expression.stop("bakery", BlipCategory.FOOD.imageId),
            Expression.stop("ice_cream", BlipCategory.FOOD.imageId),
            // Nightlife / Bar / Club / Cafe
            Expression.stop("bar", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("pub", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("nightclub", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("cafe", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("biergarten", BlipCategory.NIGHTLIFE.imageId),
            Expression.stop("casino", BlipCategory.NIGHTLIFE.imageId),
            // Store / Grocery / Mall / Warzone Buy Station
            Expression.stop("supermarket", BlipCategory.STORE.imageId),
            Expression.stop("grocery", BlipCategory.STORE.imageId),
            Expression.stop("convenience", BlipCategory.STORE.imageId),
            Expression.stop("department_store", BlipCategory.STORE.imageId),
            Expression.stop("mall", BlipCategory.STORE.imageId),
            Expression.stop("shop", BlipCategory.STORE.imageId),
            Expression.stop("hardware", BlipCategory.STORE.imageId),
            Expression.stop("electronics", BlipCategory.STORE.imageId),
            Expression.stop("alcohol", BlipCategory.STORE.imageId),
            // Clothing / Barber / Binco
            Expression.stop("clothes", BlipCategory.CLOTHING.imageId),
            Expression.stop("clothing_store", BlipCategory.CLOTHING.imageId),
            Expression.stop("shoes", BlipCategory.CLOTHING.imageId),
            Expression.stop("hairdresser", BlipCategory.CLOTHING.imageId),
            Expression.stop("beauty", BlipCategory.CLOTHING.imageId),
            Expression.stop("jewelry", BlipCategory.CLOTHING.imageId),
            // Gym / Stadium / Sports / Arena
            Expression.stop("fitness_centre", BlipCategory.GYM.imageId),
            Expression.stop("sports_centre", BlipCategory.GYM.imageId),
            Expression.stop("stadium", BlipCategory.GYM.imageId),
            Expression.stop("pitch", BlipCategory.GYM.imageId),
            Expression.stop("golf_course", BlipCategory.GYM.imageId),
            Expression.stop("swimming_pool", BlipCategory.GYM.imageId),
            // Hotels / Lodging / Safehouse
            Expression.stop("lodging", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("hotel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("motel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("hostel", BlipCategory.SAFEHOUSE.imageId),
            Expression.stop("guest_house", BlipCategory.SAFEHOUSE.imageId),
            // Airport / Helipad / Exfil
            Expression.stop("airport", BlipCategory.AIRPORT.imageId),
            Expression.stop("aerodrome", BlipCategory.AIRPORT.imageId),
            Expression.stop("helipad", BlipCategory.AIRPORT.imageId),
            // Armory / Outdoor / Tactical Gear / Sporting
            Expression.stop("weapons", BlipCategory.ARMORY.imageId),
            Expression.stop("hunting", BlipCategory.ARMORY.imageId),
            Expression.stop("outdoor", BlipCategory.ARMORY.imageId),
            Expression.stop("sports", BlipCategory.ARMORY.imageId),
            Expression.stop("bicycle", BlipCategory.ARMORY.imageId),
            // Landmarks / Parks / Cinema / Museum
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
            // Parking / Transit
            Expression.stop("parking", BlipCategory.PARKING.imageId),
            Expression.stop("bus", BlipCategory.PARKING.imageId),
            Expression.stop("rail", BlipCategory.PARKING.imageId),
            Expression.stop("station", BlipCategory.PARKING.imageId),
            Expression.stop("ferry_terminal", BlipCategory.PARKING.imageId)
        )
    }

    /**
     * Pure-Kotlin helper used by tests and UI tags to classify an OSM POI class/subclass.
     */
    fun classifyOsmCategory(osmClass: String?, osmSubclass: String?): BlipCategory {
        val token = (osmSubclass?.takeIf { it.isNotBlank() } ?: osmClass ?: "").lowercase()
        return when (token) {
            "fuel", "charging_station" -> BlipCategory.FUEL
            "car_repair", "car", "car_wash", "car_parts", "tyres" -> BlipCategory.GARAGE
            "bank", "atm" -> BlipCategory.BANK
            "hospital", "pharmacy", "clinic", "doctors", "dentist" -> BlipCategory.HOSPITAL
            "police", "courthouse", "fire_station" -> BlipCategory.POLICE
            "restaurant", "fast_food", "food_court", "bakery", "ice_cream" -> BlipCategory.FOOD
            "bar", "pub", "nightclub", "cafe", "biergarten", "casino" -> BlipCategory.NIGHTLIFE
            "supermarket", "grocery", "convenience", "department_store", "mall", "shop", "hardware", "electronics", "alcohol" -> BlipCategory.STORE
            "clothes", "clothing_store", "shoes", "hairdresser", "beauty", "jewelry" -> BlipCategory.CLOTHING
            "fitness_centre", "sports_centre", "stadium", "pitch", "golf_course", "swimming_pool" -> BlipCategory.GYM
            "lodging", "hotel", "motel", "hostel", "guest_house" -> BlipCategory.SAFEHOUSE
            "airport", "aerodrome", "helipad" -> BlipCategory.AIRPORT
            "weapons", "hunting", "outdoor", "sports", "bicycle" -> BlipCategory.ARMORY
            "park", "museum", "cinema", "theatre", "attraction", "monument", "viewpoint", "artwork", "theme_park", "zoo" -> BlipCategory.LANDMARK
            "parking", "bus", "rail", "station", "ferry_terminal" -> BlipCategory.PARKING
            else -> BlipCategory.DEFAULT
        }
    }

    private fun renderBlipBitmap(category: BlipCategory, theme: MapTheme): Bitmap {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f

        val isWarzone = theme.id == GameMapThemes.WARZONE_TACTICAL.id
        val isVice = theme.id == GameMapThemes.VICE_NEON.id

        val glyphColor = glyphColorFor(category, theme)
        val badgeFill = when {
            isWarzone -> Color.argb(238, 18, 24, 19)
            isVice -> Color.argb(238, 22, 11, 44)
            else -> Color.argb(242, 16, 18, 22) // Classic GTA V high-contrast dark backing
        }
        val borderColor = when {
            isWarzone -> glyphColor
            isVice -> glyphColor
            else -> Color.argb(230, 0, 0, 0)
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeFill
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = if (isWarzone) 3.5f else 3f
        }

        // Badge frame shape differs by game!
        when {
            isWarzone -> {
                // Tactical angled diamond/square HUD plate (Warzone Buy Station / Contract feel)
                val plate = Path().apply {
                    val r = 24f
                    val cut = 8f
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
                canvas.drawPath(plate, fillPaint)
                canvas.drawPath(plate, borderPaint)
            }
            isVice -> {
                // Neon glow halo + dark circular badge
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = glyphColor
                    alpha = 65
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, cy, 29f, glow)
                canvas.drawCircle(cx, cy, 24f, fillPaint)
                canvas.drawCircle(cx, cy, 23.5f, borderPaint)
            }
            else -> {
                // Classic GTA V crisp circular minimap blip with dark outline
                val outerWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(220, 255, 255, 255)
                    style = Paint.Style.STROKE
                    strokeWidth = 2.2f
                }
                canvas.drawCircle(cx, cy, 25f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
                canvas.drawCircle(cx, cy, 22f, fillPaint)
                canvas.drawCircle(cx, cy, 22f, outerWhite)
            }
        }

        drawCategoryGlyph(canvas, cx, cy, category, glyphColor, isWarzone)
        return bmp
    }

    private fun glyphColorFor(category: BlipCategory, theme: MapTheme): Int {
        return when (theme.id) {
            GameMapThemes.WARZONE_TACTICAL.id -> when (category) {
                BlipCategory.STORE, BlipCategory.BANK -> Color.parseColor("#69F0AE") // Warzone Buy Station / Cash Green
                BlipCategory.HOSPITAL -> Color.parseColor("#FF5252")                 // Med / Revive Red
                BlipCategory.POLICE, BlipCategory.ARMORY -> Color.parseColor("#F5A623") // Stronghold / Loadout Gold
                BlipCategory.AIRPORT, BlipCategory.PARKING -> Color.parseColor("#00E5FF") // Exfil Cyan
                BlipCategory.FUEL, BlipCategory.GARAGE -> Color.parseColor("#FFD54F")
                else -> Color.parseColor("#E6F2E5")
            }
            GameMapThemes.VICE_NEON.id -> when (category) {
                BlipCategory.NIGHTLIFE, BlipCategory.CLOTHING -> Color.parseColor("#FF2A85")
                BlipCategory.BANK, BlipCategory.STORE -> Color.parseColor("#00F5D4")
                BlipCategory.HOSPITAL -> Color.parseColor("#FF4D6D")
                BlipCategory.POLICE -> Color.parseColor("#38BDF8")
                BlipCategory.FUEL, BlipCategory.GARAGE -> Color.parseColor("#FFB703")
                BlipCategory.AIRPORT, BlipCategory.LANDMARK -> Color.parseColor("#C77DFF")
                else -> Color.parseColor("#00E5FF")
            }
            else -> when (category) { // Los Santos Classic GTA V colors
                BlipCategory.HOSPITAL -> Color.parseColor("#FF4B4B")      // Red medical cross
                BlipCategory.BANK -> Color.parseColor("#4ADE80")          // Cash green $
                BlipCategory.POLICE -> Color.parseColor("#60A5FA")        // LSPD blue badge
                BlipCategory.GARAGE, BlipCategory.FUEL -> Color.parseColor("#FACC15") // LS Customs gold
                BlipCategory.NIGHTLIFE -> Color.parseColor("#E879F9")     // Club magenta
                BlipCategory.FOOD -> Color.parseColor("#FB923C")          // Burger Shot orange
                BlipCategory.SAFEHOUSE -> Color.parseColor("#4ADE80")     // Safehouse green
                BlipCategory.ARMORY -> Color.parseColor("#F87171")        // Ammu-Nation red
                else -> Color.WHITE
            }
        }
    }

    private fun drawCategoryGlyph(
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

        when (category) {
            BlipCategory.FUEL -> {
                // Fuel pump body + hose
                canvas.drawRoundRect(RectF(cx - 10f, cy - 12f, cx + 4f, cy + 12f), 3f, 3f, fill)
                val screenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.argb(220, 15, 18, 24) }
                canvas.drawRect(cx - 7f, cy - 9f, cx + 1f, cy - 2f, screenPaint)
                val hose = Path().apply {
                    moveTo(cx + 4f, cy - 5f)
                    lineTo(cx + 10f, cy - 5f)
                    lineTo(cx + 10f, cy + 7f)
                    lineTo(cx + 13f, cy + 7f)
                    lineTo(cx + 13f, cy - 9f)
                }
                canvas.drawPath(hose, stroke)
            }

            BlipCategory.GARAGE -> {
                // Wrench (Los Santos Customs / Vehicle Repair)
                val wrench = Path().apply {
                    moveTo(cx - 10f, cy + 10f)
                    lineTo(cx + 6f, cy - 6f)
                }
                stroke.strokeWidth = 5f
                canvas.drawPath(wrench, stroke)
                canvas.drawCircle(cx + 8f, cy - 8f, 6f, fill)
                canvas.drawCircle(cx + 10f, cy - 10f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.BLACK })
                canvas.drawCircle(cx - 10f, cy + 10f, 3.5f, fill)
            }

            BlipCategory.BANK -> {
                // Iconic GTA Dollar $ / Warzone Cash icon
                drawCenteredLetter(canvas, cx, cy, "$", color, 28f)
            }

            BlipCategory.HOSPITAL -> {
                // Bold medical cross +
                canvas.drawRoundRect(RectF(cx - 4.5f, cy - 13f, cx + 4.5f, cy + 13f), 2f, 2f, fill)
                canvas.drawRoundRect(RectF(cx - 13f, cy - 4.5f, cx + 13f, cy + 4.5f), 2f, 2f, fill)
            }

            BlipCategory.POLICE -> {
                // Police Shield / Stronghold Emblem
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
                canvas.drawCircle(cx, cy - 1f, 3.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.BLACK })
            }

            BlipCategory.FOOD -> {
                // Stylized Burger (Burger Shot / Diner)
                canvas.drawArc(RectF(cx - 12f, cy - 12f, cx + 12f, cy + 2f), 180f, 180f, true, fill)
                canvas.drawRoundRect(RectF(cx - 13f, cy - 2f, cx + 13f, cy + 3.5f), 2f, 2f, fill)
                canvas.drawRoundRect(RectF(cx - 11f, cy + 5.5f, cx + 11f, cy + 11f), 3f, 3f, fill)
            }

            BlipCategory.NIGHTLIFE -> {
                // Cocktail Martini Glass (Malibu Club / Bar)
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

            BlipCategory.STORE -> {
                if (isWarzone) {
                    // Iconic Warzone Buy Station Shopping Cart!
                    val cart = Path().apply {
                        moveTo(cx - 13f, cy - 9f)
                        lineTo(cx - 8f, cy - 9f)
                        lineTo(cx - 5f, cy + 4f)
                        lineTo(cx + 10f, cy + 4f)
                        lineTo(cx + 13f, cy - 5f)
                        lineTo(cx - 6f, cy - 5f)
                    }
                    canvas.drawPath(cart, stroke)
                    canvas.drawCircle(cx - 3f, cy + 10f, 3f, fill)
                    canvas.drawCircle(cx + 8f, cy + 10f, 3f, fill)
                } else {
                    // Classic GTA 24/7 Shopping Bag
                    canvas.drawRoundRect(RectF(cx - 10f, cy - 5f, cx + 10f, cy + 12f), 3f, 3f, fill)
                    canvas.drawArc(RectF(cx - 6f, cy - 13f, cx + 6f, cy - 1f), 180f, 180f, false, stroke)
                }
            }

            BlipCategory.CLOTHING -> {
                // GTA Clothing T-Shirt blip
                val shirt = Path().apply {
                    moveTo(cx - 5f, cy - 11f)
                    lineTo(cx + 5f, cy - 11f)
                    lineTo(cx + 13f, cy - 5f)
                    lineTo(cx + 10f, cy + 1f)
                    lineTo(cx + 7f, cy - 1f)
                    lineTo(cx + 7f, cy + 12f)
                    lineTo(cx - 7f, cy + 12f)
                    lineTo(cx - 7f, cy - 1f)
                    lineTo(cx - 10f, cy + 1f)
                    lineTo(cx - 13f, cy - 5f)
                    close()
                }
                canvas.drawPath(shirt, fill)
            }

            BlipCategory.GYM -> {
                // Dumbbell (GTA Gym / Sports)
                canvas.drawLine(cx - 11f, cy, cx + 11f, cy, stroke)
                canvas.drawRoundRect(RectF(cx - 13f, cy - 8f, cx - 7f, cy + 8f), 2f, 2f, fill)
                canvas.drawRoundRect(RectF(cx + 7f, cy - 8f, cx + 13f, cy + 8f), 2f, 2f, fill)
            }

            BlipCategory.SAFEHOUSE -> {
                // Iconic GTA Safehouse House blip
                val roof = Path().apply {
                    moveTo(cx, cy - 13f)
                    lineTo(cx + 13f, cy - 1f)
                    lineTo(cx - 13f, cy - 1f)
                    close()
                }
                canvas.drawPath(roof, fill)
                canvas.drawRect(cx - 9f, cy - 1f, cx + 9f, cy + 12f, fill)
                canvas.drawRect(cx - 3f, cy + 4f, cx + 3f, cy + 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.BLACK })
            }

            BlipCategory.AIRPORT -> {
                // Jet Airplane (LSIA / Vice Intl / Warzone Exfil)
                val jet = Path().apply {
                    moveTo(cx, cy - 14f)
                    lineTo(cx + 3f, cy - 4f)
                    lineTo(cx + 14f, cy + 2f)
                    lineTo(cx + 14f, cy + 5f)
                    lineTo(cx + 3f, cy + 3f)
                    lineTo(cx + 3f, cy + 10f)
                    lineTo(cx + 7f, cy + 13f)
                    lineTo(cx + 7f, cy + 15f)
                    lineTo(cx, cy + 13f)
                    lineTo(cx - 7f, cy + 15f)
                    lineTo(cx - 7f, cy + 13f)
                    lineTo(cx - 3f, cy + 10f)
                    lineTo(cx - 3f, cy + 3f)
                    lineTo(cx - 14f, cy + 5f)
                    lineTo(cx - 14f, cy + 2f)
                    lineTo(cx - 3f, cy - 4f)
                    close()
                }
                canvas.drawPath(jet, fill)
            }

            BlipCategory.ARMORY -> {
                // Crosshair Target (Ammu-Nation / Warzone Loadout Drop)
                canvas.drawCircle(cx, cy, 9f, stroke)
                canvas.drawLine(cx, cy - 14f, cx, cy - 5f, stroke)
                canvas.drawLine(cx, cy + 5f, cx, cy + 14f, stroke)
                canvas.drawLine(cx - 14f, cy, cx - 5f, cy, stroke)
                canvas.drawLine(cx + 5f, cy, cx + 14f, cy, stroke)
                canvas.drawCircle(cx, cy, 2.5f, fill)
            }

            BlipCategory.LANDMARK -> {
                // 5-Point Star (Mission / Landmark / POI)
                val star = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 13f else 5.5f
                    val angle = Math.toRadians((i * 36 - 90).toDouble())
                    val x = cx + (r * kotlin.math.cos(angle)).toFloat()
                    val y = cy + (r * kotlin.math.sin(angle)).toFloat()
                    if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                }
                star.close()
                canvas.drawPath(star, fill)
            }

            BlipCategory.PARKING -> {
                drawCenteredLetter(canvas, cx, cy, "P", color, 24f)
            }

            BlipCategory.DEFAULT -> {
                // Clean tactical diamond dot
                val diamond = Path().apply {
                    moveTo(cx, cy - 9f)
                    lineTo(cx + 9f, cy)
                    lineTo(cx, cy + 9f)
                    lineTo(cx - 9f, cy)
                    close()
                }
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
