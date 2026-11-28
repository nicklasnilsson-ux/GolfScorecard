package com.nicnil.golfscorecard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoTest {

    @Test
    fun distanceMeters_matchesKnownDistances() {
        // En breddgrad ≈ 111,2 km.
        assertEquals(111_195.0, distanceMeters(LatLng(55.0, 13.0), LatLng(56.0, 13.0)), 50.0)
        assertEquals(0.0, distanceMeters(LatLng(55.6, 13.07), LatLng(55.6, 13.07)), 1e-9)
        // 0,001 grad longitud på 55,6° N ≈ 62,9 m.
        assertEquals(62.9, distanceMeters(LatLng(55.6, 13.070), LatLng(55.6, 13.071)), 0.2)
    }

    @Test
    fun distancesFrom_roundsToWholeMeters() {
        val green = GreenGeo(
            front = LatLng(55.6010, 13.07),
            center = LatLng(55.6011, 13.07),
            back = LatLng(55.6012, 13.07)
        )
        val distances = green.distancesFrom(LatLng(55.6, 13.07))
        assertEquals(111, distances.front)
        assertEquals(122, distances.center)
        assertEquals(133, distances.back)
    }

    @Test
    fun everyCourseHoleHasAGreen() {
        COURSES.forEach { course ->
            assertEquals(course.id, course.holeCount, course.physicalHoleNumbers.size)
            repeat(course.holeCount) { hole ->
                assertNotNull("${course.id} hål ${hole + 1}", course.greenFor(hole))
            }
        }
    }

    @Test
    fun greensHaveFrontCenterBackInLineAndPlausibleDepth() {
        assertEquals(27, CourseGeo.greens.size)
        CourseGeo.greens.forEach { (hole, green) ->
            val frontToBack = distanceMeters(green.front, green.back)
            val viaCenter = distanceMeters(green.front, green.center) + distanceMeters(green.center, green.back)
            assertTrue("hål $hole: greendjup $frontToBack m", frontToBack in 8.0..50.0)
            assertEquals("hål $hole: mitt ligger på linjen fram–bak", frontToBack, viaCenter, 0.5)
        }
    }

    @Test
    fun physicalHolesFollowCourseNames() {
        assertEquals((19..27).toList() + (1..9).toList(), courseById("18_19_09")!!.physicalHoleNumbers)
        assertEquals((10..18).toList(), courseById("9_10_18")!!.physicalHoleNumbers)
    }
}
