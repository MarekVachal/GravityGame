package com.marks2games.gravitygame.battle_game.domain.ai

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.BattleEngine
import com.marks2games.gravitygame.battle_game.domain.Battlefield
import com.marks2games.gravitygame.battle_game.domain.TinyMapTopology
import com.marks2games.gravitygame.battle_game.domain.opponentDeployment
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Destroyer
import com.marks2games.gravitygame.core.data.model.Ghost
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.Warper
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AiBattleParityTest {
    private val first = Players.PLAYER1
    private val second = Players.PLAYER2
    private val field = TinyMapTopology.battlefield
    private val map = TinyMapTopology.nodes.map { Location(it.id, it.connections) }

    @Test
    fun prespreadFleetsMatchArchivedLoss() = runTest {
        replay(archivedPrespread)
    }

    @Test
    fun mixedFleetsMatchArchivedDraw() = runTest {
        replay(archivedMixed)
    }

    @Test
    fun advancedWarperMatchesArchivedWin() = runTest {
        replay(archivedWarperFlank)
    }

    @Test
    fun seededOpponentPlanCommitsOnlyWhileSessionIsActive() = runTest {
        val engine = BattleEngine()
        engine.setMap(field.copy(shipLimitOnMap = 6), map)
        engine.createArmy(first, listOf(Cruiser(-41), Warper(-12)))
        engine.createOfflineOpponent(second) { limit -> createAiArmy(limit, Random(19)) }
        val before = engine.snapshot.value
        val fleet = before.locations[field.player2Base].enemyShipList
        val expected = listOf(Warper(0), Cruiser(1), Cruiser(2), Destroyer(3), Destroyer(4), Ghost(5))
        assertEquals(expected.map { it.withMovement(field.player2Base, field.player2Base) }, fleet)

        var planned: List<Location>? = null
        suspend fun plan(
            board: List<Location>,
            field: Battlefield,
            player: Players,
            opponent: Players,
            difficulty: AiDifficulty,
        ): List<Location> = AiMovement(Random(23)).planTurn(board, field, player, opponent, difficulty)
            .also { planned = it }

        assertFalse(engine.playAiTurn(first, second, AiDifficulty.EASY, ::plan) { false })
        val discarded = assertNotNull(planned)
        assertSame(before, engine.snapshot.value, "An inactive session published a deployment")

        assertTrue(engine.playAiTurn(first, second, AiDifficulty.EASY, ::plan))
        assertEquals(discarded, planned)
        assertEquals(discarded.map { it.enemyShipList }, engine.snapshot.value.locations.map { it.enemyShipList })
        assertEquals(discarded.flatMap { it.enemyShipList }.filter { it.hasMoved },
            engine.snapshot.value.movementRecord.enemyRecord)
    }

    private suspend fun replay(fixture: ArchivedBattle) {
        val (seed, p1, p2, expected) = fixture
        val engine = BattleEngine()
        engine.setMap(field, map.map { location ->
            location.copy(myShipList = p1.at(location.id), enemyShipList = p2.at(location.id))
        })
        val firstPlanner = AiMovement(Random(seed))
        val secondPlanner = AiMovement(Random(seed xor 91))
        var actions = 0
        var firstCasualties = 0
        var secondCasualties = 0

        for (turn in 1..24) {
            val board = engine.snapshot.value.locations
            val mirrored = board.map { it.copy(myShipList = it.enemyShipList, enemyShipList = it.myShipList) }
            val firstPlan = firstPlanner.planTurn(mirrored, field, second, first, p1.difficulty)
            val secondPlan = secondPlanner.planTurn(board, field, first, second, p2.difficulty)
            // Both sides plan from the same pre-deployment board, as in the archived replay.
            val label = "seed $seed turn $turn"
            applyPlan(engine, firstPlan, local = true, label = "$label P1")
            applyPlan(engine, secondPlan, local = false, label = "$label P2")
            actions += (firstPlan + secondPlan).sumOf { node -> node.enemyShipList.count(Ship::hasMoved) }

            val losses = engine.conductBattles(first, second)
            firstCasualties += losses.player
            secondCasualties += losses.opponent
            val result = engine.result(first)
            if (result != null) {
                val finalBoard = engine.snapshot.value.locations
                assertEquals(p1.fleet.size - firstCasualties, finalBoard.sumOf { it.myShipList.size }, "seed $seed P1 survivors")
                assertEquals(p2.fleet.size - secondCasualties, finalBoard.sumOf { it.enemyShipList.size }, "seed $seed P2 survivors")
                assertEquals(expected.termination, result.name, "seed $seed termination")
                assertEquals(expected.turns, turn, "seed $seed turns")
                assertEquals(expected.actions, actions, "seed $seed actions")
                assertEquals(expected.firstCasualties, firstCasualties, "seed $seed P1 casualties")
                assertEquals(expected.secondCasualties, secondCasualties, "seed $seed P2 casualties")
                assertEquals(expected.board.size, finalBoard.size, "seed $seed final board size")
                finalBoard.forEachIndexed { index, node ->
                    val normalized = "${node.id}:${node.owner}:${node.myShipList.map(Ship::id)}:${node.enemyShipList.map(Ship::id)}"
                    assertEquals(expected.board[index], normalized, "seed $seed final node ${node.id}")
                }
                return
            }
            engine.prepareTurn()
            engine.beginPlanning()
        }
        error("Seed $seed reached the archive's 24-turn limit. Expected ${expected.termination}.")
    }

    private fun applyPlan(engine: BattleEngine, plan: List<Location>, local: Boolean, label: String) {
        assertTrue(engine.applyDeployment(plan.opponentDeployment(), isSetup = false, local = local),
            "$label produced an invalid deployment")
        assertEquals(plan.map { node -> node.enemyShipList.map(Ship::id) },
            engine.snapshot.value.locations.map { node ->
                (if (local) node.myShipList else node.enemyShipList).map(Ship::id)
            }, "$label applied ordered IDs")
    }
}
