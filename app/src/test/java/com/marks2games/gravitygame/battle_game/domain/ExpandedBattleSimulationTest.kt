package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.ui.maps.TinyMap
import com.marks2games.gravitygame.core.data.model.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

class ExpandedBattleSimulationTest {
    private data class Fixture(val name: String, val left: String, val right: String, val advanced: Boolean = false)

    private val fixtures = listOf(
        Fixture("mixed", "CDGW", "CDGW"),
        Fixture("cruiser-heavy", "CCCDGW", "CDGW"),
        Fixture("destroyer-heavy", "CDDDGW", "CDGW"),
        Fixture("ghost-heavy", "CDGGGW", "CDGW"),
        Fixture("warper-flank", "CW", "CDGW", advanced = true),
        Fixture("unequal", "DGW", "CCDDGW"),
        Fixture("max-prespread", "CCCCDDGGGGW", "CCDDDDGGGGW"),
    )

    @Test
    fun expandedBatch() {
        val count = (System.getProperty("battle.scenarios") ?: "0").toInt()
        assumeTrue("Run with -PbattleScenarios to opt in", count > 0)
        val seed0 = (System.getProperty("battle.seed") ?: "1000").toInt()
        val out = File(requireNotNull(System.getProperty("battle.csv"))).resolveSibling("expanded.csv")
        out.parentFile?.mkdirs()
        val map = TinyMap()
        val pairings = AiDifficulty.entries.flatMap { left -> AiDifficulty.entries.map { left to it } }
        val executor = Executors.newSingleThreadExecutor { job ->
            Thread(job, "headless-battle-watchdog-target").apply { isDaemon = true }
        }
        val failures = mutableListOf<Int>()
        try {
            out.bufferedWriter().use { writer ->
                writer.appendLine("seed,map,fixture,swapped,p1Difficulty,p2Difficulty,p1Fleet,p2Fleet,p1Positions,p2Positions,termination,turns,actions,p1Casualties,p2Casualties,finalBoard,violation,idSubstitutions,elapsedMs")
                repeat(count) { index ->
                    val seed = seed0 + index
                    val (d1, d2) = pairings[Math.floorMod(seed, pairings.size)]
                    val fixture = fixtures[Math.floorMod(Math.floorDiv(seed, pairings.size), fixtures.size)]
                    val swapped = Math.floorMod(Math.floorDiv(seed, pairings.size * fixtures.size), 2) != 0
                    val first = ships(if (swapped) fixture.right else fixture.left)
                    val second = ships(if (swapped) fixture.left else fixture.right)
                    val p1Positions = positions(first, 0, 1, fixture.advanced && !swapped)
                    val p2Positions = positions(second, 7, 4, fixture.advanced && swapped)
                    val start = System.nanoTime()
                    val future = executor.submit<SimulationResult> {
                        runBlocking {
                            HeadlessBattle(map.locationList, map.battlefield(),
                                ai(seed, d1, Players.PLAYER2, Players.PLAYER1),
                                ai(seed xor 91, d2, Players.PLAYER1, Players.PLAYER2),
                            ).run(first, second, p1Positions, p2Positions)
                        }
                    }
                    val result = try {
                        future.get(20, TimeUnit.SECONDS)
                    } catch (_: TimeoutException) {
                        future.cancel(true)
                        SimulationResult("WATCHDOG_TIMEOUT", 0, 0, "", "Worker exceeded 20 seconds")
                    } catch (error: java.util.concurrent.ExecutionException) {
                        SimulationResult("ERROR", 0, 0, "", error.cause?.toString() ?: error.toString())
                    }
                    writer.appendLine(listOf(
                        seed, "TINY", fixture.name, swapped, d1, d2,
                        quote(first.joinToString("|") { "${it.id}:${it.type}" }),
                        quote(second.joinToString("|") { "${it.id}:${it.type}" }),
                        p1Positions.joinToString("|"), p2Positions.joinToString("|"),
                        result.termination, result.turns, result.actions,
                        result.firstCasualties, result.secondCasualties, quote(result.finalBoard),
                        quote(result.violation), result.idSubstitutions, (System.nanoTime() - start) / 1_000_000,
                    ).joinToString(","))
                    writer.flush()
                    if (result.violation.isNotEmpty()) failures += seed
                    // A synchronous loop can outlive interruption. Release the JUnit worker
                    // and let the forked JVM exit instead of submitting more work to it.
                    check(result.termination != "WATCHDOG_TIMEOUT") { "Hung simulation seed $seed. See $out" }
                }
            }
        } finally {
            executor.shutdownNow()
        }
        assertTrue("Failing seeds: $failures. Results: $out", failures.isEmpty())
    }

    private fun quote(value: String) = "\"" + value.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ") + "\""

    private fun positions(fleet: List<Ship>, base: Int, neighbor: Int, advanceWarper: Boolean) =
        fleet.mapIndexed { index, ship ->
            if (index >= 6 || (advanceWarper && ship is Warper)) neighbor else base
        }

    private fun ships(composition: String) = composition.mapIndexed { index, type ->
        val id = -index - 1
        when (type) {
            'C' -> Cruiser(id)
            'D' -> Destroyer(id)
            'G' -> Ghost(id)
            'W' -> Warper(id)
            else -> error("Unknown fixture ship $type")
        }
    }
}
