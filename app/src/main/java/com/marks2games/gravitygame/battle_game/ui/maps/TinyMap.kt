package com.marks2games.gravitygame.battle_game.ui.maps

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.battle_game.data.model.FleetMove
import com.marks2games.gravitygame.battle_game.data.model.Location
import com.marks2games.gravitygame.battle_game.domain.TinyMapTopology
import com.marks2games.gravitygame.battle_game.ui.utils.MapBox
import com.marks2games.gravitygame.battle_game.ui.screens.battleMapScreen.BattleViewModel
import androidx.constraintlayout.compose.ConstraintLayout
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.core.data.model.Ship
import com.marks2games.gravitygame.battle_game.ui.utils.MovementRecordOnLine

class TinyMap : BattleMap() {
    override val mapName = R.string.tinyMapName
    override val boxSize = 100.dp
    override val planetSize = 54.dp
    override val explosionSize = 24.dp
    override val flagSize = 24.dp
    override val secondsForTurn = TinyMapTopology.secondsForTurn
    override val shipLimitOnPosition = TinyMapTopology.battlefield.shipLimitOnPosition
    override val shipLimitOnMap = TinyMapTopology.battlefield.shipLimitOnMap
    override val locationList = TinyMapTopology.nodes.map { Location(it.id, it.connections) }
    override val player1Base = TinyMapTopology.battlefield.player1Base
    override val player2Base = TinyMapTopology.battlefield.player2Base

