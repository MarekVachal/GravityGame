package com.marks2games.gravitygame.building_game.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import com.marks2games.gravitygame.ui.theme.ConsoleDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.marks2games.gravitygame.ui.theme.ConsoleOutlinedButton as OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.BuilderGameConstants.DISTRICT_BUILD_COST
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.DistrictEnum
import com.marks2games.gravitygame.building_game.data.model.IndustrialMode
import com.marks2games.gravitygame.building_game.data.model.InfrastructureSetting
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.ProspectorsMode
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.RocketMaterialsSetting
import com.marks2games.gravitygame.building_game.data.model.UrbanCenterMode
import com.marks2games.gravitygame.building_game.data.model.productionMode
import com.marks2games.gravitygame.building_game.ui.utils.DistrictIcon
import com.marks2games.gravitygame.building_game.ui.viewmodel.PlanetViewModel

@Composable
internal fun PlanetDistrictList(
    planet: Planet,
    actions: List<Action>,
    planetModel: PlanetViewModel,
    modifier: Modifier = Modifier,
) {
    val groups = remember(planet.districts) {
        planet.districts.filter { it.type != DistrictEnum.UNNOCUPATED }.groupBy { it.type }
    }
    var selectedType by rememberSaveable(planet.id) { mutableStateOf<DistrictEnum?>(null) }

    Card(modifier) {
        Text(
            text = stringResource(R.string.planetDistrictList, groups.values.sumOf { it.size }, planet.districts.size),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            style = MaterialTheme.typography.titleSmall,
        )
        LazyColumn {
            items(DistrictEnum.entries.filter { it in groups }, key = { it.name }) { type ->
                val districts = groups.getValue(type)
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        if (districts.size == 1 && type != DistrictEnum.EMPTY &&
                            type != DistrictEnum.IN_CONSTRUCTION
                        ) {
                            planetModel.openDistrictDetails(districts.single())
                        } else {
                            selectedType = type
                        }
                    }.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DistrictIcon(type, Modifier.size(28.dp))
                    Text(stringResource(R.string.planetDistrictCount, stringResource(type.nameIdNominative), districts.size))
                }
            }
        }
    }

    val type = selectedType
    val districts = groups[type]
    if (type != null && !districts.isNullOrEmpty()) {
        DistrictInstancesDialog(
            type = type,
            districts = districts,
            planet = planet,
            actions = actions,
            planetModel = planetModel,
            onDismiss = { selectedType = null },
            onDistrictClick = { district ->
                selectedType = null
                planetModel.openDistrictDetails(district)
            },
        )
    }
}

