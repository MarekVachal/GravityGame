package com.marks2games.gravitygame.building_game.ui.utils

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.battle_game.ui.utils.ShipInfoDialog
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.core.data.model.enum_class.nameNominative
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog

@Composable
fun FleetStatsDialog(
    fleetCounts: Map<ShipType, Int>,
    onDismissRequest: () -> Unit,
) {
    var selectedShip by remember { mutableStateOf<ShipType?>(null) }

    if (selectedShip == null) {
        ConsoleAlertDialog(
            onDismissRequest = onDismissRequest,
            title = { Text(stringResource(R.string.fleet)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ShipType.entries.forEach { ship ->
                        val icon = when (ship) {
                            ShipType.CRUISER -> R.drawable.cruiser
                            ShipType.DESTROYER -> R.drawable.destroyer
                            ShipType.GHOST -> R.drawable.ghost
                            ShipType.WARPER -> R.drawable.warper
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(role = Role.Button) { selectedShip = ship },
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(icon),
                                contentDescription = stringResource(ship.nameNominative),
                                modifier = Modifier.size(36.dp),
                            )
                            Text((fleetCounts[ship] ?: 0).toString())
                        }
                    }
                }
            },
        )
    }

    selectedShip?.let { ship ->
        ShipInfoDialog(
            shipType = ship,
            toShow = true,
            onDismissRequest = { selectedShip = null },
        )
    }
}
