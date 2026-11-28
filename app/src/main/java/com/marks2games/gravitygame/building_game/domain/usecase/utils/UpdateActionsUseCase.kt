package com.marks2games.gravitygame.building_game.domain.usecase.utils

import com.marks2games.gravitygame.building_game.data.model.Action
import javax.inject.Inject

class UpdateActionsUseCase @Inject constructor() {
    operator fun invoke(
        newList: List<Action>,
        oldList: List<Action>,
        planetId: Int?
    ): List<Action>{
        return planetId?.let {
            val updatedOldList = oldList.filter { it.planetId != planetId }
            val merged = updatedOldList + newList
            val tradeOrders = merged.filterIsInstance<Action.TradeAction>().associateBy { it.id }
            val previousOrder = oldList.mapNotNull { tradeOrders[it.id] }
            val previousIds = previousOrder.mapTo(hashSetOf()) { it.id }
            merged.filterNot { it is Action.TradeAction } + previousOrder +
                tradeOrders.values.filterNot { it.id in previousIds }
        } ?: oldList
    }
}