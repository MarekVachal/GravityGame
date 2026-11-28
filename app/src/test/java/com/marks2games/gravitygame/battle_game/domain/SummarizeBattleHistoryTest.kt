package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import org.junit.Assert.assertEquals
import org.junit.Test

class SummarizeBattleHistoryTest {
    @Test
    fun `totals are derived from the same account history as the details`() {
        val result = SummarizeBattleHistory()(
            listOf(
                BattleResult("one", BattleResultEnum.WIN, 100, 2, 5, 8),
                BattleResult("two", BattleResultEnum.LOSE, 200, 4, 1, 5),
                BattleResult("three", BattleResultEnum.DRAW, 300, 3, 3, 3),
            ),
        )
        assertEquals(BattleHistoryTotals(9, 9, 5, 3, 1, 1, 1), result)
        assertEquals(BattleHistoryTotals(), SummarizeBattleHistory()(emptyList()))
    }
}
