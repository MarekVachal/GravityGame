package com.marks2games.gravitygame.building_game.ui.screen

import androidx.compose.foundation.Image
import com.marks2games.gravitygame.ui.theme.DialogCloseButton
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Clear
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.Transport
import com.marks2games.gravitygame.building_game.data.model.TransportUiState
import com.marks2games.gravitygame.building_game.ui.utils.PlanetCard
import com.marks2games.gravitygame.building_game.ui.utils.PlanetList
import com.marks2games.gravitygame.building_game.ui.utils.TradingResourceRow
import com.marks2games.gravitygame.building_game.ui.viewmodel.TransportViewModel

@Composable
fun TransportDialog(
    modifier: Modifier,
    transportModel: TransportViewModel,
    planet: Planet?,
    toShow: Boolean,
    empire: Empire?,
    closeDialog: () -> Unit,
    addTransportAction: (Transport) -> Unit,
    onPlanetNotFound: () -> Unit
) {

    val transportUiState by transportModel.transportUiState.collectAsState()
    val transportEmpire by transportModel.modifiedEmpire.collectAsState()

    LaunchedEffect(toShow) {
        if(empire == null){
            closeDialog()
        } else if (toShow) {
            transportModel.launchTransportDialog(empire, planet)
        }
    }

    if (toShow && planet != null) {
        Dialog(
            onDismissRequest = closeDialog,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Card(
                modifier = modifier
                    .fillMaxWidth(0.85f)
            ) {
                Column(
                    modifier = modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box{}
                        Text(text = stringResource(R.string.transport), style = MaterialTheme.typography.titleLarge)
                        DialogCloseButton(onClick = closeDialog)

                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.isLongTermTransport))
                        Checkbox(
                            checked = transportUiState.transport.isLongTime,
                            onCheckedChange = { transportModel.updateIsLongTermChosen(it) }
                        )
                    }
                    Row{
                        Text(
                            text = stringResource(R.string.cost, transportUiState.transport.cost.toInt())
                        )
                        Spacer(modifier = modifier.width(12.dp))
                        Image(
                            painter = painterResource(R.drawable.organic_sediments_icon_detail),
                            contentDescription = "Cost",
                            modifier = modifier.size(24.dp)
                        )
                    }
                    Row(
                        modifier = modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            transportModel.getPlanet(
                                planetId = planet.id,
                                empire = transportEmpire
                            )?.let { testPlanet ->
                                PlanetCard(
                                    modifier = modifier,
                                    planet = testPlanet,
                                    testPlanet = testPlanet,
                                    isForTransport = true,
                                    onPlanetClick = { }
                                )
                            }
                            if (transportUiState.isTransportReady){
                                listOf(
                                    Resource.ORGANIC_SEDIMENTS,
                                    Resource.METAL,
                                    Resource.ROCKET_MATERIALS
                                ).forEach { resource ->
                                    TransportResourceRow(
                                        transportUiState = transportUiState,
                                        transportModel = transportModel,
                                        resource = resource,
                                        planet = planet,
                                        isPlanet1 = true,
                                    )
                                }
                            }
                        }
                        if (!transportUiState.isTransportReady) {
                            Box(
                                modifier = modifier
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                            ) {
                                transportEmpire?.let{ testEmpire ->
                                    empire?.let{ empire ->
                                        PlanetList(
                                            modifier = modifier,
                                            isForTransport = true,
                                            empire = empire,
                                            testEmpire = testEmpire,
                                            excludedPlanet = planet,
                                            onPlanetClick = {
                                                transportModel.updateChosen2Planet(
                                                    planet = it,
                                                    onPlanetNotFound = { onPlanetNotFound() }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box {
                                    transportUiState.transport.planet2Id?.let{ planetId ->
                                            transportModel.getPlanet(
                                                planetId = planetId,
                                                empire = transportEmpire
                                            )?.let { testPlanet2 ->
                                                PlanetCard(
                                                    modifier = modifier.align(Alignment.CenterStart),
                                                    planet = testPlanet2,
                                                    testPlanet = testPlanet2,
                                                    isForTransport = true,
                                                    onPlanetClick = { }
                                                )
                                            }
                                        }

                                    IconButton(
                                        modifier = modifier.align(Alignment.TopEnd),
                                        onClick = {
                                            transportModel.updateChosen2Planet(
                                                planet = null,
                                                onPlanetNotFound = {}
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            contentDescription = "Close button"
                                        )
                                    }
                                }
                                transportUiState.transport.planet2Id?.let{ planet2Id ->
                                    transportModel.getPlanet(
                                        planetId = planet2Id,
                                        empire = empire
                                    )?.let{ planet2 ->
                                        if (transportModel.canPlanet2Export(planet2)) {
                                            listOf(
                                                Resource.ORGANIC_SEDIMENTS,
                                                Resource.METAL,
                                                Resource.ROCKET_MATERIALS
                                            ).forEach { resource ->
                                                TransportResourceRow(
                                                    transportUiState = transportUiState,
                                                    transportModel = transportModel,
                                                    resource = resource,
                                                    planet = planet2,
                                                    isPlanet1 = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                addTransportAction(transportModel.transportUiState.value.transport)
                                closeDialog()
                            },
                            enabled = transportUiState.isTransportReady
                        ) {
                            Text(stringResource(R.string.ok))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransportResourceRow(
    transportUiState: TransportUiState,
    transportModel: TransportViewModel,
    resource: Resource,
    planet: Planet,
    isPlanet1: Boolean,
) {
    val transport = transportUiState.transport
    val amounts = if (isPlanet1) transport.exportFromPlanet1 else transport.exportFromPlanet2
    TradingResourceRow(
        resource = resource,
        amount = amounts[resource] ?: 0,
        addEnabled = transportModel.isAddButtonEnabled(planet, resource, isPlanet1),
        removeEnabled = transportModel.isRemoveButtonEnabled(planet, resource, isPlanet1),
        onAmountChange = { transportModel.setResourceAmount(planet, resource, isPlanet1, it) },
        onAdd = { transportModel.addResource(resource, isPlanet1) },
        onRemove = { transportModel.removeResource(resource, isPlanet1) },
        resourceIconId = transportModel.getResourceIcon(resource),
        reversed = !isPlanet1,
        endContent = {
            Icon(
                imageVector = if (isPlanet1) Icons.AutoMirrored.Filled.ArrowForward else Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Arrow",
                tint = Color.White
            )
        },
    )
}