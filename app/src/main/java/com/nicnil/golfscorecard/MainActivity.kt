package com.nicnil.golfscorecard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicnil.golfscorecard.ui.theme.GolfScorecardTheme
import com.nicnil.golfscorecard.ui.theme.GolfTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GolfScorecardTheme {
                GolfScorecardScreen()
            }
        }
    }
}

private data class Player(
    val id: Long,
    /** Namnet som det skrivs i fältet. Tomt betyder att det förvalda namnet används. */
    val name: String,
    val handicapIndexText: String
)

/** Namnet som visas: det inskrivna namnet, eller det förvalda om fältet är tomt. */
private fun Player.displayName(index: Int): String = name.trim().ifEmpty { defaultPlayerName(index) }

private const val SCREEN_LIST = "list"
private const val SCREEN_SETUP = "setup"
private const val SCREEN_SCORE = "score"
private const val SCREEN_DISTANCE = "distance"
private const val SCREEN_SUMMARY = "summary"

@Composable
private fun GolfScorecardScreen() {
    val context = LocalContext.current
    val repository = remember { ScorecardRepository(context.applicationContext) }
    val playerDefaults = remember { PlayerDefaults(context.applicationContext) }
    var selectedCourseId by rememberSaveable { mutableStateOf(COURSES.first().id) }
    var selectedTee by rememberSaveable { mutableStateOf(DEFAULT_TEE) }
    var currentScreen by rememberSaveable { mutableStateOf(SCREEN_LIST) }
    var activeScorecardId by rememberSaveable { mutableStateOf<Long?>(null) }
    var distanceHoleIndex by rememberSaveable { mutableStateOf(0) }

    val savedScorecards = remember {
        mutableStateListOf<Scorecard>().apply {
            addAll(repository.loadAll().sortedByDescending { it.createdAt })
        }
    }
    val players = remember { mutableStateListOf<Player>() }
    // Slag per spelar-id, så att slagen följer spelaren även när andra spelare läggs till/tas bort.
    val strokesByPlayerId = remember { mutableStateMapOf<Long, List<Int>>() }

    fun newOwnPlayer() = Player(
        id = 1L,
        name = playerDefaults.ownName ?: defaultPlayerName(0),
        handicapIndexText = playerDefaults.ownHandicapText ?: DEFAULT_HANDICAP_TEXT
    )

    fun loadIntoState(card: Scorecard?) {
        players.clear()
        strokesByPlayerId.clear()
        card?.players?.forEach { p ->
            players.add(Player(p.id, p.name, p.handicapIndexText))
            strokesByPlayerId[p.id] = p.strokes
        }
        if (players.isEmpty()) players.add(newOwnPlayer())
    }

    // Initiera (även efter t.ex. rotation, då aktivt scorekort återställs från lagringen).
    remember {
        loadIntoState(savedScorecards.firstOrNull { it.id == activeScorecardId })
        true
    }

    val selectedCourse = courseById(selectedCourseId) ?: COURSES.first()

    fun strokesFor(playerId: Long, holeCount: Int): List<Int> {
        val stored = strokesByPlayerId[playerId].orEmpty()
        return List(holeCount) { stored.getOrElse(it) { 0 } }
    }

    fun buildScorecard(id: Long, name: String, createdAt: Long): Scorecard = Scorecard(
        id = id,
        name = name,
        createdAt = createdAt,
        courseId = selectedCourseId,
        tee = selectedTee,
        players = players.mapIndexed { index, p ->
            SavedPlayer(p.id, p.displayName(index), p.handicapIndexText, strokesFor(p.id, selectedCourse.holeCount))
        }
    )

    /** Sparar aktuellt scorekort om ett sådant finns. */
    fun persistActive() {
        val id = activeScorecardId ?: return
        val index = savedScorecards.indexOfFirst { it.id == id }
        if (index < 0) return
        val existing = savedScorecards[index]
        savedScorecards[index] = buildScorecard(existing.id, existing.name, existing.createdAt)
        repository.saveAll(savedScorecards)
    }

    fun createScorecard() {
        val now = System.currentTimeMillis()
        val card = buildScorecard(now, scorecardNameFor(now), now)
        savedScorecards.add(0, card)
        activeScorecardId = card.id
        repository.saveAll(savedScorecards)
    }

    /** Numrerar om automatiska namn ("Spelare 3" → "Spelare 2"); egna namn lämnas orörda. */
    fun renumberDefaultNames() {
        players.forEachIndexed { index, player ->
            if (isDefaultPlayerName(player.name) && player.name != defaultPlayerName(index)) {
                players[index] = player.copy(name = defaultPlayerName(index))
            }
        }
    }

    fun rememberOwnPlayer() {
        val own = players.firstOrNull() ?: return
        playerDefaults.ownName = own.name.trim().ifEmpty { null }
        if (parseHandicapIndex(own.handicapIndexText) != null) {
            playerDefaults.ownHandicapText = own.handicapIndexText
        }
    }

    val activeScorecard = savedScorecards.firstOrNull { it.id == activeScorecardId }
    val hasRegisteredStrokes = players.any { p -> strokesByPlayerId[p.id].orEmpty().any { it != 0 } }
    val allHandicapsValid = players.all { parseHandicapIndex(it.handicapIndexText) != null }

    when (currentScreen) {
        SCREEN_LIST -> ScorecardListScreen(
            savedScorecards = savedScorecards,
            onNewScorecard = {
                activeScorecardId = null
                loadIntoState(null)
                currentScreen = SCREEN_SETUP
            },
            onOpenScorecard = { card ->
                selectedCourseId = courseById(card.courseId)?.id ?: selectedCourseId
                selectedTee = card.tee
                loadIntoState(card)
                activeScorecardId = card.id
                // Ogiltigt handicap måste rättas innan poäng kan räknas.
                currentScreen = if (players.all { parseHandicapIndex(it.handicapIndexText) != null }) {
                    SCREEN_SCORE
                } else {
                    SCREEN_SETUP
                }
            },
            onDeleteScorecard = { card ->
                savedScorecards.removeAll { it.id == card.id }
                repository.saveAll(savedScorecards)
                if (activeScorecardId == card.id) activeScorecardId = null
            }
        )
        SCREEN_SETUP -> {
            val backToList = { currentScreen = SCREEN_LIST }
            BackHandler(onBack = backToList)
            SetupScreen(
                selectedCourse = selectedCourse,
                selectedTee = selectedTee,
                players = players,
                courseLocked = hasRegisteredStrokes,
                canStart = allHandicapsValid,
                title = activeScorecard?.name ?: "Nytt scorekort",
                onBack = backToList,
                onCourseSelected = {
                    if (!hasRegisteredStrokes) {
                        selectedCourseId = it
                        persistActive()
                    }
                },
                onTeeSelected = { selectedTee = it; persistActive() },
                onPlayerNameChange = { playerIndex, value ->
                    players[playerIndex] = players[playerIndex].copy(name = value)
                    if (playerIndex == 0) rememberOwnPlayer()
                    persistActive()
                },
                onPlayerHandicapTextChange = { playerIndex, value ->
                    players[playerIndex] = players[playerIndex].copy(handicapIndexText = value)
                    if (playerIndex == 0) rememberOwnPlayer()
                    persistActive()
                },
                onAdjustPlayerHandicap = { playerIndex, delta ->
                    val current = parseHandicapIndex(players[playerIndex].handicapIndexText)
                        ?: parseHandicapIndex(DEFAULT_HANDICAP_TEXT)!!
                    val next = (current + delta).coerceIn(MIN_HANDICAP_INDEX, MAX_HANDICAP_INDEX)
                    players[playerIndex] = players[playerIndex].copy(handicapIndexText = formatHandicap(next))
                    if (playerIndex == 0) rememberOwnPlayer()
                    persistActive()
                },
                onRemovePlayer = { playerIndex ->
                    if (playerIndex > 0 && playerIndex < players.size) {
                        val removed = players.removeAt(playerIndex)
                        strokesByPlayerId.remove(removed.id)
                        renumberDefaultNames()
                        persistActive()
                    }
                },
                onAddPlayerClick = {
                    val nextId = (players.maxOfOrNull { it.id } ?: 0L) + 1
                    players.add(Player(nextId, defaultPlayerName(players.size), DEFAULT_HANDICAP_TEXT))
                    persistActive()
                },
                onStartRound = {
                    if (allHandicapsValid) {
                        if (activeScorecard == null) createScorecard() else persistActive()
                        currentScreen = SCREEN_SCORE
                    }
                }
            )
        }
        SCREEN_SUMMARY -> {
            BackHandler { currentScreen = SCREEN_SCORE }
            SummaryScreen(
                title = activeScorecard?.name ?: "",
                course = selectedCourse,
                tee = selectedTee,
                playerNames = players.mapIndexed { index, p -> p.displayName(index) },
                handicapIndexes = players.map {
                    parseHandicapIndex(it.handicapIndexText) ?: parseHandicapIndex(DEFAULT_HANDICAP_TEXT)!!
                },
                strokesByPlayer = players.map { strokesFor(it.id, selectedCourse.holeCount) },
                onBack = { currentScreen = SCREEN_SCORE }
            )
        }
        SCREEN_DISTANCE -> {
            BackHandler { currentScreen = SCREEN_SCORE }
            DistanceScreen(
                course = selectedCourse,
                tee = selectedTee,
                holeIndex = distanceHoleIndex.coerceIn(0, selectedCourse.holeCount - 1),
                onHoleChange = { distanceHoleIndex = it.coerceIn(0, selectedCourse.holeCount - 1) },
                onBack = { currentScreen = SCREEN_SCORE }
            )
        }
        else -> {
            BackHandler { currentScreen = SCREEN_SETUP }
            ScoreScreen(
                course = selectedCourse,
                tee = selectedTee,
                playerNames = players.mapIndexed { index, p -> p.displayName(index) },
                handicapIndexes = players.map {
                    parseHandicapIndex(it.handicapIndexText) ?: parseHandicapIndex(DEFAULT_HANDICAP_TEXT)!!
                },
                strokesByPlayer = players.map { strokesFor(it.id, selectedCourse.holeCount) },
                onSetStrokes = { playerIndex, holeIndex, value ->
                    val playerId = players[playerIndex].id
                    strokesByPlayerId[playerId] = strokesFor(playerId, selectedCourse.holeCount)
                        .toMutableList()
                        .also { it[holeIndex] = value }
                    persistActive()
                },
                onShowDistance = { holeIndex ->
                    distanceHoleIndex = holeIndex
                    currentScreen = SCREEN_DISTANCE
                },
                onShowSummary = { currentScreen = SCREEN_SUMMARY },
                onBack = { currentScreen = SCREEN_SETUP }
            )
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SetupScreen(
    selectedCourse: CourseSetup,
    selectedTee: String,
    players: List<Player>,
    courseLocked: Boolean,
    canStart: Boolean,
    title: String,
    onCourseSelected: (String) -> Unit,
    onTeeSelected: (String) -> Unit,
    onPlayerNameChange: (Int, String) -> Unit,
    onPlayerHandicapTextChange: (Int, String) -> Unit,
    onAdjustPlayerHandicap: (Int, Double) -> Unit,
    onRemovePlayer: (Int) -> Unit,
    onAddPlayerClick: () -> Unit,
    onStartRound: () -> Unit,
    onBack: () -> Unit
) {
    val handicapControlHeight = 80.dp
    val focusManager = LocalFocusManager.current
    var playerPendingRemoval by remember { mutableStateOf<Int?>(null) }
    playerPendingRemoval?.let { index ->
        val player = players.getOrNull(index)
        if (player == null) {
            playerPendingRemoval = null
        } else {
            AlertDialog(
                onDismissRequest = { playerPendingRemoval = null },
                title = { DialogTitle("Ta bort spelare?") },
                text = {
                    DialogBodyText("${player.displayName(index)} tas bort, tillsammans med spelarens registrerade slag.")
                },
                confirmButton = {
                    DialogTextButton(
                        label = "Ta bort",
                        color = MaterialTheme.colorScheme.error,
                        onClick = {
                            onRemovePlayer(index)
                            playerPendingRemoval = null
                        }
                    )
                },
                dismissButton = {
                    DialogTextButton(label = "Avbryt", onClick = { playerPendingRemoval = null })
                }
            )
        }
    }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                navigationIcon = { BackButton(onBack) }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeading("Välj slinga")
            }
            item {
                CourseSectionedPicker(
                    selectedCourseId = selectedCourse.id,
                    locked = courseLocked,
                    onCourseSelected = onCourseSelected
                )
                if (courseLocked) {
                    Row(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Slingan är låst eftersom slag är registrerade.",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
            item {
                SectionHeading("Välj tee")
                Spacer(modifier = Modifier.height(8.dp))
                TeePicker(selectedTee = selectedTee, onTeeSelected = onTeeSelected)
            }
            item {
                HorizontalDivider(Modifier.padding(top = 4.dp), DividerDefaults.Thickness, DividerDefaults.color)
            }
            items(players.size, key = { players[it].id }) { index ->
                val player = players[index]
                val handicapIndex = parseHandicapIndex(player.handicapIndexText)
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = player.name,
                                onValueChange = { onPlayerNameChange(index, it) },
                                label = { Text("Namn") },
                                placeholder = { Text(defaultPlayerName(index)) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                trailingIcon = if (player.name.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { onPlayerNameChange(index, "") }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Rensa namn")
                                        }
                                    }
                                } else {
                                    null
                                },
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                modifier = Modifier.weight(1f)
                            )
                            if (index > 0) {
                                IconButton(onClick = { playerPendingRemoval = index }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Ta bort ${player.displayName(index)}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Exakt handicap",
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            OutlinedTextField(
                                value = player.handicapIndexText,
                                onValueChange = { new ->
                                    onPlayerHandicapTextChange(
                                        index,
                                        new.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' || ch == '-' }
                                    )
                                },
                                placeholder = { Text("Hcp") },
                                isError = handicapIndex == null,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(handicapControlHeight)
                                    .semantics { contentDescription = "Exakt handicap för ${player.displayName(index)}" },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            HandicapAdjustButton(
                                onTapAdjust = { onAdjustPlayerHandicap(index, -0.1) },
                                onHoldStepAdjust = { onAdjustPlayerHandicap(index, -0.5) },
                                iconRes = R.drawable.ic_minus,
                                contentDescription = "Minska handicap",
                                size = handicapControlHeight
                            )
                            HandicapAdjustButton(
                                onTapAdjust = { onAdjustPlayerHandicap(index, 0.1) },
                                onHoldStepAdjust = { onAdjustPlayerHandicap(index, 0.5) },
                                iconRes = R.drawable.ic_plus,
                                contentDescription = "Öka handicap",
                                size = handicapControlHeight
                            )
                        }
                        if (handicapIndex == null) {
                            Text(
                                text = "Ange ett handicap mellan ${MIN_HANDICAP_INDEX.toInt()} och ${MAX_HANDICAP_INDEX.toInt()}, t.ex. 18,4.",
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            val playingHandicap = CourseRatings.playingHandicap(selectedCourse.id, selectedTee, handicapIndex)
                            Text(
                                text = "Spelhandicap: $playingHandicap",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = onAddPlayerClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(text = "Lägg till spelare", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            item {
                Button(
                    onClick = onStartRound,
                    enabled = canStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Text(text = "Registrera slag", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
                if (!canStart) {
                    Text(
                        text = "Rätta handicap ovan för att fortsätta.",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScorecardListScreen(
    savedScorecards: List<Scorecard>,
    onNewScorecard: () -> Unit,
    onOpenScorecard: (Scorecard) -> Unit,
    onDeleteScorecard: (Scorecard) -> Unit
) {
    var scorecardPendingDelete by remember { mutableStateOf<Scorecard?>(null) }
    scorecardPendingDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { scorecardPendingDelete = null },
            title = { DialogTitle("Ta bort scorekort?") },
            text = { DialogBodyText("Scorekortet ${card.name} tas bort permanent.") },
            confirmButton = {
                DialogTextButton(
                    label = "Ta bort",
                    color = MaterialTheme.colorScheme.error,
                    onClick = {
                        onDeleteScorecard(card)
                        scorecardPendingDelete = null
                    }
                )
            },
            dismissButton = {
                DialogTextButton(label = "Avbryt", onClick = { scorecardPendingDelete = null })
            }
        )
    }

    Scaffold { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Golf Scorekort",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
            }
            item {
                Button(
                    onClick = onNewScorecard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Text(text = "Nytt scorekort", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            item {
                SectionHeading("Sparade scorekort", Modifier.padding(top = 8.dp))
            }
            if (savedScorecards.isEmpty()) {
                item {
                    Text(
                        "Inga sparade scorekort ännu.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(savedScorecards, key = { it.id }) { card ->
                val course = courseById(card.courseId)
                val results = course?.let {
                    card.players.map { p ->
                        val hcp = parseHandicapIndex(p.handicapIndexText) ?: parseHandicapIndex(DEFAULT_HANDICAP_TEXT)!!
                        p.name to calculateRound(it, card.tee, hcp, p.strokes).totalPoints
                    }
                }.orEmpty()
                OutlinedCard(
                    onClick = { onOpenScorecard(card) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .semantics(mergeDescendants = true) {}
                        ) {
                            Text(
                                text = card.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Slinga ${course?.name ?: card.courseId} · Tee ${card.tee} · ${card.players.size} spelare",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (results.isNotEmpty()) {
                                Text(
                                    text = results.joinToString("  ·  ") { (name, points) -> "$name $points p" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clearAndSetSemantics {
                                            contentDescription = results.joinToString(", ") { (name, points) ->
                                                "$name $points poäng"
                                            }
                                        }
                                )
                            }
                        }
                        IconButton(onClick = { scorecardPendingDelete = card }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Ta bort scorekort ${card.name}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandicapAdjustButton(
    onTapAdjust: () -> Unit,
    onHoldStepAdjust: () -> Unit,
    iconRes: Int,
    contentDescription: String,
    size: Dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var didAutoRepeat by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            didAutoRepeat = false
            delay(400)
            while (isPressed) {
                didAutoRepeat = true
                onHoldStepAdjust()
                delay(400)
            }
        } else {
            didAutoRepeat = false
        }
    }

    FilledTonalButton(
        onClick = {
            if (!didAutoRepeat) {
                onTapAdjust()
            }
        },
        modifier = Modifier.size(size),
        contentPadding = PaddingValues(0.dp),
        interactionSource = interactionSource
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription
        )
    }
}

private fun strokesLabel(strokes: Int): String = if (strokes == STROKES_PICKUP) "–" else strokes.toString()

private fun strokesSpoken(strokes: Int): String = when (strokes) {
    STROKES_PICKUP -> "streck"
    0 -> "inga slag registrerade"
    1 -> "1 slag"
    else -> "$strokes slag"
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ScoreScreen(
    course: CourseSetup,
    tee: String,
    playerNames: List<String>,
    handicapIndexes: List<Double>,
    strokesByPlayer: List<List<Int>>,
    onSetStrokes: (playerIndex: Int, holeIndex: Int, value: Int) -> Unit,
    onShowDistance: (holeIndex: Int) -> Unit,
    onShowSummary: () -> Unit,
    onBack: () -> Unit
) {
    val results = playerNames.indices.map { index ->
        calculateRound(course, tee, handicapIndexes[index], strokesByPlayer[index])
    }

    var pickerTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    pickerTarget?.let { (playerIndex, holeIndex) ->
        StrokesPickerDialog(
            title = "${playerNames[playerIndex]} – hål ${holeIndex + 1}",
            currentValue = strokesByPlayer[playerIndex][holeIndex],
            onSelect = { value ->
                onSetStrokes(playerIndex, holeIndex, value)
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Registrera slag")
                        Text(
                            text = "Slinga ${course.name} · Tee $tee",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    FilledTonalIconButton(onClick = onShowSummary, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.List,
                            contentDescription = "Visa scorekort"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            // En rad per spelare: namn och spelhcp till vänster, "Slag: X · Poäng: Y" till höger.
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                colors = CardDefaults.cardColors(containerColor = GolfTheme.accent.highlight),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    results.forEachIndexed { index, result ->
                        if (index > 0) {
                            HorizontalDivider(color = GolfTheme.accent.onHighlight.copy(alpha = 0.3f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .clearAndSetSemantics {
                                    contentDescription = "${playerNames[index]}, spelhandicap ${result.playingHandicap}, " +
                                        "${result.totalStrokes} slag, ${result.totalPoints} poäng"
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playerNames[index],
                                    color = GolfTheme.accent.onHighlight,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Spelhcp ${result.playingHandicap}",
                                    color = GolfTheme.accent.onHighlight.copy(alpha = 0.8f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                text = "Slag: ${result.totalStrokes}  ·  Poäng: ${result.totalPoints}",
                                color = GolfTheme.accent.onHighlight,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(course.holeCount) { holeIndex ->
                    HoleCard(
                        course = course,
                        holeIndex = holeIndex,
                        playerNames = playerNames,
                        playingHandicaps = results.map { it.playingHandicap },
                        strokesByPlayer = strokesByPlayer,
                        onStrokesClick = { playerIndex -> pickerTarget = playerIndex to holeIndex },
                        onShowDistance = { onShowDistance(holeIndex) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HoleCard(
    course: CourseSetup,
    holeIndex: Int,
    playerNames: List<String>,
    playingHandicaps: List<Int>,
    strokesByPlayer: List<List<Int>>,
    onStrokesClick: (playerIndex: Int) -> Unit,
    onShowDistance: () -> Unit
) {
    val holeNumber = holeIndex + 1
    val par = course.parPerHole[holeIndex]
    val strokeIndex = course.holeStrokeIndex[holeIndex]
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clearAndSetSemantics {
                            heading()
                            contentDescription = "Hål $holeNumber, index $strokeIndex, par $par"
                        },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$holeNumber",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Index $strokeIndex - Par $par",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (course.greenFor(holeIndex) != null) {
                    FilledTonalIconButton(
                        onClick = onShowDistance,
                        modifier = Modifier.padding(start = 8.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "Avstånd till green, hål $holeNumber"
                        )
                    }
                }
            }

            playerNames.forEachIndexed { playerIndex, name ->
                val strokes = strokesByPlayer[playerIndex][holeIndex]
                val playingHandicap = playingHandicaps[playerIndex]
                val received = course.strokesReceived(playingHandicap, holeIndex)
                val points = course.holePoints(playingHandicap, holeIndex, strokes)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            ExtraStrokesIndicator(received, Modifier.padding(start = 8.dp))
                        }
                        Text(
                            text = "Poäng: $points",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { onStrokesClick(playerIndex) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .semantics {
                                contentDescription = "$name, hål $holeNumber: ${strokesSpoken(strokes)}, " +
                                    "$points poäng. Tryck för att ändra."
                            },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = strokesLabel(strokes),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                }
            }
        }
    }
}

/** En prick per extraslag på hålet. Vid plushandicap visas antalet slag som ges tillbaka, t.ex. "−1". */
@Composable
private fun ExtraStrokesIndicator(strokesReceived: Int, modifier: Modifier = Modifier) {
    when {
        strokesReceived > 0 -> Row(
            modifier = modifier.clearAndSetSemantics {
                contentDescription = if (strokesReceived == 1) "1 extraslag" else "$strokesReceived extraslag"
            },
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            repeat(strokesReceived) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }
        }
        strokesReceived < 0 -> Text(
            text = "−${-strokesReceived}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.clearAndSetSemantics {
                contentDescription = "ger tillbaka ${-strokesReceived} slag"
            }
        )
    }
}

/** Väljare för 0–12 slag samt streck. */
@Composable
private fun StrokesPickerDialog(
    title: String,
    currentValue: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val options = (0..12).toList() + STROKES_PICKUP
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { value ->
                            val isPickup = value == STROKES_PICKUP
                            val isSelected = value == currentValue
                            val label = if (isPickup) "Streck" else value.toString()
                            // "Streck" får resten av raden så att texten får plats i full storlek.
                            val modifier = Modifier
                                .weight(if (isPickup) 3f else 1f)
                                .height(56.dp)
                                .semantics {
                                    contentDescription = if (isPickup) "Streck" else "$value slag"
                                    selected = isSelected
                                }
                            if (isSelected) {
                                Button(
                                    onClick = { onSelect(value) },
                                    modifier = modifier,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp)
                                ) { Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                            } else {
                                FilledTonalButton(
                                    onClick = { onSelect(value) },
                                    modifier = modifier,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp)
                                ) { Text(label, fontSize = 22.sp, fontWeight = FontWeight.SemiBold) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            DialogTextButton(label = "Avbryt", onClick = onDismiss)
        }
    )
}

@Composable
internal fun BackButton(onBack: () -> Unit) {
    FilledTonalIconButton(onClick = onBack) {
        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tillbaka")
    }
}

@Composable
private fun SectionHeading(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.semantics { heading() }
    )
}

/** Gemensamma dialogtexter i samma storlekar som resten av appen. */
@Composable
private fun DialogTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun DialogBodyText(text: String) {
    Text(text = text, fontSize = 18.sp, lineHeight = 26.sp)
}

@Composable
private fun DialogTextButton(
    label: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary
) {
    TextButton(onClick = onClick) {
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun TeePicker(
    selectedTee: String,
    onTeeSelected: (String) -> Unit
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TEE_OPTIONS.forEachIndexed { index, tee ->
            SegmentedButton(
                onClick = { onTeeSelected(tee) },
                selected = tee == selectedTee,
                icon = {},
                colors = pickerColors(),
                shape = SegmentedButtonDefaults.itemShape(index = index, count = TEE_OPTIONS.size),
                modifier = Modifier.semantics { contentDescription = "Tee $tee" }
            ) {
                Text(text = tee, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun CourseSectionedPicker(
    selectedCourseId: String,
    locked: Boolean,
    onCourseSelected: (String) -> Unit
) {
    val grouped = COURSES.groupBy { it.categoryLabel }
    val sectionOrder = listOf("9 hål", "18 hål")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        sectionOrder.forEach { section ->
            val sectionCourses = grouped[section].orEmpty()
            if (sectionCourses.isNotEmpty()) {
                Text(
                    text = section,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    sectionCourses.forEachIndexed { index, course ->
                        val isSelected = selectedCourseId == course.id
                        SegmentedButton(
                            selected = isSelected,
                            // Låst slinga: bara den valda slingan visas som aktiv.
                            enabled = !locked || isSelected,
                            icon = {},
                            colors = pickerColors(),
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = sectionCourses.size),
                            onClick = { onCourseSelected(course.id) },
                            modifier = Modifier.semantics { contentDescription = "Slinga ${course.name}, $section" }
                        ) {
                            Text(
                                text = course.name,
                                textAlign = TextAlign.Center,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun pickerColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primary,
    activeContentColor = MaterialTheme.colorScheme.onPrimary,
    inactiveContainerColor = MaterialTheme.colorScheme.surface,
    inactiveContentColor = MaterialTheme.colorScheme.onSurface,
    disabledActiveContainerColor = MaterialTheme.colorScheme.primary,
    disabledActiveContentColor = MaterialTheme.colorScheme.onPrimary,
    disabledInactiveContainerColor = MaterialTheme.colorScheme.surface,
    disabledInactiveContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledInactiveBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
)
