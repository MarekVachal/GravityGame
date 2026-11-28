package com.marks2games.gravitygame.ui.screens.statisticScreen

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.domain.BattleResult
import com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen.labelRes
import com.marks2games.gravitygame.battle_game.domain.BattleHistoryTotals
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.domain.formatDate

@Composable
fun StatisticScreen(
    modifier: Modifier = Modifier,
    statisticModel: StatisticViewModel,
    onBackButtonClick: () -> Unit
) {
    
    val statisticUiState by statisticModel.state.collectAsState()
    val account = statisticUiState.account
    Image(
        painter = painterResource(id = R.drawable.main_menu_back),
        contentDescription = "Background for main menu",
        contentScale = ContentScale.FillBounds,
        modifier = modifier.fillMaxSize()
    )

    Row (
        modifier = modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround
    ){
        Card{
            Column {
                when {
                    statisticUiState.loading -> Text(stringResource(R.string.battleHistoryLoading))
                    account == null -> Text(stringResource(R.string.battleHistorySignIn))
                    statisticUiState.loadFailed -> Button(onClick = statisticModel::reload) {
                        Text(stringResource(R.string.battleHistoryRetry))
                    }
                    statisticUiState.results.isEmpty() -> Text(stringResource(R.string.battleHistoryEmpty))
                }
                LazyColumn (
                    modifier = modifier
                        .padding(12.dp)
                        .fillMaxHeight(0.9f),
                    contentPadding = PaddingValues(8.dp)
                ){
                    items(statisticUiState.results, key = { it.id }) { item ->
                        BattleResultItem(battleResult = item, onClick = { statisticModel.select(item) })
                    }
                }
            }
        }

        Card{
            Column (
                modifier = modifier.padding(12.dp)
            ){
                if(statisticUiState.battleResult == null){
                    GeneralStatistics(totals = statisticUiState.totals)
                } else {
                    statisticUiState.battleResult?.let {
                        DetailStatistics(
                            battleResult = it,
                            onDetailStatisticButtonClick = { statisticModel.select(null) }
                        )
                    }
                }
            }
        }
    }
    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ConsoleBackButton(onClick = onBackButtonClick, modifier = Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun BattleResultItem(
    battleResult: BattleResult,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
){
    Column (
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 4.dp)
            .width(IntrinsicSize.Max)
    ){
        Text(text = stringResource(id = R.string.date, formatDate(battleResult.timestamp)))
        Text(text = stringResource(id = R.string.battleResult, stringResource(battleResult.result.labelRes())))
        Text(battleResult.modeLabel())
        HorizontalDivider()
    }
}

@Composable
private fun DetailStatistics(
    modifier: Modifier = Modifier,
    battleResult: BattleResult,
    onDetailStatisticButtonClick: () -> Unit
){
    Column (
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
        modifier = modifier.width(IntrinsicSize.Max)
    ){
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ){
            Text(
                text = stringResource(id = R.string.detailOfBattle),
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(
                onClick = {onDetailStatisticButtonClick()}
            ){
                Icon(painter = painterResource(id = R.drawable.close), contentDescription = "Close icon", tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        HorizontalDivider()
        Text(text = stringResource(id = R.string.battleResult, stringResource(battleResult.result.labelRes())))
        Text(battleResult.modeLabel())
        Text(text = stringResource(id = R.string.turns, battleResult.turn))
        Text(text = stringResource(id = R.string.myShipLost, battleResult.myShipLost))
        Text(text = stringResource(id = R.string.enemyShipDestroyed, battleResult.enemyShipDestroyed))
    }
}

@Composable
private fun GeneralStatistics(
    modifier: Modifier = Modifier,
    totals: BattleHistoryTotals
){
    Column (
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
        modifier = modifier.width(IntrinsicSize.Max)
    ){
        Text(
            text = stringResource(id = R.string.generalStatistics),
            style = MaterialTheme.typography.titleLarge)
        HorizontalDivider()
        Text(text = stringResource(id = R.string.totalBattle, totals.totalBattle))
        Text(text = stringResource(id = R.string.averageTurns, totals.averageTurn))
        Text(text = stringResource(id = R.string.countOfWins, totals.countOfWins))
        Text(text = stringResource(id = R.string.countOfLost, totals.countOfLost))
        Text(text = stringResource(id = R.string.countOfDraw, totals.countOfDraw))
        Text(text = stringResource(id = R.string.myShipLost, totals.totalMyShipLost))
        Text(text = stringResource(id = R.string.enemyShipDestroyed, totals.totalEnemyShipDestroyed))
    }
}

@Composable
private fun BattleResult.modeLabel(): String {
    val mode = stringResource(if (gameType == GameType.SCORED) R.string.scoredBattle else R.string.freeBattle)
    val difficulty = aiDifficulty ?: return mode
    return stringResource(R.string.aiBattleHistoryLabel, mode, stringResource(difficulty.labelRes()))
}

private fun BattleResultEnum.labelRes(): Int = when (this) {
    BattleResultEnum.WIN -> R.string.winNominative
    BattleResultEnum.LOSE -> R.string.lostNominative
    BattleResultEnum.DRAW -> R.string.drawNominative
}
