package com.marks2games.gravitygame.building_game.data.model

import com.marks2games.gravitygame.core.domain.error.NewTurnError

data class PlanetUiState(
    val planetId: Int? = null,
    val empire: Empire? = null,
    val testEmpire: Empire? = null,
    val productionInputs: Map<Resource, Planet> = emptyMap(),
    val errors: List<NewTurnError> = emptyList(),
    val transports: List<Transport> = emptyList(),
    val actions: List<Action> = emptyList(),
    val isErrorsShown: Boolean = false,
    val isActionsShown: Boolean = false,
    val isDistrictDialogShown: Boolean = false,
    val isTransportDialogShown: Boolean = false,
    val isTransportMenuShown: Boolean = false,
    val districtForDialog: District? = null,
    val districtToBuild: DistrictEnum = DistrictEnum.PROSPECTORS,
    val showResourceInfoDialog: Boolean = false,
    val resourceType: Resource = Resource.BIOMASS,
    val showDistrictInfoDialog: Boolean = false,
    val districtTypeForInfoDialog: District? = null
)