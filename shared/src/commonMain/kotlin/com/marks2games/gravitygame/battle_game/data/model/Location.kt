package com.marks2games.gravitygame.battle_game.data.model

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType

data class Location(
    val id: Int,
    private val connections: List<Int>,
    val myShipList: List<Ship> = emptyList(),
    val enemyShipList: List<Ship> = emptyList(),
    val myAcceptableLost: Int = 1,
    val enemyAcceptableLost: Int = 1,
    val owner: Players = Players.NONE,
    val wasBattleHere: Boolean = false,
    val accessible: Boolean = false,
    val originalMyShipList: Map<ShipType, Int> = emptyMap(),
    val originalEnemyShipList: Map<ShipType, Int> = emptyMap(),
    val mapMyLost: Map<ShipType, Int> = emptyMap(),
    val mapEnemyLost: Map<ShipType, Int> = emptyMap(),
    val lastBattleResult: BattleResultEnum? = null,
) {
    fun getConnectionsList(): List<Int> = connections

    fun countShipsByType(shipType: ShipType): Int = myShipList.count { it.type == shipType }

    fun countEnemyShipsByType(shipType: ShipType): Int = enemyShipList.count { it.type == shipType }

    fun countMovableShips(shipType: ShipType): Int = myShipList.count { it.type == shipType && !it.hasMoved }

    fun hasExceededShipLimit(shipLimit: Int): Boolean = myShipList.size > shipLimit

    fun canAddMoreShips(shipLimit: Int): Boolean = myShipList.size < shipLimit
}
