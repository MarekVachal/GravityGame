package com.marks2games.gravitygame.battle_game.domain.turn

import com.marks2games.gravitygame.battle_game.ui.utils.timer.TurnTimer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TurnTimerRegressionTest {
    @Test
    fun startsImmediatelyAndExpiresAtVirtualDeadline() = runTest {
        val timer = TurnTimer(this)
        var calls = 0
        timer.makeTimer(2) { calls++ }
        assertTrue(timer.state.value.isRunning)
        assertEquals(2L, timer.remainingSeconds)
        runCurrent()
        assertEquals(1L, timer.remainingSeconds)
        advanceTimeBy(1_999)
        assertEquals(0, calls)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(1, calls)
        assertFalse(timer.state.value.isRunning)
    }

    @Test
    fun queuedStartsKeepOneTimerAndRestartRestoresInitialDuration() = runTest {
        val timer = TurnTimer(this)
        var calls = 0
        timer.makeTimer(3) { calls++ }
        launch { timer.startTimer() }
        launch { timer.startTimer() }
        advanceTimeBy(1_000)
        timer.stopTimer()
        timer.restartTurn()
        assertEquals(3L, timer.remainingSeconds)
        advanceTimeBy(2_999)
        assertEquals(0, calls)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(1, calls)
    }

    @Test
    fun cancelClearsCallbackAndPreventsRestart() = runTest {
        val timer = TurnTimer(this)
        timer.makeTimer(1) { fail("Cancelled callback fired") }
        runCurrent()
        timer.cancelTimer()
        timer.restartTurn()
        advanceTimeBy(2_000)
        runCurrent()
        assertFalse(timer.state.value.isRunning)
    }
}
