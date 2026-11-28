package com.marks2games.gravitygame.battle_game.domain

import android.app.Activity
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleMapEnum
import com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen.ChooseGameTypeScreen
import com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen.ChooseAiDifficultyScreen
import android.content.Context
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import com.marks2games.gravitygame.battle_game.ui.screens.battleMapScreen.BattleMapScreen
import com.marks2games.gravitygame.battle_game.ui.screens.battleMapScreen.BattleViewModel
import com.marks2games.gravitygame.battle_game.ui.screens.matchmakingScreen.MatchmakingScreen
import com.marks2games.gravitygame.battle_game.ui.screens.matchmakingScreen.MatchmakingViewModel
import com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen.SelectArmyScreen
import com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen.SelectArmyViewModel
import com.marks2games.gravitygame.battle_game.ui.screens.selectMapScreen.SelectMapScreen
import com.marks2games.gravitygame.battle_game.ui.tutorial.TutorialViewModel
import com.marks2games.gravitygame.battle_game.ui.utils.timer.TimerViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.EmpireViewModel
import com.marks2games.gravitygame.core.domain.navigation.Destinations
import com.marks2games.gravitygame.core.domain.navigation.Matchmaking
import com.marks2games.gravitygame.ui.screens.accountScreen.AccountScreen
import com.marks2games.gravitygame.ui.screens.accountScreen.AccountViewModel
import com.marks2games.gravitygame.ui.screens.mainMenuScreen.MainMenuScreen
import com.marks2games.gravitygame.ui.screens.mainMenuScreen.MainMenuViewModel
import com.marks2games.gravitygame.ui.screens.settingScreen.SettingScreen
import com.marks2games.gravitygame.ui.screens.settingScreen.SettingViewModel
import com.marks2games.gravitygame.ui.screens.achievementScreen.AchievementsScreen
import com.marks2games.gravitygame.ui.screens.achievementScreen.AchievementsViewModel
import com.marks2games.gravitygame.ui.screens.globalStatisticScreen.GlobalStatisticScreen
import com.marks2games.gravitygame.ui.screens.globalStatisticScreen.GlobalStatisticViewModel
import com.marks2games.gravitygame.ui.screens.statisticScreen.StatisticScreen
import com.marks2games.gravitygame.ui.screens.statisticScreen.StatisticViewModel

