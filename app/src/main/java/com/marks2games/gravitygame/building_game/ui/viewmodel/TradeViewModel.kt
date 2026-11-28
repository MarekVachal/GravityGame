package com.marks2games.gravitygame.building_game.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.TradeOrder
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.TradeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class TradeViewModel @Inject constructor(
    private val tradeUseCase: TradeUseCase
) : ViewModel() {
    fun preview(empire: Empire): TradeUseCase.TurnResult = tradeUseCase.applyOrders(empire)

    fun quote(empire: Empire, planetId: Int?, order: TradeOrder): TradeUseCase.Quote =
        tradeUseCase.quote(empire, empire.planets.find { it.id == planetId }, order)
}
