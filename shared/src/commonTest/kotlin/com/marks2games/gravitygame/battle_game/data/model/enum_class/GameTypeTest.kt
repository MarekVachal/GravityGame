package com.marks2games.gravitygame.battle_game.data.model.enum_class

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameTypeTest {
    @Test
    fun persistedNamesRoundTrip() {
        assertEquals(listOf("FREE", "SCORED"), GameType.entries.map { it.name })
        assertEquals(GameType.FREE, "FREE".toGameType())
        assertEquals(GameType.SCORED, "SCORED".toGameType())
    }

    @Test
    fun invalidWireValuesReturnNull() {
        for (value in listOf("UNKNOWN", "", "free", "Scored", " FREE", "SCORED ")) {
            assertNull(value.toGameType(), "Unexpected game type for '$value'")
        }
    }

    @Test
    fun missingWireFieldPropagatesNullAtTheCallSite() {
        val fields = emptyMap<String, String>()
        assertNull(fields["gameType"]?.toGameType())
    }
}
