package com.marks2games.gravitygame.battle_game.data

import com.google.firebase.database.DatabaseReference
import com.marks2games.gravitygame.battle_game.data.model.PlayerData
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleMapEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.ui.maps.BattleMap
import com.marks2games.gravitygame.battle_game.ui.maps.TinyMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.marks2games.gravitygame.battle_game.domain.ScoredFleet
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import javax.inject.Inject

class SharedPlayerDataRepository @Inject constructor() {

    var scoredSelection: ScoredFleet? = null

    private val _playerData = MutableStateFlow(PlayerData())
    val playerData: StateFlow<PlayerData> = _playerData.asStateFlow()

    fun updatePlayer(player: Players, opponent: Players){
        _playerData.update { state ->
            state.copy(
                player = player,
                opponent = opponent
            )
        }
    }

    fun getBattleMap(): BattleMap{
        return when (playerData.value.battleMap) {
            BattleMapEnum.TINY -> TinyMap()
        }
    }

    fun getPlayer(): Players {
        return playerData.value.player
    }

    fun getRoomRef(): DatabaseReference? {
        return playerData.value.roomRef
    }

    fun getIsOnline(): Boolean {
        return playerData.value.isOnline
    }

    fun startOnlineBattle(
        roomRef: DatabaseReference,
        player: Players,
        opponent: Players,
        battleMap: BattleMapEnum?,
        gameType: GameType?,
    ) {
        _playerData.update { state ->
            state.copy(
                roomRef = roomRef,
                player = player,
                opponent = opponent,
                battleMap = battleMap ?: state.battleMap,
                gameType = gameType ?: state.gameType,
                isOnline = true,
            )
        }
    }

    fun updateBattleResult(battleResult: BattleResultEnum){
        _playerData.update { state ->
            state.copy(
                playerBattleResult = battleResult
            )
        }
    }

    fun updateBattleMap(battleMap: BattleMapEnum){
        _playerData.update { state ->
            state.copy(
                battleMap = battleMap
            )
        }
    }

    fun prepareAiBattle(difficulty: AiDifficulty) {
        _playerData.update {
            it.copy(
                player = Players.PLAYER1,
                opponent = Players.PLAYER2,
                isOnline = false,
                gameType = GameType.FREE,
                roomRef = null,
                aiDifficulty = difficulty
            )
        }
    }

    fun updateGameType(gameType: GameType){
        _playerData.update { state ->
            state.copy(
                gameType = gameType
            )
        }
    }

    fun updateIsOnline(isOnline: Boolean){
        _playerData.update { state ->
            state.copy(
                isOnline = isOnline
            )
        }
    }
}