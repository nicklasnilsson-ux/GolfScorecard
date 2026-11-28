package com.nicnil.golfscorecard

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Värde som betyder att spelaren har satt streck på hålet. */
const val STROKES_PICKUP = -1

const val MIN_HANDICAP_INDEX = -10.0
const val MAX_HANDICAP_INDEX = 54.0
const val DEFAULT_HANDICAP_TEXT = "18.0"

/** Tolkar ett handicapindex ("18.0", "18,5", "-2"). Returnerar null om texten inte är ett giltigt värde. */
fun parseHandicapIndex(text: String): Double? {
    val value = text.replace(',', '.').trim().toDoubleOrNull() ?: return null
    if (value.isNaN() || value < MIN_HANDICAP_INDEX || value > MAX_HANDICAP_INDEX) return null
    return value
}

fun formatHandicap(value: Double): String {
    val rounded = (value * 10.0).roundToInt() / 10.0
    return String.format(Locale.ROOT, "%.1f", rounded)
}

/**
 * Slag från spelhcp fördelas efter officiellt hålindex (1 = första extra slaget).
 * För Malmö-Burlöv 9-hål i OnTag används fortfarande indexskalan 1–18 på scorekortet,
 * så vi fördelar slag över 18 indexsteg även på 9-hålsrundan.
 *
 * Plushandicap (negativt spelhcp) ger tillbaka slag med början på det lättaste hålet (högsta index), enligt WHS.
 */
fun strokesReceivedForHole(
    playingHandicap: Int,
    strokeAllocationIndex: Int,
    strokeAllocationScale: Int
): Int {
    if (strokeAllocationScale <= 0) return 0
    val clampedIndex = strokeAllocationIndex.coerceIn(1, strokeAllocationScale)
    val absoluteHandicap = abs(playingHandicap)
    val baseStrokes = absoluteHandicap / strokeAllocationScale
    val remainder = absoluteHandicap % strokeAllocationScale
    return if (playingHandicap >= 0) {
        baseStrokes + if (clampedIndex <= remainder) 1 else 0
    } else {
        -(baseStrokes + if (clampedIndex > strokeAllocationScale - remainder) 1 else 0)
    }
}

fun stablefordPoints(
    grossStrokes: Int,
    par: Int,
    playingHandicap: Int,
    strokeAllocationIndex: Int,
    strokeAllocationScale: Int
): Int {
    if (grossStrokes <= 0) return 0
    val strokesReceived = strokesReceivedForHole(playingHandicap, strokeAllocationIndex, strokeAllocationScale)
    // WHS: max hålscore (nettodubbelbogey) = par + 2 + mottagna slag på hålet — sänker poäng vid mycket höga brutto.
    val adjustedGross = if (strokesReceived >= 0) {
        minOf(grossStrokes, par + 2 + strokesReceived)
    } else {
        grossStrokes
    }
    val netStrokes = adjustedGross - strokesReceived
    return (2 + par - netStrokes).coerceAtLeast(0)
}

fun CourseSetup.strokesReceived(playingHandicap: Int, holeIndex: Int): Int =
    strokesReceivedForHole(playingHandicap, strokeAllocationIndexPerHole[holeIndex], strokeAllocationScale)

fun CourseSetup.holePoints(playingHandicap: Int, holeIndex: Int, strokes: Int): Int =
    stablefordPoints(
        grossStrokes = strokes,
        par = parPerHole[holeIndex],
        playingHandicap = playingHandicap,
        strokeAllocationIndex = strokeAllocationIndexPerHole[holeIndex],
        strokeAllocationScale = strokeAllocationScale
    )

/** Slag som räknas i slagsumman. Streck räknas som nettodubbelbogey (par + 2 + erhållna slag), enligt WHS. */
fun CourseSetup.strokesForTotal(playingHandicap: Int, holeIndex: Int, strokes: Int): Int {
    if (strokes != STROKES_PICKUP) return strokes
    return parPerHole[holeIndex] + 2 + strokesReceived(playingHandicap, holeIndex).coerceAtLeast(0)
}

data class RoundResult(
    val playingHandicap: Int,
    val totalStrokes: Int,
    val totalPoints: Int
)

fun calculateRound(course: CourseSetup, tee: String, handicapIndex: Double, strokes: List<Int>): RoundResult {
    val playingHandicap = CourseRatings.playingHandicap(course.id, tee, handicapIndex)
    val holes = 0 until course.holeCount
    val holeStrokes = { hole: Int -> strokes.getOrElse(hole) { 0 } }
    return RoundResult(
        playingHandicap = playingHandicap,
        totalStrokes = holes.sumOf { course.strokesForTotal(playingHandicap, it, holeStrokes(it)) },
        totalPoints = holes.sumOf { course.holePoints(playingHandicap, it, holeStrokes(it)) }
    )
}

/** Förvalda spelarnamn: "Jag", "Spelare 2", "Spelare 3" … */
fun defaultPlayerName(index: Int): String = if (index == 0) "Jag" else "Spelare ${index + 1}"

private val autoNameRegex = Regex("""Jag|Spelare \d+""")

/** Sant om namnet är ett automatiskt namn som ska numreras om när spelare läggs till eller tas bort. */
fun isDefaultPlayerName(name: String): Boolean = autoNameRegex.matches(name.trim())
