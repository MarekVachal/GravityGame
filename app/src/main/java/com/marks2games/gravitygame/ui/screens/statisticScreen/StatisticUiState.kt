package com.marks2games.gravitygame.ui.screens.statisticScreen

import com.marks2games.gravitygame.battle_game.domain.BattleHistoryTotals
import com.marks2games.gravitygame.battle_game.domain.BattleResult
import com.marks2games.gravitygame.battle_game.domain.HistoryAccount

data class StatisticUiState(
    val account: HistoryAccount? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val battleResult: BattleResult? = null,
    val results: List<BattleResult> = emptyList(),
    val totals: BattleHistoryTotals = BattleHistoryTotals(),
)
