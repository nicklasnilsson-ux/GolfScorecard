package com.nicnil.golfscorecard

data class CourseSetup(
    val id: String,
    val categoryLabel: String,
    val name: String,
    val holeCount: Int,
    val parPerHole: List<Int>,
    /** Hål-HCP (slagindex) enligt klubbens scorekort för vald slinga. */
    val holeStrokeIndex: List<Int>,
    /** Index som används i slagfördelningen (på denna bana = officiellt hål-HCP). */
    val strokeAllocationIndexPerHole: List<Int>,
    /** Skala för slagfördelning, t.ex. 18 när index följer 1–18 även på 9 hål. */
    val strokeAllocationScale: Int
)

val TEE_OPTIONS = listOf("61", "57", "53", "48")
const val DEFAULT_TEE = "57"

/** Malmö Burlöv GK — par och HCP enligt Golf i Skåne / klubbens 27-håls scorekort (herr). */
val COURSES: List<CourseSetup> = run {
    // 1–18: scorekort 1–18. 10–27 resp. 19–09: egna 18-håls kort med SI 1–18 per kombination.
    val si1_18 = listOf(1, 17, 7, 3, 9, 11, 5, 15, 13, 10, 18, 2, 8, 16, 6, 14, 4, 12)
    val par1_18 = listOf(4, 5, 4, 3, 4, 3, 4, 4, 4, 4, 4, 4, 3, 5, 4, 4, 3, 5)

    val si10_27 = listOf(9, 17, 1, 7, 15, 5, 13, 3, 11, 6, 14, 4, 16, 18, 12, 2, 10, 8)
    val par10_27 = listOf(4, 4, 4, 3, 5, 4, 4, 3, 5, 4, 4, 3, 4, 4, 5, 5, 3, 4)

    val si19_09First9 = listOf(5, 13, 3, 15, 17, 11, 1, 9, 7)
    val par19_27 = listOf(4, 4, 3, 4, 4, 5, 5, 3, 4)
    val si19_09Last9 = listOf(2, 18, 8, 4, 10, 12, 6, 16, 14)
    val par1_9 = listOf(4, 5, 4, 3, 4, 3, 4, 4, 4)

    val si10_18 = si1_18.slice(9..17)
    val par10_18 = par1_18.slice(9..17)
    val si19_27 = si10_27.slice(9..17)

    listOf(
        CourseSetup("9_1_9", "9 hål", "1-9", 9, par1_9, si1_18.slice(0..8), si1_18.slice(0..8), 18),
        CourseSetup("9_10_18", "9 hål", "10-18", 9, par10_18, si10_18, si10_18, 18),
        CourseSetup("9_19_27", "9 hål", "19-27", 9, par19_27, si19_27, si19_27, 18),
        CourseSetup("18_1_18", "18 hål", "1-18", 18, par1_18, si1_18, si1_18, 18),
        CourseSetup("18_10_27", "18 hål", "10-27", 18, par10_27, si10_27, si10_27, 18),
        CourseSetup(
            "18_19_09",
            "18 hål",
            "19-09",
            18,
            par19_27 + par1_9,
            si19_09First9 + si19_09Last9,
            si19_09First9 + si19_09Last9,
            18
        )
    )
}

fun courseById(id: String): CourseSetup? = COURSES.firstOrNull { it.id == id }
