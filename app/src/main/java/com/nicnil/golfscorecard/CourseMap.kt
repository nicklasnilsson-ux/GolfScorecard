package com.nicnil.golfscorecard

import android.content.Context

/** Typer av kartobjekt, i den ordning de ritas (underst först). */
enum class FeatureKind(val key: String) {
    BOUNDARY("boundary"),
    WATER("water"),
    FAIRWAY("fairway"),
    TEE("tee"),
    BUNKER("bunker"),
    GREEN("green"),
    PATH("path");

    val isLine: Boolean get() = this == PATH
}

/** Ett kartobjekt. Ytor ritas med even-odd, så att inre ringar blir urklipp. */
data class MapFeature(val kind: FeatureKind, val rings: List<List<LatLng>>)

/**
 * Tolkar kartfilen (assets/course_map.txt, genererad av tools/generate_course_geo.py).
 * Rader: `<typ> lat,lon lat,lon ... [| lat,lon ...]`. Tomma rader och rader som börjar med # ignoreras,
 * liksom okända typer.
 */
fun parseCourseMap(text: String): List<MapFeature> {
    val kinds = FeatureKind.entries.associateBy { it.key }
    return text.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") }
        .mapNotNull { line ->
            val kind = kinds[line.substringBefore(' ')] ?: return@mapNotNull null
            val rings = line.substringAfter(' ').split('|').map { ring ->
                ring.trim().split(' ').filter { it.isNotEmpty() }.map { pair ->
                    val (lat, lon) = pair.split(',')
                    LatLng(lat.toDouble(), lon.toDouble())
                }
            }.filter { it.size >= 2 }
            if (rings.isEmpty()) null else MapFeature(kind, rings)
        }
        .sortedBy { it.kind.ordinal }
        .toList()
}

object CourseMapData {
    @Volatile
    private var cached: List<MapFeature>? = null

    /** Läser kartdatan en gång och håller den i minnet. */
    fun load(context: Context): List<MapFeature> = cached ?: synchronized(this) {
        cached ?: context.assets.open("course_map.txt").bufferedReader().use { parseCourseMap(it.readText()) }
            .also { cached = it }
    }
}
