package com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.domain.ScoredBattleRepository
import com.marks2games.gravitygame.battle_game.domain.ScoredFleet
import io.sentry.Sentry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.marks2games.gravitygame.battle_game.data.SharedPlayerDataRepository
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class SelectArmyViewModel @Inject constructor(
    private val sharedPlayerData: SharedPlayerDataRepository,
    private val scoredBattles: ScoredBattleRepository,
): ViewModel() {

    private val _selectArmyUiState = MutableStateFlow(SelectArmyUiState())
    val selectArmyUiState: StateFlow<SelectArmyUiState> = _selectArmyUiState.asStateFlow()

    fun isOnlineGame(): Boolean {
        return sharedPlayerData.getIsOnline()
    }

    private val _scoredFleet = MutableStateFlow<ScoredFleet?>(null)
    val scoredFleet = _scoredFleet.asStateFlow()
    val isScored: Boolean get() = sharedPlayerData.playerData.value.gameType == GameType.SCORED

    fun loadScoredFleet() {
        _scoredFleet.value = null
        viewModelScope.launch {
            try {
                _scoredFleet.value = scoredBattles.loadFleet()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Sentry.captureException(e)
            }
        }
    }

    fun prepareAiGame(difficulty: AiDifficulty) {
        sharedPlayerData.prepareAiBattle(difficulty)
        sharedPlayerData.scoredSelection = null
        cleanUiStates()
    }

    fun prepareGame(type: GameType, online: Boolean) {
        sharedPlayerData.updateGameType(type)
        sharedPlayerData.updateIsOnline(online)
        sharedPlayerData.scoredSelection = null
        cleanUiStates()
    }

    fun checkArmySize(shipLimit: Int): Boolean =
        if (isScored) countArmySize() in 1..shipLimit else countArmySize() == shipLimit

    fun countArmySize(): Int = ShipType.entries.sumOf { count(it) }

    private fun count(type: ShipType): Int = _selectArmyUiState.value.let {
        when (type) {
            ShipType.CRUISER -> it.numberCruisers
            ShipType.DESTROYER -> it.numberDestroyers
            ShipType.GHOST -> it.numberGhosts
            ShipType.WARPER -> if (isScored) it.numberWarpers else 1
        }
    }

    fun shipAvailability(type: ShipType): Int? =
        if (isScored) _scoredFleet.value?.ships?.values?.count { it == type } ?: 0 else null

    fun canAdd(type: ShipType, shipLimit: Int): Boolean =
        countArmySize() < shipLimit && (shipAvailability(type)?.let { count(type) < it } ?: true)

    fun confirmArmy(shipLimit: Int): Boolean {
        if (!checkArmySize(shipLimit)) return false
        if (!isScored) return true
        val fleet = _scoredFleet.value ?: return false
        val selected = ShipType.entries.flatMap { type ->
            val ships = fleet.ships.entries.filter { it.value == type }
            if (ships.size < count(type)) return false
            ships.take(count(type))
        }.associate { it.key to it.value }
        sharedPlayerData.scoredSelection = fleet.copy(ships = selected)
        return true
    }

    fun changeShipType(shipType: ShipType){
        _selectArmyUiState.update { state ->
            state.copy(shipType = shipType)
        }
    }

    fun addShip(ship: ShipType, shipLimit: Int) {
        if (canAdd(ship, shipLimit)) changeCount(ship, 1)
    }

    fun removeShip(ship: ShipType) {
        if (count(ship) > 0 && (ship != ShipType.WARPER || isScored)) changeCount(ship, -1)
    }

    private fun changeCount(ship: ShipType, amount: Int) {
        _selectArmyUiState.update { state ->
            when (ship) {
                ShipType.CRUISER -> state.copy(numberCruisers = state.numberCruisers + amount)
                ShipType.DESTROYER -> state.copy(numberDestroyers = state.numberDestroyers + amount)
                ShipType.GHOST -> state.copy(numberGhosts = state.numberGhosts + amount)
                ShipType.WARPER -> state.copy(numberWarpers = state.numberWarpers + amount)
            }
        }
    }

    fun showShipInfoDialog(toShow: Boolean){
        _selectArmyUiState.update { state ->
            state.copy(showShipInfoDialog = toShow)
        }
    }

    fun cleanUiStates(){
        _selectArmyUiState.update { state ->
            state.copy(
                numberCruisers = 0,
                numberDestroyers = 0,
                numberGhosts = 0,
                numberWarpers = 0,
            )
        }
    }
}