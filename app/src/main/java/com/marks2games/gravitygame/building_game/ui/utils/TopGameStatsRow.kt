package com.marks2games.gravitygame.building_game.ui.utils

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import com.marks2games.gravitygame.ui.theme.ConsoleDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog
import com.marks2games.gravitygame.ui.theme.ConsolePanel
import java.math.BigInteger

@Composable
fun TopGameStatsRow(
    actionsCount: Int,
    transportsCount: Int,
    empire: Empire?,
    testEmpire: Empire?,
    toResearchScreen: () -> Unit,
    toTradeScreen: () -> Unit,
    isErrorsListEmpty: Boolean,
    errorsSize: Int,
    onErrorMenuClick: () -> Unit,
    onActionMenuClick: () -> Unit,
    onTransportMenuClick: () -> Unit,
    getTechnologyPrice: () -> Int,
    getColonizationCost: (Empire) -> Int,
    onPlanetSelected: ((Int) -> Unit)? = null,
) {
    var showExpeditions by remember { mutableStateOf(false) }
    var showPlanets by remember { mutableStateOf(false) }
    var showFleet by remember { mutableStateOf(false) }
    val fleetCounts = (empire?.fleet?.values.orEmpty() +
        empire?.planets.orEmpty().mapNotNull { it.dockingShip }).groupingBy { it }.eachCount()
    val colonizationCost = empire?.let(getColonizationCost)

    ConsolePanel(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ErrorMenu(
                    modifier = Modifier,
                    isErrorsListEmpty = isErrorsListEmpty,
                    errorsSize = errorsSize,
                    onErrorMenuClick = onErrorMenuClick,
                )
                ActionMenu(
                    modifier = Modifier,
                    actionsCount = actionsCount,
                    onActionMenuClick = onActionMenuClick,
                )
                TransportMenu(
                    modifier = Modifier,
                    transportCount = transportsCount,
                    onTransportMenuClick = onTransportMenuClick,
                )
            }

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatButton(onClick = toResearchScreen) {
                        ResourceCard(
                            modifier = Modifier,
                            resourceCount = empire?.research ?: 0,
                            icon = R.drawable.research_icon_detail,
                            isStoredResource = true,
                            possibleIncome = testEmpire?.empireResourcesPossibleIncome?.resources
                                ?.get(Resource.RESEARCH) ?: 0,
                            isBordered = true,
                            border = getTechnologyPrice(),
                        )
                    }
                    StatButton(onClick = toTradeScreen, enabled = empire?.hasLaunched == true) {
                        ResourceCard(
                            modifier = Modifier,
                            resourceCount = empire?.credits ?: BigInteger.ZERO,
                            icon = R.drawable.money_icon_detail,
                            isStoredResource = true,
                            possibleIncome = if (empire != null && testEmpire != null) {
                                testEmpire.credits - empire.credits
                            } else 0,
                            isBordered = false,
                        )
                    }
                    StatButton(onClick = { showExpeditions = true }) {
                        ResourceCard(
                            modifier = Modifier,
                            resourceCount = empire?.expeditions ?: 0,
                            icon = R.drawable.expedition_icon_detail,
                            isStoredResource = true,
                            possibleIncome = testEmpire?.empireResourcesPossibleIncome?.resources
                                ?.get(Resource.EXPEDITIONS) ?: 0,
                            isBordered = true,
                            border = colonizationCost ?: 0,
                        )
                    }
                    StatButton(onClick = { showFleet = true }, enabled = empire != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_hangar),
                                contentDescription = stringResource(R.string.fleet),
                            )
                            Text(fleetCounts.values.sum().toString())
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.turns, empire?.turns ?: 0))
                if (onPlanetSelected != null) {
                    val planets = empire?.planets.orEmpty()
                    Box {
                        IconButton(onClick = { showPlanets = true }, enabled = planets.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = stringResource(R.string.planetPicker),
                            )
                        }
                        ConsoleDropdownMenu(expanded = showPlanets, onDismissRequest = { showPlanets = false }) {
                            planets.forEach { planet ->
                                DropdownMenuItem(
                                    text = { Text(planet.name) },
                                    onClick = {
                                        showPlanets = false
                                        onPlanetSelected(planet.id)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFleet) {
        FleetStatsDialog(
            fleetCounts = fleetCounts,
            onDismissRequest = { showFleet = false },
        )
    }

    if (showExpeditions) {
        ConsoleAlertDialog(
            onDismissRequest = { showExpeditions = false },
            title = { Text(stringResource(R.string.expeditions)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.expeditionsTurnInfo))
                    colonizationCost?.let {
                        Text(stringResource(R.string.expeditionsNextPlanetCost, it))
                    }
                }
            },

        )
    }
}

@Composable
private fun StatButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
