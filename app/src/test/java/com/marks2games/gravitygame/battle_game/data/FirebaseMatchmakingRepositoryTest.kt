package com.marks2games.gravitygame.battle_game.data

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.Query
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.data.model.enum_class.RoomStatus
import com.marks2games.gravitygame.battle_game.data.model.realtime_database.Room
import com.marks2games.gravitygame.battle_game.domain.MatchmakingRoom
import com.marks2games.gravitygame.battle_game.domain.MatchmakingRoomState
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseMatchmakingRepositoryTest {
    private val auth = mockk<FirebaseAuth> { every { uid } returns "me" }
    private val database = mockk<FirebaseDatabase>()
    private val root = mockk<DatabaseReference>()
    private val rooms = mockk<DatabaseReference>()
    private val playerData = SharedPlayerDataRepository()
    private val repository: FirebaseMatchmakingRepository

    init {
        every { database.reference } returns root
        every { root.child("rooms") } returns rooms
        repository = FirebaseMatchmakingRepository(auth, database, playerData, mockk())
    }

    @Test
    fun `room taken after the query is skipped`() = runBlocking {
        val taken = mockk<DatabaseReference>()
        val available = mockk<DatabaseReference>()
        every { rooms.child("taken") } returns taken
        every { rooms.child("available") } returns available
        val parameters = "TINY - FREE"
        val waiting = Room(player1Id = "opponent", parameters = parameters, status = RoomStatus.WAITING.name)
        val query = mockk<Query>()
        every { rooms.orderByChild("status").equalTo(RoomStatus.WAITING.name) } returns query
        val candidates = mockk<DataSnapshot> {
            every { children } returns listOf(snapshot("taken", waiting), snapshot("available", waiting))
        }
        every { query.get() } returns completed(candidates)

        val occupied = waiting.copy(player2Id = "someone", status = RoomStatus.TO_CONFIRM.name)
        val takenData = mockk<MutableData>(relaxed = true)
        every { takenData.getValue(Room::class.java) } returns occupied
        every { taken.runTransaction(any(), false) } answers {
            val handler = firstArg<Transaction.Handler>()
            handler.doTransaction(takenData)
            handler.onComplete(null, false, snapshot("taken", occupied))
        }

        val joined = waiting.copy(player2Id = "me", status = RoomStatus.TO_CONFIRM.name)
        val availableData = mockk<MutableData>(relaxed = true)
        every { availableData.getValue(Room::class.java) } returns waiting
        every { available.runTransaction(any(), false) } answers {
            val handler = firstArg<Transaction.Handler>()
            handler.doTransaction(availableData)
            handler.onComplete(null, true, snapshot("available", joined))
        }

        assertEquals(MatchmakingRoom("available", MatchmakingRoomState.MATCH_FOUND), repository.findOrCreateRoom())
        verify(exactly = 0) { takenData.value = any() }
        verify(exactly = 1) { availableData.value = joined }
        verify(exactly = 0) { rooms.push() }
    }

    @Test
    fun `confirmation marks the room full and hands the player role to the battle`() = runBlocking {
        val roomRef = mockk<DatabaseReference>()
        every { rooms.child("match") } returns roomRef
        val ready = Room(
            player1Id = "opponent",
            player2Id = "me",
            player1Ready = true,
            status = RoomStatus.TO_CONFIRM.name,
        )
        val full = ready.copy(player2Ready = true, status = RoomStatus.FULL.name)
        val data = mockk<MutableData>(relaxed = true)
        every { data.getValue(Room::class.java) } returns ready
        every { roomRef.runTransaction(any(), false) } answers {
            val handler = firstArg<Transaction.Handler>()
            handler.doTransaction(data)
            handler.onComplete(null, true, snapshot("match", full))
        }
        every { roomRef.get() } returns completed(snapshot("match", full))

        assertEquals(MatchmakingRoom("match", MatchmakingRoomState.CONFIRMED), repository.confirmPresence("match"))
        verify { data.value = full }
        assertTrue(repository.activateBattle("match"))
        val battle = playerData.playerData.value
        assertEquals(roomRef, battle.roomRef)
        assertEquals(Players.PLAYER2, battle.player)
        assertEquals(Players.PLAYER1, battle.opponent)
        assertTrue(battle.isOnline)
    }

    @Test
    fun `restoring a room requires membership`() = runBlocking {
        val roomRef = mockk<DatabaseReference>()
        every { rooms.child("other") } returns roomRef
        every { roomRef.get() } returns completed(
            snapshot("other", Room(player1Id = "opponent", status = RoomStatus.WAITING.name)),
        )

        assertNull(repository.restoreRoom("other"))
        assertNull(playerData.getRoomRef())
    }

    @Test
    fun `waiting for an opponent releases the Firebase listener`() = runBlocking {
        val roomRef = mockk<DatabaseReference>(relaxUnitFun = true)
        every { rooms.child("pending") } returns roomRef
        val joined = Room(player1Id = "me", player2Id = "opponent", status = RoomStatus.TO_CONFIRM.name)
        every { roomRef.addValueEventListener(any()) } answers {
            firstArg<ValueEventListener>().also { it.onDataChange(snapshot("pending", joined)) }
        }

        assertEquals(MatchmakingRoom("pending", MatchmakingRoomState.MATCH_FOUND), repository.awaitOpponent("pending"))
        verify(exactly = 1) { roomRef.removeEventListener(any<ValueEventListener>()) }
    }

    private fun snapshot(id: String, room: Room): DataSnapshot = mockk {
        every { key } returns id
        every { getValue(Room::class.java) } returns room
    }

    private fun completed(snapshot: DataSnapshot): Task<DataSnapshot> = mockk {
        every { isComplete } returns true
        every { isCanceled } returns false
        every { exception } returns null
        every { result } returns snapshot
    }
}
