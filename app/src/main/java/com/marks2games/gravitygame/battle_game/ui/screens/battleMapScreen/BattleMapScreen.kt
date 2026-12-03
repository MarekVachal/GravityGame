package com.marks2games.gravitygame.battle_game.ui.screens.battleMapScreen

import android.content.Context
import androidx.activity.compose.BackHandler
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog as AlertDialog
import androidx.compose.material3.TextButton
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.ui.theme.ConsoleNextTurnButton
import com.marks2games.gravitygame.battle_game.domain.turn.BattleTurnPhase
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Tasks
import com.marks2games.gravitygame.battle_game.ui.tutorial.TutorialDialog
import com.marks2games.gravitygame.battle_game.ui.tutorial.TutorialViewModel
import com.marks2games.gravitygame.battle_game.ui.utils.EndOfGameDialog
import com.marks2games.gravitygame.battle_game.ui.utils.LocationInfoDialog
import com.marks2games.gravitygame.battle_game.ui.utils.timer.TimerViewModel
import com.marks2games.gravitygame.battle_game.ui.utils.BattleInfoDialog
import com.marks2games.gravitygame.ui.screens.settingScreen.SettingViewModel
import androidx.compose.ui.unit.IntOffset
import com.marks2games.gravitygame.battle_game.ui.utils.CapitulateInfoDialog
import com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen.SelectArmyViewModel
import com.marks2games.gravitygame.core.data.model.enum_class.ProgressIndicatorType
import com.marks2games.gravitygame.core.ui.utils.ProgressIndicator
import com.marks2games.gravitygame.core.ui.utils.TimerCard
import kotlinx.coroutines.launch

