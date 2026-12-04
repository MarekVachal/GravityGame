package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.BattleSnapshot
import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.MovementRecord
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import kotlin.test.Test
import kotlin.test.assertEquals

class BattleSnapshotTest {
    @Test
    fun combatResultPreservesOwnershipAndBothSidesOfThePriorSnapshot() {
        val empty = BattleSnapshot()
        assertEquals(emptyList(), empty.locations)
        assertEquals(MovementRecord(), empty.movementRecord)
        val fleet = listOf(Cruiser(9), Cruiser(-2))
        val contested = Location(4, listOf(1), myShipList = fleet, enemyShipList = listOf(Cruiser(6)),
            owner = Players.PLAYER2, myAcceptableLost = 2, enemyAcceptableLost = 4)
        val before = empty.copy(locations = listOf(contested))
        val captured = contested.copy(owner = Players.PLAYER1, enemyShipList = emptyList())
        val result = BattleResolution(Players.PLAYER1, captured, emptyMap(), mapOf(ShipType.CRUISER to 1))
        val after = before.copy(locations = listOf(result.location))

        assertEquals(Players.PLAYER2, before.locations.single().owner)
        assertEquals(listOf(Cruiser(6)), before.locations.single().enemyShipList)
        assertEquals(result.winner, after.locations.single().owner)
        assertEquals(fleet, after.locations.single().myShipList)
        assertEquals(2, captured.myAcceptableLost)
        assertEquals(4, captured.enemyAcceptableLost)
        assertEquals(BattleLosses(0, 1), BattleLosses(result.myLosses.values.sum(), result.enemyLosses.values.sum()))
        assertEquals(after, after.copy())
    }
}
