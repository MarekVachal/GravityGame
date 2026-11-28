package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import javax.inject.Inject

data class BattleHistoryTotals(
    val totalMyShipLost: Int = 0,
    val totalEnemyShipDestroyed: Int = 0,
    val averageTurn: Int = 0,
    val totalBattle: Int = 0,
    val countOfWins: Int = 0,
    val countOfLost: Int = 0,
    val countOfDraw: Int = 0,
)

class SummarizeBattleHistory @Inject constructor() {
    operator fun invoke(results: List<BattleResult>): BattleHistoryTotals {
        val counts = results.groupingBy { it.result }.eachCount()
        return BattleHistoryTotals(
            totalMyShipLost = results.sumOf { it.myShipLost },
            totalEnemyShipDestroyed = results.sumOf { it.enemyShipDestroyed },
            averageTurn = if (results.isEmpty()) 0 else (results.sumOf { it.turn.toLong() } / results.size).toInt(),
            totalBattle = results.size,
            countOfWins = counts[BattleResultEnum.WIN] ?: 0,
            countOfLost = counts[BattleResultEnum.LOSE] ?: 0,
            countOfDraw = counts[BattleResultEnum.DRAW] ?: 0,
        )
    }
}
