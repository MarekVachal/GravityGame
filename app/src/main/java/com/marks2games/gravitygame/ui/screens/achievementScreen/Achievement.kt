package com.marks2games.gravitygame.ui.screens.achievementScreen

import androidx.annotation.StringRes
import com.marks2games.gravitygame.R

internal enum class AchievementCategory(@StringRes val label: Int) {
    BATTLE(R.string.globalStatisticBattles),
    EMPIRE(R.string.empireTitle),
}

internal enum class Achievement(
    val id: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val category: AchievementCategory = AchievementCategory.BATTLE,
) {
    FIRST_BATTLE("firstBattle", R.string.achievementFirstBattle, R.string.achievementFirstBattleDescription),
    VETERAN("veteran", R.string.achievementVeteran, R.string.achievementVeteranDescription),
    FLEET_COMMANDER("fleetCommander", R.string.achievementFleetCommander, R.string.achievementFleetCommanderDescription),
    FIRST_VICTORY("firstVictory", R.string.achievementFirstVictory, R.string.achievementFirstVictoryDescription),
    ACE("ace", R.string.achievementAce, R.string.achievementAceDescription),
    DRAW("draw", R.string.achievementDraw, R.string.achievementDrawDescription),
    SHIP_HUNTER("shipHunter", R.string.achievementShipHunter, R.string.achievementShipHunterDescription),
    CONQUEROR("conqueror", R.string.achievementConqueror, R.string.achievementConquerorDescription),
    DOMINION("dominion", R.string.achievementDominion, R.string.achievementDominionDescription),
    EMPIRE_FIRST_TURN("empireFirstTurn", R.string.achievementEmpireFirstTurn, R.string.achievementEmpireFirstTurnDescription, AchievementCategory.EMPIRE),
    EMPIRE_25_TURNS("empire25Turns", R.string.achievementEmpire25Turns, R.string.achievementEmpire25TurnsDescription, AchievementCategory.EMPIRE),
    EMPIRE_100_TURNS("empire100Turns", R.string.achievementEmpire100Turns, R.string.achievementEmpire100TurnsDescription, AchievementCategory.EMPIRE),
    EMPIRE_SECOND_PLANET("empireSecondPlanet", R.string.achievementEmpireSecondPlanet, R.string.achievementEmpireSecondPlanetDescription, AchievementCategory.EMPIRE),
    EMPIRE_ROCKET_SCIENCE("empireRocketScience", R.string.achievementEmpireRocketScience, R.string.achievementEmpireRocketScienceDescription, AchievementCategory.EMPIRE),
    EMPIRE_SPACE_TRAVEL("empireSpaceTravel", R.string.achievementEmpireSpaceTravel, R.string.achievementEmpireSpaceTravelDescription, AchievementCategory.EMPIRE);

    companion object {
        fun fromId(id: Any?): Achievement? = entries.firstOrNull { it.id == id }
    }
}

internal data class AchievementProgress(val achievement: Achievement, val progress: Int, val target: Int) {
    val earned: Boolean get() = progress >= target
}
