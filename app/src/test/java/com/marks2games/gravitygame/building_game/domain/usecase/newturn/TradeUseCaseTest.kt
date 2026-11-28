package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.SmallPlanet
import com.marks2games.gravitygame.building_game.data.model.Technology
import com.marks2games.gravitygame.building_game.data.model.TechnologyResearchState
import com.marks2games.gravitygame.building_game.data.model.Trade
import com.marks2games.gravitygame.building_game.data.model.TradeDirection
import com.marks2games.gravitygame.building_game.data.model.TradeOrder
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculateMetalCapacityUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculateOrganicSedimentsCapacityUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculateRocketMaterialCapacityUseCase
import java.math.BigInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TradeUseCaseTest {
    private val trade = TradeUseCase(
        CalculateMetalCapacityUseCase(),
        CalculateOrganicSedimentsCapacityUseCase(),
        CalculateRocketMaterialCapacityUseCase()
    )
    private val planet = Planet(id = 1, type = SmallPlanet, metal = 20, organicSediment = 10f)
    private val empire = Empire(
        planets = listOf(planet),
        borderForNewPlanet = 100,
        lastGetPlanet = SmallPlanet,
        credits = 1000.toBigInteger(),
        tradePower = 3
    )

    @Test
    fun `sell and buy in order consume fuel and assigned power and settle after credit deduction`() {
        val actions = listOf(
            order(TradeDirection.SELL, Resource.METAL, 5, 2),
            order(TradeDirection.BUY, Resource.METAL, 3, 1)
        )
        val result = trade.applyOrders(empire.copy(actions = actions))

        assertTrue(result.rejected.isEmpty())
        assertEquals(980.toBigInteger(), result.empire.credits)
        assertEquals(2, result.empire.trade.quantity(Resource.METAL))
        assertEquals(18, result.empire.planets.single().metal)
        assertEquals(8f, result.empire.planets.single().organicSediment, 0f)
        assertEquals(0, result.empire.tradePower)
    }

    @Test
    fun `organic sale needs fuel in addition to payload and is all or nothing`() {
        val action = order(TradeDirection.SELL, Resource.ORGANIC_SEDIMENTS, 11, 1)
        val source = planet.copy(organicSediment = 12f)
        val result = trade.applyOrders(empire.copy(planets = listOf(source), actions = listOf(action)))

        assertEquals(TradeUseCase.Rejection.PLANET_STOCK, result.rejected.single().second)
        assertEquals(source, result.empire.planets.single())
        assertEquals(990.toBigInteger(), result.empire.credits)
        assertEquals(3, result.empire.tradePower)
        assertEquals(0L, result.empire.trade.stored)
    }

    @Test
    fun `both price floors apply and research price counts finished technologies`() {
        val market = empire.copy(
            tradePower = 30,
            trade = Trade(mapOf(Resource.METAL to 1)),
            technologies = listOf(
                Technology.SimpleTechnology.RocketScience(state = TechnologyResearchState.FINISHED),
                Technology.MultiplyTechnology.Cybernetics(level = 2, state = TechnologyResearchState.SELECTED)
            )
        )
        val buy = trade.quote(market, planet, TradeOrder(TradeDirection.BUY, Resource.METAL, 1, 30))
        val sell = trade.quote(market, planet, TradeOrder(TradeDirection.SELL, Resource.METAL, 11, 0))
        val research = TradeOrder(TradeDirection.SELL, Resource.RESEARCH, 2, 0)
        val researchSale = trade.quote(market.copy(research = 2), planet, research)

        assertEquals(20.toBigInteger(), buy.credits)
        assertEquals(220.toBigInteger(), sell.credits)
        assertEquals(2, sell.fuel)
        assertEquals(165.toBigInteger(), researchSale.credits)
        assertEquals(TradeUseCase.Rejection.TRADE_POWER,
            trade.quote(market, planet, research.copy(tradePower = 1)).rejection)
    }

    @Test
    fun `losing a planet lowers shared capacity without discarding existing stock`() {
        val expanded = empire.copy(planetsCount = 2, trade = Trade(mapOf(Resource.RESEARCH to 50)))
        val sale = order(TradeDirection.SELL, Resource.METAL, 1, 0)
        val beforeLoss = trade.applyOrders(expanded.copy(actions = listOf(sale))).empire
        val afterLoss = trade.applyOrders(beforeLoss.copy(planetsCount = 1))

        assertEquals(100L, beforeLoss.tradeCapacity)
        assertEquals(50L, afterLoss.empire.tradeCapacity)
        assertEquals(51L, afterLoss.empire.trade.stored)
        assertEquals(TradeUseCase.Rejection.CENTER_CAPACITY, afterLoss.rejected.single().second)
    }

    @Test
    fun `Firestore mapping preserves large balances and legacy numeric credits`() {
        val rich = empire.copy(credits = BigInteger.TEN.pow(35), trade = Trade(mapOf(Resource.METAL to 4)))
        val data = rich.toMap().filterValues { it != null }.mapValues { checkNotNull(it.value) }
        val restored = Empire.fromMap(data)
        val legacy = Empire.fromMap((data - "trade") + (Resource.CREDITS.name to 200L))

        assertEquals(rich.credits, restored.credits)
        assertEquals(rich.trade, restored.trade)
        assertEquals(200.toBigInteger(), legacy.credits)
        assertEquals(Trade(), legacy.trade)
    }

    private fun order(direction: TradeDirection, resource: Resource, quantity: Int, power: Int) =
        Action.TradeAction(planetId = planet.id, setting = TradeOrder(direction, resource, quantity, power))
}
