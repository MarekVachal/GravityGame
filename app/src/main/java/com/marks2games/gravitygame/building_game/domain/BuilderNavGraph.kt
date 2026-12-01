package com.marks2games.gravitygame.building_game.domain

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.TechnologyEnum
import com.marks2games.gravitygame.building_game.data.model.TechnologyResearchState
import com.marks2games.gravitygame.building_game.ui.screen.EmpireOverview
import com.marks2games.gravitygame.building_game.ui.screen.PlanetScreen
import com.marks2games.gravitygame.building_game.ui.screen.ResearchScreen
import com.marks2games.gravitygame.building_game.ui.screen.TradeDialog
import com.marks2games.gravitygame.building_game.ui.viewmodel.EmpireViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.PlanetViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.ResearchViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.TradeViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.TransportViewModel
import com.marks2games.gravitygame.core.data.navigation.NavRoute
import com.marks2games.gravitygame.core.domain.navigation.Destinations
import com.marks2games.gravitygame.ui.screens.settingScreen.SettingViewModel
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog

fun NavGraphBuilder.builderNavGraph(
    navController: NavController,
    empireViewModel: EmpireViewModel,
    transportModel: TransportViewModel,
    tradeModel: TradeViewModel,
    researchModel: ResearchViewModel,
    planetModel: PlanetViewModel,
    settingModel: SettingViewModel,
){

    navigation(startDestination = NavRoute.EmpireOverview.route, route = "BuilderGame"){
        composable(NavRoute.EmpireOverview.route){
            var showTrade by rememberSaveable { mutableStateOf(false) }
            EmpireOverview(
                empireModel = empireViewModel,
                transportModel = transportModel,
                settingModel = settingModel,
                onBackButtonClicked = { navController.navigate(Destinations.MAINMENU.name) },
                toResearchScreen = { navController.navigate(NavRoute.ResearchScreen.route) },
                toTradeScreen = {
                    if (empireViewModel.empire.value.hasResearchedTrade) {
                        tradeModel.openTrade()
                    }
                    showTrade = true
                },
                toPlanetScreen = { planetId: Int?, empire: Empire, testEmpire: Empire ->
                    planetModel.launchPlanetScreen(planetId, empire, testEmpire)
                    navController.navigate(NavRoute.PlanetScreen.route)
                }
            )
            if (showTrade) {
                TradeOverlay(empireViewModel, tradeModel, onDismiss = { showTrade = false })
            }
        }
        composable(NavRoute.ResearchScreen.route){
            ResearchScreen(
                empireModel = empireViewModel,
                researchModel = researchModel,
                toEmpireScreenClicked = { navController.popBackStack(NavRoute.EmpireOverview.route, inclusive = false) }
            )
        }
        composable(NavRoute.PlanetScreen.route){
            var showTrade by rememberSaveable { mutableStateOf(false) }
            PlanetScreen(
                planetModel = planetModel,
                transportModel = transportModel,
                onBackButtonClicked = { planetId: Int?, actions: List<Action> ->
                    empireViewModel.updateActionsAfterBackToEmpireScreen(planetId, actions)
                    navController.popBackStack()
                },
                toResearchScreen = {
                    val planetState = planetModel.planetUiState.value
                    empireViewModel.updateActionsAfterBackToEmpireScreen(planetState.planetId, planetState.actions)
                    navController.navigate(NavRoute.ResearchScreen.route)
                },
                toTradeScreen = { planetId, actions ->
                    if (empireViewModel.empire.value.hasResearchedTrade) {
                        empireViewModel.updateActionsAfterBackToEmpireScreen(planetId, actions)
                        tradeModel.openTrade(planetId)
                    }
                    showTrade = true
                },
                onPlanetSelected = { currentId, actions, nextId ->
                    empireViewModel.updateActionsAfterBackToEmpireScreen(currentId, actions)
                    planetModel.launchPlanetScreen(nextId, empireViewModel.empire.value, empireViewModel.testEmpire.value)
                },
                onRenamePlanet = { planetId, name ->
                    empireViewModel.renamePlanet(planetId, name)
                    planetModel.renamePlanet(planetId, name)
                }
            )
            if (showTrade) {
                TradeOverlay(
                    empireModel = empireViewModel,
                    tradeModel = tradeModel,
                    onDismiss = { showTrade = false },
                    onTradeClosed = {
                        planetModel.launchPlanetScreen(
                            planetModel.planetUiState.value.planetId,
                            empireViewModel.empire.value,
                            empireViewModel.testEmpire.value,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun TradeOverlay(
    empireModel: EmpireViewModel,
    tradeModel: TradeViewModel,
    onDismiss: () -> Unit,
    onTradeClosed: () -> Unit = {},
) {
    val empire by empireModel.empire.collectAsState()
    if (!empire.hasLaunched) return

    if (!empire.hasResearchedTrade) {
        ConsoleAlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.tradeCenterTitle)) },
            text = { Text(stringResource(R.string.tradeResearchRequired)) },
        )
        return
    }

    TradeDialog(
        empire = empire,
        tradeModel = tradeModel,
        onAddOrder = empireModel::addTradeAction,
        onRemoveOrder = empireModel::deleteAction,
        onDismiss = {
            onTradeClosed()
            onDismiss()
        },
    )
}

private val Empire.hasResearchedTrade: Boolean
    get() = technologies.any {
        it.type == TechnologyEnum.TRADE_TECHNOLOGY && it.state == TechnologyResearchState.FINISHED
    }