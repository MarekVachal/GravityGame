package com.marks2games.gravitygame.building_game.ui.viewmodel

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.District
import com.marks2games.gravitygame.building_game.data.model.productionMode
import com.marks2games.gravitygame.building_game.data.model.DistrictEnum
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.IndustrialMode
import com.marks2games.gravitygame.building_game.data.model.InfrastructureSetting
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.PlanetUiState
import com.marks2games.gravitygame.building_game.data.model.ProspectorsMode
import com.marks2games.gravitygame.building_game.data.model.Resource
import com.marks2games.gravitygame.building_game.data.model.RocketMaterialsSetting
import com.marks2games.gravitygame.building_game.data.model.TechnologyEnum
import com.marks2games.gravitygame.building_game.data.model.Transport
import com.marks2games.gravitygame.building_game.data.model.UrbanCenterMode
import com.marks2games.gravitygame.building_game.data.util.ActionDescriptionData
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.NewTurnUseClass
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.ProduceInfrastructureUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.ProduceRocketMaterialsUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CalculatePlanetCost
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.UpdateDistrictsForSettleUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.GetTechnologyPriceUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.GetUnlockedProductionModesUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.technology.IsTechnologyResearchedUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.transport.CreateTransportListUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddArmyProductionActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddBuildingShipTypeActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddExpeditionProductionActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddInfrastructureProductionActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddProgressProductionActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddResearchProductionActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddRocketMaterialsProductionActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.AddTransportActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.BuildDistrictActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.ChangeDistrictModeActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.DestroyDistrictActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.useractions.SettleDistrictActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.DeleteActionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.DeleteTransportUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.GetActionDescriptionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.GetConsumedResourceUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.GetDistrictBorderColorUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.GetLockedShipsToBuildUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.GetResourceValueUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.MaxProgressProductionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.MaxResearchProductionUseCase
import com.marks2games.gravitygame.building_game.domain.usecase.utils.UpdateActionsUseCase
import com.marks2games.gravitygame.core.data.di.DistrictMap
import com.marks2games.gravitygame.core.data.model.DistrictNode
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.core.domain.model.MapConfig
import com.marks2games.gravitygame.core.domain.usecases.genericMap.CreateDistrictNodesUseCase
import com.marks2games.gravitygame.core.domain.usecases.genericMap.GetNodePositionUseCase
import com.marks2games.gravitygame.core.domain.usecases.genericMap.GetToroidalPositionsUseCase
import com.marks2games.gravitygame.core.domain.usecases.genericMap.UpdateButtonSizeUseCase
import com.marks2games.gravitygame.core.domain.usecases.genericMap.UpdateMapSizeUseCase
import com.marks2games.gravitygame.core.domain.usecases.genericMap.UpdateMinScaleUseCase
import com.marks2games.gravitygame.core.domain.usecases.genericMap.UpdateOffsetUseCase
import com.marks2games.gravitygame.ui.viewModel.MapViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.min
import javax.inject.Inject

