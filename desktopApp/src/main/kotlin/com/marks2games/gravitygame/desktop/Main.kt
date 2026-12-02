package com.marks2games.gravitygame.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.data.model.enum_class.toGameType

fun main() = application {
    Window(
        title = "Gravity Game",
        state = rememberWindowState(width = 960.dp, height = 540.dp),
        onCloseRequest = ::exitApplication,
        resizable = true,
    ) {
        MaterialTheme {
            Column(
                modifier = Modifier.padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Gravity Game", style = MaterialTheme.typography.h4)
                Text("Game types: " + GameType.entries.joinToString { it.name })
                val wireValue = "SCORED"
                Text("Parsed game type: " + wireValue.toGameType()?.name)
            }
        }
    }
}
