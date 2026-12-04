package com.marks2games.gravitygame.battle_game.domain.turn

import com.marks2games.gravitygame.battle_game.data.model.enum_class.EndOfGameType
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class BattleTurnStateTest {
    @Test
    fun setupAndFinishedStatesAreIndependentValues() {
        val setup = BattleTurnState()
        val finished = setup.copy(turn = 4, phase = BattleTurnPhase.FINISHED,
            endReason = EndOfGameType.REGULAR, aiDifficulty = AiDifficulty.HARD)

        assertEquals(0, setup.turn)
        assertEquals(BattleTurnPhase.SETUP, setup.phase)
        assertEquals(0, setup.deploymentRejections)
        assertFalse(setup.timed)
        assertFalse(setup.scored)
        assertFalse(setup.savingResult)
        assertFalse(setup.saveFailed)
        assertNull(setup.endReason)
        assertNull(setup.aiDifficulty)
        assertEquals(4, finished.turn)
        assertEquals(BattleTurnPhase.FINISHED, finished.phase)
        assertEquals(EndOfGameType.REGULAR, finished.endReason)
        assertEquals(AiDifficulty.HARD, finished.aiDifficulty)
        assertEquals(finished, finished.copy())
    }
}
