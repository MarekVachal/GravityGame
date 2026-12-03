package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.BattleSnapshot
import com.marks2games.gravitygame.battle_game.data.model.FleetMove
import com.marks2games.gravitygame.battle_game.data.model.MovementRecord
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.SimplifiedMove
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import com.marks2games.gravitygame.battle_game.domain.ai.AiMovement
import com.marks2games.gravitygame.battle_game.domain.ai.createAiArmy
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Destroyer
import com.marks2games.gravitygame.core.data.model.Ghost
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.Warper
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import dagger.hilt.android.scopes.ViewModelScoped
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random
import javax.inject.Inject

// Both Android loss selectors offer the six integer thresholds 1 through 6.
val battleLossRange = 1..6

data class Battlefield(
    val player1Base: Int,
    val player2Base: Int,
    val shipLimitOnPosition: Int,
    val shipLimitOnMap: Int,
) {
    fun isBase(position: Int?) = position == player1Base || position == player2Base

    fun baseOf(player: Players): Int = if (player == Players.PLAYER1) player1Base else player2Base
}

data class BattleLosses(val player: Int, val opponent: Int)

internal fun List<Ship>.selectMovable(type: ShipType, count: Int): List<Ship> =
    filter { it.type == type && !it.hasMoved }.take(count)

@ViewModelScoped
class BattleEngine @Inject constructor() {
    private val _snapshot = MutableStateFlow(BattleSnapshot())
    val snapshot = _snapshot.asStateFlow()
    private lateinit var battlefield: Battlefield
    private var localPlayer = Players.PLAYER1
    private val opponent get() = if (localPlayer == Players.PLAYER1) Players.PLAYER2 else Players.PLAYER1
    private val locations: List<Location> get() = _snapshot.value.locations
    private val record: MovementRecord get() = _snapshot.value.movementRecord

    fun setMap(field: Battlefield, locations: List<Location>) {
        battlefield = field
        _snapshot.value = BattleSnapshot(locations.map { location ->
            val owner = when (location.id) {
                field.player1Base -> Players.PLAYER1
                field.player2Base -> Players.PLAYER2
                else -> location.owner
            }
            location.copy(
                owner = owner,
                myAcceptableLost = budget(location.id, location.myAcceptableLost),
                enemyAcceptableLost = budget(location.id, location.enemyAcceptableLost),
                connections = location.getConnectionsList().toList(),
                myShipList = location.myShipList.toList(),
                enemyShipList = location.enemyShipList.toList(),
                originalMyShipList = location.originalMyShipList.toMap(),
                originalEnemyShipList = location.originalEnemyShipList.toMap(),
                mapMyLost = location.mapMyLost.toMap(),
                mapEnemyLost = location.mapEnemyLost.toMap(),
            )
        })
    }

    fun createArmy(player: Players, cruisers: Int, destroyers: Int, ghosts: Int) {
        createArmy(player, buildList {
            var id = 0
            repeat(cruisers) { add(Cruiser(id++)) }
            repeat(destroyers) { add(Destroyer(id++)) }
            repeat(ghosts) { add(Ghost(id++)) }
            add(Warper(id))
        })
    }

    fun createArmy(player: Players, ships: List<Ship>) {
        val base = battlefield.baseOf(player)
        localPlayer = player
        val fleet = ships.map { it.withMovement(currentPosition = base, startingPosition = base) }
        publish(locations.map { location ->
            location.copy(
                myShipList = if (location.id == base) fleet else emptyList(),
                enemyShipList = emptyList(),
            )
        }, MovementRecord())
    }

    fun createOfflineOpponent(opponent: Players) {
        val base = battlefield.baseOf(opponent)
        if (locations[base].enemyShipList.isNotEmpty()) return

        val ships = createAiArmy(battlefield.shipLimitOnMap)
            .map { it.withMovement(currentPosition = base, startingPosition = base) }
        updateLocation(base) { it.copy(enemyShipList = ships) }
    }

    internal fun applyOpponentMove(move: SimplifiedMove, isSetup: Boolean): Boolean =
        applyDeployment(move, isSetup, local = false)

