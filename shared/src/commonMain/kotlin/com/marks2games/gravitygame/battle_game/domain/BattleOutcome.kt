package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players

fun battleOutcome(locations: List<Location>, battlefield: Battlefield, player: Players): BattleResultEnum? {
    val opponent = when (player) {
        Players.PLAYER1 -> Players.PLAYER2
        Players.PLAYER2 -> Players.PLAYER1
        Players.NONE -> return null
    }

    val playerBaseCaptured = locations[battlefield.baseOf(player)].owner == opponent
    val opponentBaseCaptured = locations[battlefield.baseOf(opponent)].owner == player
    return when {
        playerBaseCaptured && opponentBaseCaptured -> BattleResultEnum.DRAW
        !playerBaseCaptured && !opponentBaseCaptured && locations.all {
            it.myShipList.isEmpty() && it.enemyShipList.isEmpty()
        } -> BattleResultEnum.DRAW
        playerBaseCaptured || locations.all { it.myShipList.isEmpty() } -> BattleResultEnum.LOSE
        opponentBaseCaptured || locations.all { it.enemyShipList.isEmpty() } -> BattleResultEnum.WIN
        else -> null
    }
}
