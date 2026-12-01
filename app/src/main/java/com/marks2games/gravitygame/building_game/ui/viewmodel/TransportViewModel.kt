package com.marks2games.gravitygame.building_game.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.Transport
import com.marks2games.gravitygame.building_game.data.model.TransportUiState
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.NewTurnUseClass
import com.marks2games.gravitygame.building_game.domain.usecase.transport.CanPlanet2ExportUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.transport.GenerateTransportId
import com.marks2games.gravitygame.building_game.domain.usecase.transport.GetPlanetUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.transport.IsAddButtonEnabledUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.transport.IsRemoveButtonEnabledUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.transport.UpdateModifiedEmpireUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.transport.UpdateResourceInTransportUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.transport.UpdateTransportUiUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.GetResourceIconUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class TransportViewModel @Inject constructor(
    private val testNewTurnUseClass: NewTurnUseClass,
    private val updateResource: UpdateResourceInTransportUseCase,
    private val generateTransportId: GenerateTransportId,
    private val getResourceIcon: GetResourceIconUseCase,
    private val isRemoveButtonEnabled: IsRemoveButtonEnabledUseCase,
    private val isAddButtonEnabled: IsAddButtonEnabledUseCase,
    private val getPlanet: GetPlanetUseCase,
    private val canPlanet2Export: CanPlanet2ExportUseCase,
    private val updateModifiedEmpire: UpdateModifiedEmpireUseCase,
    private val updateTransportUi: UpdateTransportUiUseCase
) : ViewModel() {

    private val _transportUiState = MutableStateFlow(TransportUiState())
    val transportUiState: StateFlow<TransportUiState> = _transportUiState
    private val _modifiedEmpire = MutableStateFlow<Empire?>(null)
    val modifiedEmpire: StateFlow<Empire?> = _modifiedEmpire
    private lateinit var realEmpire: Empire

    private fun updateTransportUi(
        isCostChange: Boolean,
        resource: Resource,
        isAdding: Boolean,
        isForPlanet1: Boolean,
        units: Int,
    ) {
        _modifiedEmpire.update { updateTransportUi.invoke(
            resource = resource,
            transport = transportUiState.value.transport,
            modifiedEmpire = modifiedEmpire.value,
            isAdding = isAdding,
            isForPlanet1 = isForPlanet1,
            isCostChange = isCostChange,
            units = units,
        ) }
    }

    fun updateTransportDialogOnTransportClick(transport: Transport) {
        _transportUiState.update { state ->
            state.copy(
                transport = transport,
                isTransportReady = true
            )
        }
    }

    fun isAddButtonEnabled(planet: Planet?, resource: Resource, isForPlanet1: Boolean): Boolean {
        val exportedPlanet = if (isForPlanet1) {
            planet
        } else {
            realEmpire.planets.firstOrNull{ it.id == transportUiState.value.transport.planet1Id }
        }
        return isAddButtonEnabled.invoke(
            exportedPlanet = exportedPlanet,
            planet = planet,
            resource = resource,
            isPlanet1 = isForPlanet1,
            transport = transportUiState.value.transport
        )
    }

    fun isRemoveButtonEnabled(planet: Planet?, resource: Resource, isForPlanet1: Boolean): Boolean {
        val map = if (isForPlanet1) {
            transportUiState.value.transport.exportFromPlanet1
        } else {
            transportUiState.value.transport.exportFromPlanet2
        }
        return isRemoveButtonEnabled.invoke(planet, resource, map)
    }

    fun getPlanet(planetId: Int, empire: Empire?): Planet? {
        return getPlanet.invoke(planetId, empire)
    }

    fun launchTransportDialog(empire: Empire, planet: Planet?) {
        planet?.let{ planet ->
            val testEmpire = testNewTurnUseClass.invoke(empire, true).first
            val modifiedEmpire = updateModifiedEmpire.invoke(testEmpire, planet.id, null)

            _modifiedEmpire.update { modifiedEmpire }
            val newTransport = Transport(
                planet1Id = planet.id,
                transportId = generateTransportId.invoke(empire)
            )

            _transportUiState.update { state ->
                state.copy(
                    isTransportReady = false,
                    transport = newTransport
                )
            }

            realEmpire = empire
        }
    }

    fun getResourceIcon(resource: Resource): Int {
        return getResourceIcon.invoke(resource)
    }

    fun updateIsLongTermChosen(isLongTermChosen: Boolean) {
        val newTransport = transportUiState.value.transport.copy(
            isLongTime = isLongTermChosen
        )
        _transportUiState.update { state ->
            state.copy(
                transport = newTransport
            )
        }
    }

    fun canPlanet2Export(planet: Planet?): Boolean {
        return canPlanet2Export.invoke(planet)
    }

    fun updateChosen2Planet(planet: Planet?, onPlanetNotFound: () -> Unit) {
        return if(planet == null){
            val newTransport = transportUiState.value.transport.copy(
                planet2Id = null
            )
            _transportUiState.update { state ->
                state.copy(
                    transport = newTransport,
                    isTransportReady = false
                )
            }
        } else {
            val testPlanet = planet.let { getPlanet.invoke(it.id, modifiedEmpire.value) }
            _modifiedEmpire.update { state ->
                updateModifiedEmpire.invoke(state, null, testPlanet?.id)
            }

            if (testPlanet == null) {
                onPlanetNotFound()
            } else {
                val newTransport = transportUiState.value.transport.copy(
                    planet2Id = planet.id
                )
                _transportUiState.update { state ->
                    state.copy(
                        transport = newTransport,
                        isTransportReady = true
                    )
                }
            }
        }
    }

    fun addResource(resource: Resource, isPlanet1: Boolean) {
        val amount = transportUiState.value.transport.amount(resource, isPlanet1)
        if (amount < Int.MAX_VALUE) applyResourceAmount(resource, isPlanet1, amount + 1)
    }

    fun removeResource(resource: Resource, isPlanet1: Boolean) {
        val amount = transportUiState.value.transport.amount(resource, isPlanet1)
        applyResourceAmount(resource, isPlanet1, (amount - 1).coerceAtLeast(0))
    }

    fun setResourceAmount(planet: Planet, resource: Resource, isPlanet1: Boolean, requested: Int): Int {
        val transport = transportUiState.value.transport
        val current = transport.amount(resource, isPlanet1)
        val planetId = if (isPlanet1) transport.planet1Id else transport.planet2Id
        if (!transportUiState.value.isTransportReady || planet.id != planetId) return current

        var amount = requested.coerceAtLeast(0)
        if (amount > current) {
            val exportedPlanet = if (isPlanet1) {
                planet
            } else {
                realEmpire.planets.firstOrNull { it.id == transport.planet1Id }
            }
            val stock = when (resource) {
                Resource.ORGANIC_SEDIMENTS -> planet.organicSediment.let { kotlin.math.ceil(it).toInt() }
                Resource.METAL -> planet.metal
                Resource.ROCKET_MATERIALS -> planet.rocketMaterials
                else -> 0
            }
            // Find the largest amount that fits both the stock and the transport cost.
            var low = current
            var high = minOf(amount, stock).coerceAtLeast(current)
            while (low < high) {
                val candidate = low + ((high.toLong() - low + 1) / 2).toInt()
                if (isAddButtonEnabled(exportedPlanet, planet, resource, isPlanet1, transport, candidate)) {
                    low = candidate
                } else {
                    high = candidate - 1
                }
            }
            amount = low
        }
        applyResourceAmount(resource, isPlanet1, amount)
        return amount
    }

    private fun applyResourceAmount(resource: Resource, isPlanet1: Boolean, amount: Int) {
        val oldTransport = transportUiState.value.transport
        val delta = amount - oldTransport.amount(resource, isPlanet1)
        if (delta == 0) return
        val newTransport = updateResource(
            resource = resource,
            isPlanet1 = isPlanet1,
            isAdding = delta > 0,
            transport = oldTransport,
            requestedAmount = amount,
        )
        _transportUiState.update { it.copy(transport = newTransport) }
        val costDelta = (newTransport.cost - oldTransport.cost).toInt()
        if (costDelta != 0) {
            updateTransportUi(
                isCostChange = true,
                resource = Resource.ORGANIC_SEDIMENTS,
                isForPlanet1 = true,
                isAdding = costDelta > 0,
                units = kotlin.math.abs(costDelta),
            )
        }
        updateTransportUi(
            isCostChange = false,
            resource = resource,
            isForPlanet1 = isPlanet1,
            isAdding = delta > 0,
            units = kotlin.math.abs(delta),
        )
    }

    private fun Transport.amount(resource: Resource, isPlanet1: Boolean): Int =
        (if (isPlanet1) exportFromPlanet1[resource] else exportFromPlanet2[resource]) ?: 0
}