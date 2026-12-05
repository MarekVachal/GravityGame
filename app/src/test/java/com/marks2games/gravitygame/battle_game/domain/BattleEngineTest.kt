package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.FleetMove
import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.domain.ai.AiMovement
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Warper
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleEngineTest {
    private val field = Battlefield(player1Base = 0, player2Base = 2, shipLimitOnPosition = 3, shipLimitOnMap = 5)
    private val map = listOf(Location(0, listOf(1)), Location(1, listOf(0, 2)), Location(2, listOf(1)))
    private val engine = BattleEngine().apply { setMap(field, map) }

    @Test
    fun `moves and undo publish new snapshots without changing earlier snapshots`() {
        engine.createArmy(Players.PLAYER1, cruisers = 1, destroyers = 0, ghosts = 0)
        val initial = engine.snapshot.value
        val cruiser = initial.locations[0].myShipList.single { it.type == ShipType.CRUISER }

        engine.moveFleet(0, 1, mapOf(ShipType.CRUISER to 1), acceptableLoss = 2)

        val moved = engine.snapshot.value
        val movedCruiser = moved.locations[1].myShipList.single()
        assertEquals(1, movedCruiser.currentPosition)
        assertTrue(movedCruiser.hasMoved)
        assertEquals(2, moved.locations[1].myAcceptableLost)
        assertEquals(listOf(FleetMove(0, 1, listOf(cruiser), initial.locations[0].myShipList)), moved.movementRecord.movementRecordOfTurn)
        assertEquals(0, cruiser.currentPosition)
        assertFalse(cruiser.hasMoved)
        assertTrue(initial.locations[1].myShipList.isEmpty())
        assertTrue(initial.movementRecord.movementRecordOfTurn.isEmpty())

        engine.undoLastMove()

        val undone = engine.snapshot.value
        assertTrue(undone.locations[1].myShipList.isEmpty())
        assertEquals(initial.locations[0].myShipList, undone.locations[0].myShipList)
        assertTrue(undone.movementRecord.movementRecordOfTurn.isEmpty())
        assertEquals(movedCruiser, moved.locations[1].myShipList.single())
        assertEquals(1, moved.movementRecord.movementRecordOfTurn.size)
    }

    @Test
    fun `capturing both bases is a draw`() {
        engine.setMap(field, listOf(
            map[0].copy(enemyShipList = listOf(Warper(0))),
            map[1],
            map[2].copy(myShipList = listOf(Cruiser(0))),
        ))
        engine.conductBattles(Players.PLAYER1, Players.PLAYER2)

        assertEquals(BattleResultEnum.DRAW, engine.result(Players.PLAYER1))
        assertEquals(BattleResultEnum.DRAW, engine.result(Players.PLAYER2))
    }

    @Test
    fun `applying the AI turn preserves the prior snapshot and records the move`() = runBlocking {
        val warper = Warper(1).withMovement(currentPosition = 2, startingPosition = 2)
        engine.setMap(field, listOf(
            map[0],
            map[1].copy(myShipList = listOf(Cruiser(0))),
            map[2].copy(enemyShipList = listOf(warper))
        ))
        val initial = engine.snapshot.value

        engine.playAiTurn(Players.PLAYER1, Players.PLAYER2, AiDifficulty.HARD, AiMovement()::planTurn)

        val result = engine.snapshot.value
        assertEquals(0, result.locations[0].enemyShipList.single().currentPosition)
        assertEquals(result.locations[0].enemyShipList, result.movementRecord.enemyRecord)
        assertTrue(initial.locations[0].enemyShipList.isEmpty())
        assertEquals(2, initial.locations[2].enemyShipList.single().currentPosition)
    }

    @Test
    fun `combat returns casualties without modifying the input fleets`() {
        val location = map[1].copy(myShipList = listOf(Warper(1)), enemyShipList = listOf(Warper(2)))
        val result = calculateBattle(location, Players.PLAYER1, Players.PLAYER2)

        assertEquals(1, result.myLosses[ShipType.WARPER])
        assertEquals(1, result.enemyLosses[ShipType.WARPER])
        assertTrue(result.location.myShipList.isEmpty())
        assertTrue(result.location.enemyShipList.isEmpty())
        assertEquals(1, location.myShipList.size)
        assertEquals(1, location.enemyShipList.size)
    }
}
