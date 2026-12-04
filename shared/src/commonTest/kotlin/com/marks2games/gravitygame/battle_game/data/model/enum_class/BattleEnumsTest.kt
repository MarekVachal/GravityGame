package com.marks2games.gravitygame.battle_game.data.model.enum_class

import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BattleEnumsTest {
    @Test
    fun tinyMapWireIdIsCaseSensitive() {
        assertEquals(listOf("TINY"), BattleMapEnum.entries.map { it.name })
        assertEquals(BattleMapEnum.TINY, "TINY".toBattleMap())
        assertNull("tiny".toBattleMap())
        assertNull("UNKNOWN".toBattleMap())
    }

    @Test
    fun enumNamesRetainTheirDeclaredOrder() {
        assertEquals(listOf("PLAYER1", "PLAYER2", "NONE"), Players.entries.map { it.name })
        assertEquals(listOf("WIN", "LOSE", "DRAW"), BattleResultEnum.entries.map { it.name })
        assertEquals(listOf("REGULAR", "DISCONNECTED", "CAPITULATION"), EndOfGameType.entries.map { it.name })
        assertEquals(listOf("EASY", "MEDIUM", "HARD"), AiDifficulty.entries.map { it.name })
    }
}
