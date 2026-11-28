package com.nicnil.golfscorecard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CourseMapTest {

    @Test
    fun parse_readsKindsRingsAndSkipsCommentsAndUnknownKinds() {
        val features = parseCourseMap(
            """
            # kommentar
            green 55.1,13.1 55.2,13.2 55.1,13.3 55.1,13.1
            fairway 55.0,13.0 55.0,13.5 55.5,13.5 55.0,13.0 | 55.1,13.1 55.1,13.2 55.2,13.2 55.1,13.1
            okand 55.0,13.0 55.1,13.1

            path 55.0,13.0 55.1,13.1
            """.trimIndent()
        )
        assertEquals(listOf(FeatureKind.FAIRWAY, FeatureKind.GREEN, FeatureKind.PATH), features.map { it.kind })
        assertEquals(2, features.first { it.kind == FeatureKind.FAIRWAY }.rings.size)
        assertEquals(LatLng(55.1, 13.1), features.first { it.kind == FeatureKind.GREEN }.rings[0][0])
    }

    @Test
    fun bundledMapContainsTheCourse() {
        val features = parseCourseMap(File("src/main/assets/course_map.txt").readText())
        val counts = features.groupingBy { it.kind }.eachCount()
        assertEquals(1, counts[FeatureKind.BOUNDARY])
        assertEquals(27, counts[FeatureKind.GREEN])
        assertTrue((counts[FeatureKind.FAIRWAY] ?: 0) >= 27)
        assertTrue((counts[FeatureKind.BUNKER] ?: 0) > 50)
        assertTrue((counts[FeatureKind.WATER] ?: 0) > 5)
        // Alla greener ligger nära en mittpunkt i CourseGeo.
        CourseGeo.greens.values.forEach { green ->
            assertTrue(features.any { f ->
                f.kind == FeatureKind.GREEN && f.rings[0].any { distanceMeters(it, green.center) < 40 }
            })
        }
    }
}
