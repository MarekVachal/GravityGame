package com.marks2games.gravitygame.battle_game.domain

/** A one-way route allows travel only from [from] to [to]. */
data class BattleMapRoute(val from: Int, val to: Int, val oneWay: Boolean = false) {
    internal fun destinationFrom(nodeId: Int): Int? = when (nodeId) {
        from -> to
        to -> if (oneWay) null else from
        else -> error("Node $nodeId is not on route $this")
    }
}
