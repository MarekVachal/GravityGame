package com.marks2games.gravitygame.core.data.di

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.marks2games.gravitygame.battle_game.data.BattleGameRepositoryFactory
import com.marks2games.gravitygame.battle_game.data.FirestoreBattleHistoryRepository
import com.marks2games.gravitygame.battle_game.domain.BattleHistoryRepository
import com.marks2games.gravitygame.battle_game.domain.ScoredBattleRepository
import com.marks2games.gravitygame.battle_game.data.FirebaseMatchmakingRepository
import com.marks2games.gravitygame.battle_game.domain.MatchmakingRepository
import com.marks2games.gravitygame.battle_game.data.SharedPlayerDataRepository
import com.marks2games.gravitygame.building_game.data.repository.EmpireRepositoryImpl
import com.marks2games.gravitygame.building_game.domain.repository.EmpireRepository
import com.marks2games.gravitygame.building_game.domain.usecase.utils.CreateNewEmpireUseCase
import com.marks2games.gravitygame.core.data.RealTimeProvider
import com.marks2games.gravitygame.core.domain.TimeProvider
import com.marks2games.gravitygame.core.data.datasource.GoogleAuthHelper
import com.marks2games.gravitygame.core.data.repository.AuthRepositoryImpl
import com.marks2games.gravitygame.core.data.repository.SharedPreferencesRepositoryImpl
import com.marks2games.gravitygame.core.domain.model.DistrictMapConfig
import com.marks2games.gravitygame.core.domain.model.MapConfig
import com.marks2games.gravitygame.core.domain.model.TechnologyMapConfig
import com.marks2games.gravitygame.core.domain.repository.AuthRepository
import com.marks2games.gravitygame.core.domain.repository.SharedPreferencesRepository
import com.marks2games.gravitygame.core.domain.usecases.sharedRepository.SetHasSignInUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideGoogleAuthHelper(): GoogleAuthHelper {
        return GoogleAuthHelper()
    }

    @Provides
    @Singleton
    fun provideSharedPreferences(
        @ApplicationContext context: Context
    ): SharedPreferences {
        return context.getSharedPreferences("AppSettings", Context.MODE_PRIVATE)
    }

    @Provides
    @Singleton
    fun provideEmpireRepository(
        firestore: FirebaseFirestore,
        auth: FirebaseAuth,
        createNewEmpireUseCase: CreateNewEmpireUseCase
    ): EmpireRepository {
        return EmpireRepositoryImpl(firestore, auth, createNewEmpireUseCase)
    }

    @Provides
    @Singleton
    fun provideAuthRepository(
        auth: FirebaseAuth,
        setHasSignInUseCase: SetHasSignInUseCase,
        googleAuthHelper: GoogleAuthHelper
    ): AuthRepository {
        return AuthRepositoryImpl(
            auth = auth,
            setHasSignInUseCase = setHasSignInUseCase,
            googleAuthHelper = googleAuthHelper
        )
    }

    @Provides
    @Singleton
    fun provideSharedPreferencesRepository(
        sharedPreferences: SharedPreferences
    ): SharedPreferencesRepository {
        return SharedPreferencesRepositoryImpl(sharedPreferences)
    }

    @Provides
    @Singleton
    fun provideTimeProvider(): TimeProvider {
        return RealTimeProvider()
    }

    @Provides
    fun provideBattleHistoryRepository(repository: FirestoreBattleHistoryRepository): BattleHistoryRepository = repository

    @Provides
    fun provideScoredBattleRepository(repository: FirestoreBattleHistoryRepository): ScoredBattleRepository = repository

    @Provides
    fun provideMatchmakingRepository(repository: FirebaseMatchmakingRepository): MatchmakingRepository = repository

    @Provides
    @Singleton
    fun provideBattleGameRepositoryFactory(
        auth: FirebaseAuth,
        sharedPlayerDataRepository: SharedPlayerDataRepository
    ): BattleGameRepositoryFactory {
        return BattleGameRepositoryFactory(
            sharedPlayerDataRepository = sharedPlayerDataRepository,
            auth = auth
        )
    }

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth {
        return FirebaseAuth.getInstance()
    }

    @Provides
    @Singleton
    fun provideFirebaseDatabase(): FirebaseDatabase {
        return FirebaseDatabase.getInstance()
    }

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore{
        return FirebaseFirestore.getInstance()
    }

    @Provides
    @Singleton
    fun provideSharedPlayerDataRepository(): SharedPlayerDataRepository {
        return SharedPlayerDataRepository()
    }


}

@Module
@InstallIn(ViewModelComponent::class)
object TechnologyMapModule {
    @Provides
    @TechnologyMap
    fun provideMapConfig(): MapConfig = TechnologyMapConfig
}

@Module
@InstallIn(ViewModelComponent::class)
object DistrictMapModule {
    @Provides
    @DistrictMap
    fun provideMapConfig(): MapConfig = DistrictMapConfig
}

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class TechnologyMap

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DistrictMap
