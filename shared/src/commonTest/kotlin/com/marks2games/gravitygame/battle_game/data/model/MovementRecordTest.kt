package com.marks2games.gravitygame.battle_game.data.model

import com.marks2games.gravitygame.core.data.model.Cruiser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MovementRecordTest {
    @Test
    fun undoMetadataKeepsTheOriginalOrderedFleetAndIndependentEnemyRecord() {
        val original = listOf(Cruiser(-7), Cruiser(-2).withMovement(hasMoved = true))
        val moved = original.first().withMovement(currentPosition = 3, startingPosition = 1, hasMoved = true)
        val move = FleetMove(1, 3, listOf(moved), original)
        val record = MovementRecord(listOf(move), listOf(Cruiser(8)))
        val superseded = record.copy(movementRecordOfTurn = listOf(move.copy(previousLoss = null)))

        assertEquals(1, record.movementRecordOfTurn.single().previousLoss)
        val entry = superseded.movementRecordOfTurn.single()
        assertNull(entry.previousLoss)
        assertEquals(listOf(-7, -2), entry.originFleetBeforeMove.map { it.id })
        assertEquals(listOf(false, true), entry.originFleetBeforeMove.map { it.hasMoved })
        assertEquals(listOf(moved), entry.ships)
        assertEquals(listOf(Cruiser(8)), superseded.enemyRecord)
        assertEquals(record, record.copy())
    }
}
