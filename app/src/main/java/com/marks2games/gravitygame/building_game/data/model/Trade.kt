package com.marks2games.gravitygame.building_game.data.model

data class Trade(
    val stock: Map<Resource, Int> = emptyMap()
) {
    val stored: Long get() = stock.values.sumOf { it.toLong() }

    fun quantity(resource: Resource): Int = stock[resource] ?: 0

    fun toMap(): Map<String, Int> = stock.mapKeys { it.key.name }

    companion object {
        val resources = listOf(
            Resource.METAL, Resource.ORGANIC_SEDIMENTS, Resource.ROCKET_MATERIALS, Resource.RESEARCH
        )

        fun fromMap(map: Map<*, *>): Trade = Trade(
            resources.mapNotNull { resource ->
                (map[resource.name] as? Number)?.toInt()?.takeIf { it > 0 }?.let { resource to it }
            }.toMap()
        )
    }
}

enum class TradeDirection { BUY, SELL }

data class TradeOrder(
    val direction: TradeDirection,
    val resource: Resource,
    val quantity: Int,
    val tradePower: Int
) {
    fun toMap(): Map<String, Any> = mapOf(
        "direction" to direction.name,
        "resource" to resource.name,
        "quantity" to quantity,
        "tradePower" to tradePower
    )

    companion object {
        fun fromMap(map: Map<*, *>): TradeOrder = TradeOrder(
            direction = if (map["direction"] == TradeDirection.BUY.name) TradeDirection.BUY else TradeDirection.SELL,
            resource = Trade.resources.firstOrNull { it.name == map["resource"] } ?: Resource.METAL,
            quantity = (map["quantity"] as? Number)?.toInt() ?: 0,
            tradePower = (map["tradePower"] as? Number)?.toInt() ?: 0
        )
    }
}
