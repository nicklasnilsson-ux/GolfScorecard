package com.nicnil.golfscorecard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nicnil.golfscorecard.ui.theme.GolfScorecardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GolfScorecardTheme {
                GolfScorecardApp()
            }
        }
    }
}

@Composable
private fun GolfScorecardApp(vm: ScorecardViewModel = viewModel()) {
    val snackbarHostState = remember { SnackbarHostState() }

    // "Ångra" visas i 10 sekunder (Material: långa snackbars med åtgärd). Compose förlänger tiden
    // automatiskt när tillgänglighetstjänster som TalkBack är på.
    vm.undoEvent?.let { event ->
        LaunchedEffect(event.id) {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = "Ångra",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) event.undo()
            vm.clearUndo(event)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (vm.screen != Screen.LIST) BackHandler { vm.back() }
        when (vm.screen) {
            Screen.LIST -> ScorecardListScreen(
                scorecards = vm.scorecards,
                onNewScorecard = vm::newScorecard,
                onOpenScorecard = vm::openScorecard,
                onDeleteScorecard = vm::deleteScorecard
            )
            Screen.SETUP -> SetupScreen(
                course = vm.course,
                tee = vm.tee,
                players = vm.players,
                courseLocked = vm.hasRegisteredStrokes,
                canStart = vm.allHandicapsValid,
                title = vm.activeScorecard?.name ?: "Nytt scorekort",
                startLabel = if (vm.hasRegisteredStrokes) "Fortsätt registrera slag" else "Registrera slag",
                onCourseSelected = vm::selectCourse,
                onTeeSelected = vm::selectTee,
                onPlayerNameChange = vm::setPlayerName,
                onPlayerHandicapTextChange = vm::setPlayerHandicapText,
                onAdjustPlayerHandicap = vm::adjustPlayerHandicap,
                onRemovePlayer = vm::removePlayer,
                onAddPlayer = vm::addPlayer,
                onStartRound = vm::startRound,
                onBack = vm::back
            )
            Screen.SCORE -> ScoreScreen(
                course = vm.course,
                tee = vm.tee,
                playerNames = vm.playerNames,
                handicapIndexes = vm.handicapIndexes,
                strokesByPlayer = vm.strokesByPlayer,
                initialHoleIndex = remember(vm.activeScorecardId) { vm.firstUnplayedHoleIndex },
                isCompleted = vm.activeScorecard?.isCompleted == true,
                onSetStrokes = vm::setStrokes,
                onShowDistance = vm::showDistance,
                onShowSummary = { vm.navigate(Screen.SUMMARY) },
                onFinishRound = vm::finishRound,
                onBack = vm::back
            )
            Screen.DISTANCE -> DistanceScreen(
                course = vm.course,
                tee = vm.tee,
                holeIndex = vm.distanceHoleIndex.coerceIn(0, vm.course.holeCount - 1),
                onHoleChange = vm::setDistanceHole,
                onBack = vm::back
            )
            Screen.SUMMARY -> SummaryScreen(
                title = vm.activeScorecard?.name ?: "",
                course = vm.course,
                tee = vm.tee,
                playerNames = vm.playerNames,
                handicapIndexes = vm.handicapIndexes,
                strokesByPlayer = vm.strokesByPlayer,
                isCompleted = vm.activeScorecard?.isCompleted == true,
                onResume = {
                    vm.resumeRound()
                    vm.navigate(Screen.SCORE)
                },
                onBack = vm::back
            )
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                // Lyft över inställningsvyns fasta knapp.
                .padding(bottom = if (vm.screen == Screen.SETUP) 88.dp else 8.dp)
        )
    }
}
