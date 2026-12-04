package com.marks2games.gravitygame.battle_game.data.model

data class BattleSnapshot(
    val locations: List<Location> = emptyList(),
    val movementRecord: MovementRecord = MovementRecord(),
)
