package com.marks2games.gravitygame.building_game.ui.utils

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.Resource

@Composable
internal fun TradingResourceRow(
    resource: Resource,
    amount: Int,
    addEnabled: Boolean,
    removeEnabled: Boolean,
    onAmountChange: (Int) -> Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    resourceIconId: Int = resource.icon,
    reversed: Boolean = false,
    endContent: (@Composable () -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    val amountField: @Composable () -> Unit = {
        TradingAmountField(
            amount = amount,
            resource = resource,
            onAmountChange = onAmountChange,
        )
    }
    val resourceIcon: @Composable () -> Unit = {
        Image(
            painter = painterResource(resourceIconId),
            contentDescription = "Resource icon $resource",
            modifier = Modifier
                .padding(start = if (!reversed) 12.dp else 0.dp, end = if (!reversed) 0.dp else 12.dp)
                .size(24.dp),
        )
    }
    val addButton: @Composable () -> Unit = {
        TradingStepButton(
            icon = if (addEnabled) R.drawable.add else R.drawable.add_disable,
            label = "Add",
            enabled = addEnabled,
            onClick = {
                focusManager.clearFocus()
                onAdd()
            },
        )
    }
    val removeButton: @Composable () -> Unit = {
        TradingStepButton(
            icon = if (removeEnabled) R.drawable.remove else R.drawable.remove_disable,
            label = "Clear",
            enabled = removeEnabled,
            onClick = {
                focusManager.clearFocus()
                onRemove()
            },
        )
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val elements = listOf(amountField, resourceIcon, addButton, removeButton) + listOfNotNull(endContent)
        (if (!reversed) elements else elements.asReversed()).forEach { it() }
    }
}

@Composable
private fun TradingStepButton(icon: Int, label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RectangleShape,
        color = Color.Transparent,
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.padding(8.dp).size(24.dp),
    ) {
        Icon(painter = painterResource(icon), contentDescription = label, tint = Color.Unspecified)
    }
}

@Composable
private fun TradingAmountField(
    amount: Int,
    resource: Resource,
    onAmountChange: (Int) -> Int,
) {
    val focusManager = LocalFocusManager.current
    val label = stringResource(resource.nameResIdNominative)
    val fieldState = remember { TextFieldState(amount.toString()) }
    val applyAmount by rememberUpdatedState(onAmountChange)
    var focused by remember { mutableStateOf(false) }
    var appliedText by remember { mutableStateOf(amount.toString()) }

    fun syncText(text: String) {
        appliedText = text
        if (fieldState.text.toString() != text) {
            fieldState.setTextAndPlaceCursorAtEnd(text)
        }
    }

    fun applyPendingAmount() {
        val input = fieldState.text.toString()
        if (input == appliedText) return

        val requested = input.toIntOrNull()
        val applied = applyAmount(requested ?: if (input.isEmpty()) 0 else Int.MAX_VALUE)
        syncText(if (input.isEmpty() || requested == applied) input else applied.toString())
    }

    LaunchedEffect(fieldState) {
        snapshotFlow { fieldState.text.toString() }.collect { applyPendingAmount() }
    }
    LaunchedEffect(amount, focused) {
        if (!focused) syncText(amount.toString())
    }

    BasicTextField(
        state = fieldState,
        inputTransformation = InputTransformation {
            if (asCharSequence().any { it !in '0'..'9' }) revertAllChanges()
        },
        modifier = Modifier
            .width(56.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
            .onFocusChanged {
                if (focused && !it.isFocused) applyPendingAmount()
                focused = it.isFocused
            }
            .semantics { contentDescription = label },
        textStyle = LocalTextStyle.current.copy(
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = { focusManager.clearFocus() },
        decorator = { innerTextField ->
            Box(Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) { innerTextField() }
        },
    )
}
