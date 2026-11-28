package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import android.util.Log
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.CHANGE_DISTRICT_MODE_COST
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.DISTRICT_BUILD_COST
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.DistrictEnum
import com.marks2games.gravitygame.building_game.data.model.IndustrialMode
import com.marks2games.gravitygame.building_game.data.model.InfrastructureSetting
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.ResourceChange
import com.marks2games.gravitygame.building_game.data.model.Technology
import com.marks2games.gravitygame.building_game.data.model.TechnologyEnum
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculatePlanetMaintenanceUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.ApplyDiversityTechnologyUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.ApplySynergyUseCase
import com.marks2games.gravitygame.core.domain.error.ProduceInfraResult
import javax.inject.Inject
import kotlin.math.min

data class ProductionWithBonus(val base: Int, val bonus: Int)

class ProduceInfrastructureUseCase @Inject constructor(
    private val maintenanceCost: CalculatePlanetMaintenanceUseCase,
    private val applyDiversity: ApplyDiversityTechnologyUseCase,
    private val applySynergy: ApplySynergyUseCase
){
    operator fun invoke(
        planet: Planet,
        actions: List<Action>,
        isPlanning: Boolean,
        technologies: List<Technology>,
        onDistrictProduction: ((districtId: Int, produced: Int, baseUsed: Int) -> Unit)? = null,
    ): ProduceInfraResult {
        val capitolDistrict = planet.districts.filterIsInstance<District.Capitol>().first()
        val capitolResources = capitolDistrict.generateResources()
        val planetMetals = planet.planetMetal
        val possibleInfraProducedByCapitol = capitolResources.produced[Resource.INFRASTRUCTURE] ?: 0
        val infraProducedByCapitol = min(possibleInfraProducedByCapitol, planetMetals)
        Log.d("ProduceInfra", "Infra produced by capitol: $infraProducedByCapitol")
        val industrialDistricts = planet.districts.filterIsInstance<District.Industrial>().filter {
            it.mode == IndustrialMode.INFRASTRUCTURE && it.isWorking &&
                (it.infrastructureSetting ?: planet.infrastructureSetting) != InfrastructureSetting.NOTHING
        }
        val availableMetal = planet.metal.coerceAtLeast(0)
        val remainingDeposit = planetMetals - infraProducedByCapitol
        val rate = industrialDistricts.firstOrNull()?.generateResources()
            ?: return ProduceInfraResult.Success(infraProducedByCapitol, availableMetal, remainingDeposit)
        val units = rate.produced[Resource.INFRASTRUCTURE] ?: 0
        val metalRate = rate.consumed[Resource.METAL] ?: 0
        val baseBudget = when {
            units <= 0 -> 0
            metalRate <= 0 -> Int.MAX_VALUE
            else -> (availableMetal.toLong() * units / metalRate).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        }
        val (infraNeeded, totalNeeded) = infraNeeded(planet, actions, maintenanceCost, capitolResources)
        val production = allocateIndustrialProduction(
            districts = industrialDistricts.map { district ->
                IndustrialCapacity(
                    base = district.generateResources().produced[Resource.INFRASTRUCTURE] ?: 0,
                    bonus = applySynergy(Resource.INFRASTRUCTURE, district.districtId, planet, TechnologyEnum.INDUSTRIAL_SYNERGY, technologies),
                    maximum = (district.infrastructureSetting ?: planet.infrastructureSetting) == InfrastructureSetting.MAXIMUM,
                )
            },
            baseBudget = baseBudget,
            demand = (totalNeeded - infraProducedByCapitol).coerceAtLeast(0),
            diversity = applyDiversity(technologies, DistrictEnum.INDUSTRIAL, planet),
            onAllocation = onDistrictProduction?.let { report ->
                { index, produced, baseUsed -> report(industrialDistricts[index].districtId, produced, baseUsed) }
            },
        )

        val metalUsed = if (units > 0 && metalRate > 0) {
            ((production.baseUsed.toLong() * metalRate + units - 1) / units).toInt()
        } else 0
        val produced = infraProducedByCapitol + production.produced
        val result = ProduceInfraResult.Success(produced, availableMetal - metalUsed, remainingDeposit)
        return if (isPlanning && produced < infraNeeded) {
            ProduceInfraResult.FailureWihSuccess(
                success = result.copy(newInfra = infraNeeded),
                error = ProduceInfraResult.Error.MissingInfra(infraNeeded - produced),
            )
        } else {
            result
        }
    }
}

private fun infraNeeded(
    planet: Planet,
    actions: List<Action>,
    maintenanceCost: CalculatePlanetMaintenanceUseCase,
    capitolResources: ResourceChange
): Pair<Int, Int> {
    val infraForMaintenance = maintenanceCost.invoke(planet.level)
    Log.d("ProduceInfra", "Infra needed for maintenance: $infraForMaintenance")
    val progressProductionRate = capitolResources.produced[Resource.PROGRESS] ?:0
    val progressInfraConsumptionRate = capitolResources.consumed[Resource.INFRASTRUCTURE] ?: 0
    val infraForProgress = (planet.progressSetting.toFloat() / progressProductionRate * progressInfraConsumptionRate).toInt()
    Log.d("ProduceInfra", "Infra for progress: $infraForProgress")

    var infraForBuilding = 0
    planet.districts
        .filterIsInstance<District.InConstruction>()
        .forEach { district ->
            val needed = DISTRICT_BUILD_COST - district.infra
            infraForBuilding += needed
            Log.d("ProduceInfra", "Infra needed for building ${district.type}: $needed")
        }
    infraForBuilding += actions.filterIsInstance<Action.DistrictAction.BuildDistrict>()
        .count() * DISTRICT_BUILD_COST

    val infraForModeChanging = actions
        .filterIsInstance<Action.DistrictAction.ChangeDistrictMode>()
        .count() * CHANGE_DISTRICT_MODE_COST
    Log.d("ProduceInfra", "Infra for mode changes: $infraForModeChanging")

    val infraNeeded =
        infraForMaintenance +
        infraForProgress +
        infraForModeChanging

    val totalNeededInfra = infraNeeded + infraForBuilding
    return Pair(infraNeeded, totalNeededInfra)
}