package com.marks2games.gravitygame.building_game.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.BASE_SHIP_PRICE
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.LargePlanet
import com.marks2games.gravitygame.building_game.data.model.MediumPlanet
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.PlanetUiState
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.TechnologyEnum
import com.marks2games.gravitygame.building_game.data.model.UrbanCenterMode
import com.marks2games.gravitygame.building_game.data.model.productionMode
import com.marks2games.gravitygame.building_game.ui.utils.ActionListPopup
import com.marks2games.gravitygame.building_game.ui.utils.PlanetGlobe
import com.marks2games.gravitygame.building_game.ui.utils.ErrorList
import com.marks2games.gravitygame.building_game.ui.utils.ResourceInfoDialog
import com.marks2games.gravitygame.building_game.ui.utils.ResourceList
import com.marks2games.gravitygame.building_game.ui.utils.TopGameStatsRow
import com.marks2games.gravitygame.building_game.ui.utils.TransportListPopup
import com.marks2games.gravitygame.building_game.ui.viewmodel.PlanetViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.TransportViewModel

@Composable
fun PlanetScreen(
    modifier: Modifier = Modifier,
    planetModel: PlanetViewModel,
    transportModel: TransportViewModel,
    onBackButtonClicked: (Int?, List<Action>) -> Unit,
    toResearchScreen: () -> Unit,
    toTradeScreen: (Int?, List<Action>) -> Unit,
    onPlanetSelected: (Int?, List<Action>, Int) -> Unit,
    onRenamePlanet: (Int, String) -> Unit,
    onDismiss: () -> Unit = { planetModel.showResourceInfoDialog(false) },
) {
    val uiState by planetModel.planetUiState.collectAsState()
    val mapState by planetModel.mapUiState.collectAsState()
    val backToEmpire = { onBackButtonClicked(uiState.planetId, uiState.actions) }
    BackHandler(onBack = backToEmpire)

    val context = LocalContext.current

    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val screenWidth = with(density) { windowInfo.containerSize.width.toDp() }

    val planet = uiState.empire?.planets?.find { it.id == uiState.planetId }
    if (uiState.planetId != null) {
        DistrictDialog(
            planet = planet,
            district = uiState.districtForDialog,
            planetModel = planetModel,
            planetUiState = uiState,
            toShow = uiState.isDistrictDialogShown
        )

        TransportDialog(
            modifier = modifier,
            transportModel = transportModel,
            planet = planet,
            toShow = uiState.isTransportDialogShown,
            empire = uiState.empire,
            closeDialog = { planetModel.closeTransportDialog() },
            addTransportAction = {
                planetModel.addTransportAction(
                    context = context,
                    transport = it
                )
            },
            onPlanetNotFound = { planetModel.closeTransportDialog() }
        )
    }

    ResourceInfoDialog(
        resource = uiState.resourceType,
        toShow = uiState.showResourceInfoDialog,
        onDismiss = onDismiss
    )

    val backgroundId = when (planet?.type?.name) {
        MediumPlanet.name -> R.drawable.planet_background_medium
        LargePlanet.name -> R.drawable.planet_background_large
        else -> R.drawable.planet_background_small
    }
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = backgroundId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
    }

    val startCutout = WindowInsets.displayCutout.only(WindowInsetsSides.Start)
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(startCutout)
                .padding(end = 8.dp),
        ) {
            TopGameStatsRow(
                empire = uiState.empire,
                testEmpire = uiState.testEmpire,
                toResearchScreen = { toResearchScreen() },
                toTradeScreen = { toTradeScreen(uiState.planetId, uiState.actions) },
                actionsCount = uiState.actions.size,
                transportsCount = uiState.transports.size,
                isErrorsListEmpty = planetModel.isErrorListEmpty(),
                errorsSize = uiState.errors.size,
                onErrorMenuClick = { planetModel.onErrorMenuClick() },
                onActionMenuClick = { planetModel.onActionMenuClick() },
                onTransportMenuClick = { planetModel.onTransportMenuClick() },
                getTechnologyPrice = { planetModel.getTechnologyPrice() },
                getColonizationCost = planetModel::getColonizationCost,
                onPlanetSelected = { id ->
                    if (id != uiState.planetId) onPlanetSelected(uiState.planetId, uiState.actions, id)
                }
            )
        }

        Box(
            modifier = modifier
                .weight(1f)
                .fillMaxSize()
        ) {

            val productionByDistrict = remember(planet, uiState.productionInputs, uiState.actions, uiState.empire?.technologies) {
                planet?.let { globeProduction(it, uiState, planetModel) }.orEmpty()
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.fillMaxHeight()
                        .windowInsetsPadding(startCutout)
                        .padding(start = 8.dp),
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        val ship = uiState.actions.filterIsInstance<Action.SetProduction.ShipTypeBuild>()
                            .lastOrNull { it.planetId == planet?.id }?.setting ?: planet?.buildingShip
                        ResourceList(
                            planet = planet,
                            shipConstructionCost = ship?.let { BASE_SHIP_PRICE },
                            testPlanet = uiState.testEmpire?.planets?.find { it.id == uiState.planetId },
                            showResourceInfoDialog = { planetModel.showResourceInfoDialog(true) },
                            changeResource = { planetModel.changeResource(it) },
                        )
                    }
                    ConsoleBackButton(
                        onClick = backToEmpire,
                        modifier = Modifier.padding(top = 16.dp, end = 16.dp, bottom = 16.dp),
                    )
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    PlanetGlobe(
                        modifier = Modifier.matchParentSize(),
                        planetId = uiState.planetId,
                        planetType = planet?.type,
                        mapState = mapState,
                        productionByDistrict = productionByDistrict,
                        onDistrictClick = { planetModel.openDistrictDetails(it.district) },
                    )
                    if (planet != null) {
                        PlanetNamePanel(
                            planet = planet,
                            onRenamePlanet = { onRenamePlanet(planet.id, it) },
                            modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 4.dp),
                        )
                    }
                }
                if (planet != null) {
                    PlanetDistrictList(
                        planet = planet,
                        actions = uiState.actions,
                        planetModel = planetModel,
                        modifier = Modifier.fillMaxHeight().width((screenWidth * 0.22f).coerceIn(120.dp, 230.dp))
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }

            if (uiState.isErrorsShown) {
                Box(
                    modifier = modifier
                        .fillMaxHeight()
                        .width(screenWidth * 0.5f)
                        .align(Alignment.TopStart)
                ) {
                    ErrorList(
                        modifier = modifier,
                        errors = uiState.errors,
                        empire = uiState.empire,
                        onCloseErrorMenuClick = { planetModel.onErrorMenuClick() },
                    )
                }
            }
            if (uiState.isActionsShown) {
                ActionListPopup(
                    modifier = Modifier
                        .width(screenWidth * 0.5f),
                    actions = uiState.actions,
                    deleteAllActions = { planetModel.deleteAllActions() },
                    getActionDescription = { planetModel.getActionDescription(it) },
                    deleteAction = { planetModel.deleteAction(it) },
                    onDismiss = { planetModel.dismissActionMenu() }
                )
            }
            if (uiState.isTransportMenuShown) {
                uiState.empire?.let { empire ->
                    TransportListPopup(
                        modifier = Modifier
                            .width(screenWidth * 0.5f),
                        empire = empire,
                        transports = planetModel.getAllTransports(),
                    onAddTransport = {
                        planetModel.dismissTransportMenu()
                        planetModel.updateTransportDialogShown(true)
                    },
                    canAddTransport = planet != null && empire.planets.size > 1 &&
                        planetModel.isTechnologyResearched(TechnologyEnum.TRANSPORT_TECHNOLOGY),
                        onTransportClick = {
                            planetModel.onTransportMenuClick()
                            transportModel.updateTransportDialogOnTransportClick(it)
                        },
                        deleteAllTransports = { planetModel.deleteAllTransports() },
                        deleteTransport = { planetModel.deleteTransport(it) },
                        onDismiss = { planetModel.dismissTransportMenu() }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanetNamePanel(
    planet: Planet,
    onRenamePlanet: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showRename by rememberSaveable(planet.id) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val renameLabel = stringResource(R.string.renamePlanet)
    Surface(
        modifier = modifier.widthIn(max = 240.dp),
        shape = CutCornerShape(topEnd = 12.dp, bottomStart = 12.dp),
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.tertiary.copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
    ) {
        Text(
            text = planet.name,
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            lerp(colors.surfaceContainerLowest, colors.tertiaryContainer, 0.55f),
                            colors.surfaceContainerLowest,
                        ),
                    ),
                )
                .clickable(
                    role = Role.Button,
                    onClickLabel = renameLabel,
                    onClick = { showRename = true },
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    if (showRename) {
        var name by rememberSaveable(planet.id) { mutableStateOf(planet.name) }
        val newName = name.trim()
        ConsoleAlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(stringResource(R.string.renamePlanet)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.planetName)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotEmpty() && newName != planet.name,
                    onClick = {
                        onRenamePlanet(newName)
                        showRename = false
                    },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        )
    }
}

private fun globeProduction(
    planet: Planet,
    state: PlanetUiState,
    planetModel: PlanetViewModel,
): Map<Int, Map<Resource, Int>> {
    val actions = state.actions.filter { it.planetId == planet.id }
    val modes = actions.filterIsInstance<Action.DistrictAction.ChangeDistrictMode>()
        .associate { it.districtId to it.newMode }
    var researchToAllocate = actions.filterIsInstance<Action.SetProduction.ResearchProduction>()
        .lastOrNull()?.setting ?: planet.researchSetting

    return planet.districts.sortedBy { it.districtId }.associate { district ->
        val mode = modes[district.districtId] ?: district.productionMode
        val production = when {
            district is District.Capitol -> mapOf(
                Resource.INFRASTRUCTURE to minOf(
                    planet.planetMetal, district.generateResources().produced[Resource.INFRASTRUCTURE] ?: 0,
                ),
                Resource.PROGRESS to (actions.filterIsInstance<Action.SetProduction.ProgressProduction>()
                    .lastOrNull()?.setting ?: planet.progressSetting),
            )
            district is District.ExpeditionPlatform -> mapOf(
                Resource.ARMY to (actions.filterIsInstance<Action.SetProduction.ArmyProduction>()
                    .lastOrNull()?.setting ?: planet.armyConstructionSetting),
                Resource.EXPEDITIONS to (actions.filterIsInstance<Action.SetProduction.ExpeditionProduction>()
                    .lastOrNull()?.setting ?: planet.expeditionsSetting),
            )
            mode == UrbanCenterMode.RESEARCH && district is District.UrbanCenter -> {
                val capacity = district.copy(mode = UrbanCenterMode.RESEARCH, isWorking = true)
                    .generateResources().produced[Resource.RESEARCH] ?: 0
                val amount = minOf(researchToAllocate, capacity)
                researchToAllocate -= amount
                mapOf(Resource.RESEARCH to amount)
            }
            mode != null -> {
                val resource = modeResource(mode)
                mapOf(resource to planetModel.modeProduction(planet, district, mode, resource, state).produced)
            }
            else -> emptyMap()
        }
        district.districtId to production
    }
}
