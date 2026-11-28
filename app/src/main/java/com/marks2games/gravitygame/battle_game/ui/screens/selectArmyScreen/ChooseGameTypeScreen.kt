package com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.ui.theme.consoleGrid

@Composable
fun ChooseGameTypeScreen(
    selectArmyModel: SelectArmyViewModel,
    onChoose: (GameType) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val fleet by selectArmyModel.scoredFleet.collectAsState()
    LaunchedEffect(selectArmyModel) { selectArmyModel.loadScoredFleet() }

    Box(Modifier.fillMaxSize().consoleGrid()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Text(stringResource(R.string.chooseGameType), style = MaterialTheme.typography.headlineSmall)
            Button(onClick = { onChoose(GameType.FREE) }) { Text(stringResource(R.string.freeBattle)) }
            Button(
                enabled = !fleet?.ships.isNullOrEmpty(),
                onClick = { onChoose(GameType.SCORED) },
            ) { Text(stringResource(R.string.scoredBattle)) }
            if (fleet?.ships.isNullOrEmpty()) Text(stringResource(R.string.scoredShipRequired))
        }

        ConsoleBackButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
        )
    }
}
