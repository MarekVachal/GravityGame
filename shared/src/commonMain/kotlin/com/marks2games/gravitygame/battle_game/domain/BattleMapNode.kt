package com.marks2games.gravitygame.battle_game.domain

/** Center in percent of map width from start and map height from top. */
data class BattleMapNode(
    val id: Int,
    val xPercent: Int,
    val yPercent: Int,
    /** Destinations reachable along outgoing routes, in traversal order. */
    val connections: List<Int>,
) {
    constructor(id: Int, xPercent: Int, yPercent: Int, vararg routes: BattleMapRoute) :
        this(id, xPercent, yPercent, routes.mapNotNull { it.destinationFrom(id) })
}
