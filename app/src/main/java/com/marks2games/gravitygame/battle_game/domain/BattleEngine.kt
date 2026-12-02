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
import com.marks2games.gravitygame.core.data.model.enum_class.toShipType
import dagger.hilt.android.scopes.ViewModelScoped
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import kotlin.random.Random

data class Battlefield(
    val player1Base: Int,
    val player2Base: Int,
    val shipLimitOnPosition: Int,
    val shipLimitOnMap: Int,
) {
    fun baseOf(player: Players): Int = if (player == Players.PLAYER1) player1Base else player2Base
}

data class BattleLosses(val player: Int, val opponent: Int)

@ViewModelScoped
class BattleEngine @Inject constructor() {
    private val _snapshot = MutableStateFlow(BattleSnapshot())
    val snapshot = _snapshot.asStateFlow()
    private lateinit var battlefield: Battlefield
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

    fun applyOpponentMove(move: SimplifiedMove, isSetup: Boolean) {
        val updated = locations.toMutableList()
        if (isSetup) {
            move.simplifiedShipList.forEach { ship ->
                val position = ship.startingPosition ?: return@forEach
                val location = updated.getOrNull(position) ?: return@forEach
                val createdShip = when (ship.shipType.toShipType()) {
                    ShipType.CRUISER -> Cruiser(ship.id)
                    ShipType.DESTROYER -> Destroyer(ship.id)
                    ShipType.GHOST -> Ghost(ship.id)
                    ShipType.WARPER -> Warper(ship.id)
                    null -> return@forEach
                }.withMovement(currentPosition = ship.currentPosition, startingPosition = position)
                updated[position] = location.copy(enemyShipList = location.enemyShipList + createdShip)
            }
        } else {
            move.acceptableLost.forEach { loss ->
                val location = updated.getOrNull(loss.locationId) ?: return@forEach
                updated[loss.locationId] = location.copy(enemyAcceptableLost = loss.lostValue)
            }
            move.simplifiedShipList.forEach { ship ->
                val start = ship.startingPosition ?: return@forEach
                val destination = ship.currentPosition ?: return@forEach
                val origin = updated.getOrNull(start) ?: return@forEach
                if (updated.getOrNull(destination) == null) return@forEach
                val movingShip = origin.enemyShipList.find { it.id == ship.id } ?: return@forEach
                updated[start] = origin.copy(enemyShipList = origin.enemyShipList - movingShip)
                val target = updated[destination]
                val moved = movingShip.withMovement(currentPosition = destination, startingPosition = destination)
                updated[destination] = target.copy(enemyShipList = target.enemyShipList + moved)
            }
        }
        publish(updated)
    }

    fun canStartMove(position: Int): Boolean =
        locations[position].myShipList.any { it.currentPosition == position && !it.hasMoved }

    fun hasWarper(position: Int): Boolean =
        locations[position].myShipList.any { it.type == ShipType.WARPER && it.currentPosition == position }

    fun isReachable(position: Int): Boolean = locations[position].accessible

    fun markReachableLocations(start: Int, opponent: Players) {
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
        if (destination == null) return false
        if (isWarperPresent && shipType != ShipType.WARPER &&
            (start == null || !canTravelBetween(start, destination, opponent))
        ) return false
        return locations[destination].myShipList.size + shipsAlreadySelected < battlefield.shipLimitOnPosition
    }

    private fun canTravelBetween(start: Int, destination: Int, opponent: Players): Boolean {
        return destination in locations[start].getConnectionsList() &&
            (locations[start].owner != opponent || locations[destination].owner != opponent)
    }

    fun moveFleet(start: Int, destination: Int, fleet: Map<ShipType, Int>, acceptableLoss: Int) {
        if (start == destination) return
        val origin = locations[start]
        val target = locations[destination]
        val selected = fleet.flatMap { (type, count) ->
            origin.myShipList.filter { it.type == type && !it.hasMoved }.take(count)
        }
        val moved = selected.map {
            it.withMovement(currentPosition = destination, startingPosition = start, hasMoved = true)
        }
        val updated = locations.toMutableList()
        updated[start] = origin.copy(myShipList = origin.myShipList - selected.toSet())
        updated[destination] = target.copy(
            myShipList = target.myShipList + moved,
            myAcceptableLost = acceptableLoss,
        )
        val nextRecord = if (selected.isEmpty()) {
            record
        } else {
            val move = FleetMove(start, destination, selected, origin.myShipList)
            record.copy(movementRecordOfTurn = record.movementRecordOfTurn + move)
        }
        publish(updated, nextRecord)
    }

    fun setAcceptableLoss(position: Int, acceptableLoss: Int) {
        updateLocation(position) { it.copy(myAcceptableLost = acceptableLoss) }
    }

    fun undoLastMove() {
        val moves = record.movementRecordOfTurn
        val last = moves.lastOrNull() ?: return
        val updated = locations.toMutableList()
        val start = updated[last.start]
        val target = updated[last.destination]
        val ids = last.ships.mapTo(mutableSetOf()) { it.id }
        updated[last.start] = start.copy(myShipList = last.originFleetBeforeMove)
        updated[last.destination] = target.copy(myShipList = target.myShipList.filterNot { it.id in ids })
        publish(updated, record.copy(movementRecordOfTurn = moves.dropLast(1)))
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

    fun distributeStartingFleet(player: Players, random: Random = Random.Default) {
        if (!hasExceededBaseLimit(player)) return

        val baseId = battlefield.baseOf(player)
        val updated = locations.toMutableList()
        val ships = updated[baseId].myShipList.shuffled(random)
        for (ship in ships) {
            val base = updated[baseId]
            val destinations = base.getConnectionsList()
                .filter { updated[it].enemyShipList.size < battlefield.shipLimitOnPosition }
                .toMutableList()
            if (base.canAddMoreShips(battlefield.shipLimitOnPosition)) destinations.add(baseId)

            val destination = destinations.random(random)
            updated[baseId] = base.copy(myShipList = base.myShipList - ship)
            val target = updated[destination]
            updated[destination] = target.copy(myShipList = target.myShipList + ship.withMovement(currentPosition = destination))
        }
        publish(updated)
    }

    suspend fun playAiTurn(player: Players, opponent: Players, difficulty: AiDifficulty) {
        val updated = AiMovement().planTurn(locations, battlefield, player, opponent, difficulty)
        val enemyMoves = updated.flatMap { location ->
            location.enemyShipList.filter { it.startingPosition != it.currentPosition }
        }
        publish(updated, record.copy(enemyRecord = enemyMoves))
    }

    fun resetEnemyAcceptableLoss() {
        publish(locations.map { it.copy(enemyAcceptableLost = 1) })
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
        val playerFleetDestroyed = locations.all { it.myShipList.isEmpty() }
        val opponentFleetDestroyed = locations.all { it.enemyShipList.isEmpty() }
        return when {
            playerBaseCaptured && opponentBaseCaptured -> BattleResultEnum.DRAW
            !playerBaseCaptured && !opponentBaseCaptured && playerFleetDestroyed && opponentFleetDestroyed ->
                BattleResultEnum.DRAW
            playerBaseCaptured || playerFleetDestroyed -> BattleResultEnum.LOSE
            opponentBaseCaptured || opponentFleetDestroyed -> BattleResultEnum.WIN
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
