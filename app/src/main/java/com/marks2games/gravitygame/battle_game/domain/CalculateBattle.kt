package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.core.data.model.mapOfShips

data class BattleResolution(
    val winner: Players,
    val location: Location,
    val myLosses: Map<ShipType, Int>,
    val enemyLosses: Map<ShipType, Int>,
)

fun calculateBattle(location: Location, player: Players, opponent: Players): BattleResolution {
    val myFleet = location.myShipList.toMutableList()
    val enemyFleet = location.enemyShipList.toMutableList()
    val myLostShips = ShipType.entries.associateWith { 0 }.toMutableMap()
    val enemyLostShips = ShipType.entries.associateWith { 0 }.toMutableMap()

    fun result(winner: Players) = BattleResolution(
        winner = winner,
        location = location.copy(myShipList = myFleet.toList(), enemyShipList = enemyFleet.toList()),
        myLosses = myLostShips.toMap(),
        enemyLosses = enemyLostShips.toMap(),
    )

    var myTargetHp = 0
    var enemyTargetHp = 0
    var myTarget: ShipType? = null
    var enemyTarget: ShipType? = null
    var myFirepower = 0
    var enemyFirepower = 0
    var myLostCount = 0
    var enemyLostCount = 0
    var myWin = false
    var enemyWin = false
    var isTurnFinished = true

    while (!myWin && !enemyWin) {
        if (isTurnFinished) {
            myFirepower = calcFirepower(
                myShipList = myFleet,
                enemyShipList = enemyFleet,
                location = location,
                player = player
            )
            enemyFirepower = calcFirepower(
                myShipList = enemyFleet,
                enemyShipList = myFleet,
                location = location,
                player = opponent
            )
        }

        if (myFirepower == 0 && enemyFirepower == 0) {
            return result(Players.NONE)
        }

        if (myTarget == null) {
            myTarget = getPriorityUnit(enemyFleet) ?: return result(player)
            myTargetHp = mapOfShips[myTarget]?.hp ?: 0
        }

        if (enemyTarget == null) {
            enemyTarget = getPriorityUnit(myFleet) ?: return result(opponent)
            enemyTargetHp = mapOfShips[enemyTarget]?.hp ?: 0
        }

        if (myFirepower != 0) {
            val damageToMyTarget = minOf(myFirepower, myTargetHp)
            myTargetHp -= damageToMyTarget
            myFirepower -= damageToMyTarget

            if (myTargetHp == 0) {
                killUnit(enemyFleet, myTarget)
                enemyLostShips[myTarget] = enemyLostShips.getOrDefault(myTarget, 0) + 1
                myTarget = null

                enemyLostCount++
            }
        }

        if(enemyFirepower != 0) {
            val damageToEnemyTarget = minOf(enemyFirepower, enemyTargetHp)
            enemyTargetHp -= damageToEnemyTarget
            enemyFirepower -= damageToEnemyTarget

            if (enemyTargetHp == 0) {
                killUnit(myFleet, enemyTarget)
                myLostShips[enemyTarget] = myLostShips.getOrDefault(enemyTarget, 0) + 1
                enemyTarget = null

                myLostCount++
            }
        }

        isTurnFinished = myFirepower == 0 && enemyFirepower == 0

        if (isTurnFinished) {
            myWin = enemyLostCount >=
                    location.enemyAcceptableLost ||
                    enemyFleet.isEmpty()
            enemyWin = myLostCount >=
                    location.myAcceptableLost ||
                    myFleet.isEmpty()
        }
    }

    val winner = when {
        myWin && enemyWin -> Players.NONE
        myWin -> player
        else -> opponent
    }
    return result(winner)
}

private fun killUnit(shipList: MutableList<Ship>, targetShipType: ShipType) {
    val index = shipList.indexOfFirst { it.type == targetShipType }
    if (index >= 0) shipList.removeAt(index)
}

private fun getPriorityUnit(shipList: List<Ship>): ShipType? {
    val counts = shipList.groupingBy { it.type }.eachCount()
    return counts.keys.maxWithOrNull(compareBy({ counts.getValue(it) }, { mapOfShips[it]?.priority ?: 0 }))
}

private fun calcFirepower(
    myShipList: List<Ship>,
    enemyShipList: List<Ship>,
    location: Location,
    player: Players
): Int {
    var firepower = 0
    var destroyerFirepower = 0
    myShipList.forEach {
        if (it.type == ShipType.DESTROYER) {
            destroyerFirepower += it.firepower
        } else {
            firepower += it.firepower
        }
    }
    enemyShipList.forEach {
        if (it.type == ShipType.GHOST) {
            destroyerFirepower -= (mapOfShips[ShipType.DESTROYER]?.firepower ?: 0)
        }
    }
    destroyerFirepower = maxOf(destroyerFirepower, 0)
    firepower += minOf(destroyerFirepower, enemyShipList.size)
    firepower += if (location.owner == player) 1 else 0
    return firepower
}
