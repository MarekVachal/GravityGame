package com.marks2games.gravitygame.battle_game.ui.screens.matchmakingScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marks2games.gravitygame.battle_game.domain.MatchmakingRepository
import com.marks2games.gravitygame.battle_game.domain.MatchmakingRoomState
import dagger.hilt.android.lifecycle.HiltViewModel
import io.sentry.Sentry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltViewModel
class MatchmakingViewModel @Inject constructor(
    private val repository: MatchmakingRepository,
) : ViewModel() {
    private val _phase = MutableStateFlow(MatchmakingPhase.IDLE)
    val phase = _phase.asStateFlow()
    private var operation: Job? = null
    private var roomId: String? = null

    fun open(invitationRoomId: String? = null) {
        _phase.value = MatchmakingPhase.SEARCHING
        runOperation {
            releaseRoom()
            if (!repository.signedIn.first()) {
                _phase.value = MatchmakingPhase.SIGN_IN
                repository.signedIn.first { it }
            }
            _phase.value = MatchmakingPhase.SEARCHING
            search(invitationRoomId)
        }
    }

    fun confirmPresence() {
        if (_phase.value != MatchmakingPhase.MATCH_FOUND) return
        val id = roomId ?: return
        _phase.value = MatchmakingPhase.SUBMITTING_CONFIRMATION
        runOperation {
            val response = repository.confirmPresence(id)
            val confirmed = when (response?.state) {
                MatchmakingRoomState.CONFIRMED -> true
                MatchmakingRoomState.MATCH_FOUND -> {
                    _phase.value = MatchmakingPhase.WAITING_FOR_CONFIRMATION
                    withTimeoutOrNull(CONFIRMATION_SECONDS * 1_000L) {
                        repository.awaitConfirmation(id)
                    } != null
                }
                else -> false
            }
            if (confirmed && completeMatch(id)) return@runOperation

            _phase.value = MatchmakingPhase.SEARCHING
            releaseRoom()
            search()
        }
    }

    fun takeConfirmedMatch(): Boolean {
        if (_phase.value != MatchmakingPhase.CONFIRMED) return false
        _phase.value = MatchmakingPhase.IDLE
        return true
    }

    fun leave() {
        if (_phase.value == MatchmakingPhase.IDLE) return
        _phase.value = MatchmakingPhase.IDLE
        runOperation(reportFailure = false) { releaseRoom() }
    }

    private suspend fun search(invitationRoomId: String? = null) {
        var restored = invitationRoomId?.takeIf { it.isNotBlank() }?.let { repository.restoreRoom(it) }
        while (true) {
            val room = restored ?: repository.findOrCreateRoom()
            restored = null
            roomId = room.id
            val match = if (room.state == MatchmakingRoomState.WAITING) {
                repository.awaitOpponent(room.id)
            } else {
                room
            }

            when (match?.state) {
                MatchmakingRoomState.MATCH_FOUND -> {
                    _phase.value = MatchmakingPhase.MATCH_FOUND
                    return
                }
                MatchmakingRoomState.CONFIRMED -> if (completeMatch(match.id)) return
                else -> Unit
            }
            roomId = null
        }
    }

    private suspend fun completeMatch(id: String): Boolean {
        if (!repository.activateBattle(id)) return false
        roomId = null
        _phase.value = MatchmakingPhase.CONFIRMED
        return true
    }

    private suspend fun releaseRoom() {
        val id = roomId ?: return
        repository.cancelRoom(id)
        roomId = null
    }

    private fun runOperation(reportFailure: Boolean = true, action: suspend () -> Unit) {
        val previous = operation
        previous?.cancel()
        operation = viewModelScope.launch {
            previous?.join()
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Sentry.captureException(e)
                if (reportFailure) _phase.value = MatchmakingPhase.FAILED
            }
        }
    }

    companion object {
        const val CONFIRMATION_SECONDS = 60
    }
}
