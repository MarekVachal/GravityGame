package com.marks2games.gravitygame.building_game.ui.utils

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.DistrictEnum
import com.marks2games.gravitygame.building_game.data.model.Resource

@Composable
internal fun DistrictIcon(type: DistrictEnum, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val icon = when (type) {
        DistrictEnum.CAPITOL -> R.drawable.capitol_icon_hd
        DistrictEnum.PROSPECTORS -> R.drawable.prospectors_icon_hd
        DistrictEnum.EMPTY -> R.drawable.wilderness_icon_hd
        DistrictEnum.INDUSTRIAL -> R.drawable.industrials_icon_hd
        DistrictEnum.EXPEDITION_PLATFORM -> R.drawable.expedition_platform_icon_hd
        DistrictEnum.URBAN_CENTER -> R.drawable.urban_icon_hd
        DistrictEnum.IN_CONSTRUCTION -> R.drawable.in_construction_icon_hd
        DistrictEnum.UNNOCUPATED -> R.drawable.wilderness_icon_hd
    }
    Image(painter = painterResource(icon), contentDescription = contentDescription, modifier = modifier)
}

@Composable
internal fun DistrictNodeButton(
    type: DistrictEnum,
    iconSize: Dp,
    statusColor: Color,
    production: Map<Resource, Int>,
    productionOverlap: Dp,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(-productionOverlap),
    ) {
        val status = if (statusColor == Color.Green || statusColor == Color.Red) {
            Modifier.border(1.dp, statusColor, CircleShape)
        } else Modifier
        Box(Modifier.size(iconSize)) {
            Canvas(Modifier.fillMaxSize()) {
                val foot = Offset(size.width * 0.51f, size.height * 0.79f)
                val shadowRadius = size.width * 0.48f
                scale(scaleX = 1f, scaleY = 0.28f, pivot = foot) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xCC091310), Color.Transparent),
                            center = foot,
                            radius = shadowRadius,
                        ),
                        radius = shadowRadius,
                        center = foot,
                    )
                }
            }
            DistrictIcon(
                type = type,
                modifier = Modifier.fillMaxSize().then(status),
                contentDescription = stringResource(type.nameIdNominative),
            )
        }
        if (production.isNotEmpty()) {
            Row(
                modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                production.forEach { (resource, amount) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(resource.icon),
                            contentDescription = stringResource(resource.nameResIdNominative),
                            modifier = Modifier.size(14.dp),
                        )
                        Text(": $amount", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
