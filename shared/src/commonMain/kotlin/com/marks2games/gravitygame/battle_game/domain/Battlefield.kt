package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players

data class Battlefield(
    val player1Base: Int,
    val player2Base: Int,
    val shipLimitOnPosition: Int,
    val shipLimitOnMap: Int,
) {
    fun isBase(position: Int?) = position == player1Base || position == player2Base

    fun baseOf(player: Players): Int = if (player == Players.PLAYER1) player1Base else player2Base
}
