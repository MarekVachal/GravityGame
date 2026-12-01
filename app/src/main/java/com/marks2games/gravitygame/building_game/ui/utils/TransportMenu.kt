package com.marks2games.gravitygame.building_game.ui.utils

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import com.marks2games.gravitygame.ui.theme.ConsoleButton
import com.marks2games.gravitygame.ui.theme.ConsoleMenuPanel
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Transport
import com.marks2games.gravitygame.core.ui.utils.SwipeUtil

@Composable
fun TransportMenu(
    modifier: Modifier = Modifier,
    transportCount: Int,
    onTransportMenuClick: () -> Unit,
){
    Box(
        modifier = modifier.clickable{ onTransportMenuClick() }
    ) {
        Icon(
            imageVector = Icons.Default.Share,
            contentDescription = "Transport icon",
            tint = Color.White,
            modifier = modifier
                .padding(16.dp)
                .align(Alignment.Center)
        )
        Card(
            modifier = modifier.align(Alignment.TopEnd),
            shape = CircleShape
        ) {
            Text(
                modifier = modifier.padding(4.dp),
                text = "$transportCount"
            )
        }
    }
}

@Composable
fun TransportListPopup(
    modifier: Modifier = Modifier,
    transports: List<Transport>,
    empire: Empire,
    onTransportClick: (Transport) -> Unit,
    deleteAllTransports: () -> Unit,
    deleteTransport: (Transport) -> Unit,
    onDismiss: () -> Unit,
    onAddTransport: (() -> Unit)? = null,
    canAddTransport: Boolean = false
) {
    Popup(
        onDismissRequest = onDismiss,
        properties = PopupProperties(
            focusable = true
        )
    ) {
        TransportsList(
            modifier = modifier,
            transports = transports,
            empire = empire,
            onTransportClick = onTransportClick,
            deleteAllTransports = deleteAllTransports,
            deleteTransport = deleteTransport,
            onAddTransport = onAddTransport,
            canAddTransport = canAddTransport
        )
    }
}

@Composable
fun TransportsList(
    modifier: Modifier,
    transports: List<Transport>,
    empire: Empire,
    onTransportClick: (Transport) -> Unit,
    deleteAllTransports: () -> Unit,
    deleteTransport: (Transport) -> Unit,
    onAddTransport: (() -> Unit)? = null,
    canAddTransport: Boolean = false
) {
    ConsoleMenuPanel(
        modifier = modifier
            .padding(8.dp)

    ){
        Column (
            modifier = modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ){
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onAddTransport != null) {
                    ConsoleButton(onClick = onAddTransport, enabled = canAddTransport) {
                        Text(stringResource(R.string.transport))
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = deleteAllTransports) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.deleteAllTransports)
                    )
                }
            }
            HorizontalDivider(
                modifier = modifier.padding(bottom = 4.dp)
            )
            LazyColumn {
                items(
                    count = transports.size,
                    key = { transports[it].transportId }
                ) {
                    TransportRow(
                        modifier = modifier,
                        transport = transports[it],
                        empire = empire,
                        onTransportClick = onTransportClick,
                        deleteTransport = deleteTransport
                    )
                }
            }
        }
    }
}

@Composable
private fun TransportRow(
    modifier: Modifier = Modifier,
    transport: Transport,
    empire: Empire,
    onTransportClick: (Transport) -> Unit,
    deleteTransport: (Transport) -> Unit
){
    SwipeUtil(
        delete = { deleteTransport(transport) },
        edit = {},
        enableEdit = false
    ) {
        Row(
            modifier = modifier.clickable{ onTransportClick(transport) }
        ){
            val planet1Name = empire.planets.find { it.id == transport.planet1Id }?.name ?: ""
            val planet2Name = empire.planets.find { it.id == transport.planet2Id }?.name ?: ""
            val icon = Icons.Default.Share
            Text(
                text = "$planet1Name $icon $planet2Name"
            )
            HorizontalDivider(
                modifier = modifier.padding(bottom = 4.dp)
            )
        }
    }
}