package com.marks2games.gravitygame.battle_game.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.domain.ScoredFleet
import com.marks2games.gravitygame.battle_game.domain.ScoredBattleRepository
import com.marks2games.gravitygame.building_game.data.model.Action
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.data.model.toFleetDocument
import com.marks2games.gravitygame.battle_game.domain.ResolveScoredTerritoryUseCase
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.core.data.model.enum_class.toShipType
import kotlin.random.Random
import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.battle_game.domain.BattleHistoryRepository
import com.marks2games.gravitygame.battle_game.domain.BattleResult
import com.marks2games.gravitygame.battle_game.domain.HistoryAccount
import com.marks2games.gravitygame.battle_game.domain.ai.AiDifficulty
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class FirestoreBattleHistoryRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val resolveTerritory: ResolveScoredTerritoryUseCase,
) : BattleHistoryRepository, ScoredBattleRepository {
    override val currentAccountId: String? get() = auth.uid

    override val accounts = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener {
            trySend(it.currentUser?.let { user -> HistoryAccount(user.uid) })
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override fun observeResults(uid: String) = callbackFlow {
        requireCurrentAccount(uid)
        val listener = results(uid).orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (currentAccountId != uid || snapshot == null) return@addSnapshotListener
                try {
                    trySend(snapshot.documents.map { document ->
                        BattleResult(
                            id = document.id,
                            result = BattleResultEnum.valueOf(requireNotNull(document.getString("result"))),
                            timestamp = requireNotNull(document.getLong("timestamp")),
                            myShipLost = requireNotNull(document.getLong("myShipLost")).toInt(),
                            enemyShipDestroyed = requireNotNull(document.getLong("enemyShipDestroyed")).toInt(),
                            turn = requireNotNull(document.getLong("turn")).toInt(),
                            gameType = document.getString("gameType")?.let(GameType::valueOf) ?: GameType.FREE,
                            aiDifficulty = AiDifficulty.entries.firstOrNull { it.name == document.getString("aiDifficulty") },
                        )
                    })
                } catch (error: IllegalArgumentException) {
                    close(error)
                }
            }
        awaitClose { listener.remove() }
    }

    override suspend fun save(uid: String, result: BattleResult) {
        requireCurrentAccount(uid)
        results(uid).document(result.id).set(result.toDocument()).await()
    }

    override suspend fun loadFleet(): ScoredFleet? {
        val uid = currentAccountId ?: return null
        val empire = firestore.collection("empires").document(uid)
        val fleet = Empire.fleetFromDocument(empire.get(Source.SERVER).await().get("fleet"))
        val planets = empire.collection("planets").get(Source.SERVER).await()
        requireCurrentAccount(uid)
        val legacyShips = planets.documents.sortedBy { it.id.toIntOrNull() }.mapNotNull { document ->
            val id = document.id.toIntOrNull() ?: return@mapNotNull null
            val type = document.getString("dockingShip")?.toShipType() ?: return@mapNotNull null
            id to type
        }.toMap()
        return ScoredFleet(uid, fleet + legacyShips)
    }

    override suspend fun settle(uid: String, result: BattleResult, lostShips: Map<Int, ShipType>) {
        requireCurrentAccount(uid)
        require(result.gameType == GameType.SCORED)
        val empireRef = firestore.collection("empires").document(uid)
        val planets = empireRef.collection("planets")
        val documents = planets.get(Source.SERVER).await().documents
        val resultRef = results(uid).document(result.id)
        requireCurrentAccount(uid)

        firestore.runTransaction { transaction ->
            if (transaction.get(resultRef).exists()) return@runTransaction Unit
            val empireData = checkNotNull(transaction.get(empireRef).data) { "Scored battle requires an empire" }
            val empire = Empire.fromMap(empireData)
            val current = documents.mapNotNull { reference ->
                transaction.get(reference.reference).data?.let(Planet::fromMap)
            }.sortedBy { it.id }
            check(current.size == empire.planetsCount) { "Planet inventory changed during settlement" }

            val territory = resolveTerritory(
                empire.copy(planets = current),
                result.result,
                Random("$uid/${result.id}".hashCode()),
            )
            val lostPlanet = territory.removed
            val newPlanet = territory.added
            if (newPlanet != null) {
                check(!transaction.get(planets.document(newPlanet.id.toString())).exists())
            }

            current.forEach { planet ->
                if (planet.id == lostPlanet?.id) {
                    transaction.delete(planets.document(planet.id.toString()))
                } else if (planet.dockingShip != null && planet.dockingShip == lostShips[planet.id]) {
                    transaction.update(planets.document(planet.id.toString()), "dockingShip", null)
                }
            }
            if (newPlanet != null) {
                transaction.set(planets.document(newPlanet.id.toString()), newPlanet.toMap())
                transaction.update(empireRef, mapOf(
                    "planetsCount" to current.size + 1,
                    "lastGetPlanet" to newPlanet.type.name,
                ))
            }
            if (lostPlanet != null) {
                val keptTransports = empire.transports.filter {
                    it.planet1Id != lostPlanet.id && it.planet2Id != lostPlanet.id
                }
                transaction.update(empireRef, mapOf(
                    "planetsCount" to current.size - 1,
                    "actions" to empire.actions.filterNot { action ->
                        action.planetId == lostPlanet.id ||
                            (action is Action.TransportAction &&
                                (action.setting.planet1Id == lostPlanet.id ||
                                    action.setting.planet2Id == lostPlanet.id))
                    }.map { it.toMap() },
                    "transports" to keptTransports.map { it.toMap() },
                ))
            }
            val survivingFleet = empire.fleet.filterNot { (id, type) -> lostShips[id] == type }
            if (survivingFleet.size != empire.fleet.size) {
                transaction.update(empireRef, "fleet", survivingFleet.toFleetDocument())
            }
            transaction.set(resultRef, result.toDocument())
        }.await()
    }

    private fun requireCurrentAccount(uid: String) {
        check(currentAccountId == uid) { "Battle history account changed" }
    }

    private fun results(uid: String) = firestore.collection("users").document(uid).collection("battleResults")

    private fun BattleResult.toDocument(): Map<String, Any> = buildMap {
        put("result", result.name)
        put("timestamp", timestamp)
        put("myShipLost", myShipLost)
        put("enemyShipDestroyed", enemyShipDestroyed)
        put("turn", turn)
        if (gameType == GameType.SCORED) put("gameType", gameType.name)
        aiDifficulty?.let { put("aiDifficulty", it.name) }
    }
}
