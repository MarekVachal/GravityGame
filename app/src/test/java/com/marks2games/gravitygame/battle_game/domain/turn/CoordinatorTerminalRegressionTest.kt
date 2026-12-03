package com.marks2games.gravitygame.battle_game.domain.turn

import com.google.firebase.database.DatabaseReference
import com.marks2games.gravitygame.battle_game.data.BattleGameRepository
import com.marks2games.gravitygame.battle_game.data.BattleGameRepositoryFactory
import com.marks2games.gravitygame.battle_game.data.SharedPlayerDataRepository
import com.marks2games.gravitygame.battle_game.data.model.enum_class.*
import com.marks2games.gravitygame.battle_game.domain.*
import com.marks2games.gravitygame.battle_game.ui.maps.TinyMap
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.ShipMovement
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import io.mockk.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CoordinatorTerminalRegressionTest {
    private class Fixture {
        private val map = TinyMap()
        val p1 = Players.PLAYER1
        val p2 = Players.PLAYER2
        val engine = BattleEngine()
        val network = mockk<BattleGameRepository>(relaxUnitFun = true)
        val history = mockk<BattleHistoryRepository>(relaxUnitFun = true)
        val scored = mockk<ScoredBattleRepository>(relaxUnitFun = true)
        val clock = mockk<BattleClock>(relaxUnitFun = true)
        private val factory = mockk<BattleGameRepositoryFactory>()
        val players = SharedPlayerDataRepository()
        val remoteCapitulation = slot<() -> Unit>()
        var detached = false
        val coordinator = BattleTurnCoordinator(engine, players, factory, history, scored)

        init {
            every { factory.create() } returns network
            every { history.currentAccountId } returns "fixture"
            every { clock.remainingSeconds } returns 0L
            every { network.listenForCapitulation(capture(remoteCapitulation)) } returns { detached = true }
            coEvery { network.sendUpdatedLocations(any(), any(), any(), any()) } returns Unit
            players.updateIsOnline(true)
            engine.setMap(map.battlefield(), map.locationList.map { node ->
                node.copy(
                    myShipList = if (node.id == 0) listOf(Cruiser(-1, ShipMovement(0, 0))) else emptyList(),
                    enemyShipList = if (node.id == 7) listOf(Cruiser(-2, ShipMovement(7, 7))) else emptyList(),
                )
            })
        }

        fun scoredBattle() {
            val ref = mockk<DatabaseReference>()
            every { ref.key } returns "fixture-room"
            players.startOnlineBattle(ref, p1, p2, BattleMapEnum.TINY, GameType.SCORED)
            players.scoredSelection = ScoredFleet("fixture", linkedMapOf(-41 to ShipType.CRUISER, -12 to ShipType.CRUISER))
            engine.setMap(map.battlefield(), map.locationList.map { node ->
                if (node.id == 1) node.copy(
                    owner = p2,
                    myShipList = listOf(Cruiser(-41, ShipMovement(1, 1)), Cruiser(-12, ShipMovement(1, 1))),
                    enemyShipList = listOf(Cruiser(-75, ShipMovement(1, 1))),
                ) else node
            })
        }
    }

    @Test
    fun remoteCapitulationSettlesOnceAndRejectsLateCommands() = runTest {
        val f = Fixture()
        val viewModel = com.marks2games.gravitygame.battle_game.ui.screens.battleMapScreen.BattleViewModel(
            f.players, f.engine, f.coordinator,
        )
        f.engine.createArmy(f.p1, listOf(Cruiser(-1)))
        f.engine.moveFleet(0, 1, mapOf(ShipType.CRUISER to 1), 2)
        val before = f.engine.snapshot.value
        viewModel.undoAttack()
        assertEquals(before, f.engine.snapshot.value)
        f.coordinator.requestTurn()
        val job = backgroundScope.launch { f.coordinator.runBattle(f.clock, 80, this@runTest) {} }
        runCurrent()
        assertEquals(BattleTurnPhase.READY, f.coordinator.state.value.phase)
        f.remoteCapitulation.captured()
        f.remoteCapitulation.captured()
        f.coordinator.capitulate()
        f.coordinator.requestTurn()
        runCurrent()
        assertEquals(EndOfGameType.CAPITULATION, f.coordinator.state.value.endReason)
        assertEquals(BattleTurnPhase.FINISHED, f.coordinator.state.value.phase)
        viewModel.undoAttack()
        viewModel.attack()
        assertEquals(before, f.engine.snapshot.value)
        assertEquals(BattleResultEnum.WIN, f.players.playerData.value.playerBattleResult)
        coVerify(exactly = 1) { f.history.save("fixture", match { it.turn == 0 && it.result == BattleResultEnum.WIN }) }
        coVerify(exactly = 1) { f.network.sendUpdatedLocations(any(), any(), any(), any()) }
        verify(exactly = 0) { f.network.capitulate() }
        job.cancel()
        runCurrent()
        assertTrue(f.detached)
    }

    @Test
    fun timeoutBeatsDuplicateManualAndLateOpponentCallbacks() = runTest {
        val f = Fixture()
        var exchanges = 0
        coEvery { f.network.sendUpdatedLocations(any(), any(), any(), any()) } coAnswers {
            if (++exchanges == 2) {
                arg<() -> Unit>(3).invoke()
                f.remoteCapitulation.captured()
            }
        }
        backgroundScope.launch { f.coordinator.runBattle(f.clock, 80, this@runTest) {} }
        runCurrent()
        f.coordinator.requestTurn()
        f.coordinator.requestTurn()
        runCurrent()
        assertEquals(EndOfGameType.DISCONNECTED, f.coordinator.state.value.endReason)
        coVerify(exactly = 1) { f.history.save("fixture", match { it.turn == 1 && it.result == BattleResultEnum.WIN }) }
        verify(exactly = 1) { f.network.deleteRoom(true) }
    }

    @Test
    fun nextTurnWaitsOneSecondAndCancellationPreventsAnotherRestart() = runTest {
        val f = Fixture()
        val job = backgroundScope.launch { f.coordinator.runBattle(f.clock, 80, this@runTest) {} }
        runCurrent()
        f.coordinator.requestTurn()
        runCurrent()
        assertEquals(BattleTurnPhase.STARTING_NEXT_TURN, f.coordinator.state.value.phase)
        advanceTimeBy(999)
        f.coordinator.requestTurn()
        runCurrent()
        assertEquals(1, f.coordinator.state.value.turn)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(BattleTurnPhase.READY, f.coordinator.state.value.phase)
        f.coordinator.requestTurn()
        runCurrent()
        assertEquals(BattleTurnPhase.STARTING_NEXT_TURN, f.coordinator.state.value.phase)
        job.cancel()
        runCurrent()
        advanceTimeBy(2_000)
        verify(exactly = 1) { f.clock.restartTurn() }
        assertTrue(f.detached)
        coVerify(exactly = 0) { f.history.save(any(), any()) }
    }

    @Test
    fun failedOpeningKeepsUndoAndAllowsASecondAttempt() = runTest {
        val f = Fixture()
        val field = Battlefield(0, 3, 2, 6)
        val nodes = listOf(
            com.marks2games.gravitygame.battle_game.data.model.Location(0, listOf(1)),
            com.marks2games.gravitygame.battle_game.data.model.Location(1, listOf(0, 2)),
            com.marks2games.gravitygame.battle_game.data.model.Location(2, listOf(1, 3)),
            com.marks2games.gravitygame.battle_game.data.model.Location(3, listOf(2)),
        )
        f.engine.setMap(field, nodes)
        f.engine.createArmy(f.p1, List(4) { Cruiser(it) } + com.marks2games.gravitygame.core.data.model.Warper(9))
        val ships = mapOf(ShipType.CRUISER to 1)
        assertFalse(f.coordinator.moveFleet(0, 1, ships, 1))
        backgroundScope.launch { f.coordinator.runBattle(f.clock, 80, this@runTest) {} }
        runCurrent()
        f.players.updatePlayer(f.p2, f.p1)
        assertFalse(f.coordinator.moveFleet(0, 1, ships, 1))
        f.players.updatePlayer(f.p1, f.p2)
        assertTrue(f.coordinator.moveFleet(0, 1, ships, 1))
        val before = f.engine.snapshot.value
        f.coordinator.requestTurn()
        runCurrent()
        assertEquals(BattleTurnPhase.READY, f.coordinator.state.value.phase)
        assertEquals(0, f.coordinator.state.value.turn)
        assertEquals(before, f.engine.snapshot.value)
        assertTrue(f.coordinator.moveFleet(0, 2, mapOf(ShipType.WARPER to 1), 1))
        f.coordinator.requestTurn()
        runCurrent()
        assertTrue(f.engine.snapshot.value.locations.all { it.myShipList.size <= field.shipLimitOnPosition })
        coVerify(exactly = 2) { f.network.sendUpdatedLocations(any(), any(), any(), any()) }
    }

    @Test
    fun malformedTurnStopsCombatAndSettlement() = runTest {
        val f = Fixture()
        var exchanges = 0
        coEvery { f.network.sendUpdatedLocations(any(), any(), any(), any()) } coAnswers {
            if (++exchanges == 2) {
                val reply = arg<(com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedMove) -> Unit>(1)
                reply(com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedMove())
            }
        }
        backgroundScope.launch { f.coordinator.runBattle(f.clock, 80, this@runTest) {} }
        runCurrent()
        f.coordinator.requestTurn()
        runCurrent()
        assertEquals(BattleTurnPhase.SYNC_ERROR, f.coordinator.state.value.phase)
        assertFalse(f.coordinator.setAcceptableLoss(1, 3))
        f.remoteCapitulation.captured()
        coVerify(exactly = 0) { f.history.save(any(), any()) }
        coVerify(exactly = 0) { f.scored.settle(any(), any(), any()) }
    }

    @Test
    fun scoredSettlementUsesExactDestroyedPersistentId() = runTest {
        val f = Fixture().apply { scoredBattle() }
        backgroundScope.launch { f.coordinator.runBattle(f.clock, 80, this@runTest) {} }
        runCurrent()
        f.coordinator.requestTurn()
        runCurrent()
        assertEquals(BattleTurnPhase.FINISHED, f.coordinator.state.value.phase)
        coVerify(exactly = 1) {
            f.scored.settle("fixture", match {
                it.id == "scored-fixture-room" && it.gameType == GameType.SCORED &&
                    it.result == BattleResultEnum.WIN && it.myShipLost == 1
            }, mapOf(-41 to ShipType.CRUISER))
        }
        coVerify(exactly = 0) { f.history.save(any(), any()) }
    }
}
