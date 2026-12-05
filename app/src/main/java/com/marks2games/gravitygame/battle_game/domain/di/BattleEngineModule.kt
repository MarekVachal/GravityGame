package com.marks2games.gravitygame.battle_game.domain.di

import com.marks2games.gravitygame.battle_game.domain.BattleEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
object BattleEngineModule {
    @Provides
    @ViewModelScoped
    fun provideBattleEngine(): BattleEngine = BattleEngine()
}
