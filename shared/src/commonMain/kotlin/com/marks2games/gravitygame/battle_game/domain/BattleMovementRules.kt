package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType

// Both Android loss selectors offer the six integer thresholds 1 through 6.
val battleLossRange = 1..6

fun List<Ship>.selectMovable(type: ShipType, count: Int): List<Ship> =
    filter { it.type == type && !it.hasMoved }.take(count)

fun Battlefield.lossBudget(position: Int, requested: Int): Int =
    if (isBase(position)) battleLossRange.last else requested

fun canTravelBetween(origin: Location, destination: Location, hostile: Players): Boolean =
    destination.id in origin.getConnectionsList() &&
        (origin.owner != hostile || destination.owner != hostile)

fun legalRoute(origin: Location, destination: Location, type: ShipType, hostile: Players): Boolean =
    type == ShipType.WARPER || canTravelBetween(origin, destination, hostile)
