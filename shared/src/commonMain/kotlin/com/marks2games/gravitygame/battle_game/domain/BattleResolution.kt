package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType

data class BattleResolution(
    val winner: Players,
    val location: Location,
    val myLosses: Map<ShipType, Int>,
    val enemyLosses: Map<ShipType, Int>,
)
