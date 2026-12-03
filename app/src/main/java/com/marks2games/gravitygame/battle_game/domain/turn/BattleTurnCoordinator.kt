package com.marks2games.gravitygame.battle_game.domain.turn

import com.marks2games.gravitygame.battle_game.data.BattleGameRepository
import com.marks2games.gravitygame.battle_game.data.BattleGameRepositoryFactory
import com.marks2games.gravitygame.battle_game.data.SharedPlayerDataRepository
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.EndOfGameType
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.BattleHistoryRepository
import com.marks2games.gravitygame.battle_game.domain.BattleResult
import com.marks2games.gravitygame.battle_game.domain.BattleEngine
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.domain.ScoredBattleRepository
import com.marks2games.gravitygame.battle_game.domain.ScoredFleet
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import io.sentry.Sentry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

interface BattleClock {
    val remainingSeconds: Long
    fun makeTimer(seconds: Int, onFinish: () -> Unit)
    fun stopTimer()
    fun cancelTimer()
    fun restartTurn()
}

enum class BattleTurnPhase {
    SETUP, READY, WAITING_FOR_OPPONENT, CALCULATING_AI, STARTING_NEXT_TURN, SYNC_ERROR, FINISHED
}

data class BattleTurnState(
    val turn: Int = 0,
    val phase: BattleTurnPhase = BattleTurnPhase.SETUP,
    val deploymentRejections: Int = 0,
    val timed: Boolean = false,
    val endReason: EndOfGameType? = null,
    val scored: Boolean = false,
    val savingResult: Boolean = false,
    val saveFailed: Boolean = false,
    val aiDifficulty: AiDifficulty? = null,
)