    // The wire represents a complete ordered deployment, so validate the final occupancy
    // before publishing. Sequential application would reject legal crossings at full nodes.
    internal fun applyDeployment(move: SimplifiedMove, isSetup: Boolean, local: Boolean, recordAiMoves: Boolean = false): Boolean {
        val role = if (local) localPlayer else opponent
        val hostile = if (local) opponent else localPlayer
        val existing = locations.flatMap { node ->
            (if (local) node.myShipList else node.enemyShipList).map { it.id to (node.id to it) }
        }.toMap()
        val orders = move.simplifiedShipList
        val ids = orders.map { it.id }.toSet()
        if (ids.size != orders.size || orders.size > battlefield.shipLimitOnMap) return false
        if (isSetup) {
            if (existing.isNotEmpty() || orders.isEmpty()) return false
        } else if (ids != existing.keys) return false

        val losses = move.acceptableLost.associate { it.locationId to it.lostValue }
        if (losses.size != move.acceptableLost.size || losses.any { (id, value) ->
                id !in locations.indices || value !in battleLossRange
            } || (!isSetup && losses.size != locations.size)) return false
        val fleets = List(locations.size) { mutableListOf<Ship>() }
        for (order in orders) {
            val start = order.startingPosition ?: return false
            val end = order.currentPosition ?: return false
            if (start !in locations.indices || end !in locations.indices) return false
            val type = ShipType.entries.find { it.name == order.shipType } ?: return false
            val ship = if (isSetup) {
                if (start != battlefield.baseOf(role) || end != start) return false
                when (type) {
                    ShipType.CRUISER -> Cruiser(order.id)
                    ShipType.DESTROYER -> Destroyer(order.id)
                    ShipType.GHOST -> Ghost(order.id)
                    ShipType.WARPER -> Warper(order.id)
                }
            } else {
                val (position, member) = existing.getValue(order.id)
                if (position != start || member.type != type ||
                    (start != end && !legalRoute(start, end, type, hostile))) return false
                member
            }
            fleets[end].add(ship.withMovement(currentPosition = end,
                startingPosition = if (recordAiMoves) start else end, hasMoved = recordAiMoves && start != end))
        }
        if (!isSetup && fleets.any { it.size > battlefield.shipLimitOnPosition }) return false
        val movement = if (recordAiMoves) record.copy(enemyRecord = fleets.flatten().filter { it.hasMoved }) else record
        publish(locations.map { node ->
            if (local) node.copy(myShipList = fleets[node.id],
                myAcceptableLost = budget(node.id, losses[node.id] ?: node.myAcceptableLost))
            else node.copy(enemyShipList = fleets[node.id],
                enemyAcceptableLost = budget(node.id, losses[node.id] ?: node.enemyAcceptableLost))
        }, movement)
        return true
    }

    private fun budget(position: Int, requested: Int) =
        if (battlefield.isBase(position)) battleLossRange.last else requested

    fun isBase(position: Int?) = battlefield.isBase(position)

    fun canStartMove(position: Int): Boolean =
        locations.getOrNull(position)?.myShipList?.any { it.currentPosition == position && !it.hasMoved } == true

    fun hasWarper(position: Int): Boolean =
        locations.getOrNull(position)?.myShipList?.any { it.type == ShipType.WARPER && !it.hasMoved && it.currentPosition == position } == true

    fun isReachable(position: Int): Boolean = locations.getOrNull(position)?.accessible == true

    fun markReachableLocations(start: Int, opponent: Players) {
        if (start !in locations.indices) return
        val destinations = if (hasWarper(start)) {
            locations.indices.filter { it != start }
        } else {
            locations[start].getConnectionsList().filter { canTravelBetween(start, it, opponent) }
        }
        val reachable = destinations.toSet()
        publish(locations.map { location ->
            location.copy(accessible = location.id in reachable &&
                location.canAddMoreShips(battlefield.shipLimitOnPosition))
        })
    }

    fun clearReachableLocations() {
        publish(locations.map { if (it.accessible) it.copy(accessible = false) else it })
    }

    fun canAddShip(
        shipType: ShipType,
        start: Int?,
        destination: Int?,
        isWarperPresent: Boolean,
        shipsAlreadySelected: Int,
        opponent: Players,
    ): Boolean {
        if (start == null || destination == null || start !in locations.indices || destination !in locations.indices ||
            start == destination || shipsAlreadySelected < 0) return false
        if (shipType == ShipType.WARPER && !isWarperPresent) return false
        if (!legalRoute(start, destination, shipType, opponent)) return false
        return locations[destination].myShipList.size + shipsAlreadySelected < battlefield.shipLimitOnPosition
    }

