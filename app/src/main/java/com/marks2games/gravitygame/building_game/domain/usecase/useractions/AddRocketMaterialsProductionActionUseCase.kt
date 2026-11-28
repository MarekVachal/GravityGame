package com.marks2games.gravitygame.building_game.domain.usecase.useractions

import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.RocketMaterialsSetting
import javax.inject.Inject

class AddRocketMaterialsProductionActionUseCase @Inject constructor() {
    operator fun invoke(actions: List<Action>, planetId: Int?, value: RocketMaterialsSetting, districtId: Int): List<Action> {
        if (planetId == null) return actions
        val action = Action.SetProduction.RocketMaterialsProduction(value, planetId, districtId = districtId)
        return actions.filterNot {
            it is Action.SetProduction.RocketMaterialsProduction && it.planetId == planetId && it.districtId == districtId
        } + action
    }
}
