package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.BASE_SHIP_PRICE
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.SmallPlanet
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import org.junit.Assert.assertEquals
import org.junit.Test

class EmpireFleetTest {
    private val buildShip = BuildNewShipUseCase()
    private val platform = District.ExpeditionPlatform(districtId = 3)

    @Test
    fun completesEveryShipTypeWithoutReplacingAnOlderDockedShip() {
        for (type in ShipType.entries) {
            val planet = Planet(
                districts = listOf(platform),
                army = BASE_SHIP_PRICE + 7,
                buildingShip = type,
                dockingShip = ShipType.CRUISER,
            )

            val (updated, completed) = buildShip(planet)

            assertEquals(type, completed)
            assertEquals(planet.copy(army = 7, buildingShip = null), updated)
        }
    }

    @Test
    fun leavesTheOrderQueuedUntilThePlatformCanBuildIt() {
        val planet = Planet(
            districts = listOf(platform),
            army = BASE_SHIP_PRICE - 1,
            buildingShip = ShipType.WARPER,
        )
        assertEquals(planet to null, buildShip(planet))
        val disabled = planet.copy(army = BASE_SHIP_PRICE, districts = listOf(platform.copy(isWorking = false)))
        assertEquals(disabled to null, buildShip(disabled))
    }

    @Test
    fun roundTripsAFullFleetAndKeepsTheNextIdAfterLosses() {
        val ships = (1..24).associate { -it to ShipType.entries[it % ShipType.entries.size] }
        val empire = Empire(
            planets = emptyList(),
            borderForNewPlanet = 100,
            lastGetPlanet = SmallPlanet,
            fleet = ships - (-24),
            nextFleetShipId = -25,
        )
        val saved = empire.toMap().mapNotNull { (key, value) -> value?.let { key to it } }.toMap()
        val restored = Empire.fromMap(saved)

        assertEquals(empire.fleet, restored.fleet)
        assertEquals(-25, restored.nextFleetShipId)
    }

    @Test
    fun loadsAnEmpireSavedBeforeFleetStorage() {
        val empire = Empire.fromMap(emptyMap())
        assertEquals(emptyMap<Int, ShipType>(), empire.fleet)
        assertEquals(-1, empire.nextFleetShipId)
    }
}