fun NavGraphBuilder.battleNavGraph (
    activity: Activity,
    navController: NavHostController,
    context: Context,
    battleModel: BattleViewModel,
    selectArmyModel: SelectArmyViewModel,
    timerModel: TimerViewModel,
    tutorialModel: TutorialViewModel,
    settingModel: SettingViewModel,
    mainMenuModel: MainMenuViewModel,
    matchmakingModel: MatchmakingViewModel,
    accountModel: AccountViewModel,
    empireModel: EmpireViewModel
){

    navigation(startDestination = Destinations.MAINMENU.name, route = "BattleGame") {
        composable(route = "${Destinations.MATCHMAKING.name}?roomId={roomId}",
            arguments = listOf(navArgument(Matchmaking.ROOM_ID_ARG) { nullable = true })
        ) { backStackEntry ->
            MatchmakingScreen(
                matchmakingModel = matchmakingModel,
                mainMenuModel = mainMenuModel,
                onMatchConfirmed = {
                    navController.navigate(Destinations.BATTLEMAP.name)
                },
                timerModel = timerModel,
                onBackMainMenuScreen = {
                    navController.navigate(Destinations.MAINMENU.name)
                },
                context = context,
                roomId = backStackEntry.arguments?.getString(Matchmaking.ROOM_ID_ARG)
            )
        }
        composable(route = Destinations.CHOOSE_AI_DIFFICULTY.name) {
            ChooseAiDifficultyScreen(
                onChoose = { difficulty ->
                    selectArmyModel.prepareAiGame(difficulty)
                    battleModel.createBattleMap(BattleMapEnum.TINY)
                    navController.navigate(Destinations.SELECTARMY.name)
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable(route = Destinations.CHOOSE_GAME_TYPE.name) {
            ChooseGameTypeScreen(
                selectArmyModel = selectArmyModel,
                onChoose = { type ->
                    selectArmyModel.prepareGame(type, online = true)
                    battleModel.createBattleMap(BattleMapEnum.TINY)
                    navController.navigate(Destinations.SELECTARMY.name)
                },
                onBack = {
                    if (!navController.popBackStack(Destinations.MAINMENU.name, inclusive = false)) {
                        navController.navigate(Destinations.MAINMENU.name) {
                            popUpTo(Destinations.CHOOSE_GAME_TYPE.name) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
            )
        }

        composable(route = Destinations.SELECTARMY.name) {
            SelectArmyScreen(
                onOfflineButtonClicked = { navController.navigate(Destinations.BATTLEMAP.name) },
                onOnlineButtonClicked = { navController.navigate(Destinations.MATCHMAKING.name) },
                battleModel = battleModel,
                selectArmyModel = selectArmyModel,
                tutorialModel = tutorialModel,
                context = context,
                settingsModel = settingModel,
                onBackButtonClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Destinations.MAINMENU.name)
                    }
                },
            )
        }

        composable(route = Destinations.BATTLEMAP.name) {
            BattleMapScreen(
                battleModel = battleModel,
                timerModel = timerModel,
                tutorialModel = tutorialModel,
                endOfGame = {
                    if (selectArmyModel.isScored) {
                        empireModel.updateHasLaunchedEmpireScreen(false)
                        selectArmyModel.prepareGame(GameType.FREE, online = false)
                        navController.navigate(Destinations.MAINMENU.name) {
                            popUpTo(Destinations.MAINMENU.name)
                            launchSingleTop = true
                        }
                    } else {
                        navController.navigate(Destinations.MAINMENU.name)
                    }
                },
                settingsModel = settingModel,
                context = context,
                selectArmyModel = selectArmyModel
            )
        }

        composable(route = Destinations.SELECTMAP.name) {
            SelectMapScreen(
                battleModel = battleModel,
                onNextButtonClicked = { navController.navigate(Destinations.SELECTARMY.name) }
            )
        }

        composable(route = Destinations.MAINMENU.name){
            MainMenuScreen(
                onBattleButtonClick = { navController.navigate(Destinations.CHOOSE_AI_DIFFICULTY.name) },
                onHumanBattleClick = { navController.navigate(Destinations.CHOOSE_GAME_TYPE.name) },
                mainMenuModel = mainMenuModel,
                activity = activity,
                context = context,
                onSettingClick = { navController.navigate(Destinations.SETTINGS.name) },
                onGlobalStatisticsClick = { navController.navigate(Destinations.GLOBAL_STATISTICS.name) },
                onAccountClick = { navController.navigate(Destinations.ACCOUNT.name) },
                onEmpireButtonClick = { navController.navigate("BuilderGame") },
                onDeleteEmpireClick = empireModel::updateHasLaunchedEmpireScreen
            )
        }

        composable(route = Destinations.SETTINGS.name){
            SettingScreen(
                context = context,
                onBackButtonClick = { navController.navigate(Destinations.MAINMENU.name) },
                settingModel = settingModel
            )
        }

        composable(route = Destinations.ACCOUNT.name){
            AccountScreen(
                onStatisticButtonClick = { navController.navigate(Destinations.STATISTICS.name) },
                onAchievementsButtonClick = { navController.navigate(Destinations.ACHIEVEMENTS.name) },
                onBackButtonClick = { navController.navigate(Destinations.MAINMENU.name) },
                accountModel = accountModel,
                context = context
            )
        }

        composable(route = Destinations.ACHIEVEMENTS.name) {
            AchievementsScreen(
                model = hiltViewModel<AchievementsViewModel>(),
                onBack = { navController.popBackStack() },
            )
        }

        composable(route = Destinations.GLOBAL_STATISTICS.name) {
            GlobalStatisticScreen(
                model = hiltViewModel<GlobalStatisticViewModel>(),
                onBack = { navController.popBackStack() },
            )
        }

        composable(route = Destinations.STATISTICS.name){
            StatisticScreen(
                onBackButtonClick = { navController.popBackStack() },
                statisticModel = hiltViewModel<StatisticViewModel>()
            )
        }
    }
}