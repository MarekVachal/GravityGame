package com.marks2games.gravitygame.building_game.data.model

/**
 * Position on the globe in degrees. Longitude 0 faces the initial camera, positive
 * longitude points right and positive latitude points down in the initial view.
 */
data class DistrictGlobePosition(val longitude: Float, val latitude: Float)

data class DistrictConfig(
    val id: String,
    val posX: Float,
    val posY: Float,
    val connections: List<String>,
    // When absent, the globe derives a position from the existing 2D layout.
    val globePosition: DistrictGlobePosition? = null,
)

// Project the eight vertices of the cube graph onto the globe.
private const val cubeLatitude = 35.26439f

val smallPlanetDistrictNodes = listOf(
    DistrictConfig(
        id = "0",
        posX = 0.1f,
        posY = 0.55f,
        connections = listOf("1", "2", "3"),
        globePosition = DistrictGlobePosition(-45f, -cubeLatitude)
    ),
    DistrictConfig(
        id = "1",
        posX = 0.4f,
        posY = 1.0f,
        connections = listOf("0", "4", "5"),
        globePosition = DistrictGlobePosition(-45f, cubeLatitude)
    ),
    DistrictConfig(
        id = "2",
        posX = 0.4f,
        posY = 0.55f,
        connections = listOf("0", "6", "4"),
        globePosition = DistrictGlobePosition(45f, -cubeLatitude)
    ),
    DistrictConfig(
        id = "3",
        posX = 0.4f,
        posY = 0.1F,
        connections = listOf("0", "6", "5"),
        globePosition = DistrictGlobePosition(-135f, -cubeLatitude)
    ),
    DistrictConfig(
        id = "4",
        posX = 0.7f,
        posY = 1.0f,
        connections = listOf("1", "7", "2"),
        globePosition = DistrictGlobePosition(45f, cubeLatitude)
    ),
    DistrictConfig(
        id = "5",
        posX = 0.7f,
        posY = 0.1f,
        connections = listOf("1", "3", "7"),
        globePosition = DistrictGlobePosition(-135f, cubeLatitude)
    ),
    DistrictConfig(
        id = "6",
        posX = 0.7f,
        posY = 0.55f,
        connections = listOf("2", "7", "3"),
        globePosition = DistrictGlobePosition(135f, -cubeLatitude)
    ),
    DistrictConfig(
        id = "7",
        posX = 1.0f,
        posY = 0.55f,
        connections = listOf("6", "5", "4"),
        globePosition = DistrictGlobePosition(135f, cubeLatitude)
    )
)

// Icosahedron vertices. Every configured connection follows one of its edges.
val mediumPlanetDistrictNodes = listOf(
    DistrictConfig(
        id = "0",
        posX = 0.55f,
        posY = 0.1f,
        connections = listOf("1", "2", "3", "4", "5"),
        globePosition = DistrictGlobePosition(0f, -37.37737f)
    ),
    DistrictConfig(
        id = "1",
        posX = 0.55f,
        posY = 0.4f,
        connections = listOf("0","7", "2", "3", "6"),
        globePosition = DistrictGlobePosition(-33.48801f, 17.66981f)
    ),
    DistrictConfig(
        id = "2",
        posX = 0.775f,
        posY = 0.4f,
        connections = listOf("0","1", "4", "6", "8"),
        globePosition = DistrictGlobePosition(33.48801f, 17.66981f)
    ),
    DistrictConfig(
        id = "3",
        posX = 0.325f,
        posY = 0.4f,
        connections = listOf("0","1", "5", "9", "7"),
        globePosition = DistrictGlobePosition(-77.56372f, -29.41445f)
    ),
    DistrictConfig(
        id = "4",
        posX = 1.0f,
        posY = 0.4f,
        connections = listOf("0", "2", "8", "10", "5"),
        globePosition = DistrictGlobePosition(77.56372f, -29.41445f)
    ),
    DistrictConfig(
        id = "5",
        posX = 0.1f,
        posY = 0.4f,
        connections = listOf("0", "3", "9", "4", "10"),
        globePosition = DistrictGlobePosition(180f, -79.18768f)
    ),
    DistrictConfig(
        id = "6",
        posX = 0.55f,
        posY = 0.7f,
        connections = listOf("1", "2", "8", "11", "7"),
        globePosition = DistrictGlobePosition(0f, 79.18768f)
    ),
    DistrictConfig(
        id = "7",
        posX = 0.325f,
        posY = 0.7f,
        connections = listOf("3","1", "6", "9", "11"),
        globePosition = DistrictGlobePosition(-102.43628f, 29.41445f)
    ),
    DistrictConfig(
        id = "8",
        posX = 0.775f,
        posY = 0.7f,
        connections = listOf("2","4", "10", "11", "6"),
        globePosition = DistrictGlobePosition(102.43628f, 29.41445f)
    ),
    DistrictConfig(
        id = "9",
        posX = 0.1f,
        posY = 0.7f,
        connections = listOf("5","3", "7", "10", "11"),
        globePosition = DistrictGlobePosition(-146.51199f, -17.66981f)
    ),
    DistrictConfig(
        id = "10",
        posX = 1.0f,
        posY = 0.7f,
        connections = listOf("4","5", "9", "8", "11"),
        globePosition = DistrictGlobePosition(146.51199f, -17.66981f)
    ),
    DistrictConfig(
        id = "11",
        posX = 0.55f,
        posY = 1.0f,
        connections = listOf("9","7", "6", "8", "10"),
        globePosition = DistrictGlobePosition(180f, 37.37737f)
    )
)

