package com.marks2games.gravitygame.building_game.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.TradeDirection
import com.marks2games.gravitygame.building_game.data.model.TradeOrder
import com.marks2games.gravitygame.building_game.data.model.TradeUiStates
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.TradeUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.GetResourceIconUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class TradeViewModel @Inject constructor(
    private val tradeUseCase: TradeUseCase,
    private val savedStateHandle: SavedStateHandle,
    private val getResourceIcon: GetResourceIconUseCase,
) : ViewModel() {
    val tradeUiState = savedStateHandle.getStateFlow("tradeUiState", TradeUiStates())

    fun openTrade(initialPlanetId: Int? = null) {
        savedStateHandle["tradeUiState"] = TradeUiStates(selectedPlanetId = initialPlanetId)
    }

    fun selectPlanet(planetId: Int) = updateState { copy(selectedPlanetId = planetId) }

    fun selectDirection(direction: TradeDirection) = updateState { copy(direction = direction) }

    fun selectResource(resource: Resource) = updateState {
        copy(resource = resource, tradePower = if (resource == Resource.RESEARCH) "0" else tradePower)
    }

    fun updateQuantity(value: String) {
        if (value.all(Char::isDigit)) updateState { copy(quantity = value) }
    }

    fun updateTradePower(value: String) {
        if (value.all(Char::isDigit)) updateState { copy(tradePower = value) }
    }

    private fun updateState(transform: TradeUiStates.() -> TradeUiStates) {
        savedStateHandle["tradeUiState"] = tradeUiState.value.transform()
    }

    fun getResourceIcon(resource: Resource): Int {
        return getResourceIcon.invoke(resource)
    }

    fun preview(empire: Empire): TradeUseCase.TurnResult = tradeUseCase.applyOrders(empire)

    fun quote(empire: Empire, planetId: Int?, order: TradeOrder): TradeUseCase.Quote =
        tradeUseCase.quote(empire, empire.planets.find { it.id == planetId }, order)
}
