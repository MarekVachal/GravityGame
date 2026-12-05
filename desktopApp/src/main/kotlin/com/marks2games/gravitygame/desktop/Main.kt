package com.marks2games.gravitygame.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.marks2games.gravitygame.battle_game.data.model.BattleSnapshot
import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.data.model.enum_class.toGameType
import com.marks2games.gravitygame.battle_game.domain.BattleEngine
import com.marks2games.gravitygame.battle_game.domain.TinyMapTopology
import com.marks2games.gravitygame.battle_game.domain.battleLossRange
import com.marks2games.gravitygame.battle_game.domain.toSimplifiedMove
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.ShipMovement
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.core.data.model.mapOfShips

fun main() = application {
    Window(
        title = "Gravity Game",
        state = rememberWindowState(width = 960.dp, height = 540.dp),
        onCloseRequest = ::exitApplication,
        resizable = true,
    ) {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize()) {
                BattleDataDemo()
            }
        }
    }
}

@Composable
private fun BattleDataDemo() {
    val map = TinyMapTopology
    val field = map.battlefield
    val start = map.nodes.first { it.id == field.player1Base }
    val neighbor = map.nodes.first { it.id == start.connections.first() }
    val otherBase = map.nodes.first { it.id == field.player2Base }
    val movement = ShipMovement(currentPosition = neighbor.id, startingPosition = start.id, hasMoved = true)
    val sample = Location(neighbor.id, neighbor.connections,
        myShipList = listOf(Cruiser(-12, movement), Cruiser(-41, movement)))
    val deployment = BattleSnapshot(locations = listOf(sample)).locations.toSimplifiedMove()

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Gravity Game", style = MaterialTheme.typography.h4)
        ScriptedBattleDemo()
        Text("Game types: " + GameType.entries.joinToString { it.name } +
            "   ·   Parsed game type: " + "SCORED".toGameType()?.name)

        Text("Map ${map.id.name}", style = MaterialTheme.typography.h6)
        Text("${map.nodes.size} locations   ·   Starting locations: P1 ${field.player1Base}, P2 ${field.player2Base}")
        Text("Location capacity: ${field.shipLimitOnPosition}   ·   Fleet limit: ${field.shipLimitOnMap}" +
            "   ·   Turn duration: ${map.secondsForTurn} s")
        Text("Outgoing connections", style = MaterialTheme.typography.subtitle2)
        Text(listOf(start, neighbor, otherBase).joinToString("     |     ") { node ->
            "${node.id} → ${node.connections.joinToString()}"
        })

        Text("Ships", style = MaterialTheme.typography.h6)
        ShipRow(listOf("Type", "HP", "Firepower", "Priority", "Maintenance"))
        for (ship in mapOfShips.values) {
            ShipRow(listOf(ship.type.name, ship.hp.toString(), ship.firepower.toString(),
                ship.priority.toString(), ship.maintenanceCost.toString()))
        }

        Text("Sample deployment", style = MaterialTheme.typography.h6)
        Text(deployment.simplifiedShipList.joinToString("     |     ") { ship ->
            "${ship.shipType} #${ship.id}: ${ship.startingPosition} → ${ship.currentPosition}"
        })
    }
}

@Composable
private fun ScriptedBattleDemo() {
    val lines = remember { runScriptedBattle() }
    Text("Scripted battle", style = MaterialTheme.typography.h6)
    for (line in lines) Text(line)
}

private fun runScriptedBattle(): List<String> {
    val topology = TinyMapTopology
    val battlefield = topology.battlefield
    val origin = battlefield.player1Base
    val destination = topology.nodes[origin].connections.first()
    val player = Players.PLAYER1
    val opponent = Players.PLAYER2
    val playerFleet = listOf(Cruiser(-12, ShipMovement(origin, origin)), Cruiser(-41, ShipMovement(origin, origin)))
    val opponentFleet = listOf(
        Cruiser(-20, ShipMovement(destination, destination)),
        Cruiser(-30, ShipMovement(destination, destination)),
        Cruiser(-10, ShipMovement(destination, destination)),
    )
    val engine = BattleEngine()
    engine.setMap(battlefield, topology.nodes.map { node ->
        when (node.id) {
            origin -> Location(node.id, node.connections, myShipList = playerFleet)
            destination -> Location(node.id, node.connections, enemyShipList = opponentFleet,
                enemyAcceptableLost = battleLossRange.last)
            else -> Location(node.id, node.connections)
        }
    })
    check(engine.moveFleet(origin, destination, mapOf(ShipType.CRUISER to playerFleet.size), battleLossRange.last))

    val encounter = engine.snapshot.value.locations[destination]
    val losses = engine.conductBattles(player, opponent)
    val resolved = engine.snapshot.value.locations[destination]
    val outcome = checkNotNull(engine.result(player))
    return listOf(
        "P1 move: $origin → $destination   ·   P1 outcome: ${outcome.name}",
        "Before combat   P1 IDs: ${encounter.myShipList.map { it.id }}   ·   P2 IDs: ${encounter.enemyShipList.map { it.id }}",
        "Survivor IDs    P1: ${resolved.myShipList.map { it.id }}   ·   P2: ${resolved.enemyShipList.map { it.id }}",
        "Casualties      P1: ${losses.player}   ·   P2: ${losses.opponent}",
    )
}

@Composable
private fun ShipRow(cells: List<String>) {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (cell in cells) Text(cell, modifier = Modifier.weight(1f))
    }
}