    private fun canTravelBetween(start: Int, destination: Int, opponent: Players): Boolean {
        return destination in locations[start].getConnectionsList() &&
            (locations[start].owner != opponent || locations[destination].owner != opponent)
    }

    private fun legalRoute(start: Int, end: Int, type: ShipType, hostile: Players) =
        type == ShipType.WARPER || canTravelBetween(start, end, hostile)

    internal fun moveFleet(start: Int, destination: Int, fleet: Map<ShipType, Int>, acceptableLoss: Int): Boolean {
        val origin = locations.getOrNull(start) ?: return false
        val target = locations.getOrNull(destination) ?: return false
        if (start == destination || acceptableLoss !in battleLossRange) return false
        val selected = mutableListOf<Ship>()
        for ((type, count) in fleet) {
            if (count < 0) return false
            if (count == 0) continue
            if (!legalRoute(start, destination, type, opponent)) return false
            val members = origin.myShipList.selectMovable(type, count)
            if (members.size != count) return false
            selected.addAll(members)
        }
        if (selected.isEmpty() || target.myShipList.size + selected.size > battlefield.shipLimitOnPosition) return false
        val moved = selected.map {
            it.withMovement(currentPosition = destination, startingPosition = start, hasMoved = true)
        }
        val updated = locations.toMutableList()
        updated[start] = origin.copy(myShipList = origin.myShipList - selected.toSet())
        updated[destination] = target.copy(
            myShipList = target.myShipList + moved,
            myAcceptableLost = budget(destination, acceptableLoss),
        )
        val move = FleetMove(start, destination, selected, origin.myShipList, target.myAcceptableLost)
        publish(updated, record.copy(movementRecordOfTurn = record.movementRecordOfTurn + move))
        return true
    }

    internal fun setAcceptableLoss(position: Int, acceptableLoss: Int): Boolean {
        if (position !in locations.indices || acceptableLoss !in battleLossRange || battlefield.isBase(position)) return false
        if (locations[position].myAcceptableLost == acceptableLoss) return true
        val updated = locations.toMutableList()
        updated[position] = updated[position].copy(myAcceptableLost = acceptableLoss)
        // A later explicit edit supersedes every outstanding movement edit on this node.
        publish(updated, record.copy(movementRecordOfTurn = record.movementRecordOfTurn.map {
            if (it.destination == position) it.copy(previousLoss = null) else it
        }))
        return true
    }

    fun undoLastMove() {
        val moves = record.movementRecordOfTurn
        val last = moves.lastOrNull() ?: return
        val updated = locations.toMutableList()
        val start = updated[last.start]
        val target = updated[last.destination]
        val ids = last.ships.mapTo(mutableSetOf()) { it.id }
        updated[last.start] = start.copy(myShipList = last.originFleetBeforeMove)
        updated[last.destination] = target.copy(
            myShipList = target.myShipList.filterNot { it.id in ids },
            myAcceptableLost = budget(last.destination, last.previousLoss ?: target.myAcceptableLost),
        )
        publish(updated, record.copy(movementRecordOfTurn = moves.dropLast(1)))
    }

    fun beginPlanning() {
        publish(locations.map { node ->
            node.copy(myShipList = node.myShipList.map { it.withMovement(startingPosition = node.id) })
        })
    }

    fun clearEnemyRecord() {
        _snapshot.update { it.copy(movementRecord = it.movementRecord.copy(enemyRecord = emptyList())) }
    }

    fun prepareTurn() {
        val updated = locations.map { location ->
            location.copy(
                wasBattleHere = false,
                myShipList = location.myShipList.map { if (it.hasMoved) it.withMovement(hasMoved = false) else it },
            )
        }
        publish(updated, record.copy(movementRecordOfTurn = emptyList()))
    }

    fun hasExceededBaseLimit(player: Players): Boolean =
        locations[battlefield.baseOf(player)].hasExceededShipLimit(battlefield.shipLimitOnPosition)

