package com.marks2games.gravitygame.battle_game.domain.ai

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.Ship
import kotlinx.coroutines.test.runTest
import kotlin.test.assertEquals
import kotlin.test.Test
import kotlin.random.Random

class AiPlannerParityTest {
    @Test
    fun orderedPlansMatchAndroidReference() = runTest {
        val records = mutableListOf<String>()
        suspend fun capture(
            name: String,
            board: () -> PlannerBoard,
            difficulty: AiDifficulty,
            seed: Int = 23,
            human: Players = Players.PLAYER1,
            calls: Int = 1,
        ) {
            val ai = if (human == Players.PLAYER1) Players.PLAYER2 else Players.PLAYER1
            val random = Random(seed)
            val planner = AiMovement(random)
            val input = board()
            repeat(calls) { index ->
                val before = board()
                val output = planner.planTurn(input.locations, input.field, human, ai, difficulty)
                assertEquals(before, input)
                assertEquals(input.locations.map { it.id }, output.map { it.id })
                assertEquals(input.locations.map { it.myShipList }, output.map { it.myShipList })
                val originals = input.locations.flatMap { it.enemyShipList }.associateBy { it.id }
                for (ship in output.flatMap { it.enemyShipList }) {
                    val original = originals.getValue(ship.id)
                    assertEquals(original.withMovement(ship.currentPosition, ship.startingPosition, ship.hasMoved), ship)
                }
                records += "$name $difficulty human=$human ai=$ai seed=$seed call=${index + 1}"
                records += output.map(::nodeRecord)
            }
            records += "nextRandom=${random.nextInt()}"
        }

        for (difficulty in AiDifficulty.entries) {
            capture("opening", PlannerBoards::opening, difficulty)
            capture("directedTie", PlannerBoards::directedTie, difficulty, 19, Players.PLAYER2,
                calls = if (difficulty == AiDifficulty.EASY) 2 else 1)
        }
        capture("warperCapture", PlannerBoards::warperCapture, AiDifficulty.MEDIUM)
        capture("homeDefense", PlannerBoards::homeDefense, AiDifficulty.HARD)
        capture("hostileRoute", PlannerBoards::hostileRoute, AiDifficulty.HARD)
        capture("emptyFleet", PlannerBoards::emptyFleet, AiDifficulty.EASY, 19)
        assertEquals(androidPlannerReference, records.joinToString("\n"))
    }

    private fun nodeRecord(node: Location): String =
        "${node.id} ${node.owner} loss=${node.myAcceptableLost}/${node.enemyAcceptableLost} " +
            "mine=${fleetRecord(node.myShipList)} enemy=${fleetRecord(node.enemyShipList)}"

    private fun fleetRecord(ships: List<Ship>): String = ships.joinToString(",", "[", "]") {
        "${it.id}:${it.type}:${it.startingPosition}>${it.currentPosition}:${it.hasMoved}"
    }
}