    @Composable
    override fun MapLayout(
        modifier: Modifier,
        battleModel: BattleViewModel,
        record: List<FleetMove>,
        enemyRecord: List<Ship>,
        locationList: List<Location>
    ) {

        ConstraintLayout {
            val nodes = TinyMapTopology.nodes
            val routes = TinyMapTopology.routes
            val xGuides = nodes.map { node ->
                if (node.xPercent <= 50) createGuidelineFromStart(node.xPercent / 100f)
                else createGuidelineFromEnd((100 - node.xPercent) / 100f)
            }
            val yGuides = nodes.map { node ->
                if (node.yPercent <= 50) createGuidelineFromTop(node.yPercent / 100f)
                else createGuidelineFromBottom((100 - node.yPercent) / 100f)
            }
            val middleLeftVerticalGuideline = xGuides[1]
            val middleRightVerticalGuideline = xGuides[4]
            val topGuideline = yGuides[1]
            val bottomGuideline = yGuides[2]
            val centerHorizontalGuideline = yGuides[0]

            val (field0, field1, field2, field3, field4, field5, field6, field7) = createRefs()
            val (route0, route1, route2, route3, route4, route5, route6, route7, route8, route9, route10, route11) = createRefs()
            val (rec0, rec1, rec2, rec3, rec4, rec5, rec6, rec7, rec8, rec9, rec10, rec11) = createRefs()



            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[0].from} and ${routes[0].to}",
                modifier = modifier
                    .rotate(-40f)
                    .constrainAs(route0) {
                        start.linkTo(field0.end)
                        top.linkTo(field0.top)
                        end.linkTo(field1.start)
                        bottom.linkTo(field1.bottom)
                    }
                    .width(150.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[0].from,
                location2 = routes[0].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec0){
                        centerVerticallyTo(route0)
                        centerHorizontallyTo(route0)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[1].from} and ${routes[1].to}",
                modifier = modifier
                    .constrainAs(route1) {
                        start.linkTo(field0.end)
                        top.linkTo(centerHorizontalGuideline)
                        end.linkTo(field3.start)
                        bottom.linkTo(centerHorizontalGuideline)
                    }
                    .width(200.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[1].from,
                location2 = routes[1].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec1){
                        centerVerticallyTo(route1)
                        centerHorizontallyTo(route1)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[2].from} and ${routes[2].to}",
                modifier = modifier
                    .rotate(40f)
                    .constrainAs(route2) {
                        start.linkTo(field0.end)
                        top.linkTo(field0.top)
                        end.linkTo(field2.start)
                        bottom.linkTo(field2.bottom)
                    }
                    .width(150.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[2].from,
                location2 = routes[2].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec2){
                        centerVerticallyTo(route2)
                        centerHorizontallyTo(route2)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[3].from} and ${routes[3].to}",
                modifier = modifier
                    .constrainAs(route3) {
                        start.linkTo(middleLeftVerticalGuideline)
                        top.linkTo(topGuideline)
                        end.linkTo(middleRightVerticalGuideline)
                        bottom.linkTo(topGuideline)
                    }
                    .width(300.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[3].from,
                location2 = routes[3].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec3){
                        centerVerticallyTo(route3)
                        centerHorizontallyTo(route3)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[4].from} and ${routes[4].to}",
                modifier = modifier
                    .rotate(25f)
                    .constrainAs(route4) {
                        start.linkTo(field1.end)
                        top.linkTo(topGuideline)
                        end.linkTo(field5.start)
                        bottom.linkTo(centerHorizontalGuideline)
                    }
                    .width(250.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[4].from,
                location2 = routes[4].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec4){
                        centerVerticallyTo(route4)
                        centerHorizontallyTo(route4)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[5].from} and ${routes[5].to}",
                modifier = modifier
                    .rotate(-25f)
                    .constrainAs(route5) {
                        start.linkTo(field3.end)
                        top.linkTo(field4.top)
                        end.linkTo(field4.start)
                        bottom.linkTo(field3.bottom)
                    }
                    .width(250.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[5].from,
                location2 = routes[5].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec5){
                        centerVerticallyTo(route5)
                        centerHorizontallyTo(route5)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[6].from} and ${routes[6].to}",
                modifier = modifier
                    .rotate(25f)
                    .constrainAs(route6) {
                        start.linkTo(field3.end)
                        top.linkTo(field3.top)
                        end.linkTo(field6.start)
                        bottom.linkTo(field6.bottom)
                    }
                    .width(250.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[6].from,
                location2 = routes[6].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec6){
                        centerVerticallyTo(route6)
                        centerHorizontallyTo(route6)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[7].from} and ${routes[7].to}",
                modifier = modifier
                    .constrainAs(route7) {
                        start.linkTo(field2.end)
                        top.linkTo(bottomGuideline)
                        end.linkTo(field6.start)
                        bottom.linkTo(bottomGuideline)
                    }
                    .width(300.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[7].from,
                location2 = routes[7].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec7){
                        centerVerticallyTo(route7)
                        centerHorizontallyTo(route7)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[8].from} and ${routes[8].to}",
                modifier = modifier
                    .rotate(-25f)
                    .constrainAs(route8) {
                        start.linkTo(field2.end)
                        top.linkTo(centerHorizontalGuideline)
                        end.linkTo(field5.start)
                        bottom.linkTo(bottomGuideline)
                    }
                    .width(250.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[8].from,
                location2 = routes[8].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec8){
                        centerVerticallyTo(route8)
                        centerHorizontallyTo(route8)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[9].from} and ${routes[9].to}",
                modifier = modifier
                    .rotate(40f)
                    .constrainAs(route9) {
                        start.linkTo(field4.end)
                        top.linkTo(field4.top)
                        end.linkTo(field7.start)
                        bottom.linkTo(field7.bottom)
                    }
                    .width(150.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[9].from,
                location2 = routes[9].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec9){
                        centerVerticallyTo(route9)
                        centerHorizontallyTo(route9)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[10].from} and ${routes[10].to}",
                modifier = modifier
                    .constrainAs(route10) {
                        start.linkTo(field5.end)
                        top.linkTo(centerHorizontalGuideline)
                        end.linkTo(field7.start)
                        bottom.linkTo(centerHorizontalGuideline)
                    }
                    .width(200.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[10].from,
                location2 = routes[10].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec10){
                        centerVerticallyTo(route10)
                        centerHorizontallyTo(route10)

                    }
            )

