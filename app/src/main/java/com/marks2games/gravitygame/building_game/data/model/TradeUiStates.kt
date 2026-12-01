package com.marks2games.gravitygame.building_game.data.model

data class TradeUiStates(
    val selectedPlanetId: Int? = null,
    val direction: TradeDirection = TradeDirection.BUY,
    val resource: Resource = Resource.METAL,
    val quantity: String = "1",
    val tradePower: String = "0",
) : java.io.Serializable {
    val order: TradeOrder
        get() = TradeOrder(
            direction = direction,
            resource = resource,
            quantity = quantity.toIntOrNull() ?: 0,
            tradePower = if (resource == Resource.RESEARCH || tradePower.isEmpty()) {
                0
            } else {
                tradePower.toIntOrNull() ?: -1
            },
        )
}
