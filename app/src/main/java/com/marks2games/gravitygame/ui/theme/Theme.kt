package com.marks2games.gravitygame.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val consoleShapes = Shapes(
    extraSmall = CutCornerShape(topEnd = 4.dp, bottomStart = 4.dp),
    small = CutCornerShape(topEnd = 7.dp, bottomStart = 7.dp),
    medium = CutCornerShape(topEnd = 10.dp, bottomStart = 10.dp),
    large = CutCornerShape(topEnd = 16.dp, bottomStart = 16.dp),
    extraLarge = CutCornerShape(topEnd = 22.dp, bottomStart = 22.dp)
)

@Composable
fun GravityGameTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ConsoleColors,
        shapes = consoleShapes,
        typography = AppTypography,
        content = content
    )
}