class BattleTurnCoordinator @Inject constructor(
    private val engine: BattleEngine,
    private val playerData: SharedPlayerDataRepository,
    private val repositoryFactory: BattleGameRepositoryFactory,
    private val battleHistory: BattleHistoryRepository,
    private val scoredBattles: ScoredBattleRepository,
) {
    private val _state = MutableStateFlow(BattleTurnState())
    val state = _state.asStateFlow()
    private var session: Session? = null
    private var retryResultSave: (() -> Unit)? = null

    private class Session(
        val scope: CoroutineScope,
        val resultScope: CoroutineScope,
        val timer: BattleClock,
        val onlineGame: BattleGameRepository?,
        val player: Players,
        val opponent: Players,
        val clearMovement: () -> Unit,
        val historyAccountId: String?,
        val aiDifficulty: AiDifficulty?,
        val scoredFleet: ScoredFleet?,
        val scoredBattleId: String?,
    ) {
        var playerLosses = 0
        var opponentLosses = 0
    }

    suspend fun runBattle(
        timer: BattleClock,
        secondsPerTurn: Int,
        resultScope: CoroutineScope,
        clearMovement: () -> Unit,
    ): Unit = coroutineScope {
        session?.scope?.cancel()
        val players = playerData.playerData.value
        val onlineGame = if (players.isOnline) repositoryFactory.create() else null
        val game = Session(
            this, resultScope, timer, onlineGame, players.player, players.opponent, clearMovement,
            historyAccountId = battleHistory.currentAccountId,
            aiDifficulty = players.aiDifficulty.takeUnless { players.isOnline },
            scoredFleet = playerData.scoredSelection.takeIf { players.isOnline && players.gameType == GameType.SCORED },
            scoredBattleId = players.roomRef?.key?.let { "scored-$it" },
        )
        session = game
        retryResultSave = null
        _state.value = BattleTurnState(scored = game.scoredFleet != null, aiDifficulty = game.aiDifficulty)
        if (onlineGame == null) timer.cancelTimer() else timer.stopTimer()

        var detach: (() -> Unit)? = null
        try {
            detach = onlineGame?.listenForCapitulation {
                completeBattle(game, BattleResultEnum.WIN, EndOfGameType.CAPITULATION)
            }
            if (onlineGame == null) {
                engine.createOfflineOpponent(game.opponent)
            } else if (isActive(game)) {
                try {
                    syncOpponent(game, isSetup = true)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failExchange(game)
                    Sentry.captureException(e)
                }
            }
            if (isActive(game)) {
                engine.clearEnemyRecord()
                _state.update { it.copy(phase = BattleTurnPhase.READY, timed = onlineGame != null) }
                if (onlineGame != null) {
                    timer.makeTimer(secondsPerTurn) { requestTurn(game) }
                }
            }
            awaitCancellation()
        } finally {
            detach?.invoke()
            if (session === game) {
                session = null
                timer.cancelTimer()
            }
        }
    }

    private fun canPlan(): Boolean = session?.let { game ->
        isActive(game) && _state.value.phase == BattleTurnPhase.READY &&
            playerData.playerData.value.player == game.player
    } == true

    fun moveFleet(start: Int, destination: Int, fleet: Map<ShipType, Int>, acceptableLoss: Int) =
        canPlan() && engine.moveFleet(start, destination, fleet, acceptableLoss)

    fun setAcceptableLoss(position: Int, value: Int) = canPlan() && engine.setAcceptableLoss(position, value)

    fun undoLastMove() {
        if (canPlan()) engine.undoLastMove()
    }

    fun requestTurn() {
        session?.let(::requestTurn)
    }

    private fun requestTurn(game: Session) {
        if (session !== game || !canPlan()) return

        if (_state.value.turn == 0 && !engine.distributeStartingFleet(game.player)) {
            _state.update { it.copy(deploymentRejections = it.deploymentRejections + 1) }
            if (game.onlineGame != null) game.timer.restartTurn()
            return
        }
        val phase = if (game.onlineGame == null) {
            BattleTurnPhase.CALCULATING_AI
        } else {
            BattleTurnPhase.WAITING_FOR_OPPONENT
        }
        _state.update { it.copy(phase = phase) }
        game.scope.launch { resolveTurn(game) }
    }

    private suspend fun resolveTurn(game: Session) {
        if (!isActive(game)) return
        game.timer.stopTimer()
        engine.prepareTurn()
        game.clearMovement()
        _state.update { it.copy(turn = it.turn + 1) }

        if (game.onlineGame != null) {
            try {
                syncOpponent(game, isSetup = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failExchange(game)
                Sentry.captureException(e)
                return
            }
        } else {
            if (!engine.playAiTurn(game.player, game.opponent, checkNotNull(game.aiDifficulty)) { isActive(game) }) failExchange(game)
        }

        if (!isActive(game)) return
        val losses = engine.conductBattles(game.player, game.opponent)
        game.playerLosses += losses.player
        game.opponentLosses += losses.opponent
        if (game.onlineGame == null) engine.resetEnemyAcceptableLoss()

        val result = engine.result(game.player)
        if (result != null) {
            completeBattle(game, result, EndOfGameType.REGULAR)
            return
        }

        _state.update { it.copy(phase = BattleTurnPhase.STARTING_NEXT_TURN) }
        delay(1_000)
        if (!isActive(game)) return
        engine.beginPlanning()
        _state.update { it.copy(phase = BattleTurnPhase.READY) }
        if (game.onlineGame != null) game.timer.restartTurn()
    }

    private suspend fun syncOpponent(game: Session, isSetup: Boolean) {
        val turn = _state.value.turn
        val phase = _state.value.phase
        var consumed = false
        fun pending() = !consumed && isActive(game) && _state.value.turn == turn && _state.value.phase == phase
        game.onlineGame?.sendUpdatedLocations(
            updatedLocations = engine.snapshot.value.locations,
            onOpponentReady = { move ->
                if (pending()) {
                    consumed = true
                    if (!engine.applyOpponentMove(move, isSetup)) failExchange(game)
                }
            },
            timeoutMillis = game.timer.remainingSeconds * 1_000 + 2_000,
            onOpponentDisconnected = {
                if (pending()) {
                    consumed = true
                    completeBattle(game, BattleResultEnum.WIN, EndOfGameType.DISCONNECTED)
                }
            },
        )
    }

    private fun failExchange(game: Session) {
        if (!isActive(game)) return
        game.timer.cancelTimer()
        _state.update { it.copy(phase = BattleTurnPhase.SYNC_ERROR, timed = false) }
    }

    fun capitulate() {
        val game = session ?: return
        if (!isActive(game)) return

        val onlineGame = game.onlineGame
        onlineGame?.capitulate()
        completeBattle(game, BattleResultEnum.LOSE, EndOfGameType.CAPITULATION)
    }

    private fun completeBattle(game: Session, result: BattleResultEnum, reason: EndOfGameType) {
        if (!isActive(game)) return

        playerData.updateBattleResult(result)
        val record = BattleResult(
            id = if (game.scoredFleet != null) checkNotNull(game.scoredBattleId) else UUID.randomUUID().toString(),
            result = result,
            timestamp = System.currentTimeMillis(),
            enemyShipDestroyed = game.opponentLosses,
            myShipLost = game.playerLosses,
            turn = _state.value.turn,
            gameType = if (game.scoredFleet != null) GameType.SCORED else GameType.FREE,
            aiDifficulty = game.aiDifficulty,
        )
        _state.update { it.copy(turn = 0, phase = BattleTurnPhase.FINISHED, endReason = reason) }
        game.timer.cancelTimer()
        val fleet = game.scoredFleet
        val lostShips = if (fleet != null) {
            val survivors = engine.snapshot.value.locations.flatMap { it.myShipList }.mapTo(mutableSetOf()) { it.id }
            fleet.ships.filterKeys { it !in survivors }
        } else emptyMap()
        val saveResult: (suspend () -> Unit)? = when {
            fleet != null -> suspend { scoredBattles.settle(fleet.uid, record, lostShips) }
            game.historyAccountId != null -> suspend { battleHistory.save(game.historyAccountId, record) }
            else -> null
        }
        if (saveResult != null) {
            retryResultSave = {
                _state.update { it.copy(savingResult = true, saveFailed = false) }
                game.resultScope.launch {
                    try {
                        saveResult()
                        retryResultSave = null
                        _state.update { it.copy(savingResult = false) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Sentry.captureException(e)
                        _state.update { it.copy(savingResult = false, saveFailed = true) }
                    }
                }
            }
            retryResultSave?.invoke()
        }
        game.onlineGame?.deleteRoom(reason == EndOfGameType.DISCONNECTED)
    }

    fun retrySaveResult() {
        if (_state.value.saveFailed) retryResultSave?.invoke()
    }

    private fun isActive(game: Session): Boolean =
        session === game && game.scope.isActive && _state.value.endReason == null && _state.value.phase != BattleTurnPhase.SYNC_ERROR
}
