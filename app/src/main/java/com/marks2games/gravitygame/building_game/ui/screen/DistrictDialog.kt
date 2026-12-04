package com.marks2games.gravitygame.building_game.ui.screen

import androidx.compose.ui.graphics.Color
import com.marks2games.gravitygame.ui.theme.DialogCloseButton
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PendingActions
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import com.marks2games.gravitygame.ui.theme.ConsoleDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.BASE_SHIP_PRICE
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.DISTRICT_BUILD_COST
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.District.ExpeditionPlatform
import com.marks2games.gravitygame.building_game.data.model.DistrictEnum
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.InfrastructureSetting
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.PlanetUiState
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.RocketMaterialsSetting
import com.marks2games.gravitygame.building_game.data.model.TechnologyEnum
import com.marks2games.gravitygame.building_game.ui.utils.actionDescriptionText
import com.marks2games.gravitygame.building_game.ui.utils.DistrictIcon
import com.marks2games.gravitygame.building_game.ui.utils.DistrictInfoDialog
import com.marks2games.gravitygame.building_game.ui.utils.ResourceInfoDialog
import com.marks2games.gravitygame.building_game.ui.viewmodel.PlanetViewModel
import com.marks2games.gravitygame.building_game.ui.viewmodel.ProductionPreview
import java.text.NumberFormat
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.core.data.model.enum_class.nameNominative
import com.marks2games.gravitygame.core.ui.utils.NumberInputField
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog
import kotlin.reflect.KClass

