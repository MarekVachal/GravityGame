package com.marks2games.gravitygame.building_game.ui.tutorial

import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.SmallPlanet
import com.marks2games.gravitygame.building_game.data.model.TechnologyEnum
import com.marks2games.gravitygame.building_game.data.model.TechnologyResearchState
import org.junit.Assert.assertEquals
import org.junit.Test

class BuilderTutorialStepTest {
    private val planet = Planet()
    private val empire = Empire(planets = listOf(planet), borderForNewPlanet = 100, lastGetPlanet = SmallPlanet)

    @Test
    fun guidesANewEmpireThroughResearchAndProduction() {
        val city = planet.copy(districts = planet.districts + District.UrbanCenter(districtId = 2))
        val research = city.copy(researchSetting = 10)
        assertEquals(BuilderTutorialStep.BUILD_PROSPECTORS, step(empire))
        val mining = planet.copy(districts = planet.districts + District.Prospectors(districtId = 1))
        assertEquals(BuilderTutorialStep.BUILD_CITY, step(empire.copy(planets = listOf(mining))))
        assertEquals(BuilderTutorialStep.START_RESEARCH, step(empire.copy(planets = listOf(city))))
        assertEquals(BuilderTutorialStep.ROCKET_SCIENCE, step(empire.copy(planets = listOf(research))))

        val rocketScience = empire.copy(planets = listOf(research)).finish(TechnologyEnum.ROCKET_SCIENCE)
        assertEquals(BuilderTutorialStep.SPACE_TRAVEL, step(rocketScience))
        val spaceTravel = rocketScience.finish(TechnologyEnum.SPACE_TRAVELLING)
        assertEquals(BuilderTutorialStep.BUILD_PLATFORM, step(spaceTravel))

        val platform = research.copy(districts = research.districts + District.ExpeditionPlatform(districtId = 3))
        assertEquals(BuilderTutorialStep.PLAN_EXPEDITIONS, step(spaceTravel.copy(planets = listOf(platform))))
        val producing = spaceTravel.copy(planets = listOf(platform.copy(expeditionsSetting = 10)))
        assertEquals(BuilderTutorialStep.SUPPLY_ROCKET_MATERIALS, step(producing))
        assertEquals(BuilderTutorialStep.COLONIZE, step(producing, projectedIncome = 10))
    }

    @Test
    fun showsTheFinalLessonOnlyAfterActualColonization() {
        val multiplePlanets = empire.copy(planets = listOf(planet, planet.copy(id = 1)), planetsCount = 2)
        assertEquals(BuilderTutorialStep.BUILD_PROSPECTORS, step(multiplePlanets))
        assertEquals(BuilderTutorialStep.COLONIZE, step(multiplePlanets.copy(expeditions = 100)))
        assertEquals(BuilderTutorialStep.AFTER_COLONIZATION, step(multiplePlanets, colony = "Planet 2"))
    }

    private fun step(state: Empire, projectedIncome: Int = 0, colony: String? = null): BuilderTutorialStep =
        builderTutorialStep(state, nextPlanetCost = 100, expeditionIncome = projectedIncome, colonizedPlanetName = colony)

    private fun Empire.finish(type: TechnologyEnum): Empire = copy(
        technologies = technologies.map {
            if (it.type == type) it.changeTechnologyState(TechnologyResearchState.FINISHED) else it
        },
    )
}
