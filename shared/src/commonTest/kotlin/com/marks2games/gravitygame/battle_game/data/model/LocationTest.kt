package com.marks2games.gravitygame.battle_game.data.model

import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocationTest {
    @Test
    fun fleetCountsAndCapacityUseTheLocalPerspective() {
        val empty = Location(3, listOf(4, 1))
        val fleet = listOf(Cruiser(-4), Cruiser(8).withMovement(hasMoved = true))
        val occupied = empty.copy(myShipList = fleet, enemyShipList = listOf(Cruiser(6)), owner = Players.PLAYER2)

        assertEquals(listOf(4, 1), occupied.getConnectionsList())
        assertEquals(2, occupied.countShipsByType(ShipType.CRUISER))
        assertEquals(1, occupied.countMovableShips(ShipType.CRUISER))
        assertEquals(1, occupied.countEnemyShipsByType(ShipType.CRUISER))
        assertFalse(occupied.canAddMoreShips(2))
        assertFalse(occupied.hasExceededShipLimit(2))
        assertTrue(occupied.hasExceededShipLimit(1))
        assertEquals(Players.NONE, empty.owner)
        assertTrue(empty.myShipList.isEmpty())
        assertEquals(1, empty.myAcceptableLost)
        assertEquals(1, empty.enemyAcceptableLost)
    }
}
