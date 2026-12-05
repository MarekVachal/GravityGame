package com.marks2games.gravitygame.battle_game.domain.ai

import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Destroyer
import com.marks2games.gravitygame.core.data.model.Ghost
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.Warper

internal data class ArchivedBattle(
    val seed: Int,
    val p1: OpeningFleet,
    val p2: OpeningFleet,
    val expected: ArchivedResult,
)

internal data class OpeningFleet(val difficulty: AiDifficulty, val fleet: List<Ship>, val positions: List<Int>) {
    fun at(nodeId: Int): List<Ship> = fleet.zip(positions).filter { it.second == nodeId }.map { (ship, _) ->
        ship.withMovement(currentPosition = nodeId, startingPosition = nodeId)
    }
}

internal data class ArchivedResult(
    val termination: String,
    val turns: Int,
    val actions: Int,
    val firstCasualties: Int,
    val secondCasualties: Int,
    val board: List<String>,
)

// Selected rows from docs/desktop/reference/phase-2a0-e6538f5-exact-1000-1999.csv.
internal val archivedPrespread = ArchivedBattle(
    seed = 1001,
    p1 = OpeningFleet(
        AiDifficulty.EASY,
        listOf(
            Cruiser(-1), Cruiser(-2), Destroyer(-3), Destroyer(-4), Destroyer(-5), Destroyer(-6),
            Ghost(-7), Ghost(-8), Ghost(-9), Ghost(-10), Warper(-11),
        ),
        listOf(0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1),
    ),
    p2 = OpeningFleet(
        AiDifficulty.HARD,
        listOf(
            Cruiser(-1), Cruiser(-2), Cruiser(-3), Cruiser(-4), Destroyer(-5), Destroyer(-6),
            Ghost(-7), Ghost(-8), Ghost(-9), Ghost(-10), Warper(-11),
        ),
        listOf(7, 7, 7, 7, 7, 7, 4, 4, 4, 4, 4),
    ),
    expected = ArchivedResult("LOSE", 2, 29, 4, 3, listOf(
        "0:PLAYER2:[]:[-11, -7]",
        "1:PLAYER1:[-2]:[]",
        "2:PLAYER1:[-3]:[]",
        "3:PLAYER2:[]:[-10, -9, -8, -4, -5]",
        "4:PLAYER2:[]:[]",
        "5:PLAYER1:[-7, -10, -8, -6, -5]:[-6]",
        "6:PLAYER2:[]:[]",
        "7:PLAYER2:[]:[]",
    )),
)

internal val archivedMixed = ArchivedBattle(
    seed = 1013,
    p1 = OpeningFleet(
        AiDifficulty.MEDIUM, listOf(Cruiser(-1), Destroyer(-2), Ghost(-3), Warper(-4)),
        listOf(0, 0, 0, 0),
    ),
    p2 = OpeningFleet(
        AiDifficulty.HARD, listOf(Cruiser(-1), Destroyer(-2), Ghost(-3), Warper(-4)),
        listOf(7, 7, 7, 7),
    ),
    expected = ArchivedResult("DRAW", 3, 14, 2, 2, listOf(
        "0:PLAYER2:[]:[-1, -3]",
        "1:PLAYER2:[]:[]",
        "2:PLAYER1:[]:[]",
        "3:NONE:[]:[]",
        "4:PLAYER2:[]:[]",
        "5:PLAYER1:[]:[]",
        "6:NONE:[]:[]",
        "7:PLAYER1:[-1, -3]:[]",
    )),
)

internal val archivedWarperFlank = ArchivedBattle(
    seed = 1047,
    p1 = OpeningFleet(
        AiDifficulty.MEDIUM, listOf(Cruiser(-1), Warper(-2)),
        listOf(0, 1),
    ),
    p2 = OpeningFleet(
        AiDifficulty.EASY, listOf(Cruiser(-1), Destroyer(-2), Ghost(-3), Warper(-4)),
        listOf(7, 7, 7, 7),
    ),
    expected = ArchivedResult("WIN", 2, 11, 1, 1, listOf(
        "0:PLAYER1:[]:[]",
        "1:PLAYER2:[]:[-4]",
        "2:PLAYER2:[]:[-2, -1]",
        "3:PLAYER2:[]:[]",
        "4:PLAYER1:[]:[]",
        "5:PLAYER2:[]:[]",
        "6:PLAYER2:[]:[]",
        "7:PLAYER1:[-2]:[]",
    )),
)
