package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.SharedPlayerDataRepository
import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.*
import com.marks2games.gravitygame.battle_game.domain.ai.createAiArmy
import com.marks2games.gravitygame.battle_game.ui.maps.TinyMap
import com.marks2games.gravitygame.core.data.model.*
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import org.junit.Assert.*
import org.junit.Test

internal fun TinyMap.battlefield() =
    Battlefield(player1Base, player2Base, shipLimitOnPosition, shipLimitOnMap)

class BattleRulesRegressionTest {
    private val map = TinyMap()
    private val p1 = Players.PLAYER1
    private val p2 = Players.PLAYER2

    @Test
    fun tinyMapWireIdAndOrderedTopology() {
        assertEquals(listOf("TINY"), BattleMapEnum.entries.map { it.name })
        assertEquals(BattleMapEnum.TINY, "TINY".toBattleMap())
        assertNull("tiny".toBattleMap())
        assertNull("UNKNOWN".toBattleMap())
        assertTrue(SharedPlayerDataRepository().getBattleMap() is TinyMap)
        assertEquals((0..7).toList(), map.locationList.map { it.id })
        assertEquals(
            listOf(listOf(1,2,3), listOf(0,5,4), listOf(0,5,6), listOf(0,4,6),
                listOf(1,3,7), listOf(1,2,7), listOf(2,3,7), listOf(4,5,6)),
            map.locationList.map { it.getConnectionsList() },
        )
        assertEquals(listOf(0, 7, 6, 11, 80),
            listOf(map.player1Base, map.player2Base, map.shipLimitOnPosition, map.shipLimitOnMap, map.secondsForTurn))
    }

    @Test
    fun fleetInitializationForEitherRole() {
        for (role in listOf(p1, p2)) {
            val engine = BattleEngine()
            engine.setMap(map.battlefield(), map.locationList)
            engine.createArmy(role, 1, 1, 1)
            val base = if (role == p1) 0 else 7
            val board = engine.snapshot.value
            assertEquals(role, board.locations[base].owner)
            val fleet = board.locations[base].myShipList
            assertEquals(listOf(Cruiser(0), Destroyer(1), Ghost(2), Warper(3)).map {
                it.withMovement(currentPosition = base, startingPosition = base)
            }, fleet)
            assertEquals(listOf(10, 10, 5, 1), fleet.map { it.hp })
            assertEquals(listOf(1, 2, 1, 2), fleet.map { it.firepower })
            assertEquals(listOf(4, 3, 2, 1), fleet.map { it.priority })
            assertTrue(board.locations.all { it.enemyShipList.isEmpty() })
            assertTrue(board.movementRecord.movementRecordOfTurn.isEmpty())
        }
    }

    @Test
    fun generatedOpponentFleetFitsMapTotalAndHasEachType() {
        repeat(12) {
            val fleet = createAiArmy(map.shipLimitOnMap)
            assertEquals(11, fleet.size)
            assertEquals((0..10).toList(), fleet.map { it.id })
            assertEquals(ShipType.entries.toSet(), fleet.map { it.type }.toSet())
            assertEquals(1, fleet.count { it is Warper })
        }
    }

    @Test
    fun reachabilityDistinguishesWarpsHostileRoutesAndFullPositions() {
        val board = map.locationList.map {
            when (it.id) {
                1 -> it.copy(owner = p2, myShipList = listOf(Cruiser(0).withMovement(currentPosition = 1)))
                4 -> it.copy(owner = p2)
                5 -> it.copy(myShipList = List(6) { id -> Cruiser(id + 1) })
                else -> it
            }
        }
        val engine = BattleEngine()
        engine.setMap(map.battlefield(), board)
        engine.markReachableLocations(1, p2)
        assertEquals(listOf(0), engine.snapshot.value.locations.filter { it.accessible }.map { it.id })
        assertFalse(engine.canAddShip(ShipType.CRUISER, 1, 4, true, 0, p2))
        assertFalse(engine.canAddShip(ShipType.CRUISER, 1, 7, true, 0, p2))
        assertTrue(engine.canAddShip(ShipType.WARPER, 1, 7, true, 0, p2))
        assertFalse(engine.canAddShip(ShipType.WARPER, 1, 5, true, 0, p2))
        assertFalse(engine.canAddShip(ShipType.WARPER, 1, null, true, 0, p2))
        engine.clearReachableLocations()
        assertTrue(engine.snapshot.value.locations.none { it.accessible })
    }

