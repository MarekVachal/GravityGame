package com.marks2games.gravitygame.ui.screens.achievementScreen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.ui.theme.ConsoleButton
import com.marks2games.gravitygame.ui.theme.ConsolePanel
import com.marks2games.gravitygame.ui.theme.consoleGrid

@Composable
internal fun AchievementsScreen(model: AchievementsViewModel, onBack: () -> Unit) {
    val state by model.state.collectAsState()
    var category by rememberSaveable { mutableStateOf(AchievementCategory.BATTLE) }
    val visibleAchievements = Achievement.entries.filter { it.category == category }
    val battleScroll = rememberLazyListState()
    val empireScroll = rememberLazyListState()
    val progress = (state as? AchievementsState.Loaded)?.entries.orEmpty()
        .associateBy { it.achievement }
    Column(
        Modifier.fillMaxSize().consoleGrid().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.achievementsTitle), style = MaterialTheme.typography.headlineSmall)
            when (state) {
                AchievementsState.Loading -> CircularProgressIndicator(Modifier.size(24.dp))
                AchievementsState.SignInRequired -> Text(stringResource(R.string.achievementSignIn))
                AchievementsState.LoadFailed -> {
                    Text(stringResource(R.string.achievementLoadFailed), modifier = Modifier.weight(1f))
                    ConsoleButton(onClick = model::reload) { Text(stringResource(R.string.battleHistoryRetry)) }
                }
                is AchievementsState.Loaded ->
                    Text(stringResource(
                        R.string.achievementCount,
                        visibleAchievements.count { progress[it]?.earned == true },
                        visibleAchievements.size,
                    ))
            }
        }

        PrimaryTabRow(selectedTabIndex = category.ordinal) {
            AchievementCategory.entries.forEach { tab ->
                Tab(
                    selected = category == tab,
                    onClick = { category = tab },
                    text = { Text(stringResource(tab.label)) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = if (category == AchievementCategory.BATTLE) battleScroll else empireScroll,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(visibleAchievements, key = { it.id }) { achievement ->
                val item = progress[achievement]
                ConsolePanel(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AchievementSummary(achievement, item?.earned, Modifier.weight(1f))
                        if (item != null && !item.earned) {
                            Text(stringResource(R.string.achievementCount, item.progress, item.target))
                        }
                    }
                }
            }
        }
        ConsoleBackButton(onClick = onBack)
    }
}

@Composable
internal fun PlayerAchievementsDialog(playerName: String, achievements: Set<Achievement>, onDismiss: () -> Unit) {
    ConsoleAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.achievementPlayerTitle, playerName)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (achievements.isEmpty()) Text(stringResource(R.string.achievementEmpty))
                Achievement.entries.filter { it in achievements }.forEach {
                    AchievementSummary(it, earned = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.planetDistrictListClose)) }
        },
    )
}

@Composable
private fun AchievementSummary(achievement: Achievement, earned: Boolean?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (earned == null) {
            Spacer(Modifier.size(24.dp))
        } else {
            Icon(
                imageVector = if (earned) Icons.Default.EmojiEvents else Icons.Default.Lock,
                contentDescription = stringResource(if (earned) R.string.achievementEarned else R.string.achievementLocked),
                tint = if (earned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column {
            Text(stringResource(achievement.title), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(achievement.description), style = MaterialTheme.typography.bodySmall)
        }
    }
}