@HiltViewModel
class PlanetViewModel @Inject constructor(
    private val newTurnUseCase: NewTurnUseClass,
    private val produceInfrastructure: ProduceInfrastructureUseCase,
    private val produceRocketMaterials: ProduceRocketMaterialsUseCase,
    private val calculatePlanetCost: CalculatePlanetCost,
    override val updateOffset: UpdateOffsetUseCase,
    override val updateButtonSize: UpdateButtonSizeUseCase,
    override val updateMinScale: UpdateMinScaleUseCase,
    override val updateMapSize: UpdateMapSizeUseCase,
    private val createDistrictNodes: CreateDistrictNodesUseCase,
    private val getDistrictBorder: GetDistrictBorderColorUseCase,
    private val getTechnologyPrice: GetTechnologyPriceUseCase,
    private val getActionDescription: GetActionDescriptionUseCase,
    private val getAllTransports: CreateTransportListUseCase,
    private val addArmyProductionActionUseCase: AddArmyProductionActionUseCase,
    private val addExpeditionProductionActionUseCase: AddExpeditionProductionActionUseCase,
    private val addInfrastructureProductionActionUseCase: AddInfrastructureProductionActionUseCase,
    private val addProgressProductionActionUseCase: AddProgressProductionActionUseCase,
    private val addResearchProductionActionUseCase: AddResearchProductionActionUseCase,
    private val addRocketMaterialsProductionActionUseCase: AddRocketMaterialsProductionActionUseCase,
    private val addTransportActionUseCase: AddTransportActionUseCase,
    private val buildDistrictActionUseCase: BuildDistrictActionUseCase,
    private val changeDistrictModeActionUseCase: ChangeDistrictModeActionUseCase,
    private val destroyDistrictActionUseCase: DestroyDistrictActionUseCase,
    private val settleDistrictAction: SettleDistrictActionUseCase,
    private val addShipTypeBuildAction: AddBuildingShipTypeActionUseCase,
    private val deleteActionUseCase: DeleteActionUseCase,
    private val deleteTransportUseCase: DeleteTransportUseCase,
    private val updateEmpireList: UpdateActionsUseCase,
    private val getResourceValue: GetResourceValueUseCase,
    private val getConsumedResource: GetConsumedResourceUseCase,
    private val isTechnologyResearched: IsTechnologyResearchedUseCase,
    private val getUnlockedProductionModes: GetUnlockedProductionModesUseCase,
    private val getLockedShipsUseCase: GetLockedShipsToBuildUseCase,
    private val maxResearchProduction: MaxResearchProductionUseCase,
    private val maxProgressProduction: MaxProgressProductionUseCase,
    private val createTransports: CreateTransportListUseCase,
    private val updateDistrictsForSettle: UpdateDistrictsForSettleUseCase,
    @param:DistrictMap override val mapConfig: MapConfig,
    getToroidalPositions: GetToroidalPositionsUseCase<DistrictNode>,
    getNodePosition: GetNodePositionUseCase<DistrictNode>
) : MapViewModel<DistrictNode>(
    updateOffset = updateOffset,
    updateButtonSize = updateButtonSize,
    updateMinScale = updateMinScale,
    updateMapSize = updateMapSize,
    mapConfig = mapConfig,
    getToroidalPositions = getToroidalPositions,
    getNodePosition = getNodePosition
) {

    private val _planetUiState = MutableStateFlow(PlanetUiState())
    val planetUiState = _planetUiState.asStateFlow()

    fun launchPlanetScreen(planetId: Int?, empire: Empire, testEmpire: Empire){
        val productionInputs = mutableMapOf<Resource, Planet>()
        val result = newTurnUseCase(empire, true) { resource, planet ->
            if (planet.id == planetId) productionInputs[resource] = planet
        }
        _planetUiState.update { state ->
            state.copy(
                planetId = planetId,
                empire = empire,
                testEmpire = testEmpire,
                errors = result.second,
                productionInputs = productionInputs,
                transports = createTransports.invoke(empire, planetId),
                actions = empire.actions.filter{it.planetId == planetId}
            )
        }
        val planet = empire.planets.find { it.id == planetId }
        updateDistrictNodes(planet)
    }
    fun renamePlanet(planetId: Int, name: String) {
        _planetUiState.update {
            it.copy(
                empire = it.empire?.withPlanetName(planetId, name),
                testEmpire = it.testEmpire?.withPlanetName(planetId, name),
            )
        }
    }

    fun updateDistrictNodes(planet: Planet?){
        val districts = planet?.let{
            updateDistrictsForSettle.invoke(planet.districts, planet)
        }?: emptyList()

        Log.d("PlanetViewModel", "updateDistrictNodes: $planet")
        planet?.let{
            val nodes = createDistrictNodes.invoke(planet.type, districts)
            val updatedNodes = nodes.map { node ->
                val newColor = getDistrictBorder(node.district)
                node.copy(buttonColor = newColor)
            }
            updateNodes(updatedNodes)
            Log.d("PlanetViewModel", "UpdatedDistrictNodes success.")
        }
    }

    fun canSettleDistrict(district: District?): Boolean{
        return district?.let{
            getDistrictBorder(it) == Color.Green
        } ?: false
    }

    fun updateNodesColor(planet: Planet?){
        val districts = planet?.let {
            updateDistrictsForSettle.invoke(it.districts, it)
        }?: emptyList()
        val updatedDistricts = mapUiState.value.nodes.map{ node ->
            node.copy(district = districts.first{ it.districtId == node.district.districtId })
        }
        val updatedNodes = planet?.let{ _ ->
            updatedDistricts.map { node ->
                val newColor = getDistrictBorder(node.district)
                node.copy(buttonColor = newColor)
            }
        }
        updatedNodes?.let{updateNodes(it)}
    }

    private fun getDistrictBorder(district: District): Color{
        val testPlanet = planetUiState.value.testEmpire?.planets?.find { it.id == planetUiState.value.planetId }
        val planet = planetUiState.value.empire?.planets?.find { it.id == planetUiState.value.planetId }
        val progress =
            min(testPlanet?.progress ?: 0, planet?.progress ?: 0) >= (testPlanet?.planetGrowthBorder
                ?: 0)
        return getDistrictBorder.invoke(district, progress)
    }

    fun isTechnologyResearched(technologyEnum: TechnologyEnum): Boolean {
        return isTechnologyResearched.invoke(technologyEnum, planetUiState.value.empire?.technologies)
    }

    fun getLockedShips(): Set<ShipType> {
        return getLockedShipsUseCase.invoke(planetUiState.value.empire?.technologies)
    }

    fun isErrorListEmpty(): Boolean {
        return planetUiState.value.errors.isEmpty()
    }

    fun onErrorMenuClick(){
        if(planetUiState.value.isErrorsShown){
            updateErrorsShown(false)
        } else {
            updateErrorsShown(true)
            updateActionsShown(false)
            updateTransportMenuShown(false)
        }
    }

    fun onActionMenuClick(){
        if(planetUiState.value.isActionsShown){
            updateActionsShown(false)
        } else {
            updateActionsShown(true)
            updateErrorsShown(false)
            updateTransportMenuShown(false)
        }
    }

    fun onTransportMenuClick(){
        if(planetUiState.value.isTransportMenuShown){
            updateTransportMenuShown(false)
        } else {
            updateTransportMenuShown(true)
            updateErrorsShown(false)
            updateActionsShown(false)
        }
    }

    fun dismissActionMenu(){
        updateActionsShown(false)
    }

    fun dismissTransportMenu(){
        updateTransportMenuShown(false)
    }

    private fun updateErrorsShown(isShown: Boolean) {
        _planetUiState.update { state ->
            state.copy(
                isErrorsShown = isShown
            )
        }
    }

    private fun updateActionsShown(isShown: Boolean) {
        _planetUiState.update { state ->
            state.copy(
                isActionsShown = isShown
            )
        }
    }

    private fun updateTransportMenuShown(isShown: Boolean){
        _planetUiState.update{ state ->
            state.copy(
                isTransportMenuShown = isShown
            )
        }
    }

    fun getAllTransports(): List<Transport> {
        return getAllTransports.invoke(planetUiState.value.empire, planetUiState.value.planetId)
    }

    fun deleteAllTransports(){
        planetUiState.value.empire?.let{ empire ->
            _planetUiState.update { state ->
                state.copy(
                    transports = emptyList()
                )
            }
            val newTransports = empire.transports.filterNot {
                it.planet1Id == planetUiState.value.planetId || it.planet2Id == planetUiState.value.planetId
            }
            val updatedEmpire = empire.copy(
                transports = newTransports
            )
            testTurn(updatedEmpire)
        }
    }

    fun getColonizationCost(empire: Empire): Int =
        calculatePlanetCost(empire.planetsCount, empire.technologies)

    fun getTechnologyPrice(): Int{
        return getTechnologyPrice.invoke(
            planetUiState.value.empire?.technologies
        )
    }

    fun getActionDescription(action: Action): ActionDescriptionData {
        return getActionDescription.invoke(action, planetUiState.value.empire)
    }

    fun deleteAction(action: Action){
        _planetUiState.update { state ->
            state.copy(
                actions = deleteActionUseCase.invoke(
                    action = action,
                    actions = planetUiState.value.actions
                )
            )
        }
        var empire = _planetUiState.value.empire
        empire = empire?.copy(
            actions = updateEmpireList.invoke(
                _planetUiState.value.actions,
                planetUiState.value.empire?.actions ?: emptyList(),
                planetUiState.value.planetId
            )
        )
        empire?.let { testTurn(it) }
        if(action is Action.DistrictAction.SettleDistrict){
            updateDistrictNodes(planetUiState.value.testEmpire?.planets?.find { it.id == planetUiState.value.planetId })
        }
    }

    fun deleteTransport(transport: Transport){
        _planetUiState.update { state ->
            state.copy(
                transports = deleteTransportUseCase.invoke(
                    transport = transport,
                    transports = planetUiState.value.transports
                )
            )
        }
        var empire = _planetUiState.value.empire
        empire = empire?.copy(
            transports = deleteTransportUseCase.invoke(
                transport = transport,
                transports = planetUiState.value.empire?.transports ?: emptyList()
            )
        )
        empire?.let { testTurn(it) }
    }

    fun deleteAllActions(){
        _planetUiState.update { state ->
            state.copy(
                actions = emptyList()
            )
        }
        var empire = _planetUiState.value.empire
        empire = empire?.copy(
            actions = updateEmpireList.invoke(
                emptyList(),
                planetUiState.value.empire?.actions ?: emptyList(),
                planetUiState.value.planetId
            )
        )

        empire?.let {
            testTurn(it)
        }
        val planet = planetUiState.value.testEmpire?.planets?.find { planet -> planet.id == planetUiState.value.planetId }
        updateNodesColor(planet)
    }

    fun closeTransportDialog(){
        _planetUiState.update { state ->
            state.copy(
                isTransportDialogShown = false,
            )
        }
    }

    fun updateDistrictDialogShown(isShown: Boolean, district: District?) {
        _planetUiState.update { state ->
            state.copy(
                isDistrictDialogShown = isShown,
                districtForDialog = district
            )
        }
    }

    fun openDistrictDetails(district: District) {
        if (currentPlanet() == null) return
        _planetUiState.update { it.copy(isDistrictDialogShown = true, districtForDialog = district) }
    }

    private fun currentPlanet(): Planet? = planetUiState.value.let { state ->
        state.empire?.planets?.find { it.id == state.planetId }
    }

    fun testTurn(empire: Empire?){
        empire?.let{ empire ->
            planetUiState.value.planetId?.let{
                val productionInputs = mutableMapOf<Resource, Planet>()
                val result = newTurnUseCase(empire, true, listOf(it)) { resource, planet ->
                    productionInputs[resource] = planet
                }
                _planetUiState.update { state ->
                    state.copy(
                        testEmpire = result.first,
                        errors = result.second,
                        productionInputs = productionInputs
                    )
                }
            }
        }
    }

    private fun callToast(context: Context){
        Toast.makeText(
            context,
            context.getString(R.string.actionAdded),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateStatesAfterActionAdded(newActions: List<Action>, context: Context) {
        updatePlannedActions(newActions)
        callToast(context)
    }

    private fun updatePlannedActions(newActions: List<Action>) {
        val state = planetUiState.value
        if (newActions == state.actions) return
        _planetUiState.update { it.copy(actions = newActions) }
        testTurn(state.empire?.copy(
            actions = updateEmpireList(newActions, state.empire.actions, state.planetId)
        ))
    }

    private fun <T> updatePlannedSetting(
        value: T,
        original: T,
        matches: (Action) -> Boolean,
        plan: (List<Action>) -> List<Action>,
    ) {
        val actions = planetUiState.value.actions
        if (value == original) {
            updatePlannedActions(actions.filterNot(matches))
            return
        }
        val pending = actions.lastOrNull(matches)
        val pendingValue = if (pending is Action.DistrictAction.ChangeDistrictMode) pending.newMode else pending?.setting
        if (pendingValue != value) updatePlannedActions(plan(actions))
    }

    fun addShipTypeBuildAction(value: ShipType) {
        val planet = currentPlanet() ?: return
        updatePlannedSetting(value, planet.buildingShip, { action ->
            action is Action.SetProduction.ShipTypeBuild && action.planetId == planet.id
        }) { actions -> addShipTypeBuildAction.invoke(actions, planet.id, value) }
    }

    fun addArmyProductionAction(value: Int) {
        val planet = currentPlanet() ?: return
        val original = planet.armyConstructionSetting
        updatePlannedSetting(value, original, { action ->
            action is Action.SetProduction.ArmyProduction && action.planetId == planet.id
        }) { actions -> addArmyProductionActionUseCase(actions, planet.id, value) }
    }

    fun addExpeditionProductionAction(value: Int) {
        val planet = currentPlanet() ?: return
        val original = planet.expeditionsSetting
        updatePlannedSetting(value, original, { action ->
            action is Action.SetProduction.ExpeditionProduction && action.planetId == planet.id
        }) { actions -> addExpeditionProductionActionUseCase(actions, planet.id, value) }
    }

    fun addInfrastructureProductionAction(value: InfrastructureSetting, districtId: Int) {
        val planet = currentPlanet() ?: return
        val original = (planet.districts.find { it.districtId == districtId } as? District.Industrial)
            ?.infrastructureSetting ?: planet.infrastructureSetting
        updatePlannedSetting(value, original, { action ->
            action is Action.SetProduction.InfrastructureProduction && action.planetId == planet.id && action.districtId == districtId
        }) { actions -> addInfrastructureProductionActionUseCase(actions, planet.id, value, districtId) }
    }

    fun addProgressProductionAction(value: Int) {
        val planet = currentPlanet() ?: return
        val original = planet.progressSetting
        updatePlannedSetting(value, original, { action ->
            action is Action.SetProduction.ProgressProduction && action.planetId == planet.id
        }) { actions -> addProgressProductionActionUseCase(actions, planet.id, value) }
    }

    fun addResearchProductionAction(value: Int) {
        val planet = currentPlanet() ?: return
        val original = planet.researchSetting
        updatePlannedSetting(value, original, { action ->
            action is Action.SetProduction.ResearchProduction && action.planetId == planet.id
        }) { actions -> addResearchProductionActionUseCase(actions, planet.id, value) }
    }

    fun addRocketMaterialsProductionAction(value: RocketMaterialsSetting, districtId: Int) {
        val planet = currentPlanet() ?: return
        val original = (planet.districts.find { it.districtId == districtId } as? District.Industrial)
            ?.rocketMaterialsSetting ?: planet.rocketMaterialsSetting
        updatePlannedSetting(value, original, { action ->
            action is Action.SetProduction.RocketMaterialsProduction && action.planetId == planet.id && action.districtId == districtId
        }) { actions -> addRocketMaterialsProductionActionUseCase(actions, planet.id, value, districtId) }
    }

    fun addTransportAction(context: Context, transport: Transport) {
        val newActions = addTransportActionUseCase.invoke(
            planetUiState.value.actions,
            planetUiState.value.planetId,
            transport
        )
        updateStatesAfterActionAdded(newActions, context)
    }

    fun buildDistrictAction(context: Context, district: DistrictEnum, districtId: Int) {
        val newActions = buildDistrictActionUseCase.invoke(
                    actions = planetUiState.value.actions,
                    planetId = planetUiState.value.planetId,
                    districtId = districtId,
                    district = district
                )
        updateStatesAfterActionAdded(newActions, context)
    }

    fun changeDistrictModeAction(districtId: Int, mode: Enum<*>) {
        val planet = currentPlanet() ?: return
        val district = planet.districts.find { it.districtId == districtId } ?: return
        val original = district.productionMode ?: return
        if (mode != original && mode !in getUnlockedProductionModes(district)) return

        updatePlannedSetting(mode, original, { action ->
            action is Action.DistrictAction.ChangeDistrictMode &&
                action.planetId == planet.id && action.districtId == districtId
        }) { actions -> changeDistrictModeActionUseCase(actions, planet.id, districtId, district.type, mode) }
    }

    fun settleDistrictAction(context: Context, districtId: Int?){
        val newActions = districtId?.let{
            settleDistrictAction.invoke(
                planetUiState.value.actions,
                planetUiState.value.planetId,
                it
            )
        }?: emptyList()
        updateStatesAfterActionAdded(newActions, context)
        val planet = planetUiState.value.testEmpire?.planets?.first { it.id == planetUiState.value.planetId }
        updateNodesColor(planet)
    }

    fun destroyDistrictAction(context: Context, districtId: Int) {
        val newActions = destroyDistrictActionUseCase.invoke(
            planetUiState.value.actions,
            planetUiState.value.planetId,
            districtId
        )
        updateStatesAfterActionAdded(newActions, context)
    }

    fun updateDistrictToBuild(district: DistrictEnum) {
        _planetUiState.update { state ->
            state.copy(
                districtToBuild = district
            )
        }
    }

    internal fun plannedProduction(resource: Resource, amount: Int): ProductionPreview {
        val (output, firstAmount, secondAmount) = getResourceValue(resource, false)
        val (first, second) = getConsumedResource(resource, false)
        val scale = amount.toDouble() / (output ?: 1)
        return ProductionPreview(amount, buildMap {
            if (first != null && firstAmount != null) put(first, firstAmount * scale)
            if (second != null && secondAmount != null) put(second, secondAmount * scale)
        })
    }

    internal fun modeProduction(
        planet: Planet,
        district: District,
        mode: Enum<*>,
        resource: Resource,
        state: PlanetUiState,
    ): ProductionPreview {
        val input = state.productionInputs[resource] ?: planet
        val configured = input.districts.firstOrNull { it.districtId == district.districtId } ?: district
        val candidate = when {
            configured is District.Industrial && mode is IndustrialMode -> configured.copy(mode = mode, isWorking = true)
            configured is District.Prospectors && mode is ProspectorsMode -> configured.copy(mode = mode, isWorking = true)
            configured is District.UrbanCenter && mode is UrbanCenterMode -> configured.copy(mode = mode, isWorking = true)
            else -> return ProductionPreview(0, emptyMap())
        }
        if (mode == UrbanCenterMode.RESEARCH) {
            val amount = state.actions.filterIsInstance<Action.SetProduction.ResearchProduction>()
                .lastOrNull { it.planetId == planet.id }?.setting ?: planet.researchSetting
            return plannedProduction(resource, amount)
        }

        val recipe = candidate.generateResources()
        val capacity = recipe.produced[resource] ?: 0
        fun preview(output: Int, base: Int): ProductionPreview {
            val scale = if (capacity > 0) base.toDouble() / capacity else 0.0
            return ProductionPreview(output, recipe.consumed.mapValues { (_, quantity) -> quantity * scale })
        }

        if (candidate is District.Industrial &&
            (mode == IndustrialMode.INFRASTRUCTURE || mode == IndustrialMode.ROCKET_MATERIALS)
        ) {
            val infrastructure = mode == IndustrialMode.INFRASTRUCTURE
            val setting = if (infrastructure) {
                (candidate.infrastructureSetting ?: input.infrastructureSetting).name
            } else {
                (candidate.rocketMaterialsSetting ?: input.rocketMaterialsSetting).name
            }
            if (setting == InfrastructureSetting.NOTHING.name) return preview(0, 0)
            if (setting == InfrastructureSetting.MAXIMUM.name) return preview(capacity, capacity)

            val scenario = input.copy(districts = input.districts.map {
                if (it.districtId == candidate.districtId) candidate else it
            })
            var forecast = preview(0, 0)
            val onProduction: (Int, Int, Int) -> Unit = { districtId, produced, base ->
                if (districtId == candidate.districtId) forecast = preview(produced, base)
            }
            val technologies = state.empire?.technologies.orEmpty()
            if (infrastructure) {
                produceInfrastructure(scenario, state.actions, false, technologies, onProduction)
            } else {
                produceRocketMaterials(scenario, technologies, onProduction)
            }
            return forecast
        }

        val available = when (candidate) {
            is District.Prospectors -> if (mode == ProspectorsMode.METAL) {
                planet.planetMetal
            } else {
                input.planetOrganicSediments.toInt()
            }
            is District.Industrial -> {
                val required = recipe.consumed[Resource.ORGANIC_SEDIMENTS] ?: 0
                if (required > 0) (input.organicSediment / required * capacity).toInt() else capacity
            }
            else -> capacity
        }
        val output = available.coerceIn(0, capacity)
        return preview(output, output)
    }

    fun calculateMaxProgressProduction(planet: Planet): Int{
        return maxProgressProduction(planet, planetUiState.value.actions, planetUiState.value.empire?.technologies)
    }

    fun calculateMaxResearchProduction(planet: Planet): Int{
        return maxResearchProduction.invoke(planet)
    }

    fun updateTransportDialogShown(toShow: Boolean){
        _planetUiState.update { state ->
            state.copy(
                isTransportDialogShown = toShow
            )
        }
    }

    fun getUnlockedProductionModes(district: District): List<Enum<*>>{
        return getUnlockedProductionModes.invoke(planetUiState.value.empire?.technologies, district)
    }

    fun showResourceInfoDialog(toShow: Boolean){
        _planetUiState.update { state ->
            state.copy(showResourceInfoDialog = toShow)
        }
    }

    fun changeResource(resource: Resource){
        _planetUiState.update { state ->
            state.copy(resourceType = resource)
        }
    }

    fun showDistrictInfoDialog(toShow: Boolean){
        _planetUiState.update { state ->
            state.copy(showDistrictInfoDialog = toShow)
        }
    }

    fun changeDistrictForDistrictDialog(district: District?){
        _planetUiState.update { state ->
            state.copy(districtTypeForInfoDialog = district)
        }
    }
}

internal data class ProductionPreview(
    val produced: Int,
    val consumed: Map<Resource, Double>,
)
