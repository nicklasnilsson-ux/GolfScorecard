package com.nicnil.golfscorecard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedPlayer(
    val id: Long,
    val name: String,
    val handicapIndexText: String,
    val strokes: List<Int>
)

data class Scorecard(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val courseId: String,
    val tee: String,
    val players: List<SavedPlayer>,
    /** Tidpunkt då rundan avslutades, eller null om den pågår. */
    val completedAt: Long? = null
) {
    val isCompleted: Boolean get() = completedAt != null
}

fun scorecardNameFor(timestamp: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(timestamp))

/** Kommer ihåg det egna namnet och handicapet ("Jag") till nästa nya scorekort. */
class PlayerDefaults(context: Context) {
    private val prefs = context.getSharedPreferences("player_defaults", Context.MODE_PRIVATE)

    var ownName: String?
        get() = prefs.getString("own_name", null)
        set(value) = prefs.edit().putString("own_name", value).apply()

    var ownHandicapText: String?
        get() = prefs.getString("own_handicap", null)
        set(value) = prefs.edit().putString("own_handicap", value).apply()
}

/** Sparar alla scorekort som JSON i appens privata lagring. */
class ScorecardRepository(context: Context) {
    private val file = File(context.filesDir, "scorecards.json")

    fun loadAll(): List<Scorecard> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveAll(scorecards: List<Scorecard>) {
        val array = JSONArray()
        scorecards.forEach { array.put(toJson(it)) }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(array.toString())
        if (!tmp.renameTo(file)) {
            file.writeText(array.toString())
            tmp.delete()
        }
    }

    private fun toJson(card: Scorecard): JSONObject = JSONObject().apply {
        put("id", card.id)
        put("name", card.name)
        put("createdAt", card.createdAt)
        put("courseId", card.courseId)
        put("tee", card.tee)
        card.completedAt?.let { put("completedAt", it) }
        put("players", JSONArray().apply {
            card.players.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("handicapIndexText", p.handicapIndexText)
                    put("strokes", JSONArray(p.strokes))
                })
            }
        })
    }

    private fun fromJson(obj: JSONObject): Scorecard {
        val playersJson = obj.getJSONArray("players")
        val players = (0 until playersJson.length()).map { i ->
            val p = playersJson.getJSONObject(i)
            val strokesJson = p.getJSONArray("strokes")
            SavedPlayer(
                id = p.getLong("id"),
                name = p.getString("name"),
                handicapIndexText = p.getString("handicapIndexText"),
                strokes = (0 until strokesJson.length()).map { strokesJson.getInt(it) }
            )
        }
        return Scorecard(
            id = obj.getLong("id"),
            name = obj.getString("name"),
            createdAt = obj.getLong("createdAt"),
            courseId = obj.getString("courseId"),
            tee = obj.getString("tee"),
            players = players,
            completedAt = if (obj.has("completedAt")) obj.getLong("completedAt") else null
        )
    }
}
