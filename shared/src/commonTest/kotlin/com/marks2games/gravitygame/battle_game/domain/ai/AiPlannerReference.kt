package com.marks2games.gravitygame.battle_game.domain.ai

import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.battle_game.domain.Battlefield
import com.marks2games.gravitygame.battle_game.domain.TinyMapTopology
import com.marks2games.gravitygame.core.data.model.Cruiser
import com.marks2games.gravitygame.core.data.model.Destroyer
import com.marks2games.gravitygame.core.data.model.Ghost
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.core.data.model.Warper

internal data class PlannerBoard(val field: Battlefield, val locations: List<Location>)

internal object PlannerBoards {
    private val human = Players.PLAYER1
    private val ai = Players.PLAYER2

    fun opening(): PlannerBoard {
        val field = Battlefield(4, 0, 2, 5)
        val board = listOf(
            Location(0, listOf(1, 2), owner = ai, enemyShipList = stationed(
                0, Warper(0), Cruiser(1), Cruiser(2), Destroyer(3), Ghost(4)
            )),
            Location(1, listOf(0, 3)),
            Location(2, listOf(0, 3)),
            Location(3, listOf(1, 2, 4)),
            Location(4, listOf(3), owner = human, myShipList = stationed(4, Cruiser(0)))
        )
        return PlannerBoard(field, board)
    }

    fun warperCapture(): PlannerBoard {
        val field = Battlefield(40, 10, 2, 2)
        val board = listOf(
            Location(30, listOf(10, 40), myShipList = stationed(30, Cruiser(0))),
            Location(10, listOf(30), owner = ai, enemyShipList = stationed(10, Warper(0), Cruiser(1))),
            Location(40, listOf(30), owner = human)
        )
        return PlannerBoard(field, board)
    }

    fun homeDefense(): PlannerBoard {
        val field = Battlefield(3, 0, 3, 3)
        val board = listOf(
            Location(0, listOf(1), owner = ai, enemyShipList = stationed(0, Cruiser(0), Cruiser(1), Cruiser(2))),
            Location(1, listOf(0, 2)),
            Location(2, listOf(1, 3)),
            Location(3, listOf(2), owner = human, myShipList = stationed(3, Warper(0), Cruiser(1)))
        )
        return PlannerBoard(field, board)
    }

    fun hostileRoute(): PlannerBoard {
        val field = Battlefield(2, 0, 2, 2)
        val board = listOf(
            Location(0, listOf(1), owner = ai, enemyShipList = stationed(0, Cruiser(0))),
            Location(1, listOf(0, 2), owner = human, enemyShipList = stationed(1, Cruiser(1))),
            Location(2, listOf(1), owner = human, myShipList = stationed(2, Cruiser(0)))
        )
        return PlannerBoard(field, board)
    }

    fun emptyFleet() = PlannerBoard(TinyMapTopology.battlefield, TinyMapTopology.nodes.map { node ->
        val owner = when (node.id) {
            TinyMapTopology.battlefield.player1Base -> human
            TinyMapTopology.battlefield.player2Base -> ai
            else -> Players.NONE
        }
        Location(node.id, node.connections, owner = owner)
    })

    // P1 acts as the AI. The two cruiser IDs and the outgoing routes deliberately descend.
    fun directedTie() = PlannerBoard(Battlefield(10, 40, 2, 4), listOf(
        Location(10, listOf(30, 20), owner = Players.PLAYER1,
            enemyShipList = stationed(10, Cruiser(91), Cruiser(-7), Destroyer(64))),
        Location(30, listOf(40), myShipList = stationed(30, Ghost(-3)), myAcceptableLost = 3),
        Location(20, listOf(40), myShipList = stationed(20, Ghost(18)), myAcceptableLost = 3),
        Location(40, emptyList(), owner = Players.PLAYER2, myShipList = stationed(40, Cruiser(5)))
    ))

    private fun stationed(position: Int, vararg ships: Ship): List<Ship> =
        ships.map { it.withMovement(currentPosition = position, startingPosition = position) }
}

