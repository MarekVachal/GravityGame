package com.marks2games.gravitygame.building_game.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.ui.utils.ActionListPopup
import com.marks2games.gravitygame.building_game.ui.utils.ErrorList
import com.marks2games.gravitygame.building_game.ui.utils.PlanetList
import com.marks2games.gravitygame.building_game.ui.utils.TopGameStatsRow
import com.marks2games.gravitygame.building_game.ui.utils.TransportListPopup
import com.marks2games.gravitygame.building_game.ui.tutorial.BuilderTutorialDialog
import com.marks2games.gravitygame.building_game.ui.tutorial.builderTutorialStep
import com.marks2games.gravitygame.building_game.ui.viewmodel.EmpireViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.TransportViewModel
import com.marks2games.gravitygame.ui.screens.settingScreen.SettingViewModel
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.ui.theme.ConsoleButton
import com.marks2games.gravitygame.ui.theme.ConsoleNextTurnButton
import com.marks2games.gravitygame.ui.theme.ConsoleLoadingPanel
import com.marks2games.gravitygame.ui.theme.ConsolePanel
import com.marks2games.gravitygame.ui.theme.consoleGrid

@Composable
fun EmpireOverview(
    modifier: Modifier = Modifier,
    empireModel: EmpireViewModel,
    transportModel: TransportViewModel,
    settingModel: SettingViewModel,
    onBackButtonClicked: () -> Unit,
    toResearchScreen: () -> Unit,
    toTradeScreen: () -> Unit,
    toPlanetScreen: (Int?, Empire, Empire) -> Unit
) {
    val empire by empireModel.empire.collectAsState()
    LaunchedEffect(Unit) {
        if (!empire.hasLaunched) empireModel.launchEmpireScreen()
    }

    if (!empire.hasLaunched) {
        BackHandler {}
        EmpireLoadingPanel(modifier)
        return
    }

    val empireUiState by empireModel.empireUiState.collectAsState()
    val testEmpire by empireModel.testEmpire.collectAsState()
    val settings by settingModel.settingUiState.collectAsState()
    val seenTutorialSteps by empireModel.seenTutorialSteps.collectAsState()
    val tutorialColony by empireModel.tutorialColony.collectAsState()
    var tutorialRequested by rememberSaveable { mutableStateOf(false) }
    val tutorialEnabled = settings.showTutorial
    if (tutorialEnabled) {
        val nextPlanetCost = empireModel.getColonizationCost(empire)
        val step = builderTutorialStep(
            empire = empire,
            nextPlanetCost = nextPlanetCost,
            expeditionIncome = testEmpire.empireResourcesPossibleIncome.resources[Resource.EXPEDITIONS] ?: 0,
            colonizedPlanetName = tutorialColony,
        )
        if (tutorialRequested || step !in seenTutorialSteps) {
            BuilderTutorialDialog(
                step = step,
                expeditions = empire.expeditions,
                nextPlanetCost = nextPlanetCost,
                colonizedPlanetName = tutorialColony,
                onClose = {
                    tutorialRequested = false
                    empireModel.acknowledgeTutorialStep(step)
                },
                onDisable = {
                    tutorialRequested = false
                    settingModel.changeShowTutorial(toShow = false)
                },
            )
        }
    }

    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val screenWidth = with(density) { windowInfo.containerSize.width.toDp() }

/*

To use it for click on item on transportMenu
    empireUiState.planetForTransport?.let {
        val planet = it
        TransportDialog(
            modifier = modifier,
            transportModel = transportModel,
            planet = planet,
            toShow = empireUiState.isTransportDialogShown,
            empire = empire,
            closeDialog = { empireModel.closeTransportDialog() },
            addTransportAction = {
                empireModel.addTransportAction(
                    context = context,
                    planetId = planet.id,
                    transport = it
                )
            },
            onPlanetNotFound = { empireModel.closeTransportDialog() }
        )
    }

 */

    Column(
        modifier = modifier.fillMaxSize().consoleGrid()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
        ) {
            TopGameStatsRow(
                empire = empire,
                testEmpire = testEmpire,
                toResearchScreen = { toResearchScreen() },
                toTradeScreen = toTradeScreen,
                actionsCount = empire.actions.size,
                transportsCount = empire.transports.size,
                isErrorsListEmpty = empireModel.isErrorListEmpty(),
                errorsSize = empireUiState.errors.size,
                onErrorMenuClick = { empireModel.onErrorMenuClick() },
                onActionMenuClick = { empireModel.onActionMenuClick() },
                onTransportMenuClick = { empireModel.onTransportMenuClick() },
                getTechnologyPrice = { empireModel.getTechnologyPrice() },
                getColonizationCost = empireModel::getColonizationCost,
            )
        }

        val fleetCounts = empire.fleet.values.groupingBy { it }.eachCount().toMutableMap()
        for (planet in empire.planets) {
            val legacyShip = planet.dockingShip ?: continue
            fleetCounts[legacyShip] = (fleetCounts[legacyShip] ?: 0) + 1
        }
        if (fleetCounts.isNotEmpty()) {
            ConsolePanel(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.fleet))
                    for ((ship, count) in fleetCounts.entries.sortedBy { it.key.ordinal }) {
                        Text("${stringResource(ship.nameNominative)} × $count")
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(screenWidth * 0.9f)
                    .fillMaxWidth()
            ) {
                PlanetList(
                    modifier = Modifier.fillMaxWidth(),
                    empire = empire,
                    testEmpire = testEmpire,
                    onPlanetClick = {
                        toPlanetScreen(it?.id, empire, testEmpire)
                    }
                )
            }

            if (empireUiState.isErrorsShown) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.TopStart)
                ) {
                    ErrorList(
                        modifier = Modifier
                            .width(screenWidth * 0.5f),
                        errors = empireUiState.errors,
                        empire = empire,
                        onCloseErrorMenuClick = { empireModel.onErrorMenuClick() }
                    )
                }
            }
            if (empireUiState.isActionsShown) {
                ActionListPopup(
                    modifier = Modifier
                        .width(screenWidth * 0.5f),
                    actions = empire.actions,
                    deleteAllActions = { empireModel.deleteAllActions() },
                    getActionDescription = { empireModel.getActionDescription(it) },
                    deleteAction = { empireModel.deleteAction(it) },
                    onDismiss = { empireModel.dismissActionMenu() }
                )
            }
            if (empireUiState.isTransportMenuShown) {
                TransportListPopup(
                    modifier = Modifier
                        .width(screenWidth * 0.5f),
                    empire = empire,
                    transports = empireModel.getAllTransports(),
                    onTransportClick = {
                        empireModel.onTransportMenuClick()
                        transportModel.updateTransportDialogOnTransportClick(it)
                    },
                    deleteAllTransports = { empireModel.deleteAllTransports() },
                    deleteTransport = { empireModel.deleteTransport(it) },
                    onDismiss = {empireModel.dismissTransportMenu()}
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ConsoleBackButton(onClick = onBackButtonClicked)
            if (tutorialEnabled) {
                ConsoleButton(onClick = { tutorialRequested = true }) {
                    Text(stringResource(R.string.builderTutorialOpen))
                }
            }
            ConsoleNextTurnButton(text = stringResource(R.string.newTurn), onClick = empireModel::newTurn)
        }

    }
}

@Composable
private fun EmpireLoadingPanel(modifier: Modifier) {
    Box(
        modifier = modifier.fillMaxSize().consoleGrid(),
        contentAlignment = Alignment.Center,
    ) {
        ConsoleLoadingPanel(R.string.empireLoading)
    }
}


