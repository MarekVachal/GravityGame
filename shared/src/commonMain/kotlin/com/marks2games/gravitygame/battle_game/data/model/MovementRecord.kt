package com.marks2games.gravitygame.battle_game.data.model

import com.marks2games.gravitygame.core.data.model.Ship

data class FleetMove(
    val start: Int,
    val destination: Int,
    val ships: List<Ship>,
    val originFleetBeforeMove: List<Ship>,
    val previousLoss: Int? = 1,
)

data class MovementRecord(
    val movementRecordOfTurn: List<FleetMove> = emptyList(),
    val enemyRecord: List<Ship> = emptyList(),
)
