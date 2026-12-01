package com.marks2games.gravitygame.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.PopupProperties
import com.marks2games.gravitygame.R

@Composable
fun ConsoleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.consoleFrame(shape, colors.primary, if (enabled) 0.75f else 0.20f),
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primaryContainer,
            contentColor = colors.onPrimaryContainer,
            disabledContainerColor = colors.surfaceContainerHigh,
            disabledContentColor = colors.onSurfaceVariant
        ),
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun ConsoleNextTurnButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.small
    ConsoleButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp).border(2.dp, MaterialTheme.colorScheme.primary, shape),
        shape = shape,
    ) {
        Text(text)
    }
}

@Composable
fun ConsoleBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String = stringResource(R.string.tradeBack),
) {
    ConsoleButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.undo),
            contentDescription = contentDescription,
            tint = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun ConsoleOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.primary
    ),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.small
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.consoleFrame(shape, MaterialTheme.colorScheme.primary, 0.55f),
        shape = shape,
        colors = colors,
        border = null,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun ConsolePanel(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface
    ),
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.consoleFrame(shape, MaterialTheme.colorScheme.outline, 0.65f),
        shape = shape,
        colors = colors,
        content = content
    )
}

@Composable
internal fun ConsoleDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.consoleMenuFrame(colors.secondary),
        properties = properties,
        shape = shape,
        containerColor = lerp(colors.surfaceContainerHigh, colors.secondaryContainer, 0.28f),
        tonalElevation = 0.dp,
        content = content,
    )
}

@Composable
internal fun ConsoleMenuPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Card(
        modifier = modifier.consoleMenuFrame(colors.secondary),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = lerp(colors.surfaceContainerHigh, colors.secondaryContainer, 0.28f),
            contentColor = colors.onSurface,
        ),
        content = content,
    )
}

private fun Modifier.consoleMenuFrame(accent: Color): Modifier = drawWithCache {
    val inset = 4.dp.toPx()
    val capLength = minOf(8.dp.toPx(), (size.width / 2 - inset).coerceAtLeast(0f))
    val stroke = 1.dp.toPx()
    onDrawWithContent {
        drawContent()
        if (size.width <= inset * 2 || size.height <= inset * 2) return@onDrawWithContent
        for (side in listOf(1f, -1f)) {
            val x = if (side > 0f) inset else size.width - inset
            val top = Offset(x, inset)
            val bottom = Offset(x, size.height - inset)
            drawLine(accent.copy(alpha = 0.65f), top, bottom, stroke)
            drawLine(accent, top, top.copy(x = x + side * capLength), stroke)
            drawLine(accent, bottom, bottom.copy(x = x + side * capLength), stroke)
        }
    }
}

@Composable
internal fun ConsoleLoadingPanel(@StringRes label: Int) {
    ConsolePanel {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeWidth = 3.dp,
            )
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
internal fun DialogCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, modifier = modifier, enabled = enabled) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.planetDistrictListClose),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun ConsoleAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    closeEnabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    Dialog(
        onDismissRequest = { if (closeEnabled) onDismissRequest() },
    ) {
        Surface(
            modifier = modifier.fillMaxWidth().consoleFrame(shape, colors.primary, 0.75f),
            shape = shape,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
        ) {
            Column {
                Row (
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
                        .fillMaxWidth(),
                ){
                    Box{
                        Row(verticalAlignment = Alignment.CenterVertically){
                            if (icon != null) {
                                Box(modifier = modifier.padding(end = 4.dp)) {
                                    CompositionLocalProvider(LocalContentColor provides colors.primary) {
                                        icon()
                                    }
                                }
                            }
                            if (title != null) {
                                ProvideTextStyle(MaterialTheme.typography.headlineSmall, title)
                            }
                        }
                    }
                    DialogCloseButton(
                        onClick = onDismissRequest,
                        enabled = closeEnabled,
                    )
                }

                Column(
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (text != null) {
                        Box(Modifier.weight(1f, fill = false)) {
                            CompositionLocalProvider(LocalContentColor provides colors.onSurfaceVariant) {
                                ProvideTextStyle(MaterialTheme.typography.bodyMedium, text)
                            }
                        }
                    }
                    if (confirmButton != null) {
                        Box(Modifier.align(Alignment.End)) { confirmButton() }
                    }
                }
            }
        }
    }
}

private fun Modifier.consoleFrame(shape: Shape, accent: Color, strength: Float): Modifier =
    border(BorderStroke(1.dp, accent.copy(alpha = strength)), shape)
        .clip(shape)
        .drawWithCache {
            val line = 2.dp.toPx()
            val length = minOf(size.width * 0.25f, 34.dp.toPx())
            val glow = Brush.horizontalGradient(
                0f to accent.copy(alpha = strength * 0.12f),
                1f to Color.Transparent,
                endX = size.width.coerceAtLeast(1f)
            )
            onDrawWithContent {
                drawContent()
                drawRect(glow, size = Size(size.width, minOf(10.dp.toPx(), size.height)))
                drawRect(accent.copy(alpha = strength), size = Size(length, line))
                drawRect(
                    accent.copy(alpha = strength * 0.70f),
                    topLeft = Offset(size.width - length, size.height - line),
                    size = Size(length, line)
                )
            }
        }

internal fun Modifier.consoleGrid(): Modifier = drawWithCache {
    val gap = 32.dp.toPx()
    val background = Brush.verticalGradient(listOf(Color(0xFF142A3C), Color(0xFF080F1A)))
    val gridColor = Color(0x186FA8BC)
    onDrawBehind {
        drawRect(background)
        var x = size.width / 2 % gap
        while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height))
            x += gap
        }
        var y = 0f
        while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y))
            y += gap
        }
    }
}

@Preview(widthDp = 480, heightDp = 280)
@Composable
private fun ConsoleComponentsPreview() {
    GravityGameTheme {
        Box(
            modifier = Modifier.fillMaxSize().consoleGrid().padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            ConsolePanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.chooseGameType),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    ConsoleButton(onClick = {}) { Text(stringResource(R.string.freeBattle)) }
                    ConsoleOutlinedButton(onClick = {}) { Text(stringResource(R.string.scoredBattle)) }
                }
            }
        }
    }
}
