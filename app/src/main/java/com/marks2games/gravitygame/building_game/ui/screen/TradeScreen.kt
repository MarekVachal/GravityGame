package com.marks2games.gravitygame.building_game.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import com.marks2games.gravitygame.ui.theme.ConsoleDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import com.marks2games.gravitygame.ui.theme.ConsoleOutlinedButton as OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.theme.DialogCloseButton
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.Trade
import com.marks2games.gravitygame.building_game.data.model.TradeDirection
import com.marks2games.gravitygame.building_game.data.model.TradeOrder
import com.marks2games.gravitygame.building_game.ui.viewmodel.TradeViewModel
import com.marks2games.gravitygame.core.domain.error.stringRes

@Composable
fun TradeDialog(
    empire: Empire,
    tradeModel: TradeViewModel,
    onAddOrder: (Int, TradeOrder) -> Unit,
    onRemoveOrder: (Action) -> Unit,
    onDismiss: () -> Unit,
) {
    val uiState by tradeModel.tradeUiState.collectAsState()
    val direction = uiState.direction
    val resource = uiState.resource
    val preview = remember(empire) { tradeModel.preview(empire) }
    val projected = preview.empire
    val planet = projected.planets.find { it.id == uiState.selectedPlanetId } ?: projected.planets.firstOrNull()
    val order = uiState.order
    val quote = remember(projected, planet?.id, order) { tradeModel.quote(projected, planet?.id, order) }
    val directionLabel: @Composable (TradeDirection) -> String = {
        stringResource(if (it == TradeDirection.BUY) R.string.tradeBuy else R.string.tradeSell)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(0.85f),
            shape = MaterialTheme.shapes.large,
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.tradeCenterTitle),
                    modifier = Modifier.padding(horizontal = 48.dp),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Box(Modifier.align(Alignment.CenterEnd)) {
                    DialogCloseButton(onClick = onDismiss)
                }
            }
            Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ResourceOverview(tradeModel.getResourceIcon(Resource.METAL), projected.trade.stock[Resource.METAL])
                    ResourceOverview(tradeModel.getResourceIcon(Resource.ORGANIC_SEDIMENTS), projected.trade.stock[Resource.ORGANIC_SEDIMENTS])
                    ResourceOverview(tradeModel.getResourceIcon(Resource.ROCKET_MATERIALS), projected.trade.stock[Resource.ROCKET_MATERIALS])
                    ResourceOverview(tradeModel.getResourceIcon(Resource.RESEARCH), projected.trade.stock[Resource.RESEARCH])
                    Text(stringResource(R.string.tradeStock, projected.trade.stored, projected.tradeCapacity))
                    VerticalDivider(modifier = Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outline)
                    ResourceOverview(resource = tradeModel.getResourceIcon(Resource.CREDITS), projected.credits.toInt())
                    ResourceOverview(tradeModel.getResourceIcon(Resource.TRADE_POWER),projected.tradePower)
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {

                if (planet != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly){
                        TradePicker(
                            selected = planet.name,
                            options = projected.planets,
                            onSelect = { tradeModel.selectPlanet(it.id) },
                            modifier = Modifier.wrapContentWidth(),
                        ) { option ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = option.name,
                                    modifier = Modifier.widthIn(max = 160.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                PlanetTradeStock(option, empire.research, tradeModel)
                            }
                        }
                        PlanetTradeStock(planet, empire.research, tradeModel)
                        ResourceOverview(
                            resource = tradeModel.getResourceIcon(Resource.CREDITS),
                            quantity = quote.credits,
                            isChange = true,
                            direction = direction,
                        )
                        ResourceOverview(
                            resource = tradeModel.getResourceIcon(Resource.ORGANIC_SEDIMENTS),
                            quantity = quote.fuel,
                            isChange = true,
                        )
                    }
                    Row(modifier = Modifier.height(IntrinsicSize.Min).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                        TradeRadioOptions(direction, TradeDirection.entries, tradeModel::selectDirection) {
                            Text(directionLabel(it))
                        }
                        VerticalDivider(modifier = Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outline)
                        TradeRadioOptions(resource, Trade.resources, tradeModel::selectResource) {
                            Image(
                                painter = painterResource(tradeModel.getResourceIcon(it)),
                                contentDescription = stringResource(it.nameResIdNominative),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)){
                        OutlinedTextField(
                            value = uiState.quantity,
                            onValueChange = tradeModel::updateQuantity,
                            label = { Text(stringResource(R.string.tradeQuantity)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        if (resource != Resource.RESEARCH) {
                            OutlinedTextField(
                                value = uiState.tradePower,
                                onValueChange = tradeModel::updateTradePower,
                                label = { Text(stringResource(R.string.tradePowerAssigned)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                    }

                    quote.rejection?.let {
                        Text(stringResource(it.stringRes), color = MaterialTheme.colorScheme.error)
                    }
                    Row(modifier = Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.End){
                        Button(
                            enabled = quote.rejection == null,
                            onClick = { onAddOrder(planet.id, order) }
                        ) { Text(stringResource(R.string.tradeAddOrder)) }
                    }

                }
                val actions = empire.actions.filterIsInstance<Action.TradeAction>()
                if (actions.isNotEmpty()) {
                    Text(stringResource(R.string.tradeOrders), style = MaterialTheme.typography.titleLarge)
                }
                actions.forEach { action ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(stringResource(
                                R.string.tradeOrderLine,
                                directionLabel(action.setting.direction),
                                action.setting.quantity,
                                stringResource(action.setting.resource.nameResIdNominative),
                                empire.planets.find { it.id == action.planetId }?.name
                                    ?: stringResource(R.string.unknown_planet),
                                action.setting.tradePower
                            ))
                            preview.rejected.firstOrNull { it.first.id == action.id }?.let {
                                Text(stringResource(it.second.stringRes), color = MaterialTheme.colorScheme.error)
                            }
                            TextButton(onClick = { onRemoveOrder(action) }) {
                                Text(stringResource(R.string.tradeRemoveOrder))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> TradeRadioOptions(
    selected: T,
    options: List<T>,
    onSelect: (T) -> Unit,
    optionContent: @Composable (T) -> Unit,
) {
    FlowRow(
        modifier = Modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        options.forEach { option ->
            Row(
                modifier = Modifier
                    .selectable(
                        selected = option == selected,
                        onClick = { onSelect(option) },
                        role = Role.RadioButton,
                    )
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = option == selected, onClick = null)
                optionContent(option)
            }
        }
    }
}

@Composable
private fun <T> TradePicker(
    selected: String,
    options: List<T>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    itemContent: @Composable (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(selected) }
        ConsoleDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = modifier,
        ) {
            options.forEach { value ->
                DropdownMenuItem(
                    text = { itemContent(value) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanetTradeStock(
    planet: Planet?,
    research: Int,
    tradeModel: TradeViewModel,
) {
    FlowRow {
        ResourceOverview(tradeModel.getResourceIcon(Resource.METAL), planet?.metal ?: 0)
        ResourceOverview(tradeModel.getResourceIcon(Resource.ORGANIC_SEDIMENTS),
            planet?.organicSediment?.toInt() ?: 0
        )
        ResourceOverview(tradeModel.getResourceIcon(Resource.ROCKET_MATERIALS),
            planet?.rocketMaterials ?: 0
        )
        ResourceOverview(tradeModel.getResourceIcon(Resource.RESEARCH), research)
    }
}

@Composable
private fun ResourceOverview(
    resource: Int,
    quantity: Number?,
    isChange: Boolean = false,
    direction: TradeDirection? = null,
) {
    val sign = when {
        !isChange -> ""
        resource == R.drawable.organic_sediments_icon_detail -> "-"
        resource == R.drawable.money_icon_detail && direction == TradeDirection.SELL -> "+"
        resource == R.drawable.money_icon_detail && direction == TradeDirection.BUY -> "-"
        else -> ""
    }
    Row (verticalAlignment = Alignment.CenterVertically){
        Image(
            painter = painterResource(resource),
            contentDescription = "Resource icon",
            modifier = Modifier
                .padding(start = 12.dp)
                .size(24.dp)
        )
        Text(text = "$sign${quantity ?: 0}")
    }
}