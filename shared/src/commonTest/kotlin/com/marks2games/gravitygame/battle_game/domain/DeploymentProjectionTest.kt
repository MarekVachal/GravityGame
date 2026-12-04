package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.AcceptableLost
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedMove
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedShip
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Ghost
import com.marks2games.gravitygame.core.data.model.ShipMovement
import kotlin.test.Test
import kotlin.test.assertEquals

class DeploymentProjectionTest {
    private val board = listOf(
        Location(4, listOf(1),
            myShipList = listOf(Cruiser(-12, ShipMovement(4, 4)), Cruiser(-41, ShipMovement(4, 1, true))),
            enemyShipList = listOf(Cruiser(8, ShipMovement(4, 1, true)), Cruiser(3, ShipMovement(4, 4))),
            myAcceptableLost = 2, enemyAcceptableLost = 5),
        Location(1, listOf(4),
            myShipList = listOf(Ghost(9)), myAcceptableLost = 6, enemyAcceptableLost = 3),
    )

    @Test
    fun localProjectionKeepsLocationAndFleetOrder() {
        assertEquals(
            SimplifiedMove(
                listOf(AcceptableLost(4, 2), AcceptableLost(1, 6)),
                listOf(
                    SimplifiedShip(-12, 4, 4, "CRUISER"),
                    SimplifiedShip(-41, 4, 1, "CRUISER"),
                    SimplifiedShip(9, null, null, "GHOST"),
                ),
            ),
            board.toSimplifiedMove(),
        )
    }

    @Test
    fun opponentProjectionUsesTheActingFleetAndItsThresholds() {
        assertEquals(
            SimplifiedMove(
                listOf(AcceptableLost(4, 5), AcceptableLost(1, 3)),
                listOf(SimplifiedShip(8, 4, 1, "CRUISER"), SimplifiedShip(3, 4, 4, "CRUISER")),
            ),
            board.opponentDeployment(),
        )
    }
}
