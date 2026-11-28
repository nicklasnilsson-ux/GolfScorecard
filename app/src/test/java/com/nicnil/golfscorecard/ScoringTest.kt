package com.nicnil.golfscorecard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringTest {

    @Test
    fun parseHandicapIndex_acceptsDotCommaAndPlusHandicap() {
        assertEquals(18.0, parseHandicapIndex("18.0")!!, 0.0)
        assertEquals(18.4, parseHandicapIndex("18,4")!!, 0.0)
        assertEquals(-2.0, parseHandicapIndex("-2")!!, 0.0)
        assertEquals(54.0, parseHandicapIndex(" 54 ")!!, 0.0)
    }

    @Test
    fun parseHandicapIndex_rejectsInvalidAndOutOfRange() {
        assertNull(parseHandicapIndex(""))
        assertNull(parseHandicapIndex("1..5"))
        assertNull(parseHandicapIndex("-"))
        assertNull(parseHandicapIndex("54.1"))
        assertNull(parseHandicapIndex("-10.5"))
    }

    @Test
    fun formatHandicap_alwaysUsesDotAndOneDecimal() {
        assertEquals("18.0", formatHandicap(18.0))
        assertEquals("20.7", formatHandicap(20.69))
        assertEquals("-1.5", formatHandicap(-1.5))
    }

    @Test
    fun strokesReceived_distributesFromIndexOne() {
        // Spelhcp 20 över 18 index: index 1–2 får 2 slag, övriga 1.
        assertEquals(2, strokesReceivedForHole(20, 1, 18))
        assertEquals(2, strokesReceivedForHole(20, 2, 18))
        assertEquals(1, strokesReceivedForHole(20, 3, 18))
        assertEquals(1, strokesReceivedForHole(20, 18, 18))
        assertEquals(0, strokesReceivedForHole(5, 6, 18))
        assertEquals(1, strokesReceivedForHole(5, 5, 18))
    }

    @Test
    fun strokesReceived_plusHandicapGivesBackOnEasiestHolesFirst() {
        // Spelhcp +2: slag ges tillbaka på index 18 och 17, inte på de svåraste hålen.
        assertEquals(-1, strokesReceivedForHole(-2, 18, 18))
        assertEquals(-1, strokesReceivedForHole(-2, 17, 18))
        assertEquals(0, strokesReceivedForHole(-2, 16, 18))
        assertEquals(0, strokesReceivedForHole(-2, 1, 18))
    }

    @Test
    fun stablefordPoints_countsNetScore() {
        // Par 4 med ett extraslag: brutto 4 = netto birdie = 3 poäng.
        assertEquals(3, stablefordPoints(4, 4, 18, 10, 18))
        // Brutto 5 = netto par = 2 poäng.
        assertEquals(2, stablefordPoints(5, 4, 18, 10, 18))
        // Utan extraslag: brutto 4 = par = 2 poäng.
        assertEquals(2, stablefordPoints(4, 4, 0, 10, 18))
    }

    @Test
    fun stablefordPoints_zeroForUnplayedPickupAndVeryHighScores() {
        assertEquals(0, stablefordPoints(0, 4, 18, 10, 18))
        assertEquals(0, stablefordPoints(STROKES_PICKUP, 4, 18, 10, 18))
        assertEquals(0, stablefordPoints(12, 4, 18, 10, 18))
    }

    @Test
    fun calculateRound_countsPickupAsNetDoubleBogey() {
        val course = courseById("9_10_18")!!
        val handicapIndex = 18.0
        val playingHandicap = CourseRatings.playingHandicap(course.id, "57", handicapIndex)
        val strokes = listOf(STROKES_PICKUP) + List(course.holeCount - 1) { 0 }

        val result = calculateRound(course, "57", handicapIndex, strokes)

        val expectedPickupStrokes = course.parPerHole[0] + 2 + course.strokesReceived(playingHandicap, 0)
        assertEquals(playingHandicap, result.playingHandicap)
        assertEquals(expectedPickupStrokes, result.totalStrokes)
        assertEquals(0, result.totalPoints)
    }

    @Test
    fun calculateRound_sumsStrokesAndPoints() {
        val course = courseById("9_1_9")!!
        val strokes = course.parPerHole
        val result = calculateRound(course, "57", 0.0, strokes)
        assertEquals(course.parPerHole.sum(), result.totalStrokes)
        val expectedPoints = course.parPerHole.indices.sumOf { course.holePoints(result.playingHandicap, it, strokes[it]) }
        assertEquals(expectedPoints, result.totalPoints)
    }

    @Test
    fun calculateRound_treatsMissingHolesAsUnplayed() {
        val course = courseById("18_1_18")!!
        val result = calculateRound(course, "57", 18.0, listOf(5))
        assertEquals(5, result.totalStrokes)
    }

    @Test
    fun defaultPlayerNames_followPattern() {
        assertEquals("Jag", defaultPlayerName(0))
        assertEquals("Spelare 2", defaultPlayerName(1))
        assertEquals("Spelare 4", defaultPlayerName(3))
    }

    @Test
    fun isDefaultPlayerName_onlyMatchesAutomaticNames() {
        assertTrue(isDefaultPlayerName("Jag"))
        assertTrue(isDefaultPlayerName("Spelare 3"))
        assertFalse(isDefaultPlayerName("Anna"))
        assertFalse(isDefaultPlayerName("Spelare"))
        assertFalse(isDefaultPlayerName("Jagge"))
        assertFalse(isDefaultPlayerName(""))
    }

    @Test
    fun courses_haveConsistentHoleData() {
        COURSES.forEach { course ->
            assertEquals(course.id, course.holeCount, course.parPerHole.size)
            assertEquals(course.id, course.holeCount, course.holeStrokeIndex.size)
            assertEquals(course.id, course.holeCount, course.strokeAllocationIndexPerHole.size)
        }
    }
}
