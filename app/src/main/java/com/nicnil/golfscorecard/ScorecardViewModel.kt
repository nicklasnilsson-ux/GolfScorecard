package com.nicnil.golfscorecard

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle

data class Player(
    val id: Long,
    /** Namnet som det skrivs i fältet. Tomt betyder att det förvalda namnet används. */
    val name: String,
    val handicapIndexText: String
)

/** Namnet som visas: det inskrivna namnet, eller det förvalda om fältet är tomt. */
fun Player.displayName(index: Int): String = name.trim().ifEmpty { defaultPlayerName(index) }

enum class Screen { LIST, SETUP, SCORE, DISTANCE, SUMMARY }

/** En åtgärd som kan ångras via snackbaren. */
data class UndoEvent(val message: String, val undo: () -> Unit, val id: Long = System.nanoTime())

private val FALLBACK_HANDICAP = parseHandicapIndex(DEFAULT_HANDICAP_TEXT)!!

/**
 * Appens tillstånd och logik: sparade scorekort, aktivt kort med spelare och slag, samt navigering.
 * Navigering och aktivt kort sparas i [SavedStateHandle] så att appen hamnar rätt även efter att
 * systemet har avslutat processen i bakgrunden.
 */
class ScorecardViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository = ScorecardRepository(application)
    private val playerDefaults = PlayerDefaults(application)

    val scorecards = mutableStateListOf<Scorecard>()
    val players = mutableStateListOf<Player>()

    // Slag per spelar-id, så att slagen följer spelaren även när andra spelare läggs till/tas bort.
    private val strokesByPlayerId = mutableStateMapOf<Long, List<Int>>()

    var screen by mutableStateOf(savedState.get<String>(KEY_SCREEN)?.let(Screen::valueOf) ?: Screen.LIST)
        private set
    var courseId by mutableStateOf(savedState.get<String>(KEY_COURSE) ?: COURSES.first().id)
        private set
    var tee by mutableStateOf(savedState.get<String>(KEY_TEE) ?: DEFAULT_TEE)
        private set
    var activeScorecardId by mutableStateOf(savedState.get<Long>(KEY_ACTIVE))
        private set
    var distanceHoleIndex by mutableStateOf(savedState.get<Int>(KEY_DISTANCE_HOLE) ?: 0)
        private set

    /** Senaste åtgärden som kan ångras; visas som snackbar. */
    var undoEvent by mutableStateOf<UndoEvent?>(null)
        private set

    init {
        scorecards.addAll(repository.loadAll().sortedByDescending { it.createdAt })
        loadPlayers(scorecards.firstOrNull { it.id == activeScorecardId })
    }

    val course: CourseSetup get() = courseById(courseId) ?: COURSES.first()
    val activeScorecard: Scorecard? get() = scorecards.firstOrNull { it.id == activeScorecardId }
    val hasRegisteredStrokes: Boolean
        get() = players.any { p -> strokesByPlayerId[p.id].orEmpty().any { it != 0 } }
    val allHandicapsValid: Boolean get() = players.all { parseHandicapIndex(it.handicapIndexText) != null }

    val playerNames: List<String> get() = players.mapIndexed { index, p -> p.displayName(index) }
    val handicapIndexes: List<Double>
        get() = players.map { parseHandicapIndex(it.handicapIndexText) ?: FALLBACK_HANDICAP }
    val strokesByPlayer: List<List<Int>> get() = players.map { strokesFor(it.id) }

    /** Första hålet där någon spelare saknar slag (för att skrolla dit), eller 0. */
    val firstUnplayedHoleIndex: Int
        get() {
            val all = strokesByPlayer
            return (0 until course.holeCount).firstOrNull { hole -> all.any { it[hole] == 0 } } ?: 0
        }

    // ---- Navigering ----

    fun navigate(to: Screen) {
        screen = to
        savedState[KEY_SCREEN] = to.name
    }

    /** Bakåt i flödet: avstånd/scorekort → slag → inställningar → lista. */
    fun back() = navigate(
        when (screen) {
            Screen.DISTANCE, Screen.SUMMARY -> Screen.SCORE
            Screen.SCORE -> Screen.SETUP
            Screen.SETUP, Screen.LIST -> Screen.LIST
        }
    )

    fun showDistance(holeIndex: Int) {
        setDistanceHole(holeIndex)
        navigate(Screen.DISTANCE)
    }

    fun setDistanceHole(holeIndex: Int) {
        distanceHoleIndex = holeIndex.coerceIn(0, course.holeCount - 1)
        savedState[KEY_DISTANCE_HOLE] = distanceHoleIndex
    }

    // ---- Lista ----

    fun newScorecard() {
        setActive(null)
        loadPlayers(null)
        navigate(Screen.SETUP)
    }

    /** Öppnar ett kort: avslutade visas som scorekort, pågående i slagregistreringen. */
    fun openScorecard(card: Scorecard) {
        setCourse(courseById(card.courseId)?.id ?: courseId)
        setTeeValue(card.tee)
        loadPlayers(card)
        setActive(card.id)
        navigate(
            when {
                !allHandicapsValid -> Screen.SETUP // Ogiltigt handicap måste rättas innan poäng kan räknas.
                card.isCompleted -> Screen.SUMMARY
                else -> Screen.SCORE
            }
        )
    }

    fun deleteScorecard(card: Scorecard) {
        val index = scorecards.indexOfFirst { it.id == card.id }
        if (index < 0) return
        scorecards.removeAt(index)
        save()
        val wasActive = activeScorecardId == card.id
        if (wasActive) setActive(null)
        undoEvent = UndoEvent("Scorekortet ${card.name} togs bort", undo = {
            scorecards.add(index.coerceAtMost(scorecards.size), card)
            save()
            if (wasActive) setActive(card.id)
        })
    }

    // ---- Inställningar ----

    fun selectCourse(id: String) {
        if (hasRegisteredStrokes) return
        setCourse(id)
        persistActive()
    }

    fun selectTee(value: String) {
        setTeeValue(value)
        persistActive()
    }

    fun setPlayerName(index: Int, value: String) {
        players[index] = players[index].copy(name = value)
        if (index == 0) rememberOwnPlayer()
        persistActive()
    }

    fun setPlayerHandicapText(index: Int, value: String) {
        players[index] = players[index].copy(handicapIndexText = value)
        if (index == 0) rememberOwnPlayer()
        persistActive()
    }

    fun adjustPlayerHandicap(index: Int, delta: Double) {
        val current = parseHandicapIndex(players[index].handicapIndexText) ?: FALLBACK_HANDICAP
        val next = (current + delta).coerceIn(MIN_HANDICAP_INDEX, MAX_HANDICAP_INDEX)
        setPlayerHandicapText(index, formatHandicap(next))
    }

    fun addPlayer() {
        val nextId = (players.maxOfOrNull { it.id } ?: 0L) + 1
        players.add(Player(nextId, defaultPlayerName(players.size), DEFAULT_HANDICAP_TEXT))
        persistActive()
    }

    fun removePlayer(index: Int) {
        if (index <= 0 || index >= players.size) return
        val playersBefore = players.toList()
        val removed = players.removeAt(index)
        val removedStrokes = strokesByPlayerId.remove(removed.id)
        val removedName = removed.displayName(index)
        renumberDefaultNames()
        persistActive()
        undoEvent = UndoEvent("$removedName togs bort", undo = {
            players.clear()
            players.addAll(playersBefore)
            if (removedStrokes != null) strokesByPlayerId[removed.id] = removedStrokes
            persistActive()
        })
    }

    fun startRound() {
        if (!allHandicapsValid) return
        if (activeScorecard == null) createScorecard() else persistActive()
        navigate(Screen.SCORE)
    }

    // ---- Slag ----

    fun setStrokes(playerIndex: Int, holeIndex: Int, value: Int) {
        val playerId = players[playerIndex].id
        strokesByPlayerId[playerId] = strokesFor(playerId).toMutableList().also { it[holeIndex] = value }
        persistActive()
    }

    /** Markerar rundan som avslutad och visar scorekortet. */
    fun finishRound() {
        val index = scorecards.indexOfFirst { it.id == activeScorecardId }
        if (index >= 0 && !scorecards[index].isCompleted) {
            scorecards[index] = scorecards[index].copy(completedAt = System.currentTimeMillis())
            save()
        }
        navigate(Screen.SUMMARY)
    }

    /** Gör en avslutad runda pågående igen. */
    fun resumeRound() {
        val index = scorecards.indexOfFirst { it.id == activeScorecardId }
        if (index >= 0 && scorecards[index].isCompleted) {
            scorecards[index] = scorecards[index].copy(completedAt = null)
            save()
        }
    }

    fun clearUndo(event: UndoEvent) {
        if (undoEvent?.id == event.id) undoEvent = null
    }

    // ---- Internt ----

    private fun strokesFor(playerId: Long): List<Int> {
        val stored = strokesByPlayerId[playerId].orEmpty()
        return List(course.holeCount) { stored.getOrElse(it) { 0 } }
    }

    private fun setActive(id: Long?) {
        activeScorecardId = id
        savedState[KEY_ACTIVE] = id
    }

    private fun setCourse(id: String) {
        courseId = id
        savedState[KEY_COURSE] = id
    }

    private fun setTeeValue(value: String) {
        tee = value
        savedState[KEY_TEE] = value
    }

    private fun newOwnPlayer() = Player(
        id = 1L,
        name = playerDefaults.ownName ?: defaultPlayerName(0),
        handicapIndexText = playerDefaults.ownHandicapText ?: DEFAULT_HANDICAP_TEXT
    )

    private fun loadPlayers(card: Scorecard?) {
        players.clear()
        strokesByPlayerId.clear()
        card?.players?.forEach { p ->
            players.add(Player(p.id, p.name, p.handicapIndexText))
            strokesByPlayerId[p.id] = p.strokes
        }
        if (players.isEmpty()) players.add(newOwnPlayer())
    }

    private fun buildScorecard(existing: Scorecard?, id: Long, name: String, createdAt: Long) = Scorecard(
        id = id,
        name = name,
        createdAt = createdAt,
        courseId = courseId,
        tee = tee,
        players = players.mapIndexed { index, p ->
            SavedPlayer(p.id, p.displayName(index), p.handicapIndexText, strokesFor(p.id))
        },
        completedAt = existing?.completedAt
    )

    /** Sparar aktuellt scorekort om ett sådant finns. */
    private fun persistActive() {
        val index = scorecards.indexOfFirst { it.id == activeScorecardId }
        if (index < 0) return
        val existing = scorecards[index]
        scorecards[index] = buildScorecard(existing, existing.id, existing.name, existing.createdAt)
        save()
    }

    private fun createScorecard() {
        val now = System.currentTimeMillis()
        val card = buildScorecard(null, now, scorecardNameFor(now), now)
        scorecards.add(0, card)
        setActive(card.id)
        save()
    }

    private fun save() = repository.saveAll(scorecards)

    /** Numrerar om automatiska namn ("Spelare 3" → "Spelare 2"); egna namn lämnas orörda. */
    private fun renumberDefaultNames() {
        players.forEachIndexed { index, player ->
            if (isDefaultPlayerName(player.name) && player.name != defaultPlayerName(index)) {
                players[index] = player.copy(name = defaultPlayerName(index))
            }
        }
    }

    private fun rememberOwnPlayer() {
        val own = players.firstOrNull() ?: return
        playerDefaults.ownName = own.name.trim().ifEmpty { null }
        if (parseHandicapIndex(own.handicapIndexText) != null) {
            playerDefaults.ownHandicapText = own.handicapIndexText
        }
    }

    private companion object {
        const val KEY_SCREEN = "screen"
        const val KEY_COURSE = "course"
        const val KEY_TEE = "tee"
        const val KEY_ACTIVE = "active"
        const val KEY_DISTANCE_HOLE = "distanceHole"
    }
}
