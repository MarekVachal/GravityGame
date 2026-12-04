package com.marks2games.gravitygame.battle_game.domain.turn

import com.marks2games.gravitygame.battle_game.data.model.enum_class.EndOfGameType
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty

enum class BattleTurnPhase {
    SETUP, READY, WAITING_FOR_OPPONENT, CALCULATING_AI, STARTING_NEXT_TURN, SYNC_ERROR, FINISHED
}

data class BattleTurnState(
    val turn: Int = 0,
    val phase: BattleTurnPhase = BattleTurnPhase.SETUP,
    val deploymentRejections: Int = 0,
    val timed: Boolean = false,
    val endReason: EndOfGameType? = null,
    val scored: Boolean = false,
    val savingResult: Boolean = false,
    val saveFailed: Boolean = false,
    val aiDifficulty: AiDifficulty? = null,
)
