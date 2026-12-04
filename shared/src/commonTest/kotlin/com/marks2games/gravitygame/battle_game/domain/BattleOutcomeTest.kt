package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.Cruiser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BattleOutcomeTest {
    private val first = Players.PLAYER1
    private val second = Players.PLAYER2
    private val field = Battlefield(player1Base = 2, player2Base = 0, shipLimitOnPosition = 6, shipLimitOnMap = 11)

    private fun assertOutcomes(
        firstResult: BattleResultEnum?,
        secondResult: BattleResultEnum?,
        firstBaseOwner: Players = first,
        secondBaseOwner: Players = second,
        firstFleet: List<Cruiser> = listOf(Cruiser(-41)),
        secondFleet: List<Cruiser> = listOf(Cruiser(-12)),
    ) {
        val locations = listOf(
            Location(0, emptyList(), owner = secondBaseOwner),
            Location(1, emptyList(), myShipList = firstFleet, enemyShipList = secondFleet),
            Location(2, emptyList(), owner = firstBaseOwner),
        )
        val mirrored = locations.map { it.copy(myShipList = it.enemyShipList, enemyShipList = it.myShipList) }
        assertEquals(firstResult, battleOutcome(locations, field, first))
        assertEquals(secondResult, battleOutcome(mirrored, field, second))
    }

    @Test
    fun noPlayerHasNoResultEvenOnAnEmptyBoard() {
        assertNull(battleOutcome(emptyList(), field, Players.NONE))
    }

    @Test
    fun survivingFleetsWithUncapturedBasesContinue() {
        assertOutcomes(null, null)
        assertOutcomes(null, null, firstBaseOwner = Players.NONE, secondBaseOwner = Players.NONE)
    }

    @Test
    fun dualCaptureDrawsEvenWhenOnlyOneFleetSurvives() {
        assertOutcomes(BattleResultEnum.DRAW, BattleResultEnum.DRAW,
            firstBaseOwner = second, secondBaseOwner = first, firstFleet = emptyList())
    }

    @Test
    fun mutualEliminationDrawsOnUncapturedBases() {
        assertOutcomes(BattleResultEnum.DRAW, BattleResultEnum.DRAW, firstFleet = emptyList(), secondFleet = emptyList())
    }

    @Test
    fun captureOfEitherOriginalBaseEndsTheBattle() {
        assertOutcomes(BattleResultEnum.LOSE, BattleResultEnum.WIN, firstBaseOwner = second)
        assertOutcomes(BattleResultEnum.WIN, BattleResultEnum.LOSE, secondBaseOwner = first)
    }

    @Test
    fun eliminationOfEitherFleetEndsTheBattle() {
        assertOutcomes(BattleResultEnum.LOSE, BattleResultEnum.WIN, firstFleet = emptyList())
        assertOutcomes(BattleResultEnum.WIN, BattleResultEnum.LOSE, secondFleet = emptyList())
    }

    @Test
    fun singleCaptureWithEmptyFleetsChecksLossBeforeVictory() {
        assertOutcomes(BattleResultEnum.LOSE, BattleResultEnum.LOSE,
            secondBaseOwner = first, firstFleet = emptyList(), secondFleet = emptyList())
    }
}
