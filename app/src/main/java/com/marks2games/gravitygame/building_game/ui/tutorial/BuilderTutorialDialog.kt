package com.marks2games.gravitygame.building_game.ui.tutorial

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.BASE_SHIP_PRICE
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.CHANGE_DISTRICT_MODE_COST
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.DISTRICT_BUILD_COST
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog
import com.marks2games.gravitygame.ui.theme.ConsoleButton

@Composable
internal fun BuilderTutorialDialog(
    step: BuilderTutorialStep,
    expeditions: Int,
    nextPlanetCost: Int,
    colonizedPlanetName: String?,
    onClose: () -> Unit,
    onDisable: () -> Unit,
) {
    val (title, message) = when (step) {
        BuilderTutorialStep.BUILD_PROSPECTORS -> R.string.builderTutorialIntroTitle to
            stringResource(R.string.builderTutorialIntro, DISTRICT_BUILD_COST)
        BuilderTutorialStep.BUILD_CITY -> R.string.builderTutorialCityTitle to
            stringResource(R.string.builderTutorialCity, DISTRICT_BUILD_COST)
        BuilderTutorialStep.START_RESEARCH -> R.string.builderTutorialStartResearchTitle to
            stringResource(R.string.builderTutorialStartResearch)
        BuilderTutorialStep.ROCKET_SCIENCE -> R.string.rocketScienceNominative to
            stringResource(R.string.builderTutorialRocketScience)
        BuilderTutorialStep.SPACE_TRAVEL -> R.string.spaceTravellingNominative to
            stringResource(R.string.builderTutorialSpaceTravel)
        BuilderTutorialStep.BUILD_PLATFORM -> R.string.expeditionPlatformDistrictName to
            stringResource(R.string.builderTutorialPlatform)
        BuilderTutorialStep.PLAN_EXPEDITIONS -> R.string.expeditions to
            stringResource(R.string.builderTutorialExpeditions)
        BuilderTutorialStep.SUPPLY_ROCKET_MATERIALS -> R.string.builderTutorialMaterialsTitle to
            stringResource(R.string.builderTutorialMaterials, CHANGE_DISTRICT_MODE_COST)
        BuilderTutorialStep.COLONIZE -> R.string.builderTutorialColonizeTitle to
            stringResource(R.string.builderTutorialColonize, expeditions, nextPlanetCost)
        BuilderTutorialStep.AFTER_COLONIZATION -> R.string.builderTutorialFinishTitle to
            stringResource(R.string.builderTutorialFinish, colonizedPlanetName.orEmpty(), BASE_SHIP_PRICE)
    }
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val maxTextHeight = with(LocalDensity.current) { windowHeight.toDp() * 0.5f }
    ConsoleAlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(title)) },
        text = {
            Text(
                text = message,
                modifier = Modifier
                    .heightIn(max = maxTextHeight)
                    .verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            ConsoleButton(onClick = onClose) { Text(stringResource(android.R.string.ok)) }
        },
        dismissButton = {
            ConsoleButton(onClick = onDisable) { Text(stringResource(R.string.closeTutorial)) }
        },
    )
}
