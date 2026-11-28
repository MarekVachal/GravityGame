package com.marks2games.gravitygame.battle_game.ui.utils

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.battle_game.data.model.FleetMove
import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.data.model.enum_class.Players
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.battle_game.ui.screens.battleMapScreen.BattleViewModel

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MapBox(
    modifier: Modifier = Modifier,
    battleModel: BattleViewModel,
    locationList: List<Location>,
    location: Int,
    planetImage: Int
) {

    Box(
        modifier = modifier
            .size(battleModel.battleMap.boxSize)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        battleModel.onDragStart(offset = offset, location = location)
                    },
                    onDragEnd = {
                        battleModel.onDragEnd()
                    },
                    onDrag = { change, dragAmount ->
                        battleModel.onDrag(dragAmount = dragAmount)
                        change.consume()
                    }
                )
            }
            .onGloballyPositioned { coordinates ->
        battleModel.createMapBoxPosition(location, coordinates.boundsInWindow())
            }
            .combinedClickable(
                onClick = {
                    battleModel.showLocationInfoDialog(true)
                    battleModel.setLocationForInfo(location = location)
                },
                onLongClick = {
                    battleModel.checkToShowBattleInfo(location = location)
                }

            )
            .border(
                BorderStroke(
                    2.dp,
                    if (locationList[location].accessible) {
                        Color.Green
                    } else {
                        Color.Unspecified
                    }
                ), shape = CircleShape
            )
    ) {
        PlanetImage(
            image = planetImage,
            myContentDescription = "location$location",
            battleModel = battleModel,
            modifier = Modifier.align(Alignment.Center)
        )

        BattleIconShow(
            location = location,
            locationList = locationList,
            battleModel = battleModel,
            modifier = Modifier.align(Alignment.Center)
        )

        AcceptableLost(
            location = location,
            locationList = locationList,
            modifier = Modifier
                .clip(shape = CircleShape)
                .align(Alignment.BottomCenter)
        )
        if (battleModel.isMyLocation(locationList[location].owner) == true) {
            PlanetFlag(
                image = R.drawable.flag_player1,
                myContentDescription = "Location$location flag",
                battleModel = battleModel,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
        if (battleModel.isMyLocation(locationList[location].owner) == false) {
            PlanetFlag(
                image = R.drawable.flag_player2,
                myContentDescription = "Location$location flag",
                battleModel = battleModel,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
        //Enemy Ships
        ArmyInfo(
            modifier = Modifier.align(if (battleModel.getPlayer() == Players.PLAYER1) Alignment.CenterEnd else Alignment.CenterStart) /*Alignment.CenterEnd*/,
            numberCruisers = locationList[location].countEnemyShipsByType(ShipType.CRUISER),
            numberDestroyers = locationList[location].countEnemyShipsByType(ShipType.DESTROYER),
            numberGhosts = locationList[location].countEnemyShipsByType(ShipType.GHOST),
            numberWarpers = locationList[location].countEnemyShipsByType(ShipType.WARPER),
            locationList = locationList,
            location = location,
            isForEnemy = true,
            battleModel = battleModel
        )
        //My Ships
        ArmyInfo(
            modifier = Modifier.align(if (battleModel.getPlayer() == Players.PLAYER1) Alignment.CenterStart else Alignment.CenterEnd),//
            numberCruisers = locationList[location].countShipsByType(ShipType.CRUISER),
            numberDestroyers = locationList[location].countShipsByType(ShipType.DESTROYER),
            numberGhosts = locationList[location].countShipsByType(ShipType.GHOST),
            numberWarpers = locationList[location].countShipsByType(ShipType.WARPER),
            locationList = locationList,
            location = location,
            isForEnemy = false,
            battleModel = battleModel
        )
    }
}

@Composable
fun MovementRecordOnLine(
    modifier: Modifier = Modifier,
    battleModel: BattleViewModel,
    location1: Int,
    location2: Int,
    myRecord: List<FleetMove>,
    //enemyRecord: List<Ship>
){
    val ships = myRecord.filter { move ->
        (move.start == location1 && move.destination == location2) ||
            (move.start == location2 && move.destination == location1)
    }.flatMap { it.ships }
    val cruisers = ships.count { it.type == ShipType.CRUISER }
    val destroyers = ships.count { it.type == ShipType.DESTROYER }
    val ghost = ships.count { it.type == ShipType.GHOST }
    val warper = ships.count { it.type == ShipType.WARPER }
    val myRecordBoolean = ships.isNotEmpty()
    if(myRecordBoolean /*|| enemyRecordBoolean */ ){
        Row(
            modifier = modifier.wrapContentSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ){
            //if (myRecordBoolean){
                Card(
                    modifier = modifier,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                ){
                    Column (
                        modifier = modifier.padding(4.dp)
                    ){
                        if(cruisers != 0) ArmyInfoRow(shipNumber = cruisers, shipType = ShipType.CRUISER, battleModel = battleModel)
                        if(destroyers != 0) ArmyInfoRow(shipNumber = destroyers, shipType = ShipType.DESTROYER, battleModel = battleModel)
                        if(ghost != 0) ArmyInfoRow(shipNumber = ghost, shipType = ShipType.GHOST, battleModel = battleModel)
                        if(warper != 0) ArmyInfoRow(shipNumber = warper, shipType = ShipType.WARPER, battleModel = battleModel)
                    }
                }
            //}
            /*
            if(myRecordBoolean && enemyRecordBoolean){
                Spacer(modifier = Modifier.size(4.dp))
            }
            if (enemyRecordBoolean){
                Card(
                    modifier = modifier,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ){
                    Column (
                        modifier = modifier.padding(4.dp)
                    ){
                        if(enemyCruisers != 0) ArmyInfoRow(shipNumber = enemyCruisers, shipType = ShipType.CRUISER, battleModel = battleModel)
                        if(enemyDestroyers != 0) ArmyInfoRow(shipNumber = enemyDestroyers, shipType = ShipType.DESTROYER, battleModel = battleModel)
                        if(enemyGhost != 0) ArmyInfoRow(shipNumber = enemyGhost, shipType = ShipType.GHOST, battleModel = battleModel)
                        if(enemyWarper != 0) ArmyInfoRow(shipNumber = enemyWarper, shipType = ShipType.WARPER, battleModel = battleModel)
                    }
                }
            }

             */
        }

    }
}

@Composable
private fun BattleIconShow(
    location: Int,
    locationList: List<Location>,
    battleModel: BattleViewModel,
    modifier: Modifier = Modifier
){
    if (locationList[location].wasBattleHere){
        Box (
            modifier = modifier
        ){
            Image(
                painter = painterResource(id = R.drawable.explosion),
                contentDescription = "Explosion icon",
                modifier = Modifier.size(battleModel.battleMap.explosionSize)
            )
        }
    }
}


@Composable
private fun AcceptableLost(
    location: Int,
    locationList: List<Location>,
    modifier: Modifier = Modifier
) {
    if (locationList[location].myShipList.isNotEmpty()) {
        Card(
            modifier = modifier
        ) {
            Text(
                text = locationList[location].myAcceptableLost.toString(),
                modifier = modifier.padding(2.dp)
            )
        }
    }
}


@Composable
private fun PlanetFlag(
    image: Int,
    myContentDescription: String,
    battleModel: BattleViewModel,
    modifier: Modifier = Modifier
) {
    Image(
        painterResource(image),
        contentDescription = myContentDescription,
        modifier = modifier
            .size(battleModel.battleMap.flagSize)
    )
}

@Composable
private fun PlanetImage(
    image: Int,
    myContentDescription: String,
    battleModel: BattleViewModel,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(image),
        contentDescription = myContentDescription,
        modifier = modifier
            .size(battleModel.battleMap.planetSize)
    )
}

@Composable
private fun ArmyInfoRow(
    modifier: Modifier = Modifier,
    shipNumber: Int,
    shipType: ShipType,
    battleModel: BattleViewModel
) {
    Row {
        Image(
            painter = painterResource(
                battleModel.getShipImage(shipType = shipType)
            ),
            contentDescription = "Ship icon",
            modifier = modifier
                .size(18.dp)
        )
        Text(
            text = shipNumber.toString()
        )
    }
}

@Composable
private fun ArmyInfo(
    modifier: Modifier = Modifier,
    numberCruisers: Int,
    numberDestroyers: Int,
    numberGhosts: Int,
    numberWarpers: Int,
    locationList: List<Location>,
    location: Int,
    isForEnemy: Boolean,
    battleModel: BattleViewModel
) {

    val shipList = if (isForEnemy) locationList[location].enemyShipList else locationList[location].myShipList

    if (shipList.isNotEmpty()) {
        Card(
            modifier = modifier
        ) {
            Column(
                modifier = Modifier.padding(4.dp)
            ) {
                listOf(
                    ShipType.CRUISER to numberCruisers,
                    ShipType.DESTROYER to numberDestroyers,
                    ShipType.GHOST to numberGhosts,
                    ShipType.WARPER to numberWarpers
                ).forEach { (shipType, shipNumber) ->
                    if (shipList.any { it.type == shipType }) {
                        ArmyInfoRow(
                            modifier = modifier,
                            shipNumber = shipNumber,
                            shipType = shipType,
                            battleModel = battleModel
                        )
                    }
                }
            }
        }
    }
}