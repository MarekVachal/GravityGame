package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedMove
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedShip
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.domain.ai.AiMovement
import com.marks2games.gravitygame.battle_game.ui.maps.TinyMap
import com.marks2games.gravitygame.core.data.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

private val p1 = Players.PLAYER1
private val p2 = Players.PLAYER2

internal fun interface Deployment {
    suspend fun plan(board: List<Location>, field: Battlefield): List<Location>
}

internal fun ai(seed: Int, difficulty: AiDifficulty, player: Players, opponent: Players): Deployment {
    val planner = AiMovement(Random(seed))
    return Deployment { board, field -> planner.planTurn(board, field, player, opponent, difficulty) }
}

internal data class SimulationResult(
    val termination: String,
    val turns: Int,
    val actions: Int,
    val finalBoard: String,
    val violation: String = "",
    val firstCasualties: Int = 0,
    val secondCasualties: Int = 0,
    val idSubstitutions: Int = 0,
)

internal class HeadlessBattle(
    private val map: List<Location>,
    private val field: Battlefield,
    private val first: Deployment,
    private val second: Deployment,
    private val turnLimit: Int = 24,
    private val actionLimit: Int = 300,
    private val exactIds: Boolean = System.getProperty("battle.exactIds", "true").toBoolean(),
) {
    private val engine = BattleEngine()

    suspend fun run(
        firstFleet: List<Ship>,
        secondFleet: List<Ship>,
        firstPositions: List<Int>? = null,
        secondPositions: List<Int>? = null,
    ): SimulationResult {
        var turns = 0
        var actions = 0
        var substitutions = 0
        engine.setMap(field, map)
        engine.createArmy(p1, firstFleet)
        engine.applyOpponentMove(SimplifiedMove(emptyList(), secondFleet.map {
            SimplifiedShip(it.id, field.player2Base, field.player2Base, it.type.name)
        }), true)
        if (firstPositions != null || secondPositions != null) {
            val left = firstPositions ?: List(firstFleet.size) { field.player1Base }
            val right = secondPositions ?: List(secondFleet.size) { field.player2Base }
            require(left.size == firstFleet.size && right.size == secondFleet.size)
            require((left + right).all { it in map.indices })
            engine.setMap(field, map.map { node ->
                fun stationed(fleet: List<Ship>, positions: List<Int>) =
                    fleet.zip(positions).filter { it.second == node.id }.map { (ship, position) ->
                        ship.withMovement(currentPosition = position, startingPosition = position)
                    }
                node.copy(myShipList = stationed(firstFleet, left), enemyShipList = stationed(secondFleet, right))
            })
        }
        fun finish(reason: String, violation: String = "") = SimulationResult(
            reason, turns, actions, engine.snapshot.value.locations.joinToString("|") { node ->
                "${node.id}:${node.owner}:${node.myShipList.map { it.id }}:${node.enemyShipList.map { it.id }}"
            }, violation,
            firstFleet.size - engine.snapshot.value.locations.sumOf { it.myShipList.size },
            secondFleet.size - engine.snapshot.value.locations.sumOf { it.enemyShipList.size },
            substitutions,
        )
        return try {
            while (turns < turnLimit) {
                val board = engine.snapshot.value.locations
                val mirrored = board.map { it.copy(myShipList = it.enemyShipList, enemyShipList = it.myShipList) }
                val ours = withTimeout(5_000) { first.plan(mirrored, field) }
                val theirs = withTimeout(5_000) { second.plan(board, field) }
                validateDeployment(mirrored, ours, p2, field.shipLimitOnPosition)
                validateDeployment(board, theirs, p1, field.shipLimitOnPosition)
                val count = (ours + theirs).sumOf { node -> node.enemyShipList.count { it.hasMoved } }
                if (actions + count > actionLimit) return finish("ACTION_LIMIT")
                actions += count
                // The first planner's enemy fleet is the engine's local fleet.
                if (exactIds) {
                    check(engine.applyDeployment(wireMove(ours), isSetup = false, local = true)) { "Invalid local deployment" }
                    check(engine.snapshot.value.locations.map { it.myShipList.map(Ship::id) } ==
                        ours.map { it.enemyShipList.map(Ship::id) }) { "Local ID substitution" }
                } else {
                    // Resolve the historical type/count selection against each ordered source fleet.
                    // The DTO describes a simultaneous turn. An arrival may depend on a later departure.
                    val remaining = board.map { it.myShipList.toMutableList() }
                    val arrivals = List(board.size) { mutableListOf<SimplifiedShip>() }
                    for (order in wireMove(ours).simplifiedShipList.filter { it.startingPosition != it.currentPosition }) {
                        val start = checkNotNull(order.startingPosition)
                        val destination = checkNotNull(order.currentPosition)
                        val type = com.marks2games.gravitygame.core.data.model.enum_class.ShipType.valueOf(order.shipType)
                        val selected = remaining[start].selectMovable(type, 1).single()
                        remaining[start].remove(selected)
                        if (selected.id != order.id) substitutions++
                        arrivals[destination].add(order.copy(id = selected.id))
                    }
                    val orders = board.indices.flatMap { position ->
                        remaining[position].map { SimplifiedShip(it.id, position, position, it.type.name) } + arrivals[position]
                    }
                    val deployment = wireMove(ours).copy(simplifiedShipList = orders)
                    check(engine.applyDeployment(deployment, isSetup = false, local = true)) { "Invalid type/count deployment" }
                }
                check(engine.applyOpponentMove(wireMove(theirs), false)) { "Invalid opponent deployment" }
                check(engine.snapshot.value.locations.map { it.enemyShipList.map(Ship::id) } ==
                    theirs.map { it.enemyShipList.map(Ship::id) }) { "Remote ID substitution" }
                val before = engine.snapshot.value.locations.sumOf { it.myShipList.size + it.enemyShipList.size }
                val losses = engine.conductBattles(p1, p2)
                val after = engine.snapshot.value.locations.sumOf { it.myShipList.size + it.enemyShipList.size }
                turns++
                check(before - after == losses.player + losses.opponent) { "Casualties do not match removed ships" }
                engine.result(p1)?.let { return finish(it.name) }
                engine.prepareTurn()
                engine.beginPlanning()
            }
            finish("TURN_LIMIT")
        } catch (e: TimeoutCancellationException) {
            finish("DECISION_TIMEOUT", "Planner exceeded 5 seconds")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            finish("ERROR", "${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun wireMove(board: List<Location>) = board.opponentDeployment()
}

private fun validateDeployment(before: List<Location>, after: List<Location>, hostile: Players, limit: Int) {
    val origins = before.flatMap { node -> node.enemyShipList.map { it.id to node } }.toMap()
    check(after.map { it.id } == before.map { it.id }) { "Planner changed node IDs or order" }
    check(after.flatMap { it.enemyShipList }.map { it.id }.sorted() == origins.keys.sorted()) { "Fleet identity changed" }
    for (node in after) {
        check(node.enemyShipList.size <= limit) { "Capacity exceeded at ${node.id}" }
        for (ship in node.enemyShipList) {
            val origin = origins.getValue(ship.id)
            check(ship.currentPosition == node.id && ship.startingPosition == origin.id) { "Inconsistent position for ${ship.id}" }
            check(ship.hasMoved == (node.id != origin.id)) { "Inconsistent move flag for ${ship.id}" }
            if (node.id != origin.id && ship !is Warper) {
                check(node.id in origin.getConnectionsList()) { "Ordinary ship warped" }
                check(origin.owner != hostile || node.owner != hostile) { "Ordinary ship crossed hostile route" }
            }
        }
    }
}

class HeadlessBattleTest {
    private val map = TinyMap()
    private val fleet = listOf(Cruiser(0), Destroyer(1), Ghost(2), Warper(3))

    @Test
    fun seededPlannersRespectDeploymentRulesAndLeaveEmptyFleetEmpty() = runBlocking {
        val board = map.locationList.map { node ->
            node.copy(
                owner = if (node.id == 0) p1 else if (node.id == 7) p2 else Players.NONE,
                enemyShipList = if (node.id == 7) fleet else emptyList(),
            )
        }
        for (difficulty in AiDifficulty.entries) {
            val first = withTimeout(5_000) { ai(19, difficulty, p1, p2).plan(board, map.battlefield()) }
            assertEquals(first, ai(19, difficulty, p1, p2).plan(board, map.battlefield()))
            validateDeployment(board, first, p1, map.shipLimitOnPosition)
            val empty = board.map { it.copy(enemyShipList = emptyList()) }
            assertEquals(empty.map { if (map.battlefield().isBase(it.id)) it.copy(enemyAcceptableLost = battleLossRange.last) else it }, ai(19, difficulty, p1, p2).plan(empty, map.battlefield()))
        }
    }

    @Test
    fun exactReplayMovesTheSecondOfTwoIdenticalTypes() = runBlocking {
        val planner = Deployment { board, _ ->
            val start = board.single { it.enemyShipList.isNotEmpty() }
            val chosen = start.enemyShipList.last()
            board.map { node -> when (node.id) {
                start.id -> node.copy(enemyShipList = start.enemyShipList.dropLast(1))
                1 -> node.copy(enemyShipList = listOf(chosen.withMovement(
                    currentPosition = 1, startingPosition = start.id, hasMoved = true)))
                else -> node
            } }
        }
        val replay = HeadlessBattle(map.locationList, map.battlefield(), planner, Deployment { board, _ -> board },
            turnLimit = 1, exactIds = true)
        val result = replay.run(listOf(Cruiser(-41), Cruiser(-12)), listOf(Cruiser(-90)))
        assertEquals("", result.violation)
        assertTrue(result.finalBoard.contains("0:PLAYER1:[-41]:[]|1:PLAYER1:[-12]:[]"))
    }

    @Test
    fun scriptedWarpsToOppositeBasesProduceDraw() = runBlocking {
        fun warpTo(target: Int) = Deployment { board, _ ->
            val start = board.single { it.enemyShipList.isNotEmpty() }.id
            board.map { node -> node.copy(enemyShipList = if (node.id == target)
                listOf(Warper(0, ShipMovement(target, start, true))) else emptyList()) }
        }
        val result = HeadlessBattle(map.locationList, map.battlefield(), warpTo(7), warpTo(0))
            .run(listOf(Warper(0)), listOf(Warper(0)))
        assertEquals("", result.violation)
        assertEquals("DRAW", result.termination)
        assertEquals(1, result.turns)
        assertEquals(2, result.actions)
        assertTrue(result.finalBoard.startsWith("0:PLAYER2:[]:[0]|"))
        assertTrue(result.finalBoard.endsWith("7:PLAYER1:[0]:[]"))
    }

    @Test
    fun extendedBatch() = runBlocking {
        val count = System.getProperty("battle.scenarios")?.toInt() ?: 0
        assumeTrue("Run with -PbattleScenarios to opt in", count > 0)
        val baseSeed = System.getProperty("battle.seed", "1000").toInt()
        val out = File(requireNotNull(System.getProperty("battle.csv")))
        out.parentFile?.mkdirs()
        out.writeText("id,seed,map,fleet1,fleet2,difficulty1,difficulty2,termination,turns,actions,finalBoard,violation,p1Casualties,p2Casualties,idSubstitutions,elapsedMs\n")
        val failures = mutableListOf<Int>()
        repeat(count) { id ->
            val seed = baseSeed + id
            val level = AiDifficulty.entries[Math.floorMod(seed, 3)]
            val start = System.nanoTime()
            val result = HeadlessBattle(
                map.locationList, map.battlefield(), ai(seed, level, p2, p1), ai(seed xor 91, level, p1, p2),
            ).run(fleet, fleet)
            fun quote(value: String) = "\"" + value.replace("\"", "\"\"") + "\""
            out.appendText(listOf(id, seed, "TINY", "C-D-G-W", "C-D-G-W", level, level,
                result.termination, result.turns, result.actions, quote(result.finalBoard),
                quote(result.violation), result.firstCasualties, result.secondCasualties, result.idSubstitutions, (System.nanoTime() - start) / 1_000_000).joinToString(",") + "\n")
            if (result.violation.isNotEmpty()) failures += seed
        }
        assertTrue("Failing seeds: $failures. Results: $out", failures.isEmpty())
    }
}
