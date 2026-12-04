package com.marks2games.gravitygame.battle_game.data.model.realtime_database

import com.google.firebase.database.core.utilities.encoding.CustomClassMapper
import org.junit.Assert.assertEquals
import org.junit.Test

class DeploymentWireTest {
    @Test
    fun firebaseMapperReadsAndWritesTheExistingDeploymentShape() {
        val wire = mapOf(
            "acceptableLost" to listOf(mapOf("locationId" to 4, "lostValue" to 2)),
            "simplifiedShipList" to listOf(
                mapOf("id" to -12, "startingPosition" to 4, "currentPosition" to 1, "shipType" to "CRUISER"),
                mapOf("id" to -41, "startingPosition" to 4, "currentPosition" to 4, "shipType" to "CRUISER"),
            ),
        )
        val expected = SimplifiedMove(listOf(AcceptableLost(4, 2)), listOf(
            SimplifiedShip(-12, 1, 4, "CRUISER"),
            SimplifiedShip(-41, 4, 4, "CRUISER"),
        ))

        assertEquals(expected, CustomClassMapper.convertToCustomClass(wire, SimplifiedMove::class.java))
        assertEquals(wire, CustomClassMapper.convertToPlainJavaTypes(expected))
    }

    @Test
    fun absentFieldsUseExistingDefaults() {
        val empty = emptyMap<String, Any>()
        assertEquals(SimplifiedMove(), CustomClassMapper.convertToCustomClass(empty, SimplifiedMove::class.java))
        assertEquals(AcceptableLost(), CustomClassMapper.convertToCustomClass(empty, AcceptableLost::class.java))
        assertEquals(SimplifiedShip(0, null, null, ""), CustomClassMapper.convertToCustomClass(empty, SimplifiedShip::class.java))
    }
}
