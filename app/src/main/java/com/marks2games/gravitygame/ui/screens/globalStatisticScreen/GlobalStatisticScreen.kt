package com.marks2games.gravitygame.ui.screens.globalStatisticScreen

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.screens.achievementScreen.PlayerAchievementsDialog
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.ui.theme.ConsoleButton
import com.marks2games.gravitygame.ui.theme.ConsolePanel
import com.marks2games.gravitygame.ui.theme.consoleGrid

private enum class StatisticColumn(
    @StringRes val label: Int,
    val widthDp: Int,
    val number: ((GlobalPlayerStatistics) -> Long)? = null,
) {
    PLAYER(R.string.globalStatisticPlayer, 160),
    ACHIEVEMENTS(R.string.achievementsTitle, 112, { it.achievements?.size?.toLong() ?: -1L }),
    PLANETS(R.string.globalStatisticPlanets, 86, GlobalPlayerStatistics::planets),
    EMPIRE_TURNS(R.string.globalStatisticEmpireTurns, 110, GlobalPlayerStatistics::empireTurns),
    BATTLES(R.string.globalStatisticBattles, 86, GlobalPlayerStatistics::battles),
    AVERAGE_TURNS(R.string.globalStatisticAverageTurns, 108, GlobalPlayerStatistics::averageBattleTurns),
    WINS(R.string.globalStatisticWins, 78, GlobalPlayerStatistics::wins),
    LOSSES(R.string.globalStatisticLosses, 78, GlobalPlayerStatistics::losses),
    DRAWS(R.string.globalStatisticDraws, 78, GlobalPlayerStatistics::draws),
    SHIPS_LOST(R.string.globalStatisticShipsLost, 108, GlobalPlayerStatistics::shipsLost),
    SHIPS_DESTROYED(R.string.globalStatisticShipsDestroyed, 126, GlobalPlayerStatistics::shipsDestroyed),
}

@Composable
internal fun GlobalStatisticScreen(model: GlobalStatisticViewModel, onBack: () -> Unit) {
    val state by model.state.collectAsState()
    Column(Modifier.fillMaxSize().consoleGrid().padding(16.dp)) {
        Text(stringResource(R.string.globalStatistics), style = MaterialTheme.typography.headlineSmall)
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            when (val current = state) {
                GlobalStatisticUiState.Loading -> CircularProgressIndicator()
                GlobalStatisticUiState.SignInRequired -> Text(stringResource(R.string.globalStatisticSignIn))
                GlobalStatisticUiState.LoadFailed -> Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.globalStatisticLoadFailed))
                    ConsoleButton(onClick = model::reload) { Text(stringResource(R.string.battleHistoryRetry)) }
                }
                is GlobalStatisticUiState.Loaded -> if (current.players.isEmpty()) {
                    Text(stringResource(R.string.globalStatisticEmpty))
                } else {
                    PlayerStatisticsTable(
                        current.players,
                        current.currentPlayerCode,
                        Modifier.fillMaxSize(),
                    )
                }
            }
        }
        ConsoleBackButton(onClick = onBack)
    }
}

@Composable
private fun PlayerStatisticsTable(
    players: List<GlobalPlayerStatistics>,
    currentPlayerCode: String,
    modifier: Modifier,
) {
    var sortColumn by rememberSaveable { mutableStateOf(StatisticColumn.PLANETS) }
    var descending by rememberSaveable { mutableStateOf(true) }
    val listState = rememberLazyListState()
    var selectedPlayerCode by rememberSaveable { mutableStateOf<String?>(null) }
    val columns = StatisticColumn.entries
    val ranked = remember(players, sortColumn, descending) {
        val comparator = sortColumn.number?.let { compareBy(it) }
            ?: compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName ?: it.playerCode }
        players.sortedWith(
            (if (descending) comparator.reversed() else comparator).thenBy { it.playerCode }
        )
    }
    LaunchedEffect(sortColumn, descending) { listState.scrollToItem(0) }

    ConsolePanel(modifier) {
        Box(Modifier.fillMaxSize().horizontalScroll(rememberScrollState())) {
            Column(Modifier.width(columns.sumOf { it.widthDp }.dp).fillMaxHeight()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    columns.forEach { column ->
                        val active = column == sortColumn
                        val arrow = if (!active) "" else if (descending) " ↓" else " ↑"
                        Box(
                            modifier = Modifier.width(column.widthDp.dp).heightIn(min = 48.dp)
                                .clickable(role = Role.Button) {
                                    if (active) descending = !descending else {
                                        sortColumn = column
                                        descending = column != StatisticColumn.PLAYER
                                    }
                                }.padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(column.label) + arrow,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                HorizontalDivider()
                LazyColumn(state = listState) {
                    itemsIndexed(ranked, key = { _, player -> player.playerCode }) { index, player ->
                        val rowModifier = if (player.playerCode == currentPlayerCode) {
                            Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        } else {
                            Modifier
                        }
                        Row(
                            modifier = rowModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            columns.forEach { column ->
                                if (column == StatisticColumn.ACHIEVEMENTS && player.achievements != null) {
                                    TextButton(
                                        onClick = { selectedPlayerCode = player.playerCode },
                                        modifier = Modifier.width(column.widthDp.dp),
                                    ) {
                                        Text(player.achievements.size.toString())
                                    }
                                    return@forEach
                                }
                                val value = if (column == StatisticColumn.ACHIEVEMENTS) "—"
                                    else column.number?.invoke(player)?.toString()
                                    ?: player.displayName
                                    ?: stringResource(R.string.globalStatisticPlayerCode, player.playerCode)
                                Text(
                                    text = value,
                                    modifier = Modifier.width(column.widthDp.dp).padding(horizontal = 6.dp, vertical = 10.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (index < ranked.lastIndex) HorizontalDivider()
                    }
                }
            }
        }
    }

    val player = players.firstOrNull { it.playerCode == selectedPlayerCode }
    val earned = player?.achievements
    if (player != null && earned != null) {
        val playerName = player.displayName ?: stringResource(R.string.globalStatisticPlayerCode, player.playerCode)
        PlayerAchievementsDialog(playerName, earned, onDismiss = { selectedPlayerCode = null })
    }
}
