package com.marks2games.gravitygame.building_game.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanetDistrictSaveTest {
    @Test
    fun keepsThePlatformAtItsSavedDistrict() {
        val planet = planetWithPlatform(SmallPlanet, districtId = 3)
        val savedPlanet = planet.toMap().mapNotNull { (key, value) ->
            value?.let { key to it }
        }.toMap()

        val savedDistricts = savedPlanet["districts"] as List<*>
        val savedPlatform = savedDistricts.last() as Map<*, *>
        assertEquals(3, savedPlatform["districtId"])
        assertEquals(planet.districtLayout(), Planet.fromMap(savedPlanet).districtLayout())
    }

    @Test
    fun recoversThePlatformFromTheUnclaimedSlotInLegacySaves() {
        for (planetType in listOf(SmallPlanet, MediumPlanet, LargePlanet)) {
            val planet = planetWithPlatform(planetType, districtId = 3)
            assertEquals(planetType.name, planet.districtLayout(), loadLegacySave(planet).districtLayout())
        }
    }

    @Test
    fun recoversALegacyPlatformThatReplacedTheCapitol() {
        val planet = planetWithPlatform(SmallPlanet, districtId = 0)
        assertEquals(planet.districtLayout(), loadLegacySave(planet).districtLayout())
    }

    private fun Planet.districtLayout() = districts.map { it.districtId to it.type }

    private fun planetWithPlatform(type: PlanetType, districtId: Int): Planet {
        // Finishing construction appends the platform to the end of the district list.
        val districts = type.districts.filterNot { it.districtId == districtId } +
            District.ExpeditionPlatform(districtId = districtId)
        return Planet(type = type, districts = districts)
    }

    private fun loadLegacySave(planet: Planet): Planet {
        val districts = planet.districts.map { district ->
            val saved = district.toMap()
            if (district is District.ExpeditionPlatform) saved - "districtId" else saved
        }
        return Planet.fromMap(mapOf("type" to planet.type.name, "districts" to districts))
    }
}
