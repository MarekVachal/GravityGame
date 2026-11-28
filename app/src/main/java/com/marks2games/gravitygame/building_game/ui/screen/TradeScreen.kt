package com.marks2games.gravitygame.building_game.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.Trade
import com.marks2games.gravitygame.building_game.data.model.TradeDirection
import com.marks2games.gravitygame.building_game.data.model.TradeOrder
import com.marks2games.gravitygame.building_game.ui.viewmodel.TradeViewModel
import com.marks2games.gravitygame.core.domain.error.stringRes
import com.marks2games.gravitygame.ui.theme.consoleGrid

@Composable
fun TradeScreen(
    empire: Empire,
    tradeModel: TradeViewModel,
    onAddOrder: (Int, TradeOrder) -> Unit,
    onRemoveOrder: (Action) -> Unit,
    onBack: () -> Unit,
    initialPlanetId: Int? = null
) {
    var selectedId by rememberSaveable { mutableStateOf(initialPlanetId) }
    var direction by rememberSaveable { mutableStateOf(TradeDirection.BUY) }
    var resource by rememberSaveable { mutableStateOf(Resource.METAL) }
    var quantity by rememberSaveable { mutableStateOf("1") }
    var tradePower by rememberSaveable { mutableStateOf("0") }
    val preview = remember(empire) { tradeModel.preview(empire) }
    val projected = preview.empire
    val planet = projected.planets.find { it.id == selectedId } ?: projected.planets.firstOrNull()
    val order = TradeOrder(
        direction, resource, quantity.toIntOrNull() ?: 0,
        if (resource == Resource.RESEARCH || tradePower.isEmpty()) 0 else tradePower.toIntOrNull() ?: -1
    )
    val quote = remember(projected, planet?.id, order) { tradeModel.quote(projected, planet?.id, order) }
    val directionLabel: @Composable (TradeDirection) -> String = {
        stringResource(if (it == TradeDirection.BUY) R.string.tradeBuy else R.string.tradeSell)
    }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().consoleGrid().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.tradeCenterTitle), style = MaterialTheme.typography.headlineMedium)
                    Text(stringResource(R.string.tradeStock, projected.trade.stored, projected.tradeCapacity))
                    Trade.resources.forEach {
                        Text(stringResource(R.string.tradeStockLine,
                            stringResource(it.nameResIdNominative), projected.trade.quantity(it)))
                    }
                    Text(stringResource(R.string.tradeTurnHint))
                    if (planet != null) {
                        TradePicker(planet.name, projected.planets, { selectedId = it.id }) { it.name }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TradePicker(directionLabel(direction), TradeDirection.entries, { direction = it }, directionLabel)
                            TradePicker(stringResource(resource.nameResIdNominative), Trade.resources, {
                                resource = it
                                if (it == Resource.RESEARCH) tradePower = "0"
                            }) { stringResource(it.nameResIdNominative) }
                        }
                        val stock = when (resource) {
                            Resource.METAL -> planet.metal
                            Resource.ORGANIC_SEDIMENTS -> planet.organicSediment
                            Resource.ROCKET_MATERIALS -> planet.rocketMaterials
                            else -> projected.research
                        }
                        Text(stringResource(R.string.tradeAvailable, stock.toString(), planet.organicSediment.toString()))
                        Text(stringResource(R.string.tradeBalances, projected.credits.toString(), projected.tradePower))
                        OutlinedTextField(
                            value = quantity,
                            onValueChange = { if (it.all(Char::isDigit)) quantity = it },
                            label = { Text(stringResource(R.string.tradeQuantity)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true
                        )
                        if (resource != Resource.RESEARCH) {
                            OutlinedTextField(
                                value = tradePower,
                                onValueChange = { if (it.all(Char::isDigit)) tradePower = it },
                                label = { Text(stringResource(R.string.tradePowerAssigned)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        }
                        Text(stringResource(
                            if (direction == TradeDirection.BUY) R.string.tradeBuyQuote else R.string.tradeSellQuote,
                            quote.credits.toString(), quote.fuel
                        ))
                        quote.rejection?.let {
                            Text(stringResource(it.stringRes), color = MaterialTheme.colorScheme.error)
                        }
                        Button(
                            enabled = quote.rejection == null,
                            onClick = { onAddOrder(planet.id, order) }
                        ) { Text(stringResource(R.string.tradeAddOrder)) }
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
            ConsoleBackButton(onClick = onBack, modifier = Modifier.padding(start = 16.dp, bottom = 16.dp))
        }
    }
}

@Composable
private fun <T> TradePicker(
    selected: String,
    options: List<T>,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String
) {
    var expanded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        OutlinedButton(onClick = { expanded = true }) { Text(selected) }
        ConsoleDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { value ->
                DropdownMenuItem(text = { Text(label(value)) }, onClick = {
                    onSelect(value)
                    expanded = false
                })
            }
        }
    }
}
