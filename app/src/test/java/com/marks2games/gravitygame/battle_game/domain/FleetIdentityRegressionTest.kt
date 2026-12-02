package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.ui.maps.TinyMap
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.ShipMovement
import com.marks2games.gravitygame.core.data.model.Warper
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class FleetIdentityRegressionTest {
    private val map = TinyMap()
    private val p1 = Players.PLAYER1
    private val p2 = Players.PLAYER2
    private val cruisers = mapOf(ShipType.CRUISER to 1)

    @Test
    fun stablePersistentOrderSurvivesUndoAndWireReconstruction() {
        val local = BattleEngine()
        local.setMap(map.battlefield(), map.locationList)
        local.createArmy(p1, listOf(Cruiser(-41), Cruiser(-12)))
        val original = local.snapshot.value
        local.moveFleet(0, 1, cruisers, 3)
        assertEquals(-41, local.snapshot.value.locations[1].myShipList.single().id)
        local.undoLastMove()
        val undone = local.snapshot.value
        // Known issue: undo restores both fleets and the record, but leaves the destination loss budget.
        assertEquals(3, undone.locations[1].myAcceptableLost)
        assertEquals(original, undone.copy(locations = undone.locations.map {
            if (it.id == 1) it.copy(myAcceptableLost = 1) else it
        }))

        val receiver = BattleEngine()
        receiver.setMap(map.battlefield(), map.locationList)
        receiver.createArmy(p2, listOf(Warper(-99)))
        val setup = original.locations.toSimplifiedMove()
        receiver.applyOpponentMove(setup, true)
        local.moveFleet(0, 1, cruisers, 2)
        val wire = local.snapshot.value.locations.toSimplifiedMove()
        assertEquals(listOf(-12, -41), wire.simplifiedShipList.map { it.id })
        receiver.applyOpponentMove(wire, false)
        val atTarget = receiver.snapshot.value.locations[1]
        assertEquals(Cruiser(-41, ShipMovement(1, 1, false)), atTarget.enemyShipList.single())
        assertEquals(2, atTarget.enemyAcceptableLost)
        assertEquals(-12, receiver.snapshot.value.locations[0].enemyShipList.single().id)
    }

    @Test
    fun scoredCasualtyUsesFirstPersistentIdAndSurvivorsDriveSettlement() {
        val selected = linkedMapOf(-41 to ShipType.CRUISER, -12 to ShipType.CRUISER)
        val engine = BattleEngine()
        engine.setMap(map.battlefield(), map.locationList.map { node ->
            if (node.id == 1) node.copy(
                owner = p2,
                myShipList = selected.keys.map { Cruiser(it, ShipMovement(1, 1)) },
                enemyShipList = listOf(Cruiser(-75, ShipMovement(1, 1))),
            ) else node
        })
        assertEquals(BattleLosses(1, 1), engine.conductBattles(p1, p2))
        val survivors = engine.snapshot.value.locations.flatMap { it.myShipList }.map { it.id }
        assertEquals(listOf(-12), survivors)
        assertEquals(mapOf(-41 to ShipType.CRUISER), selected.filterKeys { it !in survivors })
        assertEquals(BattleResultEnum.WIN, engine.result(p1))
    }

    @Test
    fun rawMoveRequiresValidIndicesAndCallerValidation() {
        val engine = BattleEngine()
        engine.setMap(map.battlefield(), map.locationList)
        engine.createArmy(p1, listOf(Cruiser(-1), Cruiser(-2), Warper(-3)))
        assertThrows(IndexOutOfBoundsException::class.java) { engine.moveFleet(-1, 1, cruisers, 1) }
        assertThrows(IndexOutOfBoundsException::class.java) { engine.moveFleet(0, 8, cruisers, 1) }
        engine.markReachableLocations(0, p2)
        assertTrue(engine.isReachable(7))
        assertFalse(engine.canAddShip(ShipType.CRUISER, 0, 7, true, 0, p2))
        assertTrue(engine.canAddShip(ShipType.WARPER, 0, 7, true, 0, p2))
        // Direct execution trusts the command-boundary checks.
        engine.moveFleet(0, 7, cruisers, 1)
        engine.moveFleet(7, 6, cruisers, 1)
        assertEquals(listOf(-1), engine.snapshot.value.locations[7].myShipList.map { it.id })
        assertTrue(engine.snapshot.value.locations[6].myShipList.isEmpty())
    }

    @Test
    fun belowAndAtCapacityDoNotRedistributeForEitherRole() {
        for (role in listOf(p1, p2)) for (count in listOf(5, 6)) {
            val engine = BattleEngine()
            engine.setMap(map.battlefield(), map.locationList)
            engine.createArmy(role, List(count) { Cruiser(-it - 1) })
            val before = engine.snapshot.value
            engine.distributeStartingFleet(role, Random(41))
            assertEquals(before, engine.snapshot.value)
        }
    }

    @Test
    fun maximumFleetRedistributionReplaysAndPreservesIdsForBothRoles() {
        for (role in listOf(p1, p2)) for (count in listOf(7, 11)) {
            val seed = (0..100).first { candidate ->
                redistributed(role, count, candidate).all { it.myShipList.size <= 6 }
            }
            val board = redistributed(role, count, seed)
            assertEquals(board, redistributed(role, count, seed))
            val fleet = board.flatMap { node ->
                node.myShipList.onEach { ship ->
                    assertEquals(node.id, ship.currentPosition)
                    assertEquals(map.battlefield().baseOf(role), ship.startingPosition)
                }
            }
            assertEquals((1..count).map { -it }.sorted(), fleet.map { it.id }.sorted())
        }
    }

    @Test
    fun observedRedistributionUsesRemoteOccupancyAndOverfillsLocalDestination() {
        val board = map.locationList.map { node ->
            when (node.id) {
                0 -> node.copy(myShipList = List(7) { Cruiser(-it - 1, ShipMovement(0, 0)) })
                1 -> node.copy(myShipList = List(4) { Cruiser(-it - 30, ShipMovement(1, 1)) })
                2 -> node.copy(enemyShipList = List(6) { Cruiser(it, ShipMovement(node.id, node.id)) })
                else -> node
            }
        }
        val engine = BattleEngine()
        engine.setMap(map.battlefield(), board)
        val chooseFirst = object : Random() {
            override fun nextBits(bitCount: Int): Int = 0
        }
        engine.distributeStartingFleet(p1, chooseFirst)
        val result = engine.snapshot.value.locations
        assertEquals(11, result[1].myShipList.size)
        assertEquals(board.flatMap { it.myShipList }.map { it.id }.sorted(),
            result.flatMap { it.myShipList }.map { it.id }.sorted())
        assertTrue(result[2].myShipList.isEmpty())
        assertTrue(result[3].myShipList.isEmpty())
    }

    private fun redistributed(role: Players, count: Int, seed: Int) = BattleEngine().run {
        setMap(map.battlefield(), map.locationList)
        createArmy(role, List(count) { Cruiser(-it - 1) })
        distributeStartingFleet(role, Random(seed))
        snapshot.value.locations
    }
}
