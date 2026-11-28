package com.marks2games.gravitygame.building_game.domain.usecase.useractions

import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.InfrastructureSetting
import javax.inject.Inject

class AddInfrastructureProductionActionUseCase @Inject constructor() {
    operator fun invoke(actions: List<Action>, planetId: Int?, value: InfrastructureSetting, districtId: Int): List<Action> {
        if (planetId == null) return actions
        val action = Action.SetProduction.InfrastructureProduction(value, planetId, districtId = districtId)
        return actions.filterNot {
            it is Action.SetProduction.InfrastructureProduction && it.planetId == planetId && it.districtId == districtId
        } + action
    }
}
