package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType

fun canTravelBetween(origin: Location, destination: Location, hostile: Players): Boolean =
    destination.id in origin.getConnectionsList() &&
        (origin.owner != hostile || destination.owner != hostile)

fun legalRoute(origin: Location, destination: Location, type: ShipType, hostile: Players): Boolean =
    type == ShipType.WARPER || canTravelBetween(origin, destination, hostile)
