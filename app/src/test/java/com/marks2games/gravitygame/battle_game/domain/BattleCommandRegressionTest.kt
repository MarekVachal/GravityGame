package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.domain.ai.AiMovement
import com.marks2games.gravitygame.battle_game.domain.ai.createAiArmy
import com.marks2games.gravitygame.battle_game.ui.maps.TinyMap
import com.marks2games.gravitygame.core.data.model.*
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class BattleCommandRegressionTest {
    private val map = TinyMap()
    private val field = map.battlefield()
    private val roles = listOf(Players.PLAYER1, Players.PLAYER2)
    private val cruiser = mapOf(ShipType.CRUISER to 1)
    private fun board(nodes: List<Location> = map.locationList) =
        BattleEngine().apply { setMap(field, nodes) }

    @Test
    fun oneWayRouteAllowsCruiserMovementOnlyFromItsSource() {
        val route = BattleMapRoute(0, 1, oneWay = true)
        val nodes = listOf(BattleMapNode(0, 0, 50, route), BattleMapNode(1, 100, 50, route))
        val engine = BattleEngine()
        engine.setMap(Battlefield(0, 1, 6, 11), nodes.map { Location(it.id, it.connections) })

        engine.createArmy(Players.PLAYER1, listOf(Cruiser(3)))
        engine.markReachableLocations(0, Players.PLAYER2)
        assertTrue(engine.isReachable(1))
        assertTrue(engine.moveFleet(0, 1, cruiser, 6))

        engine.createArmy(Players.PLAYER2, listOf(Cruiser(4)))
        engine.markReachableLocations(1, Players.PLAYER1)
        assertFalse(engine.isReachable(0))
        val before = engine.snapshot.value
        assertFalse(engine.moveFleet(1, 0, cruiser, 6))
        assertEquals(before, engine.snapshot.value)
    }

    @Test
    fun manualAndAutomaticOpeningRoundTripOnEitherClient() {
        for (role in roles) {
            val enemy = roles.single { it != role }
            val base = field.baseOf(role)
            val neighbor = map.locationList[base].getConnectionsList().first()
            val local = board()
            local.createArmy(role, List(11) { Cruiser(-100 - it) })
            val remote = board()
            remote.createArmy(enemy, listOf(Warper(-50)))
            assertEquals(11, local.snapshot.value.locations[base].myShipList.size)
            assertTrue(remote.applyOpponentMove(local.snapshot.value.locations.toSimplifiedMove(), true))
            assertTrue(local.moveFleet(base, neighbor, cruiser, 3))
            assertFalse(local.distributeStartingFleet(enemy, Random(19)))
            assertTrue(local.distributeStartingFleet(role, Random(19)))
            val deployment = local.snapshot.value.locations
            assertEquals(-100, deployment[neighbor].myShipList.first().id)
            assertTrue(deployment.all { it.myShipList.size <= field.shipLimitOnPosition })
            assertTrue(remote.applyOpponentMove(deployment.toSimplifiedMove(), false))
            assertEquals(deployment.map { n -> n.myShipList.map { it.id } },
                remote.snapshot.value.locations.map { n -> n.enemyShipList.map { it.id } })
            assertEquals((100..110).map { -it }.toSet(), deployment.flatMap { it.myShipList }.map { it.id }.toSet())
            assertBaseBudgets(local)
            assertBaseBudgets(remote)
        }
    }

    private fun assertBaseBudgets(engine: BattleEngine) {
        for (base in listOf(field.player1Base, field.player2Base)) {
            val node = engine.snapshot.value.locations[base]
            assertEquals(6, node.myAcceptableLost)
            assertEquals(6, node.enemyAcceptableLost)
        }
    }

    @Test
    fun impossibleOpeningIsAtomicEvenAfterOneAssignmentWouldFit() {
        val engine = BattleEngine()
        val field = Battlefield(0, 2, 2, 6)
        engine.setMap(field, listOf(
            Location(0, listOf(1), myShipList = List(4) { Cruiser(it) }),
            Location(1, listOf(0, 2), myShipList = listOf(Cruiser(8))),
            Location(2, listOf(1)),
        ))
        val before = engine.snapshot.value
        assertFalse(engine.distributeStartingFleet(Players.PLAYER1, Random(17)))
        assertEquals(before, engine.snapshot.value)
    }

    @Test
    fun consecutiveUndoRestoresOrderedFleetsAndIndependentEdits() {
        val engine = board()
        engine.createArmy(roles.first(), listOf(Cruiser(-1), Ghost(-2), Cruiser(-3)))
        val initial = engine.snapshot.value
        assertTrue(engine.moveFleet(0, 1, cruiser, 3))
        val firstMove = engine.snapshot.value
        val mixed = mapOf(ShipType.GHOST to 1, ShipType.CRUISER to 1)
        assertTrue(engine.moveFleet(0, 1, mixed, 4))
        engine.undoLastMove()
        assertEquals(firstMove, engine.snapshot.value)
        engine.undoLastMove()
        assertEquals(initial, engine.snapshot.value)
        engine.moveFleet(0, 1, cruiser, 3)
        engine.moveFleet(0, 1, mixed, 4)
        engine.setAcceptableLoss(1, 5)
        engine.undoLastMove()
        engine.undoLastMove()
        assertEquals(initial.locations[0], engine.snapshot.value.locations[0])
        assertEquals(5, engine.snapshot.value.locations[1].myAcceptableLost)
    }

    @Test
    fun editingOneDestinationKeepsTheOtherDestinationsUndoThreshold() {
        val engine = board()
        engine.createArmy(Players.PLAYER1, listOf(Warper(-1), Warper(-2)))
        val warper = mapOf(ShipType.WARPER to 1)
        assertTrue(engine.setAcceptableLoss(2, 2))
        assertTrue(engine.moveFleet(0, 1, warper, 3))
        assertTrue(engine.moveFleet(0, 2, warper, 4))
        assertTrue(engine.setAcceptableLoss(1, 5))

        engine.undoLastMove()
        val afterFirstUndo = engine.snapshot.value
        assertEquals(2, afterFirstUndo.locations[2].myAcceptableLost)
        assertEquals(5, afterFirstUndo.locations[1].myAcceptableLost)

        engine.undoLastMove()
        assertEquals(5, engine.snapshot.value.locations[1].myAcceptableLost)
    }

    @Test
    fun offlineOpponentUsesMapLimitAndSkipsSupplierWhenBaseIsPopulated() {
        val customField = field.copy(shipLimitOnMap = 8)
        val fleet = listOf(Ghost(-17), Warper(-3))
        for (role in roles) {
            val opponent = roles.single { it != role }
            val base = customField.baseOf(opponent)
            val engine = BattleEngine()
            engine.setMap(customField, map.locationList)
            engine.createArmy(role, listOf(Cruiser(-1)))

            val requestedLimits = mutableListOf<Int>()
            engine.createOfflineOpponent(opponent) { limit ->
                requestedLimits.add(limit)
                fleet
            }
            assertEquals(listOf(customField.shipLimitOnMap), requestedLimits)
            val initial = engine.snapshot.value
            assertEquals(fleet.map { it.withMovement(currentPosition = base, startingPosition = base) },
                initial.locations[base].enemyShipList)

            engine.createOfflineOpponent(opponent) { error("Repeated setup requested a new fleet") }
            assertSame(initial, engine.snapshot.value)
        }
    }

    @Test
    fun baseBudgetsSurviveCommandsResetAndAi() = runBlocking {
        for (role in roles) {
            val opponent = roles.single { it != role }
            val engine = board()
            engine.createArmy(role, listOf(Warper(-1)))
            engine.createOfflineOpponent(opponent, ::createAiArmy)
            for (base in listOf(field.player1Base, field.player2Base)) {
                assertFalse(engine.setAcceptableLoss(base, 1))
                assertFalse(engine.setAcceptableLoss(base, 7))
            }
            assertTrue(engine.moveFleet(field.baseOf(role), field.baseOf(opponent), mapOf(ShipType.WARPER to 1), 1))
            assertBaseBudgets(engine)
            engine.undoLastMove()
            assertBaseBudgets(engine)
            assertTrue(engine.playAiTurn(role, opponent, AiDifficulty.EASY, AiMovement()::planTurn))
            assertBaseBudgets(engine)
            engine.resetEnemyAcceptableLoss()
            engine.prepareTurn()
            assertBaseBudgets(engine)
        }
    }

    @Test
    fun capturedOriginalBasesKeepBothLossThresholdsAtSix() {
        val engine = board(map.locationList.map { node ->
            when (node.id) {
                field.player1Base -> node.copy(enemyShipList = listOf(Warper(-1)))
                field.player2Base -> node.copy(myShipList = listOf(Warper(-2)))
                else -> node
            }
        })
        engine.conductBattles(Players.PLAYER1, Players.PLAYER2)
        val locations = engine.snapshot.value.locations
        assertEquals(Players.PLAYER2, locations[field.player1Base].owner)
        assertEquals(Players.PLAYER1, locations[field.player2Base].owner)

        engine.resetEnemyAcceptableLoss()
        for (base in listOf(field.player1Base, field.player2Base)) {
            assertFalse(engine.setAcceptableLoss(base, 1))
        }
        assertBaseBudgets(engine)
    }

    @Test
    fun fullDestinationsCanExchangeExactIdsInOneDeployment() {
        val first = Cruiser(-12, ShipMovement(0, 0))
        val second = Cruiser(-41, ShipMovement(1, 1))
        val nodes = listOf(
            Location(0, listOf(1), enemyShipList = listOf(first)),
            Location(1, listOf(0), enemyShipList = listOf(second)),
        )
        val receiver = BattleEngine()
        receiver.setMap(Battlefield(0, 1, shipLimitOnPosition = 1, shipLimitOnMap = 2), nodes)
        val planned = listOf(
            nodes[0].copy(enemyShipList = listOf(second.withMovement(currentPosition = 0))),
            nodes[1].copy(enemyShipList = listOf(first.withMovement(currentPosition = 1))),
        )
        assertTrue(receiver.applyOpponentMove(planned.opponentDeployment(), isSetup = false))
        assertEquals(listOf(-41, -12), receiver.snapshot.value.locations.map { it.enemyShipList.single().id })
    }

    @Test
    fun malformedDeploymentsAreRejectedAsAWhole() {
        val sender = board()
        sender.createArmy(roles.first(), listOf(Cruiser(-1), Cruiser(-2)))
        val receiver = board()
        receiver.createArmy(roles.last(), listOf(Warper(-3)))
        val setup = sender.snapshot.value.locations.toSimplifiedMove()
        val initial = receiver.snapshot.value
        assertFalse(receiver.applyOpponentMove(setup.copy(simplifiedShipList =
            setup.simplifiedShipList.map { it.copy(startingPosition = 7, currentPosition = 7) }), true))
        assertEquals(initial, receiver.snapshot.value)
        assertTrue(receiver.applyOpponentMove(setup, true))
        val before = receiver.snapshot.value
        val member = setup.simplifiedShipList.last()
        for (invalid in listOf(member.copy(id = 100), member.copy(id = -1), member.copy(startingPosition = 1),
                member.copy(currentPosition = null), member.copy(currentPosition = 7),
                member.copy(currentPosition = 99), member.copy(shipType = "WARPER"), member.copy(shipType = "?"))) {
            assertFalse(receiver.applyOpponentMove(setup.copy(simplifiedShipList =
                listOf(setup.simplifiedShipList.first(), invalid)), false))
            assertEquals(before, receiver.snapshot.value)
        }
        assertFalse(receiver.applyOpponentMove(setup.copy(simplifiedShipList = listOf(member)), false))
        assertFalse(receiver.applyOpponentMove(setup.copy(acceptableLost = emptyList()), false))
        assertEquals(before, receiver.snapshot.value)
        assertTrue(receiver.applyOpponentMove(setup.copy(acceptableLost = setup.acceptableLost.map {
            it.copy(lostValue = 2)
        }), false))
        assertBaseBudgets(receiver)
    }

    @Test
    fun invalidQuantityMovedShipHostileRouteAndCapacityAreAtomic() {
        val engine = board(map.locationList.map { n ->
            when (n.id) {
                1 -> n.copy(owner = roles.last(), myShipList = listOf(Cruiser(-1), Warper(-2)))
                4 -> n.copy(owner = roles.last())
                5 -> n.copy(myShipList = List(6) { Cruiser(it) })
                else -> n
            }
        })
        val before = engine.snapshot.value
        assertFalse(engine.moveFleet(1, 0, mapOf(ShipType.CRUISER to -1), 1))
        assertFalse(engine.moveFleet(1, 0, mapOf(ShipType.CRUISER to 2), 1))
        assertFalse(engine.moveFleet(1, 4, cruiser, 1))
        assertFalse(engine.moveFleet(1, 5, mapOf(ShipType.WARPER to 1), 1))
        assertEquals(before, engine.snapshot.value)
        assertTrue(engine.moveFleet(1, 4, mapOf(ShipType.WARPER to 1), 1))
        val moved = engine.snapshot.value
        assertFalse(engine.moveFleet(4, 0, mapOf(ShipType.WARPER to 1), 1))
        assertEquals(moved, engine.snapshot.value)
    }

    @Test
    fun mutualDestructionRetainsOriginalOwnerOnBothClients() {
        for (owner in Players.entries) for (role in roles) {
            val engine = board(map.locationList.map { n -> if (n.id == 1) n.copy(
                owner = owner, myShipList = listOf(Warper(-1)), enemyShipList = listOf(Warper(-2))
            ) else n })
            assertEquals(BattleLosses(1, 1), engine.conductBattles(role, roles.single { it != role }))
            assertEquals(owner, engine.snapshot.value.locations[1].owner)
        }
    }
}
