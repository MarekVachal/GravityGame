package com.marks2games.gravitygame.battle_game.domain.ai

import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Destroyer
import com.marks2games.gravitygame.core.data.model.Ghost
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.Warper
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class AiSelectArmyTest {
    @Test
    fun minimumFleetHasOneShipOfEachType() {
        assertFleet(
            4,
            listOf(Warper(0), Cruiser(1), Destroyer(2), Ghost(3)),
            (1 until 2) to 1,
            (1 until 2) to 1,
        )
    }

    @Test
    fun customMapLimitUsesTheSecondDrawBoundFromTheCruiserCount() {
        assertFleet(
            8,
            listOf(Warper(0), Cruiser(1), Cruiser(2), Destroyer(3), Destroyer(4),
                Destroyer(5), Destroyer(6), Ghost(7)),
            (1 until 6) to 2,
            (1 until 5) to 4,
        )
    }

    @Test
    fun tinyMapLimitFillsRemainingSlotsWithGhostsInOrder() {
        assertFleet(
            11,
            listOf(Warper(0), Cruiser(1), Cruiser(2), Cruiser(3), Cruiser(4), Cruiser(5),
                Destroyer(6), Ghost(7), Ghost(8), Ghost(9), Ghost(10)),
            (1 until 9) to 5,
            (1 until 5) to 1,
        )
    }

    @Test
    fun sameSeedReproducesMultipleFleetsFromOneRandomStream() {
        val limits = listOf(11, 8, 4, 11)
        val first = Random(23)
        val second = Random(23)

        assertEquals(
            limits.map { createAiArmy(it, first) },
            limits.map { createAiArmy(it, second) },
        )
    }

    private fun assertFleet(limit: Int, expected: List<Ship>, vararg draws: Pair<IntRange, Int>) {
        val remaining = draws.iterator()
        val random = object : Random() {
            override fun nextInt(from: Int, until: Int): Int {
                val (range, value) = remaining.next()
                assertEquals(range.first, from)
                assertEquals(range.last + 1, until)
                return value
            }

            override fun nextBits(bitCount: Int): Int = error("Unexpected random bit draw")
        }

        val fleet = createAiArmy(limit, random)

        assertFalse(remaining.hasNext(), "Fleet generation skipped a random draw")
        assertEquals(limit, fleet.size)
        assertEquals(expected, fleet)
        assertEquals(expected.map(::shipAttributes), fleet.map(::shipAttributes))
    }

    private fun shipAttributes(ship: Ship): List<Int> =
        listOf(ship.firepower, ship.hp, ship.priority, ship.maintenanceCost)
}
