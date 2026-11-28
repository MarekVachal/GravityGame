package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.DistrictEnum
import com.marks2games.gravitygame.building_game.data.model.IndustrialMode
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.RocketMaterialsSetting
import com.marks2games.gravitygame.building_game.data.model.Technology
import com.marks2games.gravitygame.building_game.data.model.TechnologyEnum
import com.marks2games.gravitygame.building_game.domain.usecase.technology.ApplyDiversityTechnologyUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.ApplySynergyUseCase
import com.marks2games.gravitygame.core.domain.error.RocketMaterialsResult
import javax.inject.Inject

class ProduceRocketMaterialsUseCase @Inject constructor(
    private val applyDiversity: ApplyDiversityTechnologyUseCase,
    private val applySynergy: ApplySynergyUseCase
) {
    operator fun invoke(
        planet: Planet,
        technologies: List<Technology>,
        onDistrictProduction: ((districtId: Int, produced: Int, baseUsed: Int) -> Unit)? = null,
    ): RocketMaterialsResult {
        val districts = planet.districts.filterIsInstance<District.Industrial>().filter {
            it.isWorking && it.mode == IndustrialMode.ROCKET_MATERIALS &&
                (it.rocketMaterialsSetting ?: planet.rocketMaterialsSetting) != RocketMaterialsSetting.NOTHING
        }
        val rate = districts.firstOrNull()?.generateResources()
            ?: return RocketMaterialsResult.Success(planet.rocketMaterials, planet.metal, planet.organicSediment)
        val units = rate.produced[Resource.ROCKET_MATERIALS] ?: 0
        val metalRate = rate.consumed[Resource.METAL] ?: 0
        val sedimentRate = rate.consumed[Resource.ORGANIC_SEDIMENTS] ?: 0
        val metalBudget = if (metalRate > 0) {
            (planet.metal.coerceAtLeast(0).toLong() * units / metalRate)
                .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        } else Int.MAX_VALUE
        val sedimentBudget = if (sedimentRate > 0) {
            (planet.organicSediment.coerceAtLeast(0f).toDouble() * units / sedimentRate).toInt()
        } else Int.MAX_VALUE
        val baseBudget = minOf(metalBudget, sedimentBudget)

        val expeditionProduction = planet.districts.filterIsInstance<District.ExpeditionPlatform>()
            .firstOrNull()?.generateResources()
        fun materialsNeeded(resource: Resource, planned: Int): Int {
            val batchSize = expeditionProduction?.produced?.get(resource) ?: 0
            val materialCost = expeditionProduction?.consumed?.get(resource) ?: 0
            return if (batchSize > 0) (planned.toLong() * materialCost / batchSize).toInt() else 0
        }
        val forArmy = materialsNeeded(Resource.ARMY, planet.armyConstructionSetting)
        val forExpedition = materialsNeeded(Resource.EXPEDITIONS, planet.expeditionsSetting)

        val production = allocateIndustrialProduction(
            districts = districts.map { district ->
                IndustrialCapacity(
                    base = district.generateResources().produced[Resource.ROCKET_MATERIALS] ?: 0,
                    bonus = applySynergy(Resource.ROCKET_MATERIALS, district.districtId, planet, TechnologyEnum.INDUSTRIAL_SYNERGY, technologies),
                    maximum = (district.rocketMaterialsSetting ?: planet.rocketMaterialsSetting) == RocketMaterialsSetting.MAXIMUM,
                )
            },
            baseBudget = baseBudget,
            demand = (forArmy + forExpedition - planet.rocketMaterials).coerceAtLeast(0),
            diversity = applyDiversity(technologies, DistrictEnum.INDUSTRIAL, planet),
            onAllocation = onDistrictProduction?.let { report ->
                { index, produced, baseUsed -> report(districts[index].districtId, produced, baseUsed) }
            },
        )

        val metalUsed = if (units > 0 && metalRate > 0) {
            ((production.baseUsed.toLong() * metalRate + units - 1) / units).toInt()
        } else 0
        val sedimentUsed = if (units > 0) production.baseUsed.toFloat() / units * sedimentRate else 0f
        val result = RocketMaterialsResult.Success(
            updatedRocketMaterials = planet.rocketMaterials + production.produced,
            updatedMetal = planet.metal.coerceAtLeast(0) - metalUsed,
            updatedOrganicSediments = (planet.organicSediment - sedimentUsed).coerceAtLeast(0f),
        )
        val lackingForArmy = result.updatedRocketMaterials - forArmy
        val lackingForExpedition = lackingForArmy - forExpedition
        val error = when {
            lackingForArmy < 0 && lackingForExpedition < 0 ->
                RocketMaterialsResult.Error.InsufficientRocketMaterialsForArmyAndExpedition(lackingForArmy, lackingForExpedition)
            lackingForArmy < 0 -> RocketMaterialsResult.Error.InsufficientRocketMaterialsForArmy(lackingForArmy)
            lackingForExpedition < 0 -> RocketMaterialsResult.Error.InsufficientRocketMaterialsForExpedition(lackingForExpedition)
            else -> null
        }
        return if (error == null) result else RocketMaterialsResult.FailureWithSuccess(error = error, success = result)
    }
}