// Dodecahedron vertices. Every configured connection follows one of its edges.
val largePlanetDistrictNodes = listOf(
    DistrictConfig(
        id = "0",
        posX = 0.46f,
        posY = 0.1f,
        connections = listOf("1", "2", "3"),
        globePosition = DistrictGlobePosition(0f, -37.37737f)
    ),
    DistrictConfig(
        id = "1",
        posX = 0.46f,
        posY = 0.28f,
        connections = listOf("0", "7", "4"),
        globePosition = DistrictGlobePosition(36f, -10.81232f)
    ),
    DistrictConfig(
        id = "2",
        posX = 0.82f,
        posY = 0.28f,
        connections = listOf("0", "5", "8"),
        globePosition = DistrictGlobePosition(-36f, -10.81232f)
    ),
    DistrictConfig(
        id = "3",
        posX = 0.1f,
        posY = 0.28f,
        connections = listOf("0", "6", "9"),
        globePosition = DistrictGlobePosition(0f, -79.18768f)
    ),
    DistrictConfig(
        id = "4",
        posX = 0.46f,
        posY = 0.46f,
        connections = listOf("1", "5", "10"),
        globePosition = DistrictGlobePosition(24.18141f, 29.41445f)
    ),
    DistrictConfig(
        id = "5",
        posX = 0.64f,
        posY = 0.46f,
        connections = listOf("4", "2", "11"),
        globePosition = DistrictGlobePosition(-24.18141f, 29.41445f)
    ),
    DistrictConfig(
        id = "6",
        posX = 0.1f,
        posY = 0.46f,
        connections = listOf("3", "12", "7"),
        globePosition = DistrictGlobePosition(108f, -52.62263f)
    ),
    DistrictConfig(
        id = "7",
        posX = 0.28f,
        posY = 0.46f,
        connections = listOf("6", "1", "13"),
        globePosition = DistrictGlobePosition(78.64537f, -17.66981f)
    ),
    DistrictConfig(
        id = "8",
        posX = 0.82f,
        posY = 0.46f,
        connections = listOf("2", "9", "14"),
        globePosition = DistrictGlobePosition(-78.64537f, -17.66981f)
    ),
    DistrictConfig(
        id = "9",
        posX = 1.0f,
        posY = 0.46f,
        connections = listOf("8", "15", "3"),
        globePosition = DistrictGlobePosition(-108f, -52.62263f)
    ),
    DistrictConfig(
        id = "10",
        posX = 0.46f,
        posY = 0.64f,
        connections = listOf("13", "16", "4"),
        globePosition = DistrictGlobePosition(72f, 52.62263f)
    ),
    DistrictConfig(
        id = "11",
        posX = 0.64f,
        posY = 0.64f,
        connections = listOf("5", "16", "14"),
        globePosition = DistrictGlobePosition(-72f, 52.62263f)
    ),
    DistrictConfig(
        id = "12",
        posX = 0.1f,
        posY = 0.64f,
        connections = listOf("6", "15", "17"),
        globePosition = DistrictGlobePosition(155.81859f, -29.41445f)
    ),
    DistrictConfig(
        id = "13",
        posX = 0.28f,
        posY = 0.64f,
        connections = listOf("7", "17", "10"),
        globePosition = DistrictGlobePosition(101.35463f, 17.66981f)
    ),
    DistrictConfig(
        id = "14",
        posX = 0.82f,
        posY = 0.64f,
        connections = listOf("8", "11", "18"),
        globePosition = DistrictGlobePosition(-101.35463f, 17.66981f)
    ),
    DistrictConfig(
        id = "15",
        posX = 1.0f,
        posY = 0.64f,
        connections = listOf("12", "9", "18"),
        globePosition = DistrictGlobePosition(-155.81859f, -29.41445f)
    ),
    DistrictConfig(
        id = "16",
        posX = 0.64f,
        posY = 0.82f,
        connections = listOf("11", "10", "19"),
        globePosition = DistrictGlobePosition(180f, 79.18768f)
    ),
    DistrictConfig(
        id = "17",
        posX = 0.28f,
        posY = 0.82f,
        connections = listOf("12", "13", "19"),
        globePosition = DistrictGlobePosition(144f, 10.81232f)
    ),
    DistrictConfig(
        id = "18",
        posX = 1.0f,
        posY = 0.82f,
        connections = listOf("14", "15", "19"),
        globePosition = DistrictGlobePosition(-144f, 10.81232f)
    ),
    DistrictConfig(
        id = "19",
        posX = 0.64f,
        posY = 1.0f,
        connections = listOf("17", "16", "18"),
        globePosition = DistrictGlobePosition(180f, 37.37737f)
    ),
)