package com.marks2games.gravitygame.building_game.domain

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.ui.screen.EmpireOverview
import com.marks2games.gravitygame.building_game.ui.screen.PlanetScreen
import com.marks2games.gravitygame.building_game.ui.screen.ResearchScreen
import com.marks2games.gravitygame.building_game.ui.screen.TradeScreen
import com.marks2games.gravitygame.building_game.ui.viewmodel.EmpireViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.PlanetViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.ResearchViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.TradeViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.TransportViewModel
import com.marks2games.gravitygame.core.data.navigation.NavRoute
import com.marks2games.gravitygame.core.domain.navigation.Destinations
import com.marks2games.gravitygame.ui.screens.settingScreen.SettingViewModel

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
            EmpireOverview(
                empireModel = empireViewModel,
                transportModel = transportModel,
                settingModel = settingModel,
                onBackButtonClicked = { navController.navigate(Destinations.MAINMENU.name) },
                toResearchScreen = { navController.navigate(NavRoute.ResearchScreen.route) },
                toTradeScreen = { navController.navigate(NavRoute.TradeScreen.route) },
                toPlanetScreen = { planetId: Int?, empire: Empire, testEmpire: Empire ->
                    planetModel.launchPlanetScreen(planetId, empire, testEmpire)
                    navController.navigate(NavRoute.PlanetScreen.route)
                }
            )
        }
        composable(NavRoute.TradeScreen.route) {
            val empire by empireViewModel.empire.collectAsState()
            val fromPlanet = navController.previousBackStackEntry?.destination?.route == NavRoute.PlanetScreen.route
            val planetState by planetModel.planetUiState.collectAsState()
            val planetId = planetState.planetId.takeIf { fromPlanet }
            val closeTrade: () -> Unit = {
                if (fromPlanet) {
                    planetModel.launchPlanetScreen(planetId, empireViewModel.empire.value, empireViewModel.testEmpire.value)
                }
                navController.popBackStack()
            }
            BackHandler(onBack = closeTrade)
            TradeScreen(
                empire = empire,
                tradeModel = tradeModel,
                onAddOrder = empireViewModel::addTradeAction,
                onRemoveOrder = empireViewModel::deleteAction,
                onBack = closeTrade,
                initialPlanetId = planetId
            )
        }
        composable(NavRoute.ResearchScreen.route){
            ResearchScreen(
                empireModel = empireViewModel,
                researchModel = researchModel,
                toEmpireScreenClicked = { navController.popBackStack(NavRoute.EmpireOverview.route, inclusive = false) }
            )
        }
        composable(NavRoute.PlanetScreen.route){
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
                    empireViewModel.updateActionsAfterBackToEmpireScreen(planetId, actions)
                    navController.navigate(NavRoute.TradeScreen.route)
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
        }
    }
}