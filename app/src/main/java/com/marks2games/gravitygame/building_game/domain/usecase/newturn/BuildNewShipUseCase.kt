package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import com.marks2games.gravitygame.building_game.data.BuilderGameConstants
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import javax.inject.Inject

class BuildNewShipUseCase @Inject constructor() {
    operator fun invoke(planet: Planet): Pair<Planet, ShipType?> {
        val ship = planet.buildingShip ?: return planet to null
        val price = BuilderGameConstants.BASE_SHIP_PRICE
        if (planet.army < price || planet.districts.none { it is District.ExpeditionPlatform && it.isWorking }) {
            return planet to null
        }
        return planet.copy(army = planet.army - price, buildingShip = null) to ship
    }
}