// Captured on Android at f0b1cbc before moving AiMovement into shared.
internal val androidPlannerReference = """
    opening EASY human=PLAYER1 ai=PLAYER2 seed=23 call=1
    0 PLAYER2 loss=1/6 mine=[] enemy=[2:CRUISER:0>0:false]
    1 NONE loss=1/1 mine=[] enemy=[1:CRUISER:0>1:true,3:DESTROYER:0>1:true]
    2 NONE loss=1/1 mine=[] enemy=[4:GHOST:0>2:true]
    3 NONE loss=1/1 mine=[] enemy=[0:WARPER:0>3:true]
    4 PLAYER1 loss=1/6 mine=[0:CRUISER:4>4:false] enemy=[]
    nextRandom=1194121809
    directedTie EASY human=PLAYER2 ai=PLAYER1 seed=19 call=1
    10 PLAYER1 loss=1/6 mine=[] enemy=[]
    30 NONE loss=3/1 mine=[-3:GHOST:30>30:false] enemy=[64:DESTROYER:10>30:true,-7:CRUISER:10>30:true]
    20 NONE loss=3/1 mine=[18:GHOST:20>20:false] enemy=[91:CRUISER:10>20:true]
    40 PLAYER2 loss=1/6 mine=[5:CRUISER:40>40:false] enemy=[]
    directedTie EASY human=PLAYER2 ai=PLAYER1 seed=19 call=2
    10 PLAYER1 loss=1/6 mine=[] enemy=[]
    30 NONE loss=3/1 mine=[-3:GHOST:30>30:false] enemy=[64:DESTROYER:10>30:true,91:CRUISER:10>30:true]
    20 NONE loss=3/1 mine=[18:GHOST:20>20:false] enemy=[-7:CRUISER:10>20:true]
    40 PLAYER2 loss=1/6 mine=[5:CRUISER:40>40:false] enemy=[]
    nextRandom=1210237819
    opening MEDIUM human=PLAYER1 ai=PLAYER2 seed=23 call=1
    0 PLAYER2 loss=1/6 mine=[] enemy=[3:DESTROYER:0>0:false,4:GHOST:0>0:false]
    1 NONE loss=1/1 mine=[] enemy=[1:CRUISER:0>1:true]
    2 NONE loss=1/1 mine=[] enemy=[2:CRUISER:0>2:true]
    3 NONE loss=1/1 mine=[] enemy=[0:WARPER:0>3:true]
    4 PLAYER1 loss=1/6 mine=[0:CRUISER:4>4:false] enemy=[]
    nextRandom=1292080044
    directedTie MEDIUM human=PLAYER2 ai=PLAYER1 seed=19 call=1
    10 PLAYER1 loss=1/6 mine=[] enemy=[64:DESTROYER:10>10:false]
    30 NONE loss=3/1 mine=[-3:GHOST:30>30:false] enemy=[91:CRUISER:10>30:true]
    20 NONE loss=3/1 mine=[18:GHOST:20>20:false] enemy=[-7:CRUISER:10>20:true]
    40 PLAYER2 loss=1/6 mine=[5:CRUISER:40>40:false] enemy=[]
    nextRandom=-918532087
    opening HARD human=PLAYER1 ai=PLAYER2 seed=23 call=1
    0 PLAYER2 loss=1/6 mine=[] enemy=[3:DESTROYER:0>0:false,4:GHOST:0>0:false]
    1 NONE loss=1/1 mine=[] enemy=[1:CRUISER:0>1:true]
    2 NONE loss=1/1 mine=[] enemy=[2:CRUISER:0>2:true]
    3 NONE loss=1/1 mine=[] enemy=[0:WARPER:0>3:true]
    4 PLAYER1 loss=1/6 mine=[0:CRUISER:4>4:false] enemy=[]
    nextRandom=1292080044
    directedTie HARD human=PLAYER2 ai=PLAYER1 seed=19 call=1
    10 PLAYER1 loss=1/6 mine=[] enemy=[64:DESTROYER:10>10:false]
    30 NONE loss=3/1 mine=[-3:GHOST:30>30:false] enemy=[91:CRUISER:10>30:true]
    20 NONE loss=3/1 mine=[18:GHOST:20>20:false] enemy=[-7:CRUISER:10>20:true]
    40 PLAYER2 loss=1/6 mine=[5:CRUISER:40>40:false] enemy=[]
    nextRandom=-918532087
    warperCapture MEDIUM human=PLAYER1 ai=PLAYER2 seed=23 call=1
    30 NONE loss=1/1 mine=[0:CRUISER:30>30:false] enemy=[]
    10 PLAYER2 loss=1/6 mine=[] enemy=[1:CRUISER:10>10:false]
    40 PLAYER1 loss=1/6 mine=[] enemy=[0:WARPER:10>40:true]
    nextRandom=1292080044
    homeDefense HARD human=PLAYER1 ai=PLAYER2 seed=23 call=1
    0 PLAYER2 loss=1/6 mine=[] enemy=[1:CRUISER:0>0:false,2:CRUISER:0>0:false]
    1 NONE loss=1/1 mine=[] enemy=[0:CRUISER:0>1:true]
    2 NONE loss=1/1 mine=[] enemy=[]
    3 PLAYER1 loss=1/6 mine=[0:WARPER:3>3:false,1:CRUISER:3>3:false] enemy=[]
    nextRandom=1292080044
    hostileRoute HARD human=PLAYER1 ai=PLAYER2 seed=23 call=1
    0 PLAYER2 loss=1/6 mine=[] enemy=[0:CRUISER:0>0:false]
    1 PLAYER1 loss=1/1 mine=[] enemy=[1:CRUISER:1>1:false]
    2 PLAYER1 loss=1/6 mine=[0:CRUISER:2>2:false] enemy=[]
    nextRandom=1292080044
    emptyFleet EASY human=PLAYER1 ai=PLAYER2 seed=19 call=1
    0 PLAYER1 loss=1/6 mine=[] enemy=[]
    1 NONE loss=1/1 mine=[] enemy=[]
    2 NONE loss=1/1 mine=[] enemy=[]
    3 NONE loss=1/1 mine=[] enemy=[]
    4 NONE loss=1/1 mine=[] enemy=[]
    5 NONE loss=1/1 mine=[] enemy=[]
    6 NONE loss=1/1 mine=[] enemy=[]
    7 PLAYER2 loss=1/6 mine=[] enemy=[]
    nextRandom=-918532087
""".trimIndent()

