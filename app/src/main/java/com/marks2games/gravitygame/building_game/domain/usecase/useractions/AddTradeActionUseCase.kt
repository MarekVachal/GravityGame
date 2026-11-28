package com.marks2games.gravitygame.building_game.domain.usecase.useractions

import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.TradeOrder
import javax.inject.Inject

class AddTradeActionUseCase @Inject constructor() {
    operator fun invoke(actions: List<Action>, planetId: Int, order: TradeOrder): List<Action> =
        actions + Action.TradeAction(planetId = planetId, setting = order)
}
