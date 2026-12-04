package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleMapEnum

object TinyMapTopology {
    val id = BattleMapEnum.TINY
    const val secondsForTurn = 80

    private val route01 = BattleMapRoute(0, 1)
    private val route03 = BattleMapRoute(0, 3)
    private val route02 = BattleMapRoute(0, 2)
    private val route14 = BattleMapRoute(1, 4)
    private val route15 = BattleMapRoute(1, 5)
    private val route34 = BattleMapRoute(3, 4)
    private val route36 = BattleMapRoute(3, 6)
    private val route26 = BattleMapRoute(2, 6)
    private val route25 = BattleMapRoute(2, 5)
    private val route74 = BattleMapRoute(7, 4)
    private val route75 = BattleMapRoute(7, 5)
    private val route76 = BattleMapRoute(7, 6)

    // Rendering and movement overlays use this order and endpoint orientation.
    val routes = listOf(route01, route03, route02, route14, route15, route34,
        route36, route26, route25, route74, route75, route76)

    // Planning traverses each node's connections in its own order.
    val nodes = listOf(
        BattleMapNode(0, 10, 50, route01, route02, route03),
        BattleMapNode(1, 30, 25, route01, route15, route14),
        BattleMapNode(2, 30, 75, route02, route25, route26),
        BattleMapNode(3, 40, 50, route03, route34, route36),
        BattleMapNode(4, 70, 25, route14, route34, route74),
        BattleMapNode(5, 60, 50, route15, route25, route75),
        BattleMapNode(6, 70, 75, route26, route36, route76),
        BattleMapNode(7, 90, 50, route74, route75, route76),
    )

    val battlefield = Battlefield(
        player1Base = nodes.first().id,
        player2Base = nodes.last().id,
        shipLimitOnPosition = 6,
        shipLimitOnMap = 11,
    )

}
