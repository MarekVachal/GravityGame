package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import kotlinx.coroutines.flow.Flow

data class BattleResult(
    val id: String,
    val result: BattleResultEnum,
    val timestamp: Long,
    val myShipLost: Int,
    val enemyShipDestroyed: Int,
    val turn: Int,
    val gameType: GameType = GameType.FREE,
    val aiDifficulty: AiDifficulty? = null,
)

data class HistoryAccount(val uid: String)

interface BattleHistoryRepository {
    val accounts: Flow<HistoryAccount?>
    val currentAccountId: String?
    fun observeResults(uid: String): Flow<List<BattleResult>>
    suspend fun save(uid: String, result: BattleResult)
}