@Composable
fun DistrictDialog(
    modifier: Modifier = Modifier,
    toShow: Boolean,
    planet: Planet?,
    district: District?,
    planetModel: PlanetViewModel,
    planetUiState: PlanetUiState,
    onDismissResource: () -> Unit = {planetModel.showResourceInfoDialog(false)},
    onDismissDistrictInfo: () -> Unit = {planetModel.showDistrictInfoDialog(false)}
) {
    val context = LocalContext.current

    ResourceInfoDialog(
        resource = planetUiState.resourceType,
        toShow = planetUiState.showResourceInfoDialog,
        onDismiss = onDismissResource
    )

    DistrictInfoDialog(
        district = planetUiState.districtTypeForInfoDialog,
        toShow = planetUiState.showDistrictInfoDialog,
        onDismiss = onDismissDistrictInfo
    )

    if (toShow && planet != null) {
        Dialog(
            onDismissRequest = { planetModel.updateDistrictDialogShown(false, null) },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = modifier
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 8.dp)
                    .fillMaxWidth(0.5f),
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = modifier
                        .padding(16.dp).verticalScroll(rememberScrollState())
                        .wrapContentWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.clickable {
                            planetModel.changeDistrictForDistrictDialog(district)
                            planetModel.showDistrictInfoDialog(true)
                        }
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box{
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ){
                                district?.let { DistrictIcon(it.type, Modifier.size(36.dp).padding(end = 4.dp)) }
                                Text(stringResource(district?.type?.nameIdNominative ?: R.string.unknown_district))
                            }

                        }
                        DialogCloseButton(onClick = { planetModel.updateDistrictDialogShown(false, null) })
                    }
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.outline
                    )
                    val actions = planetUiState.actions
                    when (district) {
                        is District.Industrial, is District.Prospectors, is District.UrbanCenter -> {
                            val actualDistrict = planet.districts.find { it.districtId == district.districtId }
                            if (actualDistrict != null) {
                                DistrictProductionOptions(actualDistrict, planet, actions, planetModel)
                            }
                        }

                        is District.Capitol -> ProductionSetRow(
                            original = planet.progressSetting,
                            pending = actions.filterIsInstance<Action.SetProduction.ProgressProduction>().lastOrNull(),
                            onValueChange = planetModel::addProgressProductionAction,
                            producedResource = Resource.PROGRESS,
                            planetModel = planetModel,
                            maxValue = planetModel.calculateMaxProgressProduction(planet),
                        )

                        is ExpeditionPlatform -> {
                            val shipAction = actions.filterIsInstance<Action.SetProduction.ShipTypeBuild>().lastOrNull()
                            val buildingShip = shipAction?.setting ?: planet.buildingShip
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProductionSetRow(
                                    original = planet.armyConstructionSetting,
                                    pending = actions.filterIsInstance<Action.SetProduction.ArmyProduction>().lastOrNull(),
                                    onValueChange = planetModel::addArmyProductionAction,
                                    producedResource = Resource.ARMY,
                                    planetModel = planetModel,
                                    maxValue = 10,
                                    constructionCost = buildingShip?.let { BASE_SHIP_PRICE },
                                )
                                DropdownSelector(
                                    enumClass = ShipType::class,
                                    onItemSelected = planetModel::addShipTypeBuildAction,
                                    disabledItems = planetModel.getLockedShips(),
                                    label = stringResource(buildingShip?.nameNominative
                                        ?: R.string.noShip),
                                )
                                PlannedDistrictAction(shipAction, planetModel)
                            }
                            HorizontalDivider(
                                modifier = modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.outline
                            )
                            ProductionSetRow(
                                original = planet.expeditionsSetting,
                                pending = actions.filterIsInstance<Action.SetProduction.ExpeditionProduction>().lastOrNull(),
                                onValueChange = planetModel::addExpeditionProductionAction,
                                producedResource = Resource.EXPEDITIONS,
                                planetModel = planetModel,
                                maxValue = 10,
                            )
                        }

                        is District.Empty -> {
                            val isExpeditionPlatformResearched = planetModel.isTechnologyResearched(TechnologyEnum.SPACE_TRAVELLING)

                            val excludedItems = if (planet.districts.any { it is ExpeditionPlatform }) {
                                setOf(
                                    DistrictEnum.EMPTY,
                                    DistrictEnum.CAPITOL,
                                    DistrictEnum.EXPEDITION_PLATFORM,
                                    DistrictEnum.IN_CONSTRUCTION
                                )
                            } else {
                                setOf(
                                    DistrictEnum.EMPTY,
                                    DistrictEnum.CAPITOL,
                                    DistrictEnum.IN_CONSTRUCTION
                                )
                            }

                            val disabledItems = if (!isExpeditionPlatformResearched) {
                                setOf(DistrictEnum.EXPEDITION_PLATFORM)
                            } else {
                                emptySet()
                            }
                            SpinnerProductionRow(
                                actionFunction = {
                                    planetModel.buildDistrictAction(
                                        context = context,
                                        planetUiState.districtToBuild,
                                        district.districtId
                                    )
                                    planetModel.updateDistrictDialogShown(
                                        isShown = false,
                                        district = district
                                    )
                                },
                                textOnButton = stringResource(R.string.buildDistrict),
                                enumClass = DistrictEnum::class,
                                onItemSelected = { selected ->
                                    planetModel.updateDistrictToBuild(
                                        selected
                                    )
                                },
                                excludedItems = excludedItems,
                                disabledItems = disabledItems,
                                label = stringResource(planetUiState.districtToBuild.nameIdNominative)
                            )
                        }
                        is District.InConstruction -> {
                            Row{
                                Text(
                                    stringResource(
                                        R.string.inConstruction,
                                        stringResource(R.string.infrastructure),
                                        district.infra,
                                        DISTRICT_BUILD_COST
                                    )
                                )
                            }
                            Row{
                                Text(
                                    stringResource(
                                        R.string.districtToBuildDescription,
                                        stringResource(planetUiState.districtToBuild.nameIdNominative)
                                    )
                                )
                            }
                        }
                        else -> println("Do nothing")
                    }
                    if(district !is District.Capitol && district !is District.Empty && district !is District.Unnocupated){
                        HorizontalDivider(
                            modifier = modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.outline
                        )
                        Button(
                            onClick = {
                                planetModel.destroyDistrictAction(
                                    context = context,
                                    districtId = district?.districtId ?: 0
                                )
                            }
                        ) { Text(stringResource(R.string.destroyDistrict)) }
                    }
                    if(planetModel.canSettleDistrict(district)){
                        Button(
                            onClick = {
                                planetModel.settleDistrictAction(context, district?.districtId)
                                planetModel.updateDistrictDialogShown(false, null)
                            }
                        ) { Text(stringResource(R.string.settleNewDistrict))}
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProductionSetRow(
    original: Int,
    pending: Action.SetProduction?,
    onValueChange: (Int) -> Unit,
    producedResource: Resource,
    planetModel: PlanetViewModel,
    maxValue: Int,
    constructionCost: Int? = null,
) {
    val value = pending?.setting as? Int ?: original
    var draft by remember(value, pending?.id) { mutableStateOf(value.toString()) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NumberInputField(
                value = draft,
                onValueChange = { input ->
                    draft = input
                    input.toIntOrNull()?.takeIf { it != value }?.let(onValueChange)
                },
                label = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.districtProduce))
                        Image(
                            painter = painterResource(producedResource.icon),
                            contentDescription = stringResource(producedResource.nameResIdNominative),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                maxValue = maxValue,
                modifier = Modifier.width(152.dp),
            )
            PlannedDistrictAction(pending, planetModel)
        }
        ProductionLabelRow(
            producedResource = producedResource,
            production = planetModel.plannedProduction(producedResource, value),
            planetModel = planetModel,
            constructionCost = constructionCost,
        )
    }
}

