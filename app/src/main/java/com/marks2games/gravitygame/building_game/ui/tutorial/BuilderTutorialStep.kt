package com.marks2games.gravitygame.building_game.ui.tutorial

import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.TechnologyEnum
import com.marks2games.gravitygame.building_game.data.model.TechnologyResearchState
import com.marks2games.gravitygame.building_game.data.model.UrbanCenterMode

internal enum class BuilderTutorialStep {
    BUILD_PROSPECTORS,
    BUILD_CITY,
    START_RESEARCH,
    ROCKET_SCIENCE,
    SPACE_TRAVEL,
    BUILD_PLATFORM,
    PLAN_EXPEDITIONS,
    SUPPLY_ROCKET_MATERIALS,
    COLONIZE,
    AFTER_COLONIZATION,
}

internal fun builderTutorialStep(
    empire: Empire,
    nextPlanetCost: Int,
    expeditionIncome: Int,
    colonizedPlanetName: String?,
): BuilderTutorialStep {
    if (colonizedPlanetName != null) return BuilderTutorialStep.AFTER_COLONIZATION
    if (empire.expeditions >= nextPlanetCost || expeditionIncome > 0) return BuilderTutorialStep.COLONIZE

    fun finished(technology: TechnologyEnum): Boolean = empire.technologies.any {
        it.type == technology && it.state == TechnologyResearchState.FINISHED
    }

    if (!finished(TechnologyEnum.ROCKET_SCIENCE)) {
        val hasCity = empire.planets.any { planet -> planet.districts.any { it is District.UrbanCenter } }
        val hasResearch = empire.planets.any { planet ->
            planet.researchSetting > 0 && planet.districts.any {
                it is District.UrbanCenter && it.mode == UrbanCenterMode.RESEARCH
            }
        }
        val rocketScienceCost = empire.technologies.first { it.type == TechnologyEnum.ROCKET_SCIENCE }.cost
        if (!hasResearch && empire.research < rocketScienceCost) {
            if (hasCity) return BuilderTutorialStep.START_RESEARCH
            val hasProspectors = empire.planets.any { planet ->
                planet.districts.any { it is District.Prospectors }
            }
            return if (hasProspectors) BuilderTutorialStep.BUILD_CITY else BuilderTutorialStep.BUILD_PROSPECTORS
        }
        return BuilderTutorialStep.ROCKET_SCIENCE
    }
    if (!finished(TechnologyEnum.SPACE_TRAVELLING)) return BuilderTutorialStep.SPACE_TRAVEL

    val platformPlanets = empire.planets.filter { planet ->
        planet.districts.any { it is District.ExpeditionPlatform }
    }
    return when {
        platformPlanets.isEmpty() -> BuilderTutorialStep.BUILD_PLATFORM
        platformPlanets.none { it.expeditionsSetting > 0 } -> BuilderTutorialStep.PLAN_EXPEDITIONS
        else -> BuilderTutorialStep.SUPPLY_ROCKET_MATERIALS
    }
}
