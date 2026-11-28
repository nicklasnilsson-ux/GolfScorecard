package com.nicnil.golfscorecard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nicnil.golfscorecard.ui.theme.GolfTheme

private fun strokesLabel(strokes: Int): String = if (strokes == STROKES_PICKUP) "–" else strokes.toString()

private fun strokesSpoken(strokes: Int): String = when (strokes) {
    STROKES_PICKUP -> "streck"
    0 -> "inga slag registrerade"
    1 -> "1 slag"
    else -> "$strokes slag"
}

@Composable
fun ScoreScreen(
    course: CourseSetup,
    tee: String,
    playerNames: List<String>,
    handicapIndexes: List<Double>,
    strokesByPlayer: List<List<Int>>,
    initialHoleIndex: Int,
    isCompleted: Boolean,
    onSetStrokes: (playerIndex: Int, holeIndex: Int, value: Int) -> Unit,
    onShowDistance: (holeIndex: Int) -> Unit,
    onShowSummary: () -> Unit,
    onFinishRound: () -> Unit,
    onBack: () -> Unit
) {
    val results = playerNames.indices.map { calculateRound(course, tee, handicapIndexes[it], strokesByPlayer[it]) }

    // Väljaren går vidare till nästa spelare på samma hål och stängs efter sista spelaren.
    var pickerTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    pickerTarget?.let { (playerIndex, holeIndex) ->
        StrokesPickerDialog(
            title = "${playerNames[playerIndex]} – hål ${holeIndex + 1}",
            currentValue = strokesByPlayer[playerIndex][holeIndex],
            onSelect = { value ->
                onSetStrokes(playerIndex, holeIndex, value)
                pickerTarget = if (playerIndex < playerNames.lastIndex) playerIndex + 1 to holeIndex else null
            },
            onDismiss = { pickerTarget = null }
        )
    }

    // Börja vid första ospelade hålet.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialHoleIndex)

    Scaffold(
        topBar = {
            AppTopBar(
                title = "Registrera slag",
                subtitle = "Slinga ${course.name} · Tee $tee",
                onBack = onBack,
                actions = {
                    FilledTonalIconButton(onClick = onShowSummary, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(imageVector = Icons.AutoMirrored.Outlined.List, contentDescription = "Visa scorekort")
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
            TotalsCard(playerNames, results)
            LazyColumn(
                state = listState,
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
                item {
                    Button(
                        onClick = if (isCompleted) onShowSummary else onFinishRound,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (isCompleted) "Visa scorekort" else "Avsluta runda",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/** En rad per spelare: namn och spelhcp till vänster, slag och poäng till höger (två korta rader för stor text). */
@Composable
private fun TotalsCard(playerNames: List<String>, results: List<RoundResult>) {
    val onHighlight = GolfTheme.accent.onHighlight
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 10.dp),
        colors = CardDefaults.cardColors(containerColor = GolfTheme.accent.highlight),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
            results.forEachIndexed { index, result ->
                if (index > 0) HorizontalDivider(color = onHighlight.copy(alpha = 0.3f))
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
                            color = onHighlight,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Spelhcp ${result.playingHandicap}", color = onHighlight, style = MaterialTheme.typography.bodyMedium)
                    }
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            "Slag ${result.totalStrokes}",
                            color = onHighlight,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            "Poäng ${result.totalPoints}",
                            color = onHighlight,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                    Text(text = "$holeNumber", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Index $strokeIndex - Par $par",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.padding(start = 8.dp)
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
                        Icon(imageVector = Icons.Outlined.LocationOn, contentDescription = "Avstånd till green, hål $holeNumber")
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
                            .heightIn(min = 56.dp)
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
            modifier = modifier.clearAndSetSemantics { contentDescription = "ger tillbaka ${-strokesReceived} slag" }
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
                                .heightIn(min = 56.dp)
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
                                ) { Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                            } else {
                                FilledTonalButton(
                                    onClick = { onSelect(value) },
                                    modifier = modifier,
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(0.dp)
                                ) { Text(label, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { DialogTextButton(label = "Avbryt", onClick = onDismiss) }
    )
}
