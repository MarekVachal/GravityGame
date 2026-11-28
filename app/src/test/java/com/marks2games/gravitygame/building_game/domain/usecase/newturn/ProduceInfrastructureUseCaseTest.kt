package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import android.util.Log
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.RocketMaterialsSetting
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddInfrastructureProductionActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddRocketMaterialsProductionActionUseCase
import com.marks2games.gravitygame.core.domain.error.RocketMaterialsResult
import com.marks2games.gravitygame.building_game.data.model.IndustrialMode
import com.marks2games.gravitygame.building_game.data.model.InfrastructureSetting
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.ResourceChange
import com.marks2games.gravitygame.building_game.data.model.SmallPlanet
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculatePlanetMaintenanceUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.ApplyDiversityTechnologyUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.ApplySynergyUseCase
import com.marks2games.gravitygame.core.domain.error.ProduceInfraResult
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@ExperimentalCoroutinesApi
class ProduceInfrastructureUseCaseTest {

    private lateinit var maintenanceCost: CalculatePlanetMaintenanceUseCase
    private lateinit var applyDiversity: ApplyDiversityTechnologyUseCase
    private lateinit var applySynergy: ApplySynergyUseCase
    private lateinit var useCase: ProduceInfrastructureUseCase

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.d("ProduceInfra", any()) } returns 0
        maintenanceCost = mockk()
        applyDiversity = mockk()
        applySynergy = mockk()
        useCase = ProduceInfrastructureUseCase(maintenanceCost, applyDiversity, applySynergy)
    }

    @After
    fun tearDown() {
        unmockkStatic(Log::class)
    }

    private fun createCapitolDistrict(infraProduced: Int): District.Capitol {
        return mockk(relaxed = true) {
            every { generateResources() } returns ResourceChange(
                produced = mapOf(Resource.INFRASTRUCTURE to infraProduced),
                consumed = emptyMap()
            )
        }
    }

    private fun createIndustrialDistrict(
        districtId: Int,
        baseInfra: Int,
        metalConsumed: Int,
        isWorking: Boolean = true
    ): District.Industrial {
        return mockk {
            every { this@mockk.mode } returns IndustrialMode.INFRASTRUCTURE
            every { infrastructureSetting } returns null
            every { this@mockk.isWorking } returns isWorking
            every { this@mockk.districtId } returns districtId
            every { generateResources() } returns ResourceChange(
                produced = mapOf(Resource.INFRASTRUCTURE to baseInfra),
                consumed = mapOf(Resource.METAL to metalConsumed)
            )
        }
    }

    @Test
    fun `produces infrastructure only from capitol`() {
        val planet = Planet(
            districts = listOf(createCapitolDistrict(3)),
            planetMetal = 10,
            metal = 10,
            infrastructureSetting = InfrastructureSetting.NOTHING,
            level = 1,
            progressSetting = 0,
            type = SmallPlanet
        )

        every { maintenanceCost.invoke(any()) } returns 0
        every { applyDiversity(any(), any(), any()) } returns 1f
        every { applySynergy(any(), any(), any(), any(), any()) } returns 0

        val result = useCase(planet, emptyList(), isPlanning = false, technologies = emptyList())

        assertTrue(result is ProduceInfraResult.Success)
        result as ProduceInfraResult.Success
        assertEquals(3, result.newInfra)
        assertEquals(10, result.newMetal)
        assertEquals(7, result.newPlanetMetal)
    }

    @Test
    fun `produces infrastructure with synergy and diversity`() {
        val capitol = createCapitolDistrict(2)
        val industrial = createIndustrialDistrict(1, 5, 1)

        val planet = Planet(
            districts = listOf(capitol, industrial),
            planetMetal = 10,
            metal = 10,
            infrastructureSetting = InfrastructureSetting.MAXIMUM,
            level = 1,
            progressSetting = 0,
            type = SmallPlanet
        )

        every { maintenanceCost.invoke(any()) } returns 0
        every { applyDiversity(any(), any(), any()) } returns 1.5f
        every { applySynergy(any(), any(), any(), any(), any()) } returns 3

        val result = useCase(planet, emptyList(), isPlanning = false, technologies = emptyList())

        assertTrue(result is ProduceInfraResult.Success)
        result as ProduceInfraResult.Success
        assertEquals(14, result.newInfra) // (5+3)*1.5 + 2 = 14
    }

    @Test
    fun `maximum production spends only available metal and has no industrial bonus at zero stock`() {
        val planet = Planet(
            districts = listOf(createCapitolDistrict(2), createIndustrialDistrict(1, 10, 50)),
            planetMetal = 10,
            metal = 0,
            infrastructureSetting = InfrastructureSetting.MAXIMUM,
            type = SmallPlanet,
        )
        every { maintenanceCost.invoke(any()) } returns 0
        every { applyDiversity(any(), any(), any()) } returns 1f
        every { applySynergy(any(), any(), any(), any(), any()) } returns 3

        assertEquals(
            ProduceInfraResult.Success(2, 0, 8),
            useCase(planet, emptyList(), isPlanning = false, technologies = emptyList()),
        )
        every { applySynergy(any(), any(), any(), any(), any()) } returns 0
        assertEquals(
            ProduceInfraResult.Success(3, 2, 8),
            useCase(planet.copy(metal = 7), emptyList(), isPlanning = false, technologies = emptyList()),
        )
    }

    @Test
    fun `infrastructure actions target one district and usage covers only remaining demand`() {
        val first = District.Industrial(districtId = 1)
        val second = District.Industrial(districtId = 2)
        val third = District.Industrial(districtId = 3, infrastructureSetting = InfrastructureSetting.USAGE)
        val planet = Planet(districts = listOf(createCapitolDistrict(0), third, second, first), metal = 140, type = SmallPlanet)
        val queue = AddInfrastructureProductionActionUseCase()
        val firstAction = queue(emptyList(), planet.id, InfrastructureSetting.MAXIMUM, districtId = 1)
        val actions = queue(firstAction, planet.id, InfrastructureSetting.NOTHING, districtId = 2)
        val updated = SetResourcesProduceUseCase()(planet, actions)
        every { maintenanceCost.invoke(any()) } returns 60
        every { applyDiversity(any(), any(), any()) } returns 1f
        every { applySynergy(any(), any(), any(), any(), any()) } returns 0

        assertEquals(2, actions.size)
        val allocations = mutableMapOf<Int, Pair<Int, Int>>()
        val result = useCase(updated, emptyList(), false, emptyList()) { id, produced, base ->
            allocations[id] = produced to base
        }
        assertEquals(ProduceInfraResult.Success(60, 80, planet.planetMetal), result)
        assertEquals(mapOf(1 to (50 to 50), 3 to (10 to 10)), allocations)
    }

    @Test
    fun `rocket material settings are applied per district and inherit the planet setting when absent`() {
        val first = District.Industrial(districtId = 1, mode = IndustrialMode.ROCKET_MATERIALS)
        val second = District.Industrial(districtId = 2, mode = IndustrialMode.ROCKET_MATERIALS)
        val planet = Planet(districts = listOf(first, second), metal = 60, organicSediment = 60f, type = SmallPlanet)
        val actions = AddRocketMaterialsProductionActionUseCase()(
            emptyList(), planet.id, RocketMaterialsSetting.NOTHING, districtId = 1,
        )
        val updated = SetResourcesProduceUseCase()(planet, actions)
        every { applyDiversity(any(), any(), any()) } returns 1f
        every { applySynergy(any(), any(), any(), any(), any()) } returns 0

        val allocations = mutableMapOf<Int, Pair<Int, Int>>()
        val result = ProduceRocketMaterialsUseCase(applyDiversity, applySynergy)(updated, emptyList()) { id, produced, base ->
            allocations[id] = produced to base
        }
        assertEquals(RocketMaterialsResult.Success(10, 40, 40f), result)
        assertEquals(mapOf(2 to (10 to 10)), allocations)
    }

    @Test
    fun `rocket materials cover partial expedition and army plans with less than a full batch of inputs`() {
        val planet = Planet(
            districts = listOf(
                District.Industrial(districtId = 1, mode = IndustrialMode.ROCKET_MATERIALS),
                District.ExpeditionPlatform(districtId = 2),
            ),
            metal = 18,
            organicSediment = 18f,
            rocketMaterialsSetting = RocketMaterialsSetting.USAGE,
            armyConstructionSetting = 4,
            expeditionsSetting = 5,
            type = SmallPlanet,
        )
        every { applyDiversity(any(), any(), any()) } returns 1f
        every { applySynergy(any(), any(), any(), any(), any()) } returns 0

        val result = ProduceRocketMaterialsUseCase(applyDiversity, applySynergy)(planet, emptyList())

        assertEquals(RocketMaterialsResult.Success(9, 0, 0f), result)
    }

    @Test
    fun `returns FailureWithSuccess when not enough infra and planning`() {
        val capitol = createCapitolDistrict(1)
        val industrial = createIndustrialDistrict(1, 5, 1)

        val planet = Planet(
            districts = listOf(capitol, industrial),
            planetMetal = 10,
            metal = 10,
            infrastructureSetting = InfrastructureSetting.USAGE,
            level = 1,
            progressSetting = 10,
            type = SmallPlanet
        )

        every { maintenanceCost.invoke(any()) } returns 10
        every { applyDiversity(any(), any(), any()) } returns 1f
        every { applySynergy(any(), any(), any(), any(), any()) } returns 0

        val result = useCase(planet, emptyList(), isPlanning = true, technologies = emptyList())

        assertTrue(result is ProduceInfraResult.FailureWihSuccess)
        result as ProduceInfraResult.FailureWihSuccess
        assertTrue(result.error is ProduceInfraResult.Error.MissingInfra)
    }

    @Test
    fun `returns affordable production when not enough infra and not planning`() {
        val capitol = createCapitolDistrict(1)
        val industrial = createIndustrialDistrict(1, 5, 1)

        val planet = Planet(
            districts = listOf(capitol, industrial),
            planetMetal = 10,
            metal = 10,
            infrastructureSetting = InfrastructureSetting.USAGE,
            level = 1,
            progressSetting = 10,
            type = SmallPlanet
        )

        every { maintenanceCost.invoke(any()) } returns 10
        every { applyDiversity(any(), any(), any()) } returns 1f
        every { applySynergy(any(), any(), any(), any(), any()) } returns 0

        val result = useCase(planet, emptyList(), isPlanning = false, technologies = emptyList())

        assertEquals(ProduceInfraResult.Success(6, 9, 9), result)
    }
}
