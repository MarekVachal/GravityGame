package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Warper
import org.junit.Assert.assertEquals
import org.junit.Test

class CombatOracleTest {
    private val first = Players.PLAYER1
    private val second = Players.PLAYER2

    @Test
    fun finalDrawIsSymmetricForFleetEliminationAndDualBaseCapture() {
        val map = com.marks2games.gravitygame.battle_game.ui.maps.TinyMap()
        for (captured in listOf(false, true)) {
            val board = map.locationList.map { node ->
                when {
                    captured && node.id == 0 -> node.copy(enemyShipList = listOf(Warper(-2)))
                    captured && node.id == 7 -> node.copy(myShipList = listOf(Warper(-1)))
                    !captured && node.id == 1 -> node.copy(
                        myShipList = listOf(Cruiser(-1)),
                        enemyShipList = listOf(Cruiser(-2)),
                    )
                    else -> node
                }
            }
            val forward = BattleEngine()
            val reverse = BattleEngine()
            forward.setMap(map.battlefield(), board)
            reverse.setMap(map.battlefield(), board.map {
                it.copy(myShipList = it.enemyShipList, enemyShipList = it.myShipList)
            })
            assertEquals(forward.conductBattles(first, second), reverse.conductBattles(second, first))
            val draw = com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum.DRAW
            assertEquals(draw, forward.result(first))
            assertEquals(draw, reverse.result(second))
            assertEquals(forward.snapshot.value.locations.map { it.owner }, reverse.snapshot.value.locations.map { it.owner })
            assertEquals(forward.snapshot.value.locations.map { it.myShipList }, reverse.snapshot.value.locations.map { it.enemyShipList })
            assertEquals(forward.snapshot.value.locations.map { it.enemyShipList }, reverse.snapshot.value.locations.map { it.myShipList })
        }
    }
}
