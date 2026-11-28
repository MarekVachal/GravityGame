package com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.ui.theme.ConsoleButton
import com.marks2games.gravitygame.ui.theme.ConsolePanel
import com.marks2games.gravitygame.ui.theme.consoleGrid

@Composable
fun ChooseAiDifficultyScreen(onChoose: (AiDifficulty) -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Box(
        modifier = Modifier.fillMaxSize().consoleGrid().padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        ConsolePanel(modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.chooseAiDifficulty), style = MaterialTheme.typography.headlineSmall)
                AiDifficulty.entries.forEach { difficulty ->
                    ConsoleButton(
                        onClick = { onChoose(difficulty) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(difficulty.labelRes())) }
                    Text(
                        stringResource(difficulty.descriptionRes()),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        ConsoleBackButton(onClick = onBack, modifier = Modifier.align(Alignment.BottomStart))
    }
}

internal fun AiDifficulty.labelRes(): Int = when (this) {
    AiDifficulty.EASY -> R.string.aiDifficultyEasy
    AiDifficulty.MEDIUM -> R.string.aiDifficultyMedium
    AiDifficulty.HARD -> R.string.aiDifficultyHard
}

private fun AiDifficulty.descriptionRes(): Int = when (this) {
    AiDifficulty.EASY -> R.string.aiDifficultyEasyDescription
    AiDifficulty.MEDIUM -> R.string.aiDifficultyMediumDescription
    AiDifficulty.HARD -> R.string.aiDifficultyHardDescription
}
