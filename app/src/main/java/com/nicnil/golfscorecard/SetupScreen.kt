package com.nicnil.golfscorecard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AdjustButtonSize = 56.dp

@Composable
fun SetupScreen(
    course: CourseSetup,
    tee: String,
    players: List<Player>,
    courseLocked: Boolean,
    canStart: Boolean,
    title: String,
    startLabel: String,
    onCourseSelected: (String) -> Unit,
    onTeeSelected: (String) -> Unit,
    onPlayerNameChange: (Int, String) -> Unit,
    onPlayerHandicapTextChange: (Int, String) -> Unit,
    onAdjustPlayerHandicap: (Int, Double) -> Unit,
    onRemovePlayer: (Int) -> Unit,
    onAddPlayer: () -> Unit,
    onStartRound: () -> Unit,
    onBack: () -> Unit
) {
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
                dismissButton = { DialogTextButton(label = "Avbryt", onClick = { playerPendingRemoval = null }) }
            )
        }
    }

    Scaffold(
        topBar = { AppTopBar(title = title, onBack = onBack) },
        bottomBar = { StartBar(label = startLabel, canStart = canStart, onStart = onStartRound) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SectionHeading("Välj slinga", Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(6.dp))
                CourseSectionedPicker(
                    selectedCourseId = course.id,
                    locked = courseLocked,
                    onCourseSelected = onCourseSelected
                )
                if (courseLocked) {
                    Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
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
                Spacer(Modifier.height(6.dp))
                TeePicker(selectedTee = tee, onTeeSelected = onTeeSelected)
            }
            item { HorizontalDivider() }
            items(players.size, key = { players[it].id }) { index ->
                PlayerCard(
                    index = index,
                    player = players[index],
                    course = course,
                    tee = tee,
                    onNameChange = { onPlayerNameChange(index, it) },
                    onHandicapTextChange = { onPlayerHandicapTextChange(index, it) },
                    onAdjustHandicap = { onAdjustPlayerHandicap(index, it) },
                    onRemove = { playerPendingRemoval = index }
                )
            }
            item {
                OutlinedButton(onClick = onAddPlayer, modifier = Modifier.fillMaxWidth()) {
                    Text(text = "Lägg till spelare", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun PlayerCard(
    index: Int,
    player: Player,
    course: CourseSetup,
    tee: String,
    onNameChange: (String) -> Unit,
    onHandicapTextChange: (String) -> Unit,
    onAdjustHandicap: (Double) -> Unit,
    onRemove: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val handicapIndex = parseHandicapIndex(player.handicapIndexText)
    val name = player.displayName(index)
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = player.name,
                    onValueChange = onNameChange,
                    label = { Text("Namn") },
                    placeholder = { Text(defaultPlayerName(index)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    trailingIcon = if (player.name.isNotEmpty()) {
                        {
                            IconButton(onClick = { onNameChange("") }) {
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
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Ta bort $name",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = player.handicapIndexText,
                    onValueChange = { new ->
                        onHandicapTextChange(new.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' || ch == '-' })
                    },
                    label = { Text("Hcp-index") },
                    isError = handicapIndex == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = "Exakt handicap för $name" }
                )
                HandicapAdjustButton(
                    onTapAdjust = { onAdjustHandicap(-0.1) },
                    onHoldStepAdjust = { onAdjustHandicap(-0.5) },
                    iconRes = R.drawable.ic_minus,
                    contentDescription = "Minska handicap för $name",
                    size = AdjustButtonSize
                )
                HandicapAdjustButton(
                    onTapAdjust = { onAdjustHandicap(0.1) },
                    onHoldStepAdjust = { onAdjustHandicap(0.5) },
                    iconRes = R.drawable.ic_plus,
                    contentDescription = "Öka handicap för $name",
                    size = AdjustButtonSize
                )
            }
            if (handicapIndex == null) {
                Text(
                    text = "Ange ett handicap mellan ${MIN_HANDICAP_INDEX.toInt()} och ${MAX_HANDICAP_INDEX.toInt()}, t.ex. 18,4.",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Text(
                    text = "Spelhandicap: ${CourseRatings.playingHandicap(course.id, tee, handicapIndex)}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/** Fast knapp längst ner så att den alltid syns, oavsett antal spelare. */
@Composable
private fun StartBar(label: String, canStart: Boolean, onStart: () -> Unit) {
    Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (!canStart) {
                Text(
                    text = "Rätta handicap ovan för att fortsätta.",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                )
            }
            Button(onClick = onStart, enabled = canStart, modifier = Modifier.fillMaxWidth()) {
                Text(text = label, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
