package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.Planet
import javax.inject.Inject

class SetResourcesProduceUseCase @Inject constructor() {
    operator fun invoke(planet: Planet, planetActions: List<Action>): Planet {
        return planetActions.fold(planet) { updatedPlanet, action ->
            when (action) {
                is Action.SetProduction.ExpeditionProduction -> updatedPlanet.copy(expeditionsSetting = action.setting)
                is Action.SetProduction.ProgressProduction -> updatedPlanet.copy(progressSetting = action.setting)
                is Action.SetProduction.ArmyProduction -> updatedPlanet.copy(armyConstructionSetting = action.setting)
                is Action.SetProduction.ResearchProduction -> updatedPlanet.copy(researchSetting = action.setting)
                is Action.SetProduction.InfrastructureProduction -> if (action.districtId == null) {
                    updatedPlanet.copy(infrastructureSetting = action.setting)
                } else {
                    updatedPlanet.updateIndustrial(action.districtId) { it.copy(infrastructureSetting = action.setting) }
                }
                is Action.SetProduction.RocketMaterialsProduction -> if (action.districtId == null) {
                    updatedPlanet.copy(rocketMaterialsSetting = action.setting)
                } else {
                    updatedPlanet.updateIndustrial(action.districtId) { it.copy(rocketMaterialsSetting = action.setting) }
                }
                is Action.SetProduction.ShipTypeBuild -> updatedPlanet.copy(buildingShip = action.setting)
                else -> updatedPlanet
            }
        }
    }
}
private fun Planet.updateIndustrial(id: Int, update: (District.Industrial) -> District.Industrial): Planet =
    copy(districts = districts.map { district ->
        if (district is District.Industrial && district.districtId == id) update(district) else district
    })
