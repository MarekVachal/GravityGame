package com.marks2games.gravitygame.battle_game.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class BattleMapRouteTest {
    @Test
    fun incomingOnlyRoutesAreSkippedWithoutReorderingOutgoingConnections() {
        val oneToFour = BattleMapRoute(1, 4, oneWay = true)
        val twoWay = BattleMapRoute(3, 4)
        val fourToFive = BattleMapRoute(4, 5, oneWay = true)

        assertEquals(listOf(4), BattleMapNode(1, 0, 0, oneToFour).connections)
        assertEquals(listOf(5, 3), BattleMapNode(4, 0, 0, fourToFive, oneToFour, twoWay).connections)
        assertEquals(listOf(4), BattleMapNode(3, 0, 0, twoWay).connections)
        assertEquals(emptyList(), BattleMapNode(5, 0, 0, fourToFive).connections)
    }
}