    @Test
    fun movementSnapshotAndTurnReset() {
        val engine = BattleEngine()
        engine.setMap(map.battlefield(), map.locationList)
        engine.createArmy(p1, 1, 0, 0)
        engine.moveFleet(0, 1, mapOf(ShipType.CRUISER to 1), 2)
        val moved = engine.snapshot.value
        assertEquals(ShipMovement(1, 0, true), moved.locations[1].myShipList.single().movement)
        assertEquals(2, moved.locations[1].myAcceptableLost)
        assertFalse(engine.canStartMove(1))
        engine.moveFleet(1, 1, mapOf(ShipType.CRUISER to 1), 3)
        assertEquals(moved, engine.snapshot.value)
        engine.prepareTurn()
        assertTrue(engine.canStartMove(1))
        assertTrue(engine.snapshot.value.movementRecord.movementRecordOfTurn.isEmpty())
        assertEquals(ShipMovement(1, 0, false), engine.snapshot.value.locations[1].myShipList.single().movement)
    }

    @Test
    fun combatModifiersChangeCasualtyOutcomes() {
        fun fight(mine: Ship, theirs: Ship, owner: Players = Players.NONE) =
            calculateBattle(Location(1, emptyList(), listOf(mine), listOf(theirs), owner = owner), p1, p2)
        assertEquals(Players.NONE, fight(Cruiser(0), Cruiser(1)).winner)
        assertEquals(p1, fight(Cruiser(0), Cruiser(1), p1).winner)
        val cloaked = fight(Destroyer(0), Ghost(1))
        assertEquals(p2, cloaked.winner)
        assertEquals(1, cloaked.myLosses[ShipType.DESTROYER])
        assertEquals(0, cloaked.enemyLosses.values.sum())
        val fragile = fight(Cruiser(0), Warper(1))
        assertEquals(p1, fragile.winner)
        assertEquals(1, fragile.enemyLosses[ShipType.WARPER])
    }

    @Test
    fun targetUsesMostNumerousTypeThenPriority() {
        fun casualties(enemy: List<Ship>) = calculateBattle(
            Location(1, emptyList(), List(10) { Cruiser(it) }, enemy), p1, p2,
        ).enemyLosses
        assertEquals(1, casualties(listOf(Cruiser(0), Ghost(1)))[ShipType.CRUISER])
        val changingPriority = casualties(listOf(Cruiser(0), Ghost(1), Ghost(2)))
        // After the first Ghost dies the counts tie. The remaining five damage
        // goes to the higher-priority Cruiser, which needs ten damage to die.
        assertEquals(1, changingPriority[ShipType.GHOST])
        assertEquals(0, changingPriority[ShipType.CRUISER])
    }

    @Test
    fun characterizesLocalWinWhenBothWarpersDieWithFirepowerLeft() {
        val result = calculateBattle(
            Location(1, emptyList(), listOf(Warper(0)), listOf(Warper(0))), p1, p2,
        )
        assertTrue(result.location.myShipList.isEmpty())
        assertTrue(result.location.enemyShipList.isEmpty())
        assertEquals(1, result.myLosses[ShipType.WARPER])
        assertEquals(1, result.enemyLosses[ShipType.WARPER])
        // Existing early return favors the local side before checking both loss budgets.
        assertEquals(p1, result.winner)
    }

    @Test
    fun resultTracksCaptureAndEliminationWithExistingPrecedence() {
        for ((myFleet, enemyFleet, expected) in listOf(
            Triple(true, true, null),
            Triple(false, true, BattleResultEnum.LOSE),
            Triple(true, false, BattleResultEnum.WIN),
            Triple(false, false, BattleResultEnum.DRAW),
        )) {
            val engine = BattleEngine()
            engine.setMap(map.battlefield(), map.locationList.map {
                it.copy(
                    myShipList = if (it.id == 0 && myFleet) listOf(Cruiser(0)) else emptyList(),
                    enemyShipList = if (it.id == 7 && enemyFleet) listOf(Cruiser(1)) else emptyList(),
                )
            })
            assertEquals(expected, engine.result(p1))
            assertNull(engine.result(Players.NONE))
        }
        val engine = BattleEngine()
        engine.setMap(map.battlefield(), map.locationList)
        engine.createArmy(p1, 0, 0, 0)
        engine.moveFleet(0, 7, mapOf(ShipType.WARPER to 1), 1)
        assertEquals(BattleLosses(0, 0), engine.conductBattles(p1, p2))
        assertEquals(p1, engine.snapshot.value.locations[7].owner)
        assertEquals(BattleResultEnum.WIN, engine.result(p1))
    }
}
