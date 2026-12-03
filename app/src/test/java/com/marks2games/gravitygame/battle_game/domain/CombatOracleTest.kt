package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.*
import org.junit.Assert.*
import org.junit.Test

class CombatOracleTest {
    private val first = Players.PLAYER1
    private val second = Players.PLAYER2

    private fun battle(
        left: List<Ship>,
        right: List<Ship>,
        owner: Players = Players.NONE,
        leftBudget: Int = 1,
        rightBudget: Int = 1,
    ) = Location(1, emptyList(), left, right, leftBudget, rightBudget, owner)

    private fun assertMirrored(
        board: Location,
        winner: Players,
        survivorsFirst: List<Int>,
        survivorsSecond: List<Int>,
    ) {
        val forward = calculateBattle(board, first, second)
        val reverse = calculateBattle(board.copy(
            myShipList = board.enemyShipList,
            enemyShipList = board.myShipList,
            myAcceptableLost = board.enemyAcceptableLost,
            enemyAcceptableLost = board.myAcceptableLost,
        ), second, first)
        assertEquals(winner, forward.winner)
        assertEquals(winner, reverse.winner)
        assertEquals(survivorsFirst, forward.location.myShipList.map { it.id })
        assertEquals(survivorsSecond, forward.location.enemyShipList.map { it.id })
        assertEquals(forward.location.myShipList, reverse.location.enemyShipList)
        assertEquals(forward.location.enemyShipList, reverse.location.myShipList)
        assertEquals(forward.myLosses, reverse.enemyLosses)
        assertEquals(forward.enemyLosses, reverse.myLosses)
        assertEquals(board.owner, reverse.location.owner)
    }

    @Test
    fun exactDamageExhaustsBothBudgetsWithSurvivors() {
        // Each side deals 2 per volley. At volley five both lead Cruisers die.
        assertMirrored(battle(listOf(Cruiser(-1), Cruiser(-2)), listOf(Cruiser(-3), Cruiser(-4))),
            Players.NONE, listOf(-2), listOf(-4))
    }

    @Test
    fun fullBudgetsAllowSimultaneousElimination() {
        // Both sides continue after the first casualty. The remaining Cruisers trade ten exact hits.
        assertMirrored(battle(listOf(Cruiser(1), Cruiser(2)), listOf(Cruiser(3), Cruiser(4)),
            leftBudget = 2, rightBudget = 2), Players.NONE, emptyList(), emptyList())
    }

    @Test
    fun defenseBonusTurnsPartialDamageIntoExactLethal() {
        // Defender deals 2 per volley, attacker 1. Defender kills on volley five and retains 5 HP locally.
        assertMirrored(battle(listOf(Cruiser(1)), listOf(Cruiser(2)), owner = first),
            first, listOf(1), emptyList())
    }

    @Test
    fun damageToSurvivorsExpiresBetweenEncounters() {
        val firstFight = calculateBattle(battle(listOf(Cruiser(-1)), listOf(Cruiser(-2)), owner = first), first, second)
        // The defender took five damage. Against a fresh neutral Cruiser the next encounter trades both ships.
        assertMirrored(battle(firstFight.location.myShipList, listOf(Cruiser(-3))),
            Players.NONE, emptyList(), emptyList())
    }

    @Test
    fun ghostSuppressesDestroyerAwayFromOwnedLocation() {
        // Ghost cancels both points of Destroyer firepower and deals ten uncontested hits.
        assertMirrored(battle(listOf(Destroyer(1)), listOf(Ghost(2))), second, emptyList(), listOf(2))
    }

    @Test
    fun excessDamageRechecksPriorityAndSpillsIntoCruiser() {
        // Six Cruisers kill a Ghost (5 HP). One damage remains.
        // Counts now tie so the leftover hits the higher-priority Cruiser. Its 10 HP survives.
        val fleet = (1..6).map { Cruiser(it) }
        assertMirrored(battle(fleet, listOf(Cruiser(7), Ghost(8), Ghost(9))),
            first, (1..6).toList(), listOf(7, 9))
    }

    @Test
    fun spilloverCanSpendMoreThanOneCasualtyBudgetInSameVolley() {
        // Six attack points kill a Ghost (5 HP) then a Warper (1 HP).
        // A budget of one is checked after that volley and permits both casualties.
        assertMirrored(battle((1..6).map { Cruiser(it) }, listOf(Ghost(7), Warper(8))),
            first, (1..6).toList(), emptyList())
    }

    @Test
    fun equalTypeCountsChooseCruiserBeforeGhost() {
        // On volley two, damage totals 12 vs 4. Ten kills the Cruiser and two cannot kill the Ghost.
        assertMirrored(battle((1..6).map { Cruiser(it) }, listOf(Cruiser(7), Ghost(8))),
            first, (1..6).toList(), listOf(8))
    }

    @Test
    fun finalDrawIsSymmetricForFleetEliminationAndDualBaseCapture() {
        val map = com.marks2games.gravitygame.battle_game.ui.maps.TinyMap()
        for (captured in listOf(false, true)) {
            val board = map.locationList.map { node ->
                when {
                    captured && node.id == 0 -> node.copy(enemyShipList = listOf(Warper(-2)))
                    captured && node.id == 7 -> node.copy(myShipList = listOf(Warper(-1)))
                    !captured && node.id == 1 -> node.copy(
                        myShipList = listOf(Cruiser(-1)),
                        enemyShipList = listOf(Cruiser(-2)),
                    )
                    else -> node
                }
            }
            val forward = BattleEngine()
            val reverse = BattleEngine()
            forward.setMap(map.battlefield(), board)
            reverse.setMap(map.battlefield(), board.map {
                it.copy(myShipList = it.enemyShipList, enemyShipList = it.myShipList)
            })
            assertEquals(forward.conductBattles(first, second), reverse.conductBattles(second, first))
            val draw = com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum.DRAW
            assertEquals(draw, forward.result(first))
            assertEquals(draw, reverse.result(second))
            assertEquals(forward.snapshot.value.locations.map { it.owner }, reverse.snapshot.value.locations.map { it.owner })
            assertEquals(forward.snapshot.value.locations.map { it.myShipList }, reverse.snapshot.value.locations.map { it.enemyShipList })
            assertEquals(forward.snapshot.value.locations.map { it.enemyShipList }, reverse.snapshot.value.locations.map { it.myShipList })
        }
    }

    @Test
    fun mutualWarperDestructionDrawsOnBothClients() {
        val board = battle(listOf(Warper(-1)), listOf(Warper(-2)))
        val forward = calculateBattle(board, first, second)
        val reverse = calculateBattle(board.copy(myShipList = board.enemyShipList, enemyShipList = board.myShipList),
            second, first)
        assertEquals(Players.NONE, forward.winner)
        assertEquals(Players.NONE, reverse.winner)
        for (result in listOf(forward, reverse)) {
            assertTrue(result.location.myShipList.isEmpty())
            assertTrue(result.location.enemyShipList.isEmpty())
            assertEquals(1, result.myLosses.values.sum())
            assertEquals(1, result.enemyLosses.values.sum())
        }
    }
}
