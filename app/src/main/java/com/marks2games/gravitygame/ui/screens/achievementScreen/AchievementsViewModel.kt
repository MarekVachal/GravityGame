package com.marks2games.gravitygame.ui.screens.achievementScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.functions.FirebaseFunctions
import com.marks2games.gravitygame.battle_game.domain.BattleHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.sentry.Sentry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

internal sealed interface AchievementsState {
    data object Loading : AchievementsState
    data object SignInRequired : AchievementsState
    data object LoadFailed : AchievementsState
    data class Loaded(val entries: List<AchievementProgress>) : AchievementsState
}

@HiltViewModel
internal class AchievementsViewModel @Inject constructor(history: BattleHistoryRepository) : ViewModel() {
    private val _state = MutableStateFlow<AchievementsState>(AchievementsState.Loading)
    val state = _state.asStateFlow()
    private val reloadCount = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            history.accounts.combine(reloadCount) { account, count -> account to count }
                .collectLatest { (account, _) ->
                    if (account == null) {
                        _state.value = AchievementsState.SignInRequired
                        return@collectLatest
                    }
                    _state.value = AchievementsState.Loading
                    try {
                        val response = FirebaseFunctions.getInstance().getHttpsCallable("getGlobalStatistics")
                            .call(mapOf("scope" to "achievements")).await()
                        val rows = requireNotNull((response.data as? Map<*, *>)?.get("achievements") as? List<*>)
                        _state.value = AchievementsState.Loaded(rows.mapNotNull { entry ->
                            val row = entry as Map<*, *>
                            val achievement = Achievement.fromId(row["id"]) ?: return@mapNotNull null
                            AchievementProgress(achievement, (row["progress"] as Number).toInt(), (row["target"] as Number).toInt())
                        })
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Sentry.captureException(e)
                        _state.value = AchievementsState.LoadFailed
                    }
                }
        }
    }

    fun reload() {
        reloadCount.update { it + 1 }
    }
}
