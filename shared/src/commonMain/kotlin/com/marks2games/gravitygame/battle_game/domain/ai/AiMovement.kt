package com.marks2games.gravitygame.battle_game.domain.ai

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.Battlefield
import com.marks2games.gravitygame.battle_game.domain.calculateBattle
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.battle_game.domain.battleLossRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Searches legal fleet deployments on immutable copies of the live battle snapshot. */
class AiMovement(private val random: Random = Random.Default) {
    suspend fun planTurn(
        locations: List<Location>,
        battlefield: Battlefield,
        player: Players,
        opponent: Players,
        difficulty: AiDifficulty,
    ): List<Location> = withContext(Dispatchers.Default) {
        Planner(locations, battlefield, player, opponent, difficulty, random).plan()
    }

    private class Planner(
        private val initial: List<Location>,
        field: Battlefield,
        private val human: Players,
        private val ai: Players,
        private val difficulty: AiDifficulty,
        private val random: Random,
    ) {
        private val indexById = initial.mapIndexed { index, location -> location.id to index }.toMap()
        private val home = indexById.getValue(field.baseOf(ai))
        private val target = indexById.getValue(field.baseOf(human))
        private val limit = field.shipLimitOnPosition
        private val routes = initial.map { location -> location.getConnectionsList().mapNotNull(indexById::get) }
        private val stepsToTarget = distancesToTarget()
        private val beamSize = when (difficulty) {
            AiDifficulty.EASY -> 6
            AiDifficulty.MEDIUM -> 20
            AiDifficulty.HARD -> 36
        }

        private data class UnitAt(val ship: Ship, val origin: Int)
        private data class Candidate(val board: List<Location>, val score: Int)
        private data class Evaluation(val moves: List<Location>, val score: Int)

        suspend fun plan(): List<Location> {
            val reset = initial.map { location ->
                location.copy(enemyShipList = location.enemyShipList.map {
                    it.withMovement(currentPosition = location.id, startingPosition = location.id, hasMoved = false)
                }, enemyAcceptableLost = if (location.id == initial[home].id || location.id == initial[target].id) battleLossRange.last else 1)
            }
            val units = reset.flatMapIndexed { index, location ->
                location.enemyShipList.map { UnitAt(it, index) }
            }
            val prioritized = units.sortedByDescending {
                if (it.ship.type == ShipType.WARPER) Int.MAX_VALUE else shipValue(it.ship)
            }
            val orders = when (difficulty) {
                AiDifficulty.EASY -> listOf(units.shuffled(random))
                AiDifficulty.MEDIUM -> listOf(prioritized)
                AiDifficulty.HARD -> listOf(prioritized, prioritized.reversed())
            }

            val finalists = orders.flatMap { search(reset, it) }
                .filter { board -> board.all { it.enemyShipList.size <= limit } }
                .distinctBy(::deploymentKey)
            if (finalists.isEmpty()) return reset

            val evaluations = finalists.map {
                currentCoroutineContext().ensureActive()
                evaluate(it)
            }.sortedByDescending { it.score }
            val best = evaluations.first()
            return if (difficulty == AiDifficulty.EASY && best.score < terminalScore) {
                evaluations.take(4).filter { it.score >= best.score - 45 }.random(random).moves
            } else best.moves
        }

        private suspend fun search(reset: List<Location>, order: List<UnitAt>): List<List<Location>> {
            var beam = listOf(Candidate(reset, 0))
            for (unit in order) {
                currentCoroutineContext().ensureActive()
                beam = beam.flatMap { previous ->
                    destinations(previous.board, unit).map { destination ->
                        val board = if (destination == unit.origin) previous.board
                        else move(previous.board, unit, destination)
                        val variation = if (difficulty == AiDifficulty.EASY) random.nextInt(0, 20) else 0
                        Candidate(board, positionScore(board) + variation)
                    }
                }.sortedByDescending { it.score }
                    .distinctBy { deploymentKey(it.board) }
                    .take(beamSize)
            }
            return beam.map { it.board }
        }

        // Equivalent formations share a slot in the beam, regardless of which same-type ships moved.
        private fun deploymentKey(board: List<Location>): List<List<Int>> =
            board.map { location -> ShipType.entries.map(location::countEnemyShipsByType) }

        private fun destinations(board: List<Location>, unit: UnitAt): List<Int> {
            val origin = unit.origin
            val options = if (unit.ship.type == ShipType.WARPER) board.indices.toList() else routes[origin]
            return listOf(origin) + options.filter { destination ->
                destination != origin && board[destination].enemyShipList.size < limit &&
                    (unit.ship.type == ShipType.WARPER ||
                        board[origin].owner != human || board[destination].owner != human)
            }
        }

        private fun move(board: List<Location>, unit: UnitAt, destination: Int): List<Location> {
            val origin = board[unit.origin]
            val targetLocation = board[destination]
            return board.toMutableList().apply {
                this[unit.origin] = origin.copy(enemyShipList = origin.enemyShipList - unit.ship)
                this[destination] = targetLocation.copy(enemyShipList = targetLocation.enemyShipList +
                    unit.ship.withMovement(currentPosition = targetLocation.id, hasMoved = true))
            }
        }

        private fun positionScore(board: List<Location>): Int = board.withIndex().sumOf { (index, location) ->
            val fleet = location.enemyShipList
            val rival = location.myShipList
            val overflow = (fleet.size - limit).coerceAtLeast(0) * 150
            val progress = fleet.size * (15 - 5 * stepsToTarget[index].coerceAtMost(5))
            val control = if (fleet.isEmpty()) 0 else 5
            val combat = if (fleet.isEmpty() || rival.isEmpty()) 0
            else (strength(fleet, rival, location.owner == ai) - strength(rival, fleet, location.owner == human))
                .coerceIn(-14, 14) * 4 - 8
            val objective = when {
                index == target && fleet.isNotEmpty() && rival.isEmpty() -> 5_000
                index == target && fleet.isNotEmpty() -> combat * 2
                index == home && rival.isNotEmpty() && fleet.isEmpty() -> -5_000
                index == home && rival.isNotEmpty() -> combat * 2
                index == home && difficulty != AiDifficulty.EASY -> minOf(fleet.size, 2) * 8
                else -> 0
            }
            progress + control + combat + objective - overflow
        }

        private fun evaluate(board: List<Location>): Evaluation {
            var combatScore = 0
            val moves = board.toMutableList()
            val aftermath = board.mapIndexed { index, location ->
                val next = if (location.myShipList.isNotEmpty() && location.enemyShipList.isNotEmpty()) {
                    val maxLoss = if (difficulty == AiDifficulty.EASY) 1 else location.enemyShipList.size
                    val budgets = if (index == home || index == target) battleLossRange.last..battleLossRange.last else 1..maxLoss
                    val outcome = budgets.map { acceptable ->
                        val configured = location.copy(enemyAcceptableLost = acceptable)
                        val battle = calculateBattle(configured, human, ai)
                        val myLost = location.enemyShipList - battle.location.enemyShipList.toSet()
                        val rivalLost = location.myShipList - battle.location.myShipList.toSet()
                        val material = rivalLost.sumOf(::shipValue) - myLost.sumOf(::shipValue)
                        val objective = when (battle.winner) {
                            ai -> when (index) { target -> 600; home -> 110; else -> 16 }
                            human -> when (index) { home -> -600; target -> -60; else -> -20 }
                            else -> 0
                        }
                        Triple(configured, battle, material + objective)
                    }.maxBy { it.third }
                    moves[index] = outcome.first
                    combatScore += outcome.third
                    outcome.second.location.copy(
                        owner = outcome.second.winner.takeUnless { it == Players.NONE } ?: location.owner
                    )
                } else location
                when {
                    next.enemyShipList.isNotEmpty() && next.myShipList.isEmpty() -> next.copy(owner = ai)
                    next.myShipList.isNotEmpty() && next.enemyShipList.isEmpty() -> next.copy(owner = human)
                    else -> next
                }
            }
            val humanBaseCaptured = aftermath[target].owner == ai
            val aiBaseCaptured = aftermath[home].owner == human
            val score = when {
                humanBaseCaptured && aiBaseCaptured -> 0
                humanBaseCaptured -> terminalScore + 300 + combatScore
                aftermath.all { it.myShipList.isEmpty() } -> terminalScore + combatScore
                aiBaseCaptured || aftermath.all { it.enemyShipList.isEmpty() } -> -terminalScore + combatScore
                else -> positionScore(aftermath) + combatScore -
                    if (difficulty == AiDifficulty.HARD) counterattackRisk(aftermath) else 0
            }
            return Evaluation(moves, score)
        }

        /** Estimate possible counterattacks from units that can reach each location next turn. */
        private fun counterattackRisk(board: List<Location>): Int {
            fun threateningFleet(destination: Int): List<Ship> = board.flatMapIndexed { origin, location ->
                if (origin == destination || (destination in routes[origin] &&
                        (location.owner != ai || board[destination].owner != ai))) {
                    location.myShipList
                } else location.myShipList.filter { it.type == ShipType.WARPER }
            }.sortedByDescending(::shipValue).take(limit)

            val guard = board[home].enemyShipList
            val threats = threateningFleet(home)
            val homeRisk = when {
                threats.isEmpty() -> 0
                guard.isEmpty() -> 230
                else -> {
                    val defense = board[home].copy(
                        myShipList = threats,
                        myAcceptableLost = battleLossRange.last,
                        enemyAcceptableLost = battleLossRange.last,
                    )
                    if (calculateBattle(defense, human, ai).winner == human) 145 else 0
                }
            }
            val flankRisk = board.indices.filter { it != home && board[it].enemyShipList.isNotEmpty() }
                .maxOfOrNull { index ->
                    val defenders = board[index].enemyShipList
                    val attackers = threateningFleet(index)
                    (strength(attackers, defenders, false) -
                        strength(defenders, attackers, board[index].owner == ai)).coerceAtLeast(0) * 3
                } ?: 0
            return homeRisk + flankRisk
        }

        private fun distancesToTarget(): IntArray {
            val distance = IntArray(initial.size) { Int.MAX_VALUE }
            val queue = ArrayDeque<Int>()
            distance[target] = 0
            queue.add(target)
            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                for (origin in initial.indices) {
                    if (current in routes[origin] && distance[origin] == Int.MAX_VALUE) {
                        distance[origin] = distance[current] + 1
                        queue.add(origin)
                    }
                }
            }
            return distance
        }

        private fun strength(fleet: List<Ship>, rival: List<Ship>, defending: Boolean): Int {
            val destroyers = fleet.count { it.type == ShipType.DESTROYER }
            val ghosts = rival.count { it.type == ShipType.GHOST }
            return fleet.sumOf { it.firepower + it.hp / 5 } - minOf(destroyers, ghosts) * 2 +
                if (defending) 2 else 0
        }

        private fun shipValue(ship: Ship): Int = when (ship.type) {
            ShipType.WARPER -> 35
            ShipType.CRUISER -> 24
            ShipType.GHOST -> 22
            ShipType.DESTROYER -> 20
        }

        private companion object {
            const val terminalScore = 10_000
        }
    }
}