    fun distributeStartingFleet(player: Players, random: Random = Random.Default): Boolean {
        if (player != localPlayer) return false
        val baseId = battlefield.baseOf(player)
        val limit = battlefield.shipLimitOnPosition
        if (locations.any { it.id != baseId && it.myShipList.size > limit }) return false
        val base = locations[baseId]
        val excess = base.myShipList.size - limit
        if (excess <= 0) return true
        val updated = locations.toMutableList()
        val ships = base.myShipList.filterNot { it.hasMoved }.shuffled(random)
        if (ships.size < excess) return false
        for (ship in ships.take(excess)) {
            val destination = base.getConnectionsList().filter {
                updated[it].myShipList.size < limit && legalRoute(baseId, it, ship.type, opponent)
            }.randomOrNull(random) ?: return false
            val origin = updated[baseId]
            val target = updated[destination]
            updated[baseId] = origin.copy(myShipList = origin.myShipList - ship)
            updated[destination] = target.copy(myShipList = target.myShipList +
                ship.withMovement(currentPosition = destination, startingPosition = baseId, hasMoved = true))
        }
        publish(updated)
        return true
    }

    suspend fun playAiTurn(player: Players, opponent: Players, difficulty: AiDifficulty,
        stillActive: () -> Boolean = { true }): Boolean {
        if (player != localPlayer || opponent != this.opponent) return false
        val updated = AiMovement().planTurn(locations, battlefield, player, opponent, difficulty)
        if (!stillActive()) return false
        return applyDeployment(updated.opponentDeployment(), isSetup = false, local = false, recordAiMoves = true)
    }

    fun resetEnemyAcceptableLoss() {
        publish(locations.map { it.copy(enemyAcceptableLost = budget(it.id, 1)) })
    }

    fun conductBattles(player: Players, opponent: Players): BattleLosses {
        var playerLosses = 0
        var opponentLosses = 0
        val updated = locations.map { location ->
            val resolved = if (location.myShipList.isNotEmpty() && location.enemyShipList.isNotEmpty()) {
                val battle = calculateBattle(location, player, opponent)
                playerLosses += battle.myLosses.values.sum()
                opponentLosses += battle.enemyLosses.values.sum()
                battle.location.copy(
                    wasBattleHere = true,
                    owner = if (battle.winner == Players.NONE) location.owner else battle.winner,
                    originalMyShipList = location.myShipList.countByType(),
                    originalEnemyShipList = location.enemyShipList.countByType(),
                    mapMyLost = battle.myLosses,
                    mapEnemyLost = battle.enemyLosses,
                    lastBattleResult = when (battle.winner) {
                        Players.NONE -> BattleResultEnum.DRAW
                        player -> BattleResultEnum.WIN
                        else -> BattleResultEnum.LOSE
                    },
                )
            } else {
                location
            }
            when {
                resolved.myShipList.isNotEmpty() && resolved.enemyShipList.isEmpty() -> resolved.copy(owner = player)
                resolved.myShipList.isEmpty() && resolved.enemyShipList.isNotEmpty() -> resolved.copy(owner = opponent)
                else -> resolved
            }
        }
        publish(updated)
        return BattleLosses(playerLosses, opponentLosses)
    }

    fun result(player: Players): BattleResultEnum? {
        val opponent = when (player) {
            Players.PLAYER1 -> Players.PLAYER2
            Players.PLAYER2 -> Players.PLAYER1
            Players.NONE -> return null
        }

        val playerBaseCaptured = locations[battlefield.baseOf(player)].owner == opponent
        val opponentBaseCaptured = locations[battlefield.baseOf(opponent)].owner == player
        return when {
            playerBaseCaptured && opponentBaseCaptured -> BattleResultEnum.DRAW
            !playerBaseCaptured && !opponentBaseCaptured && locations.all {
                it.myShipList.isEmpty() && it.enemyShipList.isEmpty()
            } -> BattleResultEnum.DRAW
            playerBaseCaptured || locations.all { it.myShipList.isEmpty() } -> BattleResultEnum.LOSE
            opponentBaseCaptured || locations.all { it.enemyShipList.isEmpty() } -> BattleResultEnum.WIN
            else -> null
        }
    }

    private fun List<Ship>.countByType(): Map<ShipType, Int> {
        val counts = groupingBy { it.type }.eachCount()
        return ShipType.entries.associateWith { counts[it] ?: 0 }
    }

    private fun updateLocation(position: Int, transform: (Location) -> Location) {
        val updated = locations.toMutableList()
        updated[position] = transform(updated[position])
        publish(updated)
    }

    private fun publish(locations: List<Location>, movement: MovementRecord = record) {
        _snapshot.value = BattleSnapshot(locations.toList(), movement)
    }
}
