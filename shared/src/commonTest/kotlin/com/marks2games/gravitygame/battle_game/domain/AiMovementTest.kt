package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.domain.ai.AiMovement
import com.marks2games.gravitygame.battle_game.domain.ai.PlannerBoards
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.random.Random

class AiMovementTest {
    private val human = Players.PLAYER1
    private val ai = Players.PLAYER2
    private val movement = AiMovement(Random(23))

    @Test
    fun `all difficulties deploy within limits and only warp with a warper`() = runTest {
        val (field, board) = PlannerBoards.opening()
        for (difficulty in AiDifficulty.entries) {
            val result = movement.planTurn(board, field, human, ai, difficulty)
            val fleet = result.flatMap { it.enemyShipList }
            assertTrue(result.all { it.enemyShipList.size <= field.shipLimitOnPosition })
            assertEquals((0..4).toList(), fleet.map { it.id }.sorted())
            assertTrue(fleet.filter { it.type != ShipType.WARPER }.all { it.currentPosition in 0..2 })
            assertTrue(result.all { location ->
                location.enemyShipList.all { it.currentPosition == location.id && it.startingPosition == 0 }
            })
            assertEquals(board.map { it.myShipList }, result.map { it.myShipList })
        }
        assertEquals(5, board.first().enemyShipList.size)
    }

    @Test
    fun `warper takes an undefended base regardless of node numbering`() = runTest {
        val (field, board) = PlannerBoards.warperCapture()
        for (difficulty in AiDifficulty.entries) {
            val moves = movement.planTurn(board, field, human, ai, difficulty)
            assertEquals(ShipType.WARPER, moves.first { it.id == 40 }.enemyShipList.single().type)
        }
    }

    @Test
    fun `hard protects home from a possible warper counterattack`() = runTest {
        val (field, board) = PlannerBoards.homeDefense()
        val result = movement.planTurn(board, field, human, ai, AiDifficulty.HARD)
        assertTrue(result.first().enemyShipList.isNotEmpty())
        assertTrue(result[1].enemyShipList.isNotEmpty())
    }

    @Test
    fun `ordinary ship cannot cross between two hostile nodes`() = runTest {
        val (field, board) = PlannerBoards.hostileRoute()
        val result = movement.planTurn(board, field, human, ai, AiDifficulty.HARD)
        assertTrue(result[2].enemyShipList.isEmpty())
    }

    @Test
    fun cancellationDuringEasySearchStopsBeforeTheNextUnit() = runTest {
        val (field, board) = PlannerBoards.opening()
        var candidateDraws = 0
        val turn = async {
            val job = currentCoroutineContext().job
            val seeded = Random(23)
            val random = object : Random() {
                override fun nextBits(bitCount: Int) = seeded.nextBits(bitCount)

                // Easy draws once per candidate during each unit's beam expansion.
                override fun nextInt(from: Int, until: Int): Int {
                    candidateDraws++
                    if (candidateDraws == 1) job.cancel()
                    return seeded.nextInt(from, until)
                }
            }
            AiMovement(random).planTurn(board, field, human, ai, AiDifficulty.EASY)
        }
        turn.join()
        assertTrue(turn.isCancelled)
        assertTrue(candidateDraws in 1..board.size)
        assertEquals(PlannerBoards.opening().locations, board)
    }
}
