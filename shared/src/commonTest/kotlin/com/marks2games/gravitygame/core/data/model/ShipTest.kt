package com.marks2games.gravitygame.core.data.model

import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class ShipTest {
    @Test
    fun shipCataloguePreservesWireNamesAndAttributes() {
        val ships = mapOfShips.values.toList()
        assertEquals(listOf("CRUISER", "DESTROYER", "GHOST", "WARPER"), ShipType.entries.map { it.name })
        assertEquals(ShipType.entries.toList(), mapOfShips.keys.toList())
        assertEquals(ShipType.entries.toList(), ships.map { it.type })
        assertEquals(listOf(Cruiser(0), Destroyer(0), Ghost(0), Warper(0)), ships)
        assertEquals(listOf(10, 10, 5, 1), ships.map { it.hp })
        assertEquals(listOf(1, 2, 1, 2), ships.map { it.firepower })
        assertEquals(listOf(4, 3, 2, 1), ships.map { it.priority })
        assertEquals(listOf(20, 20, 20, 40), ships.map { it.maintenanceCost })
    }

    @Test
    fun movementCopyPreservesPersistentIdentityAndUnspecifiedFields() {
        val ships = listOf(Cruiser(-7), Destroyer(42), Ghost(-3), Warper(9))
        val expectedIds = listOf(-7, 42, -3, 9)
        for ((ship, id) in ships.zip(expectedIds)) {
            val deployed = ship.withMovement(currentPosition = 3, startingPosition = 1, hasMoved = true)
            assertEquals(id, deployed.id)
            assertEquals(ship::class, deployed::class)
            assertEquals(ShipMovement(3, 1, true), deployed.movement)
            assertEquals(ShipMovement(null, null, false), ship.movement)
            assertNotEquals(ship, deployed)
            assertEquals(deployed, deployed.withMovement())
            val cleared = deployed.withMovement(currentPosition = null)
            assertNull(cleared.currentPosition)
            assertEquals(1, cleared.startingPosition)
            assertEquals(true, cleared.hasMoved)
            assertEquals(ship, deployed.withMovement(null, null, false))
        }
    }
}