@Composable
internal fun PlannedDistrictAction(action: Action?, planetModel: PlanetViewModel) {
    if (action == null) return
    var showDetails by remember { mutableStateOf(false) }
    IconButton(onClick = { showDetails = true }) {
        Icon(Icons.Default.PendingActions, contentDescription = stringResource(R.string.districtPlannedAction))
    }
    IconButton(onClick = { planetModel.deleteAction(action) }) {
        Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.districtDeleteAction))
    }

    if (showDetails) {
        val value = when (action) {
            is Action.DistrictAction.ChangeDistrictMode -> stringResource(modeResource(action.newMode).nameResIdNominative)
            is Action.SetProduction.InfrastructureProduction -> stringResource(action.setting.nameId)
            is Action.SetProduction.RocketMaterialsProduction -> stringResource(action.setting.nameId)
            is Action.SetProduction.ShipTypeBuild -> stringResource(action.setting.nameNominative)
            else -> action.setting.toString()
        }
        ConsoleAlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text(stringResource(R.string.districtPlannedAction)) },
            text = {
                Column {
                    Text(actionDescriptionText(planetModel.getActionDescription(action)))
                    Text(stringResource(R.string.districtPlannedValue, value))
                }
            },
        )
    }
}

@Composable
internal fun ProductionLabelRow(
    producedResource: Resource,
    production: ProductionPreview,
    planetModel: PlanetViewModel,
    interactive: Boolean = true,
    constructionCost: Int? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        production.consumed.entries.forEachIndexed { index, (resource, quantity) ->
            if (index > 0) Text("+")
            DisplayResourceBox(planetModel, resource, quantity, interactive)
        }
        if (production.consumed.isNotEmpty()) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
            )
        }
        DisplayResourceBox(planetModel, producedResource, production.produced, interactive, constructionCost)
    }
}

@Composable
private fun DisplayResourceBox(
    planetModel: PlanetViewModel,
    resource: Resource,
    value: Number,
    interactive: Boolean,
    constructionCost: Int? = null,
) {
    val modifier = if (interactive) {
        Modifier.clickable {
            planetModel.changeResource(resource)
            planetModel.showResourceInfoDialog(true)
        }
    } else {
        Modifier
    }
    Box(modifier.padding(horizontal = if (interactive) 8.dp else 4.dp).wrapContentWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ){
            val amount = remember(value) {
                NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 }.format(value)
            }
            Text(constructionCost?.let { "$amount/$it" } ?: amount)
            Spacer(modifier = Modifier.width(if (interactive) 8.dp else 4.dp))
            Image(
                painter = painterResource(resource.icon),
                contentDescription = stringResource(resource.nameResIdNominative),
                modifier = Modifier.size(24.dp)
            )
        }
    }

}

@Composable
private fun <T : Enum<T>> SpinnerProductionRow(
    modifier: Modifier = Modifier,
    actionFunction: () -> Unit,
    textOnButton: String,
    enumClass: KClass<T>,
    onItemSelected: (T) -> Unit,
    excludedItems: Set<T> = emptySet(),
    disabledItems: Set<T> = emptySet(),
    label: String = ""
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = { actionFunction() }
        ) { Text(textOnButton) }

        Spacer(modifier = Modifier.width(8.dp))

        DropdownSelector(
            enumClass = enumClass,
            onItemSelected = onItemSelected,
            excludedItems = excludedItems,
            disabledItems = disabledItems,
            label = label
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T : Enum<T>> DropdownSelector(
    modifier: Modifier = Modifier,
    enumClass: KClass<T>,
    onItemSelected: (T) -> Unit,
    excludedItems: Set<T> = emptySet(),
    disabledItems: Set<T> = emptySet(),
    label: String = ""
) {
    val onItemSelectedState = rememberUpdatedState(onItemSelected)
    val items = remember(enumClass, excludedItems) {
        enumClass.java.enumConstants
            ?.filter { it !in excludedItems }
            .orEmpty()
    }
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        Text(
            text = label,
            modifier = modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, expanded)
                .clickable { expanded = true }
                .padding(16.dp)
        )

        ConsoleDropdownMenu(
            modifier = Modifier
                .width(IntrinsicSize.Min),
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { item ->
                val itemName = stringResource(
                    when(item) {
                        is DistrictEnum -> item.nameIdNominative
                        is InfrastructureSetting -> item.nameId
                        is RocketMaterialsSetting -> item.nameId
                        is ShipType -> item.nameNominative
                        else -> R.string.unknown
                    }
                )
                val isDisabled = item in disabledItems
                DropdownMenuItem(
                    text = { Text(itemName, color = if (isDisabled) Color.Gray else Color.Unspecified) },
                    onClick = {
                        if (!isDisabled) {
                            onItemSelectedState.value(item)
                            expanded = false
                        }
                    },
                    enabled = !isDisabled,
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
