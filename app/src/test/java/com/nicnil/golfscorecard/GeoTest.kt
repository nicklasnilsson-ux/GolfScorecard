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

    /** L-format hål i meter: tee (0,0) → brytpunkt (0,200) → green (100,200). */
    private val origin = LocalProjection(LatLng(55.6, 13.07))
    private fun m(x: Double, y: Double) = origin.toLatLng(x, y)
    private val doglegLine = listOf(m(0.0, 0.0), m(0.0, 200.0), m(100.0, 200.0))

    @Test
    fun distanceAlongHole_followsDoglegFromTee() {
        assertEquals(300.0, distanceAlongHole(m(0.0, 0.0), doglegLine, m(100.0, 200.0)), 0.5)
        assertEquals(150.0, distanceAlongHole(m(0.0, 150.0), doglegLine, m(100.0, 200.0)), 0.5)
    }

    @Test
    fun distanceAlongHole_isDirectAfterTheBend() {
        assertEquals(50.0, distanceAlongHole(m(50.0, 200.0), doglegLine, m(100.0, 200.0)), 0.5)
        // I ruffen bredvid andra segmentet: rakt mot green.
        val fromRough = m(40.0, 230.0)
        assertEquals(
            distanceMeters(fromRough, m(100.0, 200.0)),
            distanceAlongHole(fromRough, doglegLine, m(100.0, 200.0)),
            0.01
        )
    }

    @Test
    fun distanceAlongHole_isNeverShorterThanDirect() {
        val target = m(100.0, 200.0)
        listOf(m(-30.0, 20.0), m(10.0, 120.0), m(-20.0, 190.0), m(60.0, 180.0)).forEach { p ->
            assertTrue(distanceAlongHole(p, doglegLine, target) >= distanceMeters(p, target) - 0.01)
        }
    }

    @Test
    fun distanceAlongHole_farFromHoleLineIsDirect() {
        val farAway = m(-120.0, 60.0)
        assertEquals(
            distanceMeters(farAway, m(100.0, 200.0)),
            distanceAlongHole(farAway, doglegLine, m(100.0, 200.0)),
            0.01
        )
    }

    @Test
    fun distanceAlongHole_straightHoleEqualsDirect() {
        val straight = listOf(m(0.0, 0.0), m(0.0, 300.0))
        val p = m(20.0, 100.0)
        assertEquals(distanceMeters(p, m(0.0, 300.0)), distanceAlongHole(p, straight, m(0.0, 300.0)), 0.01)
    }

    @Test
    fun localProjection_roundTrips() {
        val p = LatLng(55.6151, 13.0712)
        val (x, y) = origin.toXY(p)
        val back = origin.toLatLng(x, y)
        assertEquals(p.lat, back.lat, 1e-9)
        assertEquals(p.lon, back.lon, 1e-9)
    }

    @Test
    fun everyHoleHasAHoleLineEndingAtItsGreen() {
        assertEquals(27, CourseGeo.holeLines.size)
        CourseGeo.holeLines.forEach { (hole, line) ->
            assertTrue("hål $hole", line.size >= 2)
            assertTrue("hål $hole", distanceMeters(line.last(), CourseGeo.greens.getValue(hole).center) < 15)
        }
    }

    @Test
    fun teesArePlacedAtScorecardLengths() {
        val course = COURSES.first { it.id == "18_1_18" }
        val courses = listOf(course, courseById("18_19_09")!!)
        assertEquals(27, CourseGeo.tees.size)
        courses.forEach { c ->
            repeat(c.holeCount) { hole ->
                val green = c.greenFor(hole)!!
                TEE_OPTIONS.forEach { tee ->
                    val length = c.lengthFor(hole, tee)!!
                    val line = c.holeLineFor(hole, tee)!!
                    val measured = distanceAlongHole(line.first(), line, green.center)
                    assertEquals("${c.id} hål ${hole + 1} tee $tee", length.toDouble(), measured, 16.0)
                }
            }
        }
    }

    @Test
    fun longerTeesAreFartherFromTheGreen() {
        CourseGeo.teeLengths.forEach { (hole, lengths) ->
            val ordered = TEE_OPTIONS.map { lengths.getValue(it) }
            assertEquals("hål $hole", ordered.sortedDescending(), ordered)
        }
    }

    @Test
    fun physicalHolesFollowCourseNames() {
        assertEquals((19..27).toList() + (1..9).toList(), courseById("18_19_09")!!.physicalHoleNumbers)
        assertEquals((10..18).toList(), courseById("9_10_18")!!.physicalHoleNumbers)
    }
}
