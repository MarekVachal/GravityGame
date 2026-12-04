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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.marks2games.gravitygame.battle_game.data.model.BattleSnapshot
import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.data.model.enum_class.toGameType
import com.marks2games.gravitygame.battle_game.domain.TinyMapTopology
import com.marks2games.gravitygame.battle_game.domain.toSimplifiedMove
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.ShipMovement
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
private fun ShipRow(cells: List<String>) {
    Row(modifier = Modifier.fillMaxWidth()) {
        for (cell in cells) Text(cell, modifier = Modifier.weight(1f))
    }
}
