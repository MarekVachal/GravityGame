package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BattleMovementRulesTest {
    private val hostile = Players.PLAYER2

    @Test
    fun ordinaryShipsFollowOutgoingConnectionsInListedOrder() {
        val origin = Location(0, listOf(3, 1, 2))
        val destinations = (1..3).associateWith { Location(it, emptyList()) }

        val reachable = origin.getConnectionsList().map(destinations::getValue).filter {
            legalRoute(origin, it, ShipType.CRUISER, hostile)
        }
        assertEquals(listOf(3, 1, 2), reachable.map { it.id })
        assertFalse(legalRoute(destinations.getValue(1), origin, ShipType.CRUISER, hostile))
    }

    @Test
    fun ordinaryShipsCanCrossOneHostileEndpointButNotTwo() {
        val origin = Location(0, listOf(1), owner = hostile)
        val destination = Location(1, emptyList(), owner = hostile)

        assertFalse(canTravelBetween(origin, destination, hostile))
        assertTrue(canTravelBetween(origin.copy(owner = Players.NONE), destination, hostile))
        assertTrue(canTravelBetween(origin, destination.copy(owner = Players.PLAYER1), hostile))
        assertTrue(canTravelBetween(origin, destination, Players.PLAYER1))
    }

    @Test
    fun onlyWarpersCanJumpBetweenDisconnectedHostileLocations() {
        val origin = Location(0, emptyList(), owner = hostile)
        val destination = Location(1, emptyList(), owner = hostile)

        for (type in ShipType.entries) {
            assertEquals(type == ShipType.WARPER, legalRoute(origin, destination, type, hostile))
        }
    }
}
