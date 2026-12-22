package com.gamenav.auto

import com.gamenav.auto.core.theme.GameMapThemes
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThemeStyleValidationTest {

    @Test
    fun allGameStyleJsonFiles_areValidMapLibreV8StylesWithOpenFreeMap() {
        val assetsRoot = File("src/main/assets")
        assertTrue("Assets folder should exist at ${assetsRoot.absolutePath}", assetsRoot.exists())

        GameMapThemes.ALL.forEach { theme ->
            val file = File(assetsRoot, theme.styleAssetPath)
            assertTrue("Missing style file for ${theme.id}: ${file.absolutePath}", file.exists())

            val style = JSONObject(file.readText())
            assertEquals("Style version must be 8 for ${theme.id}", 8, style.getInt("version"))
            assertTrue("Glyphs URL missing in ${theme.id}", style.getString("glyphs").contains("tiles.openfreemap.org"))

            val sources = style.getJSONObject("sources")
            val omt = sources.getJSONObject("openmaptiles")
            assertEquals("vector", omt.getString("type"))
            assertEquals("https://tiles.openfreemap.org/planet", omt.getString("url"))

            val layers = style.getJSONArray("layers")
            assertTrue("Expected rich layer stack (>= 15 layers) in ${theme.id}", layers.length() >= 15)

            var hasBackground = false
            var hasWater = false
            var hasBuilding3d = false
            var hasMotorway = false
            for (i in 0 until layers.length()) {
                val layer = layers.getJSONObject(i)
                assertNotNull(layer.optString("id"))
                when (layer.optString("id")) {
                    "background" -> hasBackground = true
                    "water" -> hasWater = true
                    "building-3d" -> hasBuilding3d = true
                    "road-motorway" -> hasMotorway = true
                }
            }
            assertTrue("Missing background in ${theme.id}", hasBackground)
            assertTrue("Missing water in ${theme.id}", hasWater)
            assertTrue("Missing 3D buildings in ${theme.id}", hasBuilding3d)
            assertTrue("Missing motorway in ${theme.id}", hasMotorway)
        }
    }
}