@Composable
private fun DistrictInstancesDialog(
    type: DistrictEnum,
    districts: List<District>,
    planet: Planet,
    actions: List<Action>,
    planetModel: PlanetViewModel,
    onDismiss: () -> Unit,
    onDistrictClick: (District) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Card(
            modifier = Modifier.fillMaxWidth(0.76f).fillMaxHeight(0.88f),
            shape = MaterialTheme.shapes.large,
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(type.nameIdNominative), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.planetDistrictListClose)) }
                }
                if (type == DistrictEnum.URBAN_CENTER) {
                    Text(
                        text = stringResource(R.string.planetDistrictSharedProduction),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                LazyColumn(Modifier.weight(1f)) {
                    items(districts.sortedBy { it.districtId }, key = { it.districtId }) { district ->
                        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onDistrictClick(district) }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                DistrictIcon(district.type, Modifier.size(32.dp))
                                Text(
                                    stringResource(
                                        R.string.planetDistrictNumber,
                                        stringResource(district.type.nameIdNominative),
                                        district.districtId,
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            when (district) {
                                is District.Empty -> EmptyDistrictConnections(planet, district)
                                is District.InConstruction -> {
                                    Text(stringResource(district.buildingDistrict.nameIdNominative))
                                    Text(stringResource(
                                        R.string.inConstruction,
                                        stringResource(R.string.infrastructure),
                                        district.infra,
                                        DISTRICT_BUILD_COST,
                                    ))
                                }
                                is District.Industrial, is District.UrbanCenter, is District.Prospectors ->
                                    DistrictProductionOptions(district, planet, actions, planetModel)
                                else -> Unit
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDistrictConnections(planet: Planet, district: District.Empty) {
    val districtId = district.districtId.toString()
    val config = planet.planetMapConfig
    val neighbors = config.firstOrNull { it.id == districtId }?.connections.orEmpty().toSet() +
        config.filter { districtId in it.connections }.map { it.id }
    val connected = planet.districts.filter { it.districtId.toString() in neighbors }.sortedBy { it.districtId }
    Text(stringResource(R.string.planetDistrictNeighbors), style = MaterialTheme.typography.labelLarge)
    if (connected.isEmpty()) {
        Text(stringResource(R.string.planetDistrictNoNeighbors))
    } else {
        connected.forEach { neighbor ->
            Text(stringResource(
                R.string.planetDistrictNumber,
                stringResource(neighbor.type.nameIdNominative),
                neighbor.districtId,
            ))
        }
    }
}

@Composable
internal fun DistrictProductionOptions(
    district: District,
    planet: Planet,
    actions: List<Action>,
    planetModel: PlanetViewModel,
) {
    val originalMode = district.productionMode ?: return
    val modes = district.getModes()
    val plannedMode = actions.filterIsInstance<Action.DistrictAction.ChangeDistrictMode>()
        .lastOrNull { it.planetId == planet.id && it.districtId == district.districtId && it.newMode in modes }
    val mode = plannedMode?.newMode ?: originalMode
    val unlockedModes = planetModel.getUnlockedProductionModes(district)
    var expanded by remember { mutableStateOf(false) }
    val state by planetModel.planetUiState.collectAsState()

    if (plannedMode != null) {
        Text(stringResource(R.string.planetDistrictCurrentMode, stringResource(modeResource(originalMode).nameResIdNominative)))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            OutlinedButton(onClick = { expanded = true }) {
                Text(
                    stringResource(
                        if (plannedMode == null) R.string.planetDistrictCurrentMode else R.string.planetDistrictPlannedMode,
                        stringResource(modeResource(mode).nameResIdNominative),
                    ),
                )
            }
            ConsoleDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.width(480.dp),
            ) {
                modes.forEach { option ->
                    DropdownMenuItem(
                        modifier = Modifier.fillMaxWidth(),
                        text = {
                            val resource = modeResource(option)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(stringResource(resource.nameResIdNominative), modifier = Modifier.weight(1f))
                                ProductionLabelRow(
                                    producedResource = resource,
                                    production = planetModel.modeProduction(planet, district, option, resource, state),
                                    planetModel = planetModel,
                                    interactive = false,
                                )
                            }
                        },
                        enabled = option != mode && (option == originalMode || option in unlockedModes),
                        onClick = {
                            expanded = false
                            planetModel.changeDistrictModeAction(district.districtId, option)
                        },
                    )
                }
            }
        }
        PlannedDistrictAction(plannedMode, planetModel)
    }
    if (mode != UrbanCenterMode.RESEARCH) {
        ProductionLabelRow(
            producedResource = modeResource(mode),
            production = planetModel.modeProduction(planet, district, mode, modeResource(mode), state),
            planetModel = planetModel,
        )
    }

    if (district is District.Industrial) {
        val infrastructure = actions.filterIsInstance<Action.SetProduction.InfrastructureProduction>()
            .filter { it.planetId == planet.id }
        val pendingInfrastructure = infrastructure.lastOrNull { it.districtId == district.districtId }
            ?: infrastructure.lastOrNull { it.districtId == null && district.infrastructureSetting == null }
        if (mode == IndustrialMode.INFRASTRUCTURE || pendingInfrastructure?.districtId == district.districtId) {
            val setting = pendingInfrastructure?.setting ?: district.infrastructureSetting ?: planet.infrastructureSetting
            Row(verticalAlignment = Alignment.CenterVertically) {
                DropdownSelector(
                    enumClass = InfrastructureSetting::class,
                    onItemSelected = { planetModel.addInfrastructureProductionAction(it, district.districtId) },
                    label = stringResource(Resource.INFRASTRUCTURE.nameResIdNominative) + ": " +
                        stringResource(setting.nameId),
                )
                PlannedDistrictAction(pendingInfrastructure, planetModel)
            }
        }

        val rocketMaterials = actions.filterIsInstance<Action.SetProduction.RocketMaterialsProduction>()
            .filter { it.planetId == planet.id }
        val pendingRocketMaterials = rocketMaterials.lastOrNull { it.districtId == district.districtId }
            ?: rocketMaterials.lastOrNull { it.districtId == null && district.rocketMaterialsSetting == null }
        if (mode == IndustrialMode.ROCKET_MATERIALS || pendingRocketMaterials?.districtId == district.districtId) {
            val setting = pendingRocketMaterials?.setting ?: district.rocketMaterialsSetting ?: planet.rocketMaterialsSetting
            Row(verticalAlignment = Alignment.CenterVertically) {
                DropdownSelector(
                    enumClass = RocketMaterialsSetting::class,
                    onItemSelected = { planetModel.addRocketMaterialsProductionAction(it, district.districtId) },
                    label = stringResource(Resource.ROCKET_MATERIALS.nameResIdNominative) + ": " +
                        stringResource(setting.nameId),
                )
                PlannedDistrictAction(pendingRocketMaterials, planetModel)
            }
        }
    }

    if (district is District.UrbanCenter) {
        val research = actions.filterIsInstance<Action.SetProduction.ResearchProduction>()
            .lastOrNull { it.planetId == planet.id }
        if (mode == UrbanCenterMode.RESEARCH || research != null) {
            ProductionSetRow(
                original = planet.researchSetting,
                pending = research,
                onValueChange = planetModel::addResearchProductionAction,
                producedResource = Resource.RESEARCH,
                planetModel = planetModel,
                maxValue = planetModel.calculateMaxResearchProduction(planet),
            )
        }
    }
}

internal fun modeResource(mode: Enum<*>): Resource = when (mode) {
    IndustrialMode.INFRASTRUCTURE -> Resource.INFRASTRUCTURE
    IndustrialMode.ROCKET_MATERIALS -> Resource.ROCKET_MATERIALS
    IndustrialMode.METAL, ProspectorsMode.METAL -> Resource.METAL
    ProspectorsMode.ORGANIC_SEDIMENTS -> Resource.ORGANIC_SEDIMENTS
    UrbanCenterMode.INFLUENCE -> Resource.INFLUENCE
    UrbanCenterMode.RESEARCH -> Resource.RESEARCH
    else -> error("Unsupported district mode: $mode")
}
