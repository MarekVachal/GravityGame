package com.marks2games.gravitygame.building_game.data.model

import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import java.math.BigInteger

data class Empire(
    val hasLaunched: Boolean = false,
    val research: Int = 0,
    val tradePower: Int = 0,
    val army: Int = 0,
    val expeditions: Int = 0,
    val credits: BigInteger = BigInteger.ZERO,
    val planets: List<Planet>,
    val planetsCount: Int = planets.size,
    val actions: List<Action> = emptyList(),
    val transports: List<Transport> = emptyList(),
    val empireResourcesPossibleIncome: EmpireResources = EmpireResources(),
    val borderForNewPlanet: Int,
    val turns: Int = 0,
    val lastGetPlanet: PlanetType,
    val technologies: List<Technology> = createAllTechnologies(),
    val trade: Trade = Trade(),
    val fleet: Map<Int, ShipType> = emptyMap(),
    // Negative IDs keep empire ships distinct from legacy ships identified by planet ID.
    val nextFleetShipId: Int = -1,
){
    val tradeCapacity: Long get() = 50L * planetsCount

    fun withPlanetName(planetId: Int, name: String): Empire =
        copy(planets = planets.map { if (it.id == planetId) it.copy(name = name) else it })

    fun toMap(): Map<String, Any?> = mapOf(
        Resource.RESEARCH.name to research,
        Resource.TRADE_POWER.name to tradePower,
        Resource.ARMY.name to army,
        Resource.EXPEDITIONS.name to expeditions,
        Resource.CREDITS.name to (credits.toString().toLongOrNull() ?: credits.toString()),
        "trade" to trade.toMap(),
        "fleet" to fleet.toFleetDocument(),
        "nextFleetShipId" to nextFleetShipId,
        "planetsCount" to planetsCount,
        "actions" to actions.map { it.toMap() },
        "transports" to transports.map { it.toMap() },
        "borderForNewPlanet" to borderForNewPlanet,
        "turns" to turns,
        "lastGetPlanet" to lastGetPlanet.name,
        "technologies" to technologies.toFirebaseMap()
    )

    companion object {
        internal fun fleetFromDocument(value: Any?): Map<Int, ShipType> =
            (value as? Map<*, *>)?.entries.orEmpty().mapNotNull { (key, value) ->
                val id = (key as? String)?.toIntOrNull()?.takeIf { it < 0 } ?: return@mapNotNull null
                val type = ShipType.entries.firstOrNull { it.name == value } ?: return@mapNotNull null
                id to type
            }.toMap()

        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any>): Empire {
            val actions = (map["actions"] as? List<Map<String, Any>>)
                ?.map { Action.fromMap(it) } ?: emptyList()

            val transports = (map["transports"] as? List<Map<String, Any>>)
                ?.map { Transport.fromMap(it) } ?: emptyList()

            val planetTypeName = map["lastGetPlanet"] as? String ?: "Small"
            val lastGetPlanet = when (planetTypeName) {
                SmallPlanet.name -> SmallPlanet
                MediumPlanet.name -> MediumPlanet
                LargePlanet.name -> LargePlanet
                else -> SmallPlanet
            }
            val techsMap = map["technologies"] as? Map<String, Map<String, Any>> ?: emptyMap()
            val technologies = technologiesFromFirebaseMap(techsMap)

            val fleet = fleetFromDocument(map["fleet"])
            val nextFleetShipId = minOf(
                (map["nextFleetShipId"] as? Number)?.toInt() ?: -1,
                (fleet.keys.minOrNull() ?: 0) - 1,
            )

            return Empire(
                fleet = fleet,
                nextFleetShipId = nextFleetShipId,
                research = (map[Resource.RESEARCH.name] as? Number)?.toInt() ?: 0,
                tradePower = (map[Resource.TRADE_POWER.name] as? Number)?.toInt() ?: 0,
                army = (map[Resource.ARMY.name] as? Number)?.toInt() ?: 0,
                expeditions = (map[Resource.EXPEDITIONS.name] as? Number)?.toInt() ?: 0,
                credits = map[Resource.CREDITS.name]?.toString()?.toBigIntegerOrNull() ?: BigInteger.ZERO,
                trade = Trade.fromMap(map["trade"] as? Map<*, *> ?: emptyMap<String, Int>()),
                actions = actions,
                transports = transports,
                borderForNewPlanet = (map["borderForNewPlanet"] as? Long)?.toInt() ?: 1000,
                turns = (map["turns"] as? Long)?.toInt() ?: 0,
                lastGetPlanet = lastGetPlanet,
                planets = emptyList(),
                planetsCount = (map["planetsCount"] as Number?)?.toInt()?: 1,
                technologies = technologies
            )
        }
    }
}

internal fun Map<Int, ShipType>.toFleetDocument(): Map<String, String> =
    entries.associate { (id, type) -> id.toString() to type.name }