            Image(
                painter = painterResource(id = R.drawable.route),
                contentDescription = "Route between location ${routes[11].from} and ${routes[11].to}",
                modifier = modifier
                    .rotate(-40f)
                    .constrainAs(route11) {
                        start.linkTo(field6.end)
                        top.linkTo(field7.top)
                        end.linkTo(field7.start)
                        bottom.linkTo(field6.bottom)
                    }
                    .width(150.dp)
            )

            MovementRecordOnLine(
                battleModel = battleModel,
                location1 = routes[11].from,
                location2 = routes[11].to,
                myRecord = record,
                //enemyRecord = enemyRecord,
                modifier = modifier
                    .constrainAs(rec11){
                        centerVerticallyTo(route11)
                        centerHorizontallyTo(route11)

                    }
            )

            MapBox(
                battleModel = battleModel,
                location = nodes[0].id,
                modifier = Modifier
                    .constrainAs(field0) {
                        start.linkTo(xGuides[0])
                        top.linkTo(yGuides[0])
                        end.linkTo(xGuides[0])
                        bottom.linkTo(yGuides[0])
                    },
                locationList = locationList,
                planetImage = R.drawable.blue_planet
            )

            MapBox(
                battleModel = battleModel,
                location = nodes[1].id,
                modifier = modifier
                    .constrainAs(field1) {
                        start.linkTo(xGuides[1])
                        top.linkTo(yGuides[1])
                        end.linkTo(xGuides[1])
                        bottom.linkTo(yGuides[1])
                    },
                locationList = locationList,
                planetImage = R.drawable.yellow_planet
            )

            MapBox(
                battleModel = battleModel,
                location = nodes[2].id,
                modifier = modifier
                    .constrainAs(field2) {
                        start.linkTo(xGuides[2])
                        top.linkTo(yGuides[2])
                        end.linkTo(xGuides[2])
                        bottom.linkTo(yGuides[2])
                    },
                locationList = locationList,
                planetImage = R.drawable.yellow_planet
            )

            MapBox(
                battleModel = battleModel,
                location = nodes[3].id,
                modifier = modifier
                    .constrainAs(field3) {
                        start.linkTo(xGuides[3])
                        top.linkTo(yGuides[3])
                        end.linkTo(xGuides[3])
                        bottom.linkTo(yGuides[3])
                    },
                locationList = locationList,
                planetImage = R.drawable.yellow_planet
            )

            MapBox(
                battleModel = battleModel,
                location = nodes[4].id,
                modifier = modifier
                    .constrainAs(field4) {
                        start.linkTo(xGuides[4])
                        top.linkTo(yGuides[4])
                        end.linkTo(xGuides[4])
                        bottom.linkTo(yGuides[4])
                    },
                locationList = locationList,
                planetImage = R.drawable.yellow_planet
            )

            MapBox(
                battleModel = battleModel,
                location = nodes[5].id,
                modifier = modifier
                    .constrainAs(field5) {
                        start.linkTo(xGuides[5])
                        top.linkTo(yGuides[5])
                        end.linkTo(xGuides[5])
                        bottom.linkTo(yGuides[5])
                    },
                locationList = locationList,
                planetImage = R.drawable.yellow_planet
            )

            MapBox(
                battleModel = battleModel,
                location = nodes[6].id,
                modifier = modifier
                    .constrainAs(field6) {
                        start.linkTo(xGuides[6])
                        top.linkTo(yGuides[6])
                        end.linkTo(xGuides[6])
                        bottom.linkTo(yGuides[6])
                    },
                locationList = locationList,
                planetImage = R.drawable.yellow_planet
            )

            MapBox(
                battleModel = battleModel,
                location = nodes[7].id,
                modifier = modifier
                    .constrainAs(field7) {
                        start.linkTo(xGuides[7])
                        top.linkTo(yGuides[7])
                        end.linkTo(xGuides[7])
                        bottom.linkTo(yGuides[7])
                    },
                locationList = locationList,
                planetImage = R.drawable.red_planet
            )
        }
    }
}
