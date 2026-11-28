package com.nicnil.golfscorecard

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLng(val lat: Double, val lon: Double)

/** Greenens fram-, mitt- och bakkant längs spelriktningen. */
data class GreenGeo(val front: LatLng, val center: LatLng, val back: LatLng)

data class GreenDistances(val front: Int, val center: Int, val back: Int)

private const val EARTH_RADIUS_METERS = 6371008.8

/** Avstånd i meter mellan två punkter (haversine). */
fun distanceMeters(a: LatLng, b: LatLng): Double {
    val lat1 = Math.toRadians(a.lat)
    val lat2 = Math.toRadians(b.lat)
    val dLat = lat2 - lat1
    val dLon = Math.toRadians(b.lon - a.lon)
    val h = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * EARTH_RADIUS_METERS * atan2(sqrt(h), sqrt(1 - h))
}

fun GreenGeo.distancesFrom(position: LatLng): GreenDistances = GreenDistances(
    front = Math.round(distanceMeters(position, front)).toInt(),
    center = Math.round(distanceMeters(position, center)).toInt(),
    back = Math.round(distanceMeters(position, back)).toInt()
)

/** Greenen för ett hål på en slinga (holeIndex 0-baserat), eller null om bandata saknas. */
fun CourseSetup.greenFor(holeIndex: Int): GreenGeo? =
    physicalHoleNumbers.getOrNull(holeIndex)?.let { CourseGeo.greens[it] }
