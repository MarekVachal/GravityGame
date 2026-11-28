package com.marks2games.gravitygame.core.data.navigation

import android.app.Activity
import android.content.Context
import android.view.Window
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.theme.ConsoleLoadingPanel
import com.marks2games.gravitygame.ui.theme.consoleGrid
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.marks2games.gravitygame.battle_game.domain.battleNavGraph
import com.marks2games.gravitygame.battle_game.ui.screens.battleMapScreen.BattleViewModel
import com.marks2games.gravitygame.battle_game.ui.screens.matchmakingScreen.MatchmakingViewModel
import com.marks2games.gravitygame.battle_game.ui.screens.selectArmyScreen.SelectArmyViewModel
import com.marks2games.gravitygame.battle_game.ui.tutorial.TutorialViewModel
import com.marks2games.gravitygame.battle_game.ui.utils.timer.TimerViewModel
import com.marks2games.gravitygame.building_game.domain.builderNavGraph
import com.marks2games.gravitygame.building_game.ui.viewmodel.EmpireViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.PlanetViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.ResearchViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.TradeViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.TransportViewModel
import com.marks2games.gravitygame.core.domain.repository.SharedPreferencesRepository
import com.marks2games.gravitygame.loadSettings
import com.marks2games.gravitygame.ui.screens.accountScreen.AccountViewModel
import com.marks2games.gravitygame.ui.screens.mainMenuScreen.MainMenuViewModel
import com.marks2games.gravitygame.ui.screens.settingScreen.SettingViewModel

@Composable
fun Routes(
    activity: Activity,
    window: Window,
    navController: NavHostController,
    sharedPreferences: SharedPreferencesRepository,
    context: Context
) {
    val settingModel: SettingViewModel = viewModel()
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Give Compose a chance to draw the startup screen before creating the navigation graph.
        withFrameNanos { }
        withFrameNanos { }
        try {
            loadSettings(context, settingModel, window, sharedPreferences)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Settings", "Unable to load startup settings", e)
        }
        ready = true
    }
    if (!ready) {
        Box(Modifier.fillMaxSize().consoleGrid(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.m2g_logo),
                    contentDescription = null,
                    modifier = Modifier.widthIn(max = 320.dp).fillMaxHeight(0.62f),
                )
                ConsoleLoadingPanel(R.string.appStartupLoading)
            }
        }
        return
    }

    val planetModel: PlanetViewModel = viewModel()
    val tradeModel: TradeViewModel = viewModel()
    val transportModel: TransportViewModel = viewModel()
    val empireViewModel: EmpireViewModel = viewModel()
    val researchModel: ResearchViewModel = viewModel()
    val battleModel: BattleViewModel = viewModel()
    val selectArmyModel: SelectArmyViewModel = viewModel()
    val timerModelForBattle: TimerViewModel = viewModel()
    val tutorialModel: TutorialViewModel = viewModel()
    val mainMenuModel: MainMenuViewModel = viewModel()
    val matchmakingModel: MatchmakingViewModel = viewModel()
    val accountModel: AccountViewModel = viewModel()

    NavHost(navController, startDestination = "BattleGame") {
        battleNavGraph(
            activity = activity,
            navController = navController,
            context = context,
            battleModel = battleModel,
            selectArmyModel = selectArmyModel,
            timerModel = timerModelForBattle,
            tutorialModel = tutorialModel,
            settingModel = settingModel,
            mainMenuModel = mainMenuModel,
            matchmakingModel = matchmakingModel,
            accountModel = accountModel,
            empireModel = empireViewModel
        )
        builderNavGraph(
            navController = navController,
            empireViewModel = empireViewModel,
            transportModel = transportModel,
            tradeModel = tradeModel,
            researchModel = researchModel,
            planetModel = planetModel,
            settingModel = settingModel,
        )
    }
}