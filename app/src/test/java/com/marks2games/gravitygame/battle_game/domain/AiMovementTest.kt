package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.domain.ai.AiMovement
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Destroyer
import com.marks2games.gravitygame.core.data.model.Ghost
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.Warper
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AiMovementTest {
    private val human = Players.PLAYER1
    private val ai = Players.PLAYER2
    private val movement = AiMovement(Random(23))

    @Test
    fun `all difficulties deploy within limits and only warp with a warper`() = runBlocking {
        val field = Battlefield(4, 0, 2, 5)
        val board = listOf(
            Location(0, listOf(1, 2), owner = ai, enemyShipList = stationed(
                0, Warper(0), Cruiser(1), Cruiser(2), Destroyer(3), Ghost(4)
            )),
            Location(1, listOf(0, 3)),
            Location(2, listOf(0, 3)),
            Location(3, listOf(1, 2, 4)),
            Location(4, listOf(3), owner = human, myShipList = stationed(4, Cruiser(0)))
        )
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
    fun `warper takes an undefended base regardless of node numbering`() = runBlocking {
        val field = Battlefield(40, 10, 2, 2)
        val board = listOf(
            Location(30, listOf(10, 40), myShipList = stationed(30, Cruiser(0))),
            Location(10, listOf(30), owner = ai, enemyShipList = stationed(10, Warper(0), Cruiser(1))),
            Location(40, listOf(30), owner = human)
        )
        for (difficulty in AiDifficulty.entries) {
            val moves = movement.planTurn(board, field, human, ai, difficulty)
            assertEquals(ShipType.WARPER, moves.first { it.id == 40 }.enemyShipList.single().type)
        }
    }

    @Test
    fun `hard protects home from a possible warper counterattack`() = runBlocking {
        val field = Battlefield(3, 0, 3, 3)
        val board = listOf(
            Location(0, listOf(1), owner = ai, enemyShipList = stationed(0, Cruiser(0), Cruiser(1), Cruiser(2))),
            Location(1, listOf(0, 2)),
            Location(2, listOf(1, 3)),
            Location(3, listOf(2), owner = human, myShipList = stationed(3, Warper(0), Cruiser(1)))
        )
        val result = movement.planTurn(board, field, human, ai, AiDifficulty.HARD)
        assertTrue(result.first().enemyShipList.isNotEmpty())
        assertTrue(result[1].enemyShipList.isNotEmpty())
    }

    @Test
    fun `ordinary ship cannot cross between two hostile nodes`() = runBlocking {
        val field = Battlefield(2, 0, 2, 2)
        val board = listOf(
            Location(0, listOf(1), owner = ai, enemyShipList = stationed(0, Cruiser(0))),
            Location(1, listOf(0, 2), owner = human, enemyShipList = stationed(1, Cruiser(1))),
            Location(2, listOf(1), owner = human, myShipList = stationed(2, Cruiser(0)))
        )
        val result = movement.planTurn(board, field, human, ai, AiDifficulty.HARD)
        assertTrue(result[2].enemyShipList.isEmpty())
    }

    private fun stationed(position: Int, vararg ships: Ship): List<Ship> =
        ships.map { it.withMovement(currentPosition = position, startingPosition = position) }
}
