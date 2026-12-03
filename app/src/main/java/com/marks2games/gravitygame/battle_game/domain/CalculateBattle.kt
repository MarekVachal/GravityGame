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
    val mine = EncounterFleet(location.myShipList)
    val theirs = EncounterFleet(location.enemyShipList)
    val winner = resolveEncounter(mine, theirs, location, player, opponent)
    return BattleResolution(winner, location.copy(myShipList = mine.ships, enemyShipList = theirs.ships),
        mine.losses, theirs.losses)
}

private fun resolveEncounter(
    mine: EncounterFleet, theirs: EncounterFleet, location: Location, player: Players, opponent: Players,
): Players {
    while (mine.ships.isNotEmpty() && theirs.ships.isNotEmpty()) {
        val myFirepower = calcFirepower(mine.ships, theirs.ships, location, player)
        val enemyFirepower = calcFirepower(theirs.ships, mine.ships, location, opponent)
        if (myFirepower == 0 && enemyFirepower == 0) return Players.NONE
        theirs.receive(myFirepower)
        mine.receive(enemyFirepower)
        if (mine.ships.isEmpty() || theirs.ships.isEmpty()) break
        val myLimitReached = mine.lost >= location.myAcceptableLost
        val enemyLimitReached = theirs.lost >= location.enemyAcceptableLost
        if (myLimitReached && enemyLimitReached) return Players.NONE
        if (enemyLimitReached) return player
        if (myLimitReached) return opponent
    }
    return when {
        mine.ships.isNotEmpty() -> player
        theirs.ships.isNotEmpty() -> opponent
        else -> Players.NONE
    }
}

private class EncounterFleet(initial: List<Ship>) {
    val ships = initial.toMutableList()
    val losses = ShipType.entries.associateWith { 0 }.toMutableMap()
    var lost = 0
        private set
    private var target: ShipType? = null
    private var remainingHp = 0

    fun receive(firepower: Int) {
        var damage = firepower
        while (damage > 0) {
            val type = target ?: getPriorityUnit(ships)?.also {
                target = it
                remainingHp = mapOfShips.getValue(it).hp
            } ?: return
            val hit = minOf(damage, remainingHp)
            remainingHp -= hit
            damage -= hit
            if (remainingHp == 0) {
                killUnit(ships, type)
                losses[type] = losses.getValue(type) + 1
                lost++
                target = null
            }
        }
    }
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