@Composable
fun BattleMapScreen(
    modifier: Modifier = Modifier,
    battleModel: BattleViewModel,
    timerModel: TimerViewModel,
    tutorialModel: TutorialViewModel,
    settingsModel: SettingViewModel,
    selectArmyModel: SelectArmyViewModel,
    context: Context,
    endOfGame: () -> Unit
) {
    val movementUiState by battleModel.movementUiState.collectAsState()
    val turnState by battleModel.turnState.collectAsState()
    val gameFinished = turnState.phase == BattleTurnPhase.FINISHED
    val awaitingSave = turnState.savingResult || turnState.saveFailed
    BackHandler(enabled = awaitingSave || turnState.scored || turnState.aiDifficulty != null) {
        if (!gameFinished) battleModel.showCapitulateInfoDialog(true)
        else if (!awaitingSave) endOfGame()
    }
    val progress = when (turnState.phase) {
        BattleTurnPhase.WAITING_FOR_OPPONENT -> ProgressIndicatorType.WAITING_FOR_MOVE
        BattleTurnPhase.CALCULATING_AI -> ProgressIndicatorType.AI_CALCULATE
        BattleTurnPhase.STARTING_NEXT_TURN -> ProgressIndicatorType.NEW_TURN
        else -> null
    }
    val selectArmyUiState by selectArmyModel.selectArmyUiState.collectAsState()
    val snapshot by battleModel.battleSnapshot.collectAsState()
    val movementRecord = snapshot.movementRecord
    val tutorialUiState by tutorialModel.tutorialUiState.collectAsState()
    val settingsUiState by settingsModel.settingUiState.collectAsState()
    val iconPositionX = remember { Animatable(movementUiState.iconPositionX) }
    val iconPositionY = remember { Animatable(movementUiState.iconPositionY) }

    LaunchedEffect(movementUiState.iconPositionX, movementUiState.iconPositionY) {
        launch {
            iconPositionX.animateTo(
                targetValue = movementUiState.iconPositionX,
                animationSpec = tween(100)
            )
        }
        launch {
            iconPositionY.animateTo(
                targetValue = movementUiState.iconPositionY,
                animationSpec = tween(100)
            )
        }
    }

    LaunchedEffect(battleModel, timerModel) {
        battleModel.runBattle(selectArmyUiState, timerModel.turnTimer)
    }

    LaunchedEffect(turnState.deploymentRejections) {
        if (turnState.deploymentRejections > 0) {
            Toast.makeText(context, R.string.battleDeploymentRejected, Toast.LENGTH_LONG).show()
        }
    }
    if (turnState.phase == BattleTurnPhase.SYNC_ERROR) {
        AlertDialog(
            onDismissRequest = endOfGame,
            text = { Text(stringResource(R.string.battleInvalidDeployment)) },
            confirmButton = { TextButton(onClick = endOfGame) { Text(stringResource(R.string.exit)) } },
        )
        return
    }

    if (awaitingSave) {
        AlertDialog(
            onDismissRequest = {},
            closeEnabled = false,
            text = { Text(stringResource(if (turnState.saveFailed) R.string.battleResultSaveFailed else R.string.battleResultSaving)) },
            confirmButton = {
                if (turnState.saveFailed) {
                    TextButton(onClick = battleModel::retrySaveResult) { Text(stringResource(R.string.battleResultSaveRetry)) }
                }
            },
        )
    }

    EndOfGameDialog(
        toShow = gameFinished && movementUiState.showEndOfGameDialog && !awaitingSave,
        onDismissRequest = { battleModel.showEndOfGameDialog(false) },
        confirmButton = endOfGame,
        battleModel = battleModel,
        context = context
    )

    CapitulateInfoDialog(
        toShow = movementUiState.showCapitulateInfoDialog,
        onCapitulateButtonClick = {
            battleModel.showCapitulateInfoDialog(false)
            battleModel.capitulate()
            val afterCapitulation = battleModel.turnState.value
            if (!afterCapitulation.scored && !afterCapitulation.savingResult && !afterCapitulation.saveFailed) {
                endOfGame()
            }
        },
        onDismissRequest = { battleModel.showCapitulateInfoDialog(toShow = false) }
    )

    LocationInfoDialog(
        battleModel = battleModel,
        toShow = movementUiState.showLocationInfoDialog
    )

    BattleInfoDialog(
        battleModel = battleModel,
        toShow = movementUiState.showBattleInfoOnLocation,
        location = movementUiState.indexOfBattleLocationToShow,
        context = context
    )

    TutorialDialog(
        tutorialModel = tutorialModel,
        toShow = tutorialUiState.showTutorialDialog,
        timerModel = timerModel,
        settingsModel = settingsModel
    )

    if(settingsUiState.showTutorial){
        if(!tutorialUiState.battleOverviewTask){
            tutorialModel.showTutorialDialog(
                toShow = true,
                task = Tasks.BATTLE_OVERVIEW,
                timerModel = timerModel
            )
        }
        if(!tutorialUiState.movementTask && tutorialUiState.battleOverviewTask){
            tutorialModel.showTutorialDialog(
                toShow = true,
                task = Tasks.MOVEMENT,
                timerModel = timerModel
            )
        }
        if(!tutorialUiState.locationInfoTask && tutorialUiState.acceptableLostTask && !movementUiState.showArmyDialog){
            tutorialModel.showTutorialDialog(
                toShow = true,
                task = Tasks.LOCATION_INFO,
                timerModel = timerModel
            )
        }
        if(!tutorialUiState.locationOwnerTask && turnState.turn == 2){
            tutorialModel.showTutorialDialog(
                toShow = true,
                task = Tasks.LOCATION_OWNER,
                timerModel = timerModel
            )
        }
        if(!tutorialUiState.battleInfoTask && snapshot.locations.any { location -> location.wasBattleHere }){
            tutorialModel.showTutorialDialog(
                toShow = true,
                task = Tasks.BATTLE_INFO,
                timerModel = timerModel
            )
        }
    }


    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = R.drawable.battle_map_background_hd),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }


    battleModel.battleMap.MapLayout(
        modifier = modifier,
        battleModel = battleModel,
        record = movementRecord.movementRecordOfTurn,
        enemyRecord = movementRecord.enemyRecord,
        locationList = snapshot.locations
    )

    if (movementUiState.draggingIconVisible && movementUiState.startPosition != null && !gameFinished) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        movementUiState.iconPositionX.toInt(),
                        movementUiState.iconPositionY.toInt()
                    )
                }
                .size(battleModel.battleMap.planetSize)
        ){
            Image(
                painter = painterResource(id = R.drawable.fleet_icon),
                contentDescription = "Moving icon",
                modifier = Modifier
                    .size(battleModel.battleMap.planetSize),
                contentScale = ContentScale.Fit
            )
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ){
        Box(
            modifier = modifier
                .fillMaxWidth()
        ) {
            if(turnState.timed){
                TimerCard(timerModel)
            }

            if (progress == null && !gameFinished) {
                Button(
                    onClick = { battleModel.showCapitulateInfoDialog(toShow = true) },
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(stringResource(R.string.capitulate))
                }
            }
        }
    }



    if(progress == null){
        Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
            if (gameFinished) {
                ConsoleBackButton(
                    onClick = {
                        battleModel.showEndOfGameDialog(false)
                        battleModel.showCapitulateInfoDialog(false)
                        endOfGame()
                    },
                    modifier = Modifier.align(Alignment.BottomStart),
                    contentDescription = stringResource(R.string.exit),
                )
            } else {
                ConsoleBackButton(
                    onClick = { battleModel.undoAttack() },
                    modifier = Modifier.align(Alignment.BottomStart),
                    enabled = movementRecord.movementRecordOfTurn.isNotEmpty(),
                    contentDescription = stringResource(R.string.undoMove),
                )
                ConsoleNextTurnButton(
                    text = stringResource(R.string.nextTurn),
                    modifier = Modifier.align(Alignment.BottomEnd),
                    onClick = battleModel::finishTurn,
                )
            }
        }
    }

    ArmyDialog(
        battleModel = battleModel,
        tutorialModel = tutorialModel,
        toShow = movementUiState.showArmyDialog,
        timerModel = timerModel,
        settingsModel = settingsModel
    )

    if (progress != null) {
        ProgressIndicator(toShow = true, type = progress)
    }



}