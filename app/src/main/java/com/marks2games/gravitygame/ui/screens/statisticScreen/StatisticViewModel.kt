package com.marks2games.gravitygame.ui.screens.statisticScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marks2games.gravitygame.battle_game.domain.BattleHistoryRepository
import com.marks2games.gravitygame.battle_game.domain.BattleResult
import com.marks2games.gravitygame.battle_game.domain.SummarizeBattleHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import io.sentry.Sentry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StatisticViewModel @Inject constructor(
    private val history: BattleHistoryRepository,
    private val summarize: SummarizeBattleHistory,
) : ViewModel() {
    private val _state = MutableStateFlow(StatisticUiState())
    val state = _state.asStateFlow()
    private var observer: Job? = null

    init { reload() }

    fun reload() {
        observer?.cancel()
        observer = viewModelScope.launch {
            history.accounts.collectLatest { account ->
                _state.value = StatisticUiState(account = account, loading = account != null)
                if (account == null) return@collectLatest
                try {
                    history.observeResults(account.uid).collect { results ->
                        _state.update { current ->
                            current.copy(
                                loading = false,
                                results = results,
                                totals = summarize(results),
                                battleResult = results.find { it.id == current.battleResult?.id },
                            )
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Sentry.captureException(e)
                    _state.update { it.copy(loading = false, loadFailed = true) }
                }
            }
        }
    }

    fun select(result: BattleResult?) {
        _state.update { state ->
            state.copy(battleResult = result?.let { selected -> state.results.find { it.id == selected.id } })
        }
    }

}
