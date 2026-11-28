package com.nicnil.golfscorecard

import kotlin.math.round

/**
 * Banvärden från Malmö-Burlöv GK:s slopetabeller (herr).
 * Spelhcp / banhcp (WHS): HI × (Slope/113) + (Course Rating − Par), avrundat till närmaste heltal.
 */
object CourseRatings {

    private val teeOrder = listOf("61", "57", "53", "48")

    data class TeeStats(val courseRating: Double, val slope: Int)

    /** courseId → tee 61, 57, 53, 48 i den ordningen */
    private val byCourse: Map<String, List<TeeStats>> = mapOf(
        "18_1_18" to listOf(
            TeeStats(71.8, 136),
            TeeStats(70.3, 133),
            TeeStats(67.8, 130),
            TeeStats(66.1, 124)
        ),
        "18_10_27" to listOf(
            TeeStats(72.9, 137),
            TeeStats(70.4, 132),
            TeeStats(68.6, 129),
            TeeStats(65.9, 123)
        ),
        "18_19_09" to listOf(
            TeeStats(72.1, 132),
            TeeStats(69.7, 127),
            TeeStats(68.6, 124),
            TeeStats(65.4, 118)
        ),
        "9_1_9" to listOf(
            TeeStats(70.9, 129),
            TeeStats(69.4, 126),
            TeeStats(67.8, 123),
            TeeStats(65.5, 118)
        ),
        "9_10_18" to listOf(
            TeeStats(72.4, 142),
            TeeStats(70.9, 138),
            TeeStats(68.0, 132),
            TeeStats(66.4, 128)
        ),
        "9_19_27" to listOf(
            TeeStats(73.3, 133),
            TeeStats(69.9, 127),
            TeeStats(69.2, 125),
            TeeStats(65.3, 118)
        )
    )

    private val parByCourse: Map<String, Int> = mapOf(
        "18_1_18" to 71,
        "18_10_27" to 72,
        "18_19_09" to 71,
        "9_1_9" to 70,
        "9_10_18" to 72,
        "9_19_27" to 72
    )

    /**
     * Spelhcp / banhcp (SHCP) för rundan: HI × (Slope/113) + (CR − Par), avrundat [WHS].
     * Gäller både 9- och 18-håls slingor med respektive banvärden i slopetabellen (samma som t.ex. OnTag med fullt index).
     */
    fun playingHandicap(courseId: String, teeKey: String, handicapIndex: Double): Int {
        val tees = byCourse[courseId] ?: return 0
        val par = parByCourse[courseId] ?: return 0
        val idx = teeOrder.indexOf(teeKey).coerceAtLeast(0)
        val t = tees.getOrElse(idx) { tees.first() }
        val raw = handicapIndex * (t.slope / 113.0) + (t.courseRating - par)
        return round(raw).toInt()
    }
}
