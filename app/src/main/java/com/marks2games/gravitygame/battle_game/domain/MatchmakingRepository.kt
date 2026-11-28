package com.marks2games.gravitygame.battle_game.domain

import kotlinx.coroutines.flow.Flow

enum class MatchmakingRoomState { WAITING, MATCH_FOUND, CONFIRMED }

data class MatchmakingRoom(val id: String, val state: MatchmakingRoomState)

interface MatchmakingRepository {
    val signedIn: Flow<Boolean>

    suspend fun findOrCreateRoom(): MatchmakingRoom
    suspend fun restoreRoom(roomId: String): MatchmakingRoom?
    suspend fun awaitOpponent(roomId: String): MatchmakingRoom?
    suspend fun confirmPresence(roomId: String): MatchmakingRoom?
    suspend fun awaitConfirmation(roomId: String): MatchmakingRoom?
    suspend fun activateBattle(roomId: String): Boolean
    suspend fun cancelRoom(roomId: String)
}
