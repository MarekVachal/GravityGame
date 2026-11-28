package com.marks2games.gravitygame.battle_game.ui.screens.matchmakingScreen

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import androidx.compose.material3.ButtonDefaults
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import androidx.compose.material3.MaterialTheme
import com.marks2games.gravitygame.ui.theme.ConsoleOutlinedButton as OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.battle_game.ui.utils.timer.TimerViewModel
import com.marks2games.gravitygame.core.ui.utils.SignInDialog
import com.marks2games.gravitygame.core.ui.utils.ProgressIndicator
import com.marks2games.gravitygame.core.data.model.enum_class.ProgressIndicatorType
import com.marks2games.gravitygame.ui.screens.mainMenuScreen.MainMenuViewModel
import java.util.Locale

@Composable
fun MatchmakingScreen(
    modifier: Modifier = Modifier,
    matchmakingModel: MatchmakingViewModel,
    mainMenuModel: MainMenuViewModel,
    timerModel: TimerViewModel,
    onMatchConfirmed: () -> Unit,
    onBackMainMenuScreen: () -> Unit,
    context: Context,
    roomId: String?
){
    val phase by matchmakingModel.phase.collectAsState()
    val timerUiState by timerModel.timerUiState.collectAsState()
    val leaveScreen = {
        matchmakingModel.leave()
        onBackMainMenuScreen()
    }

    LaunchedEffect(roomId) {
        timerModel.cancelTimer()
        matchmakingModel.open(roomId)
    }

    val waitingForConfirmation = phase == MatchmakingPhase.WAITING_FOR_CONFIRMATION
    DisposableEffect(timerModel, waitingForConfirmation) {
        if (waitingForConfirmation) {
            timerModel.makeTimer(MatchmakingViewModel.CONFIRMATION_SECONDS) {}
        }
        onDispose { if (waitingForConfirmation) timerModel.stopTimer() }
    }

    LaunchedEffect(phase) {
        if (phase == MatchmakingPhase.CONFIRMED && matchmakingModel.takeConfirmedMatch()) {
            onMatchConfirmed()
        }
    }

    DisposableEffect(matchmakingModel) {
        onDispose { matchmakingModel.leave() }
    }

    BackHandler(onBack = leaveScreen)

    SignInDialog(
        modifier = modifier,
        toShow = phase == MatchmakingPhase.SIGN_IN,
        backToMainMenu = leaveScreen,
        mainMenuModel = mainMenuModel,
        context = context
    )

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = R.drawable.battle_background),
            contentDescription = "Battle map background",
            contentScale = ContentScale.FillBounds,
            modifier = modifier.matchParentSize()
        )
    }

    ProgressIndicator(
        modifier = modifier,
        toShow = phase == MatchmakingPhase.SEARCHING ||
            phase == MatchmakingPhase.SUBMITTING_CONFIRMATION ||
            phase == MatchmakingPhase.WAITING_FOR_CONFIRMATION,
        type = ProgressIndicatorType.WAITING_FOR_OPPONENT
    )

    if (phase == MatchmakingPhase.WAITING_FOR_CONFIRMATION && timerUiState.isRunning) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Card(
                modifier = modifier.padding(top = 16.dp, start = 16.dp)
            ) {
                Text(
                    modifier = modifier.padding(4.dp),
                    text = "${timerUiState.minute ?: 0}:${
                        timerUiState.second?.let { String.format(Locale.US, "%02d", it) } ?: "00"
                    }",
                )
            }
        }
    }

    if (phase == MatchmakingPhase.MATCH_FOUND) {
        OutlinedButton(
            onClick = matchmakingModel::confirmPresence,
            modifier = modifier
                .fillMaxSize()
                .wrapContentSize(),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 12.dp)
        ) {
            Text(
                text = stringResource(R.string.opponentFound),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }

    if (phase == MatchmakingPhase.FAILED) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.matchmakingFailed))
                Button(onClick = { matchmakingModel.open(roomId) }) {
                    Text(stringResource(R.string.matchmakingRetry))
                }
            }
        }
    }

    if (phase in setOf(MatchmakingPhase.SEARCHING, MatchmakingPhase.WAITING_FOR_CONFIRMATION, MatchmakingPhase.FAILED)) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
            ConsoleBackButton(onClick = leaveScreen, modifier = Modifier.align(Alignment.BottomStart))
        }
    }
}
