package com.gamenav.auto

import com.gamenav.auto.core.model.GeoPoint
import com.gamenav.auto.core.model.ManeuverType
import com.gamenav.auto.core.model.SearchPlace
import com.gamenav.auto.core.network.OsrmRoutingService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OsrmRoutingServiceTest {

    private val service = OsrmRoutingService()

    @Test
    fun parseOsrmResponse_parsesPrimaryAndStepsCorrectly() {
        val sampleJson = """
            {
              "code": "Ok",
              "routes": [
                {
                  "distance": 1240.5,
                  "duration": 185.0,
                  "geometry": {
                    "type": "LineString",
                    "coordinates": [[-80.1304, 25.7826], [-80.1320, 25.7826], [-80.1320, 25.7860]]
                  },
                  "legs": [
                    {
                      "summary": "Ocean Dr, Collins Ave",
                      "steps": [
                        {
                          "name": "Ocean Dr",
                          "distance": 420.0,
                          "duration": 60.0,
                          "maneuver": {
                            "type": "depart",
                            "modifier": "north",
                            "location": [-80.1304, 25.7826]
                          }
                        },
                        {
                          "name": "Collins Ave",
                          "distance": 820.5,
                          "duration": 125.0,
                          "maneuver": {
                            "type": "turn",
                            "modifier": "right",
                            "location": [-80.1320, 25.7826]
                          }
                        },
                        {
                          "name": "Collins Ave",
                          "distance": 0.0,
                          "duration": 0.0,
                          "maneuver": {
                            "type": "arrive",
                            "location": [-80.1320, 25.7860]
                          }
                        }
                      ]
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val dest = SearchPlace("d1", "Star Island", "Miami Beach", GeoPoint(25.7860, -80.1320))
        val routes = service.parseOsrmResponse(sampleJson, dest)

        assertEquals(1, routes.size)
        val route = routes.first()
        assertEquals("Ocean Dr, Collins Ave", route.summary)
        assertEquals(3, route.geometry.size)
        assertEquals(3, route.steps.size)
        assertEquals(ManeuverType.DEPART, route.steps[0].maneuverType)
        assertEquals(ManeuverType.RIGHT, route.steps[1].maneuverType)
        assertEquals("Turn right onto Collins Ave", route.steps[1].instruction)
        assertEquals(ManeuverType.ARRIVE, route.steps[2].maneuverType)
        assertTrue(route.steps[2].instruction.contains("Star Island"))
    }
}
