package com.marks2games.gravitygame.battle_game.domain.turn

import com.marks2games.gravitygame.battle_game.data.BattleGameRepository
import com.marks2games.gravitygame.battle_game.data.BattleGameRepositoryFactory
import com.marks2games.gravitygame.battle_game.data.SharedPlayerDataRepository
import com.marks2games.gravitygame.battle_game.data.model.BattleSnapshot
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.EndOfGameType
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.BattleHistoryRepository
import com.marks2games.gravitygame.battle_game.domain.BattleResult
import com.marks2games.gravitygame.battle_game.domain.BattleEngine
import com.marks2games.gravitygame.battle_game.domain.BattleLosses
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleTurnCoordinatorTest {
    @Test
    fun `surrender against AI retries a failed save with the same battle ID`() = runBlocking {
        val engine = mockk<BattleEngine>(relaxUnitFun = true)
        val history = mockk<BattleHistoryRepository>()
        val savedResult = CompletableDeferred<BattleResult>()
        var firstAttempt: BattleResult? = null
        every { history.currentAccountId } returns "player-one"
        coEvery { history.save("player-one", any()) } coAnswers {
            val result = secondArg<BattleResult>()
            if (firstAttempt == null) {
                firstAttempt = result
                error("Save failed")
            }
            savedResult.complete(result)
        }
        val players = SharedPlayerDataRepository().apply { prepareAiBattle(AiDifficulty.HARD) }
        val turns = BattleTurnCoordinator(engine, players, mockk(), history, mockk())
        val clock = mockk<BattleClock>(relaxUnitFun = true)
        val battle = launch {
            turns.runBattle(clock, secondsPerTurn = 30, resultScope = this@runBlocking) {}
        }

        try {
            withTimeout(5_000) {
                turns.state.first { it.phase == BattleTurnPhase.READY }
                turns.capitulate()
                assertTrue(turns.state.value.savingResult)
                turns.state.first { it.saveFailed }
                turns.retrySaveResult()
                val result = savedResult.await()
                turns.state.first { !it.savingResult && !it.saveFailed }
                assertEquals(firstAttempt, result)
                assertEquals(BattleResultEnum.LOSE, result.result)
                assertEquals(AiDifficulty.HARD, result.aiDifficulty)
                assertEquals(EndOfGameType.CAPITULATION, turns.state.value.endReason)
            }
        } finally {
            battle.cancelAndJoin()
        }
    }

    @Test
    fun `timer expiry and manual request resolve and save one turn`() = runBlocking {
        val engine = mockk<BattleEngine>(relaxUnitFun = true)
        every { engine.snapshot } returns MutableStateFlow(BattleSnapshot())
        every { engine.distributeStartingFleet(Players.PLAYER1, any()) } returns true
        every { engine.conductBattles(Players.PLAYER1, Players.PLAYER2) } returns BattleLosses(2, 3)
        every { engine.result(Players.PLAYER1) } returns BattleResultEnum.WIN

        var listenerDetached = false
        val opponentReady = CompletableDeferred<Unit>()
        val onlineGame = mockk<BattleGameRepository>(relaxUnitFun = true)
        every { onlineGame.listenForCapitulation(any()) } returns { listenerDetached = true }
        var syncCount = 0
        coEvery { onlineGame.sendUpdatedLocations(any(), any(), any(), any()) } coAnswers {
            if (++syncCount == 2) opponentReady.await()
        }
        val factory = mockk<BattleGameRepositoryFactory>()
        every { factory.create() } returns onlineGame

        val savedResult = CompletableDeferred<BattleResult>()
        val history = mockk<BattleHistoryRepository>()
        every { history.currentAccountId } returns "player-one"
        coEvery { history.save("player-one", any()) } coAnswers {
            savedResult.complete(secondArg())
        }
        val players = SharedPlayerDataRepository().apply { updateIsOnline(true) }
        val turns = BattleTurnCoordinator(engine, players, factory, history, mockk())
        val expireTimer = slot<() -> Unit>()
        val clock = mockk<BattleClock>(relaxUnitFun = true)
        every { clock.remainingSeconds } returns 0
        every { clock.makeTimer(30, capture(expireTimer)) } returns Unit

        val battle = launch {
            turns.runBattle(clock, secondsPerTurn = 30, resultScope = this@runBlocking) {}
        }
        try {
            withTimeout(5_000) {
                turns.state.first { it.phase == BattleTurnPhase.READY }
                expireTimer.captured()
                turns.requestTurn()
                opponentReady.complete(Unit)

                val result = savedResult.await()
                assertEquals(BattleResultEnum.WIN, result.result)
                assertEquals(1, result.turn)
                assertEquals(null, result.aiDifficulty)
                assertEquals(2, result.myShipLost)
                assertEquals(3, result.enemyShipDestroyed)
                assertEquals(EndOfGameType.REGULAR, turns.state.value.endReason)
            }
            coVerify(exactly = 2) { onlineGame.sendUpdatedLocations(any(), any(), any(), any()) }
            coVerify(exactly = 1) { history.save("player-one", any()) }
            verify(exactly = 1) { onlineGame.deleteRoom(false) }
        } finally {
            battle.cancelAndJoin()
        }
        assertTrue(listenerDetached)
    }
}
