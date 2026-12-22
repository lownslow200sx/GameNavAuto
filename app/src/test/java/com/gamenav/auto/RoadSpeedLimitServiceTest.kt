package com.gamenav.auto

import com.gamenav.auto.core.model.DistanceUnit
import com.gamenav.auto.core.network.RoadSpeedLimitService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadSpeedLimitServiceTest {

    private val service = RoadSpeedLimitService()

    @Test
    fun parseMaxSpeedTag_handlesMphKmhAndRegionalTags() {
        val (mph1, kmh1) = service.parseMaxSpeedTag("35 mph")
        assertEquals(35, mph1)
        assertEquals(55, kmh1)

        val (mph2, kmh2) = service.parseMaxSpeedTag("80")
        assertEquals(50, mph2)
        assertEquals(80, kmh2)

        val (mph3, kmh3) = service.parseMaxSpeedTag("US:motorway")
        assertEquals(65, mph3)
        assertEquals(105, kmh3)
    }

    @Test
    fun parseOverpassResponse_prioritizesMajorRoadWithExplicitSpeedLimit() {
        val sampleJson = """
            {
              "elements": [
                {
                  "type": "way",
                  "id": 1,
                  "tags": { "highway": "footway", "name": "Sidewalk" }
                },
                {
                  "type": "way",
                  "id": 2,
                  "tags": { "highway": "service", "name": "Alley" }
                },
                {
                  "type": "way",
                  "id": 3,
                  "tags": { "highway": "primary", "name": "Collins Avenue", "maxspeed": "35 mph" }
                }
              ]
            }
        """.trimIndent()

        val info = service.parseOverpassResponse(sampleJson)
        assertNotNull(info)
        assertEquals("Collins Avenue", info!!.roadName)
        assertEquals(35, info.displayLimit(DistanceUnit.IMPERIAL))
        assertEquals(55, info.displayLimit(DistanceUnit.METRIC))
        assertFalse(info.isEstimated)
    }

    @Test
    fun parseOverpassResponse_fallsBackToHighwayClassEstimateWhenMaxspeedMissing() {
        val sampleJson = """
            {
              "elements": [
                {
                  "type": "way",
                  "id": 10,
                  "tags": { "highway": "residential", "name": "Palm Street" }
                }
              ]
            }
        """.trimIndent()

        val info = service.parseOverpassResponse(sampleJson)
        assertNotNull(info)
        assertEquals("Palm Street", info!!.roadName)
        assertEquals(25, info.displayLimit(DistanceUnit.IMPERIAL))
        assertEquals(40, info.displayLimit(DistanceUnit.METRIC))
        assertTrue(info.isEstimated)
    }
}
