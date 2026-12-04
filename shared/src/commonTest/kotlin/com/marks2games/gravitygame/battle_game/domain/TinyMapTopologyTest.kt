package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleMapEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import kotlin.test.Test
import kotlin.test.assertEquals

class TinyMapTopologyTest {
    @Test
    fun nodeIdsAndTraversalOrder() {
        assertEquals((0..7).toList(), TinyMapTopology.nodes.map { it.id })
        assertEquals(
            listOf(
                listOf(1, 2, 3), listOf(0, 5, 4), listOf(0, 5, 6), listOf(0, 4, 6),
                listOf(1, 3, 7), listOf(1, 2, 7), listOf(2, 3, 7), listOf(4, 5, 6),
            ),
            TinyMapTopology.nodes.map { it.connections },
        )
    }

    @Test
    fun routeOrderAndOrientation() {
        assertEquals(
            listOf(
                0 to 1, 0 to 3, 0 to 2, 1 to 4, 1 to 5, 3 to 4,
                3 to 6, 2 to 6, 2 to 5, 7 to 4, 7 to 5, 7 to 6,
            ),
            TinyMapTopology.routes.map { it.from to it.to },
        )
    }

    @Test
    fun logicalNodeCenters() {
        assertEquals(
            listOf(10 to 50, 30 to 25, 30 to 75, 40 to 50, 70 to 25, 60 to 50, 70 to 75, 90 to 50),
            TinyMapTopology.nodes.map { it.xPercent to it.yPercent },
        )
    }

    @Test
    fun originalBasesLimitsAndTurnDuration() {
        val field = TinyMapTopology.battlefield
        assertEquals(BattleMapEnum.TINY, TinyMapTopology.id)
        assertEquals(0, field.baseOf(Players.PLAYER1))
        assertEquals(7, field.baseOf(Players.PLAYER2))
        assertEquals(6, field.shipLimitOnPosition)
        assertEquals(11, field.shipLimitOnMap)
        assertEquals(80, TinyMapTopology.secondsForTurn)
    }
}
