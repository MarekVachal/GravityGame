package com.marks2games.gravitygame.battle_game.ui.maps

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.marks2games.gravitygame.battle_game.data.model.FleetMove
import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.battle_game.ui.screens.battleMapScreen.BattleViewModel

abstract class BattleMap {
    abstract val mapName: Int
    abstract val boxSize: Dp
    abstract val planetSize: Dp
    abstract val explosionSize: Dp
    abstract val flagSize: Dp
    abstract val secondsForTurn: Int
    abstract val shipLimitOnMap: Int
    abstract val shipLimitOnPosition: Int
    abstract val locationList: List<Location>
    abstract val player1Base: Int
    abstract val player2Base: Int

    @Composable
    abstract fun MapLayout(
        modifier: Modifier,
        battleModel: BattleViewModel,
        record: List<FleetMove>,
        enemyRecord: List<Ship>,
        locationList: List<Location>
    )
}
