package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.SmallPlanet
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CreateNewPlanetUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.GeneratePlanetIdUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.CountPlanetsInInnerSphereUseCase
import io.mockk.mockk
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResolveScoredTerritoryUseCaseTest {
    private val innerPlanet = Planet(id = 0, isInnerSpherePlanet = true)
    private val eligible = Planet(id = 1, isInnerSpherePlanet = false)
    private val empire = Empire(
        planets = listOf(innerPlanet, eligible),
        borderForNewPlanet = 432,
        lastGetPlanet = SmallPlanet,
        expeditions = 12,
    )
    private val create = CreateNewPlanetUseCase(
        mockk(),
        GeneratePlanetIdUseCase(),
        CountPlanetsInInnerSphereUseCase(),
    )
    private val resolve = ResolveScoredTerritoryUseCase(create)

    @Test
    fun `a win grants one planet without charging expeditions or changing the threshold`() {
        val change = resolve(empire, BattleResultEnum.WIN, Random(42))
        val awarded = create(empire, chargeExpeditions = false)
        assertEquals(3, awarded.planetsCount)
        assertEquals(awarded.planets.last(), change.added)
        assertEquals(empire.expeditions, awarded.expeditions)
        assertEquals(empire.borderForNewPlanet, awarded.borderForNewPlanet)
        assertNull(change.removed)
    }

    @Test
    fun `only external planets can be lost and draws have no territory change`() {
        assertEquals(eligible, resolve(empire, BattleResultEnum.LOSE, Random(42)).removed)
        assertNull(resolve(empire.copy(planets = listOf(innerPlanet)), BattleResultEnum.LOSE, Random(42)).removed)
        assertEquals(ScoredTerritoryChange(), resolve(empire, BattleResultEnum.DRAW, Random(42)))
    }
}
