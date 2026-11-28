package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.Technology
import com.marks2games.gravitygame.building_game.data.model.TechnologyResearchState
import com.marks2games.gravitygame.building_game.data.model.Trade
import com.marks2games.gravitygame.building_game.data.model.TradeDirection
import com.marks2games.gravitygame.building_game.data.model.TradeOrder
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculateMetalCapacityUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculateOrganicSedimentsCapacityUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculateRocketMaterialCapacityUseCase
import java.math.BigInteger
import javax.inject.Inject

class TradeUseCase @Inject constructor(
    private val metalCapacity: CalculateMetalCapacityUseCase,
    private val organicCapacity: CalculateOrganicSedimentsCapacityUseCase,
    private val rocketCapacity: CalculateRocketMaterialCapacityUseCase
) {
    enum class Rejection {
        INVALID_ORDER, PLANET_MISSING, TRADE_POWER, FUEL, PLANET_STOCK,
        CENTER_CAPACITY, CENTER_STOCK, CREDITS, PLANET_CAPACITY
    }

    data class Quote(
        val credits: BigInteger,
        val fuel: Int,
        val rejection: Rejection? = null
    )

    data class TurnResult(
        val empire: Empire,
        val rejected: List<Pair<Action.TradeAction, Rejection>>
    )

    fun applyOrders(empire: Empire): TurnResult {
        var updated = empire.copy(credits = empire.credits - empire.credits / BigInteger.valueOf(100))
        val rejected = buildList {
            for (action in empire.actions.filterIsInstance<Action.TradeAction>()) {
                val planet = updated.planets.find { it.id == action.planetId }
                val order = action.setting
                val quote = quote(updated, planet, order)
                val rejection = quote.rejection
                if (rejection == null && planet != null) {
                    updated = applyOrder(updated, planet, order, quote)
                } else {
                    add(action to (rejection ?: Rejection.PLANET_MISSING))
                }
            }
        }
        return TurnResult(updated, rejected)
    }

    fun quote(empire: Empire, planet: Planet?, order: TradeOrder): Quote {
        if (order.resource !in Trade.resources || order.quantity <= 0 || order.tradePower < 0) {
            return Quote(BigInteger.ZERO, 0, Rejection.INVALID_ORDER)
        }
        val buying = order.direction == TradeDirection.BUY
        val base = when (order.resource) {
            Resource.RESEARCH -> 100L + empire.technologies.sumOf { technology ->
                when {
                    technology is Technology.MultiplyTechnology -> technology.level.toLong()
                    technology.state == TechnologyResearchState.FINISHED -> 1L
                    else -> 0L
                }
            }
            Resource.ROCKET_MATERIALS -> 500L
            else -> 100L
        }.toBigInteger()
        // Keep tenths of a credit until the total is priced.
        val units = order.quantity.toBigInteger()
        val priceAdjustment = base * units - (100L * order.tradePower).toBigInteger()
        val unitTenths = (base * BigInteger.TEN + if (buying) priceAdjustment else -priceAdjustment)
            .coerceAtLeast(base * 2.toBigInteger())
        val total = (unitTenths * units + 9.toBigInteger()) / BigInteger.TEN
        val fuel = 1 + (order.quantity - 1) / 10
        val rejection = when {
            planet == null -> Rejection.PLANET_MISSING
            order.tradePower > empire.tradePower ||
                (order.resource == Resource.RESEARCH && order.tradePower != 0) -> Rejection.TRADE_POWER
            planet.organicSediment < fuel -> Rejection.FUEL
            buying && empire.trade.quantity(order.resource) < order.quantity -> Rejection.CENTER_STOCK
            buying && empire.credits < total -> Rejection.CREDITS
            buying && !fitsPlanet(empire, planet, order, fuel) -> Rejection.PLANET_CAPACITY
            !buying && !hasStock(empire, planet, order, fuel) -> Rejection.PLANET_STOCK
            !buying && (empire.trade.stored + order.quantity > empire.tradeCapacity ||
                empire.trade.quantity(order.resource).toLong() + order.quantity > Int.MAX_VALUE) ->
                Rejection.CENTER_CAPACITY
            else -> null
        }
        return Quote(total, fuel, rejection)
    }

    private fun fitsPlanet(empire: Empire, planet: Planet, order: TradeOrder, fuel: Int): Boolean =
        when (order.resource) {
            Resource.METAL -> planet.metal.toLong() + order.quantity <= metalCapacity(planet)
            Resource.ORGANIC_SEDIMENTS ->
                planet.organicSediment.toDouble() - fuel + order.quantity <= organicCapacity(planet).toDouble()
            Resource.ROCKET_MATERIALS -> planet.rocketMaterials.toLong() + order.quantity <= rocketCapacity(planet)
            Resource.RESEARCH -> empire.research.toLong() + order.quantity <= Int.MAX_VALUE
            else -> false
        }

    private fun hasStock(empire: Empire, planet: Planet, order: TradeOrder, fuel: Int): Boolean =
        when (order.resource) {
            Resource.METAL -> planet.metal >= order.quantity
            Resource.ORGANIC_SEDIMENTS -> planet.organicSediment.toDouble() - fuel >= order.quantity
            Resource.ROCKET_MATERIALS -> planet.rocketMaterials >= order.quantity
            Resource.RESEARCH -> empire.research >= order.quantity
            else -> false
        }

    private fun applyOrder(empire: Empire, planet: Planet, order: TradeOrder, quote: Quote): Empire {
        val buying = order.direction == TradeDirection.BUY
        val units = if (buying) order.quantity else -order.quantity
        val newQuantity = empire.trade.quantity(order.resource) - units
        val stock = if (newQuantity == 0) empire.trade.stock - order.resource
        else empire.trade.stock + (order.resource to newQuantity)
        val updatedPlanet = planet.copy(
            metal = planet.metal + if (order.resource == Resource.METAL) units else 0,
            organicSediment = planet.organicSediment - quote.fuel +
                if (order.resource == Resource.ORGANIC_SEDIMENTS) units else 0,
            rocketMaterials = planet.rocketMaterials +
                if (order.resource == Resource.ROCKET_MATERIALS) units else 0
        )
        return empire.copy(
            planets = empire.planets.map { if (it.id == planet.id) updatedPlanet else it },
            trade = Trade(stock),
            credits = if (buying) empire.credits - quote.credits else empire.credits + quote.credits,
            tradePower = empire.tradePower - order.tradePower,
            research = empire.research + if (order.resource == Resource.RESEARCH) units else 0
        )
    }
}
