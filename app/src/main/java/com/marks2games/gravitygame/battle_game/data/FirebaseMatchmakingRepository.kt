package com.marks2games.gravitygame.battle_game.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.data.model.enum_class.RoomStatus
import com.marks2games.gravitygame.battle_game.data.model.enum_class.toBattleMap
import com.marks2games.gravitygame.battle_game.data.model.enum_class.toGameType
import com.marks2games.gravitygame.battle_game.data.model.enum_class.GameType
import com.marks2games.gravitygame.battle_game.domain.ScoredBattleRepository
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.Room
import com.marks2games.gravitygame.battle_game.domain.MatchmakingRepository
import com.marks2games.gravitygame.battle_game.domain.MatchmakingRoom
import com.marks2games.gravitygame.battle_game.domain.MatchmakingRoomState
import io.sentry.Sentry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class FirebaseMatchmakingRepository @Inject constructor(
    private val auth: FirebaseAuth,
    database: FirebaseDatabase,
    private val playerData: SharedPlayerDataRepository,
    private val scoredBattles: ScoredBattleRepository,
) : MatchmakingRepository {
    private val rooms = database.reference.child("rooms")

    override val signedIn: Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun findOrCreateRoom(): MatchmakingRoom {
        val uid = requireUser()
        val config = playerData.playerData.value
        if (config.gameType == GameType.SCORED) {
            check(playerData.scoredSelection?.let { it.uid == uid && it.ships.isNotEmpty() } == true) {
                "Scored matchmaking requires a fleet selected by the current player"
            }
        }
        val parameters = "${config.battleMap} - ${config.gameType}"
        val candidates = rooms.orderByChild("status").equalTo(RoomStatus.WAITING.name).get().await()
        var claimedRoom: MatchmakingRoom? = null

        try {
            for (candidate in candidates.children) {
                val id = candidate.key ?: continue
                if (candidate.getValue(Room::class.java)?.parameters != parameters) continue
                currentCoroutineContext().ensureActive()
                withContext(NonCancellable) {
                    claimedRoom = claimRoom(id, uid, parameters, config.gameType)
                }
                currentCoroutineContext().ensureActive()
                claimedRoom?.let { return it }
            }

            currentCoroutineContext().ensureActive()
            val roomRef = rooms.push()
            val id = checkNotNull(roomRef.key)
            withContext(NonCancellable) {
                roomRef.setValue(
                    Room(
                        player1Id = uid,
                        parameters = parameters,
                        status = RoomStatus.WAITING.name,
                        battleMap = config.battleMap.name,
                        gameType = config.gameType.name,
                    ),
                ).await()
                claimedRoom = MatchmakingRoom(id, MatchmakingRoomState.WAITING)
            }
            currentCoroutineContext().ensureActive()
            return checkNotNull(claimedRoom)
        } catch (e: CancellationException) {
            claimedRoom?.let { room ->
                withContext(NonCancellable) {
                    runCatching { cancelRoom(room.id, uid) }.onFailure { Sentry.captureException(it) }
                }
            }
            throw e
        }
    }

    private suspend fun claimRoom(roomId: String, uid: String, parameters: String, gameType: GameType): MatchmakingRoom? {
        return rooms.child(roomId).transact { data ->
            val room = data.getValue(Room::class.java) ?: return@transact Transaction.success(data)
            when {
                room.status != RoomStatus.WAITING.name || room.parameters != parameters || room.gameType != gameType.name ||
                    room.player2Id.isNotEmpty() || room.player1Id.isEmpty() -> Transaction.abort()
                room.player1Id == uid -> Transaction.success(data)
                else -> data.write(room.copy(player2Id = uid, status = RoomStatus.TO_CONFIRM.name))
            }
        }?.toMatchmakingRoom(roomId, uid)
    }

    override suspend fun restoreRoom(roomId: String): MatchmakingRoom? =
        rooms.child(roomId).get().await().toMatchmakingRoom(roomId, requireUser())

    override suspend fun awaitOpponent(roomId: String): MatchmakingRoom? =
        observeRoom(roomId).first { it?.state != MatchmakingRoomState.WAITING }

    override suspend fun confirmPresence(roomId: String): MatchmakingRoom? {
        val uid = requireUser()
        return rooms.child(roomId).transact { data ->
            val room = data.getValue(Room::class.java) ?: return@transact Transaction.success(data)
            if (room.status !in listOf(RoomStatus.TO_CONFIRM.name, RoomStatus.FULL.name) ||
                room.player1Id.isEmpty() || room.player2Id.isEmpty()
            ) return@transact Transaction.abort()

            val updated = when (uid) {
                room.player1Id -> room.copy(player1Ready = true)
                room.player2Id -> room.copy(player2Ready = true)
                else -> return@transact Transaction.abort()
            }
            if (updated.player1Ready && updated.player2Ready) updated.status = RoomStatus.FULL.name
            data.write(updated)
        }?.toMatchmakingRoom(roomId, uid)
    }

    override suspend fun awaitConfirmation(roomId: String): MatchmakingRoom? =
        observeRoom(roomId).first { it == null || it.state != MatchmakingRoomState.MATCH_FOUND }
            ?.takeIf { it.state == MatchmakingRoomState.CONFIRMED }

    override suspend fun activateBattle(roomId: String): Boolean {
        val uid = requireUser()
        val ref = rooms.child(roomId)
        val room = ref.get().await().getValue(Room::class.java) ?: return false
        if (auth.uid != uid || room.toMatchmakingRoom(roomId, uid)?.state != MatchmakingRoomState.CONFIRMED) {
            return false
        }

        val gameType = room.gameType.toGameType() ?: return false
        if (gameType != playerData.playerData.value.gameType) return false
        if (gameType == GameType.SCORED) {
            val selection = checkNotNull(playerData.scoredSelection) { "No scored fleet selected" }
            val current = scoredBattles.loadFleet()
            check(current?.uid == uid && selection.uid == uid && selection.ships.isNotEmpty() &&
                selection.ships.all { (id, type) -> current.ships[id] == type }
            ) { "The selected scored fleet is no longer available" }
        }

        val isFirst = room.player1Id == uid
        playerData.startOnlineBattle(
            roomRef = ref,
            player = if (isFirst) Players.PLAYER1 else Players.PLAYER2,
            opponent = if (isFirst) Players.PLAYER2 else Players.PLAYER1,
            battleMap = room.battleMap.toBattleMap(),
            gameType = gameType,
        )
        return true
    }

    override suspend fun cancelRoom(roomId: String) {
        val uid = auth.uid ?: return
        cancelRoom(roomId, uid)
    }

    private suspend fun cancelRoom(roomId: String, uid: String) {
        rooms.child(roomId).transact { data ->
            val room = data.getValue(Room::class.java) ?: return@transact Transaction.success(data)
            if (uid !in listOf(room.player1Id, room.player2Id) ||
                room.status == RoomStatus.FULL.name || (room.player1Ready && room.player2Ready)
            ) return@transact Transaction.abort()
            data.value = null
            Transaction.success(data)
        }
    }

    private fun observeRoom(roomId: String): Flow<MatchmakingRoom?> = callbackFlow {
        val uid = requireUser()
        val roomRef = rooms.child(roomId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.toMatchmakingRoom(roomId, uid))
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        roomRef.addValueEventListener(listener)
        awaitClose { roomRef.removeEventListener(listener) }
    }

    private fun DataSnapshot.toMatchmakingRoom(id: String, uid: String): MatchmakingRoom? =
        getValue(Room::class.java)?.toMatchmakingRoom(id, uid)

    private fun Room.toMatchmakingRoom(id: String, uid: String): MatchmakingRoom? {
        if (uid != player1Id && uid != player2Id) return null
        val state = when {
            (status == RoomStatus.TO_CONFIRM.name || status == RoomStatus.FULL.name) &&
                player1Id.isNotEmpty() && player2Id.isNotEmpty() ->
                if (player1Ready && player2Ready) MatchmakingRoomState.CONFIRMED else MatchmakingRoomState.MATCH_FOUND
            status == RoomStatus.WAITING.name && player1Id == uid && player2Id.isEmpty() ->
                MatchmakingRoomState.WAITING
            else -> return null
        }
        return MatchmakingRoom(id, state)
    }

    private fun requireUser(): String = checkNotNull(auth.uid) { "Matchmaking requires an authenticated player" }

    private fun MutableData.write(room: Room): Transaction.Result {
        value = room
        return Transaction.success(this)
    }

    private suspend fun DatabaseReference.transact(
        change: (MutableData) -> Transaction.Result,
    ): DataSnapshot? = suspendCancellableCoroutine { continuation ->
        runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result = change(currentData)

            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                if (error == null) {
                    continuation.resume(currentData.takeIf { committed })
                } else {
                    continuation.resumeWithException(error.toException())
                }
            }
        }, false)
    }
}
