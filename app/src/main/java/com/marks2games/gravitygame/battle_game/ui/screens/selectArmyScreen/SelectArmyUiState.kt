package com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen

import com.marks2games.gravitygame.core.data.model.enum_class.ShipType

data class SelectArmyUiState(
    val numberCruisers: Int = 0,
    val numberDestroyers: Int = 0,
    val numberGhosts: Int = 0,
    val showShipInfoDialog: Boolean = false,
    val shipType: ShipType = ShipType.CRUISER,
    val numberWarpers: Int = 0,
)