package com.marks2games.gravitygame.building_game.domain.usecase.utils

import android.util.Log
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.InfrastructureSetting
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Technology
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.GenerateBiomassUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.GenerateMetalByProspectorsUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.ProduceInfrastructureUseCase
import com.marks2games.gravitygame.core.domain.error.ProduceInfraResult
import javax.inject.Inject
import kotlin.math.floor
import kotlin.math.min

class MaxProgressProductionUseCase @Inject constructor(
    private val generateBiomass: GenerateBiomassUseCase,
    private val produceInfrastructure: ProduceInfrastructureUseCase,
    private val generateMetal: GenerateMetalByProspectorsUseCase
) {
    operator fun invoke(planet: Planet, actions: List<Action>, technologies: List<Technology>?):Int{
        if(technologies == null) return 0
        var updatedPlanet = planet
        updatedPlanet = updatedPlanet.copy(
            biomass = updatedPlanet.biomass + generateBiomass.invoke(planet, technologies)
        )
        updatedPlanet = updatedPlanet.copy(
            metal = generateMetal.invoke(updatedPlanet, technologies).first,
            progressSetting = 0,
            infrastructureSetting = InfrastructureSetting.MAXIMUM,
            districts = updatedPlanet.districts.map {
                if (it is District.Industrial) it.copy(infrastructureSetting = InfrastructureSetting.MAXIMUM) else it
            },
        )
        val resultInfra = produceInfrastructure.invoke(updatedPlanet, actions, true, technologies)
        val newInfra = when (resultInfra) {
            is ProduceInfraResult.Success -> resultInfra.newInfra
            is ProduceInfraResult.FailureWihSuccess -> resultInfra.success.newInfra
            else -> null
        }
        Log.d("MaxProgressProduction", "newInfra=$newInfra")

        if (newInfra != null) {
            updatedPlanet = updatedPlanet.copy(
                infrastructure = newInfra
            )
        }
        Log.d("MaxProgressProduction", "updatedPlanet=${updatedPlanet.infrastructure}")

        val biomassInt = floor(updatedPlanet.biomass).toInt()
        return min(biomassInt, updatedPlanet.infrastructure)
    }
}