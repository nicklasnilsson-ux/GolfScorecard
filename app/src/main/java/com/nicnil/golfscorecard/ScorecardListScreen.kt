package com.nicnil.golfscorecard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FALLBACK_HANDICAP = parseHandicapIndex(DEFAULT_HANDICAP_TEXT)!!

@Composable
fun ScorecardListScreen(
    scorecards: List<Scorecard>,
    onNewScorecard: () -> Unit,
    onOpenScorecard: (Scorecard) -> Unit,
    onDeleteScorecard: (Scorecard) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<Scorecard?>(null) }
    pendingDelete?.let { card ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { DialogTitle("Ta bort scorekort?") },
            text = { DialogBodyText("Scorekortet ${card.name} tas bort.") },
            confirmButton = {
                DialogTextButton(
                    label = "Ta bort",
                    color = MaterialTheme.colorScheme.error,
                    onClick = {
                        onDeleteScorecard(card)
                        pendingDelete = null
                    }
                )
            },
            dismissButton = { DialogTextButton(label = "Avbryt", onClick = { pendingDelete = null }) }
        )
    }

    val inProgress = scorecards.filter { !it.isCompleted }
    val completed = scorecards.filter { it.isCompleted }

    Scaffold { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Golf Scorekort",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 20.dp)
                        .semantics { heading() }
                )
            }
            item {
                Button(onClick = onNewScorecard, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Nytt scorekort", fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (scorecards.isEmpty()) {
                item {
                    Text(
                        "Inga sparade scorekort ännu.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            if (inProgress.isNotEmpty()) {
                item { SectionHeading("Pågående", Modifier.padding(top = 8.dp)) }
                items(inProgress, key = { it.id }) { card ->
                    ScorecardItem(
                        card = card,
                        highlighted = true,
                        onOpen = { onOpenScorecard(card) },
                        onDelete = { pendingDelete = card }
                    )
                }
            }
            if (completed.isNotEmpty()) {
                item { SectionHeading("Avslutade", Modifier.padding(top = 8.dp)) }
                items(completed, key = { it.id }) { card ->
                    ScorecardItem(
                        card = card,
                        highlighted = false,
                        onOpen = { onOpenScorecard(card) },
                        onDelete = { pendingDelete = card }
                    )
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun ScorecardItem(card: Scorecard, highlighted: Boolean, onOpen: () -> Unit, onDelete: () -> Unit) {
    val course = courseById(card.courseId)
    val results = course?.let {
        card.players.map { p ->
            val hcp = parseHandicapIndex(p.handicapIndexText) ?: FALLBACK_HANDICAP
            p.name to calculateRound(it, card.tee, hcp, p.strokes).totalPoints
        }
    }.orEmpty()
    val holesPlayed = card.players.firstOrNull()?.strokes?.count { it != 0 } ?: 0
    val colors = if (highlighted) {
        CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    } else {
        CardDefaults.outlinedCardColors()
    }
    OutlinedCard(onClick = onOpen, modifier = Modifier.fillMaxWidth(), colors = colors) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {}
                ) {
                    Text(text = card.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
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
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Ta bort scorekort ${card.name}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (highlighted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$holesPlayed av ${course?.holeCount ?: 0} hål spelade",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = onOpen) {
                        Text("Fortsätt runda", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
