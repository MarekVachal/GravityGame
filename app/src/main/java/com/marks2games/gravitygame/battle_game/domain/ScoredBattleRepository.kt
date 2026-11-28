package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.core.data.model.enum_class.ShipType

data class ScoredFleet(val uid: String, val ships: Map<Int, ShipType>)

interface ScoredBattleRepository {
    suspend fun loadFleet(): ScoredFleet?
    suspend fun settle(uid: String, result: BattleResult, lostShips: Map<Int, ShipType>)
}
