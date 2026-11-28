package com.marks2games.gravitygame.core.data.model

import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType

data class ShipMovement(
    val currentPosition: Int? = null,
    val startingPosition: Int? = null,
    val hasMoved: Boolean = false,
)

sealed class Ship {
    abstract val id: Int
    abstract val name: String
    abstract val nameId: Int
    abstract val type: ShipType
    abstract val firepower: Int
    abstract val hp: Int
    abstract val priority: Int
    abstract val descriptionId: Int
    abstract val maintenanceCost: Int
    abstract val movement: ShipMovement

    val currentPosition: Int? get() = movement.currentPosition
    val startingPosition: Int? get() = movement.startingPosition
    val hasMoved: Boolean get() = movement.hasMoved

    fun withMovement(
        currentPosition: Int? = this.currentPosition,
        startingPosition: Int? = this.startingPosition,
        hasMoved: Boolean = this.hasMoved,
    ): Ship {
        val updated = ShipMovement(currentPosition, startingPosition, hasMoved)
        return when (this) {
            is Cruiser -> copy(movement = updated)
            is Destroyer -> copy(movement = updated)
            is Ghost -> copy(movement = updated)
            is Warper -> copy(movement = updated)
        }
    }
}

data class Cruiser(
    override val id: Int,
    override val movement: ShipMovement = ShipMovement(),
) : Ship() {
    override val name = R.string.cruiser.toString()
    override val nameId = R.string.cruiser
    override val type = ShipType.CRUISER
    override val firepower = 1
    override val hp = 10
    override val priority = 4
    override val maintenanceCost: Int = 20
    override val descriptionId = R.string.cruiserInfo
}

data class Destroyer(
    override val id: Int,
    override val movement: ShipMovement = ShipMovement(),
) : Ship() {
    override val name = R.string.destroyer.toString()
    override val nameId = R.string.destroyer
    override val type = ShipType.DESTROYER
    override val firepower = 2
    override val hp = 10
    override val priority = 3
    override val maintenanceCost: Int = 20
    override val descriptionId = R.string.destroyerInfo
}

data class Ghost(
    override val id: Int,
    override val movement: ShipMovement = ShipMovement(),
) : Ship() {
    override val name = R.string.ghost.toString()
    override val nameId = R.string.ghost
    override val type = ShipType.GHOST
    override val firepower = 1
    override val hp = 5
    override val priority = 2
    override val maintenanceCost: Int = 20
    override val descriptionId = R.string.ghostInfo
}

data class Warper(
    override val id: Int,
    override val movement: ShipMovement = ShipMovement(),
) : Ship() {
    override val name = R.string.warper.toString()
    override val nameId = R.string.warper
    override val type = ShipType.WARPER
    override val firepower = 2
    override val hp = 1
    override val priority = 1
    override val maintenanceCost: Int = 40
    override val descriptionId = R.string.warperInfo
}

val mapOfShips = mapOf(ShipType.CRUISER to Cruiser(0), ShipType.DESTROYER to Destroyer(0), ShipType.GHOST to Ghost(0), ShipType.WARPER to Warper(0))
