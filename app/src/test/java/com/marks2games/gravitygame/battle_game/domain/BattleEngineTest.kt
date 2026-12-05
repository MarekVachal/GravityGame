package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.domain.ai.AiMovement
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Warper
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleEngineTest {
    private val field = Battlefield(player1Base = 0, player2Base = 2, shipLimitOnPosition = 3, shipLimitOnMap = 5)
    private val map = listOf(Location(0, listOf(1)), Location(1, listOf(0, 2)), Location(2, listOf(1)))
    private val engine = BattleEngine().apply { setMap(field, map) }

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
}
