package com.nicnil.golfscorecard

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLng(val lat: Double, val lon: Double)

/** Greenens fram-, mitt- och bakkant längs spelriktningen. */
data class GreenGeo(val front: LatLng, val center: LatLng, val back: LatLng)

data class GreenDistances(val front: Int, val center: Int, val back: Int)

/** Avstånd till green längs hålets spellinje och fågelvägen. */
data class HoleDistances(val alongHole: GreenDistances, val direct: GreenDistances)

private const val EARTH_RADIUS_METERS = 6371008.8

/** Längre från spellinjen än så här räknas avståndet fågelvägen. */
const val MAX_DISTANCE_FROM_HOLE_LINE_METERS = 60.0

/** Avstånd i meter mellan två punkter (haversine). */
fun distanceMeters(a: LatLng, b: LatLng): Double {
    val lat1 = Math.toRadians(a.lat)
    val lat2 = Math.toRadians(b.lat)
    val dLat = lat2 - lat1
    val dLon = Math.toRadians(b.lon - a.lon)
    val h = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * EARTH_RADIUS_METERS * atan2(sqrt(h), sqrt(1 - h))
}

/** Platt projektion i meter (x österut, y norrut) kring en referenspunkt — exakt nog inom en golfbana. */
class LocalProjection(private val origin: LatLng) {
    private val metersPerDegree = Math.PI / 180 * EARTH_RADIUS_METERS
    private val cosLat = cos(Math.toRadians(origin.lat))

    fun toXY(p: LatLng): Pair<Double, Double> =
        Pair((p.lon - origin.lon) * metersPerDegree * cosLat, (p.lat - origin.lat) * metersPerDegree)

    fun toLatLng(x: Double, y: Double): LatLng =
        LatLng(origin.lat + y / metersPerDegree, origin.lon + x / (metersPerDegree * cosLat))
}

private fun distanceToSegment(p: Pair<Double, Double>, a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
    val dx = b.first - a.first
    val dy = b.second - a.second
    val lengthSquared = dx * dx + dy * dy
    val t = if (lengthSquared == 0.0) 0.0 else
        (((p.first - a.first) * dx + (p.second - a.second) * dy) / lengthSquared).coerceIn(0.0, 1.0)
    return hypot(p.first - (a.first + t * dx), p.second - (a.second + t * dy))
}

/**
 * Avstånd från [position] till [target] längs hålets spellinje.
 *
 * Spelaren knyts till närmaste segment på spellinjen; avståndet går sedan via de brytpunkter
 * som ligger framför (t.ex. ett dogleg) och därifrån till målet. När inga brytpunkter är kvar
 * blir det fågelvägen. Spellinjens sista punkt (vid green) ersätts av [target].
 * Står spelaren långt från spellinjen (t.ex. på ett annat hål) används fågelvägen.
 */
fun distanceAlongHole(position: LatLng, holeLine: List<LatLng>, target: LatLng): Double {
    if (holeLine.size < 3) return distanceMeters(position, target)
    val projection = LocalProjection(target)
    val p = projection.toXY(position)
    val points = holeLine.map(projection::toXY)
    var closestSegment = 0
    var closestDistance = Double.MAX_VALUE
    for (i in 0 until points.size - 1) {
        val d = distanceToSegment(p, points[i], points[i + 1])
        if (d < closestDistance) {
            closestDistance = d
            closestSegment = i
        }
    }
    if (closestDistance > MAX_DISTANCE_FROM_HOLE_LINE_METERS) return distanceMeters(position, target)
    var total = 0.0
    var from = position
    for (via in holeLine.subList(closestSegment + 1, holeLine.size - 1)) {
        total += distanceMeters(from, via)
        from = via
    }
    return total + distanceMeters(from, target)
}

private fun Double.roundToMeters(): Int = Math.round(this).toInt()

fun GreenGeo.distancesFrom(position: LatLng): GreenDistances = GreenDistances(
    front = distanceMeters(position, front).roundToMeters(),
    center = distanceMeters(position, center).roundToMeters(),
    back = distanceMeters(position, back).roundToMeters()
)

fun GreenGeo.distancesAlongHole(position: LatLng, holeLine: List<LatLng>): GreenDistances = GreenDistances(
    front = distanceAlongHole(position, holeLine, front).roundToMeters(),
    center = distanceAlongHole(position, holeLine, center).roundToMeters(),
    back = distanceAlongHole(position, holeLine, back).roundToMeters()
)

fun holeDistances(position: LatLng, green: GreenGeo, holeLine: List<LatLng>?): HoleDistances {
    val direct = green.distancesFrom(position)
    val along = if (holeLine != null) green.distancesAlongHole(position, holeLine) else direct
    return HoleDistances(alongHole = along, direct = direct)
}

/** Greenen för ett hål på en slinga (holeIndex 0-baserat), eller null om bandata saknas. */
fun CourseSetup.greenFor(holeIndex: Int): GreenGeo? =
    physicalHoleNumbers.getOrNull(holeIndex)?.let { CourseGeo.greens[it] }

/** Spellinjen för ett hål på en slinga (holeIndex 0-baserat), eller null om bandata saknas. */
fun CourseSetup.holeLineFor(holeIndex: Int): List<LatLng>? =
    physicalHoleNumbers.getOrNull(holeIndex)?.let { CourseGeo.holeLines[it] }

/** Spellinjen från vald tee: linjens första punkt ersätts av teens position. */
fun CourseSetup.holeLineFor(holeIndex: Int, tee: String): List<LatLng>? {
    val line = holeLineFor(holeIndex) ?: return null
    val teePosition = teesFor(holeIndex)[tee] ?: return line
    return listOf(teePosition) + line.drop(1)
}

/** Alla tee-positioner för ett hål, t.ex. "57" → position. */
fun CourseSetup.teesFor(holeIndex: Int): Map<String, LatLng> =
    physicalHoleNumbers.getOrNull(holeIndex)?.let { CourseGeo.tees[it] }.orEmpty()

/** Hållängd i meter från en tee enligt scorekortet. */
fun CourseSetup.lengthFor(holeIndex: Int, tee: String): Int? =
    physicalHoleNumbers.getOrNull(holeIndex)?.let { CourseGeo.teeLengths[it]?.get(tee) }
