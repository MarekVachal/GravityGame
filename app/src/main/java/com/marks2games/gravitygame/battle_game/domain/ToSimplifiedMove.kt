package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.realtime_database.AcceptableLost
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedMove
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedShip
import com.marks2games.gravitygame.battle_game.data.model.Location

/** Serialize an AI plan, whose acting ships occupy the opponent side of each location. */
internal fun List<Location>.opponentDeployment(): SimplifiedMove =
    map { it.copy(myShipList = it.enemyShipList, myAcceptableLost = it.enemyAcceptableLost) }.toSimplifiedMove()

fun List<Location>.toSimplifiedMove(): SimplifiedMove {
    val acceptableLostList = this.map { location ->
        AcceptableLost(
            locationId = location.id,
            lostValue = location.myAcceptableLost
        )
    }

    val simplifiedShips = this.flatMap { location ->
        val shipList = location.myShipList
        shipList.map { ship ->
            SimplifiedShip(
                id = ship.id,
                currentPosition = ship.currentPosition,
                startingPosition = ship.startingPosition,
                shipType = ship.type.name
            )
        }
    }

    return SimplifiedMove(
        acceptableLost = acceptableLostList,
        simplifiedShipList = simplifiedShips
    )
}
