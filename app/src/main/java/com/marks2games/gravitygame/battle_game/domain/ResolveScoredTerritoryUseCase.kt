package com.marks2games.gravitygame.battle_game.domain

import com.marks2games.gravitygame.battle_game.data.model.enum_class.BattleResultEnum
import com.marks2games.gravitygame.building_game.data.model.Empire
import com.marks2games.gravitygame.building_game.data.model.Planet
import com.marks2games.gravitygame.building_game.domain.usecase.newturn.utils.CreateNewPlanetUseCase
import kotlin.random.Random
import javax.inject.Inject

data class ScoredTerritoryChange(val added: Planet? = null, val removed: Planet? = null)

class ResolveScoredTerritoryUseCase @Inject constructor(
    private val createNewPlanet: CreateNewPlanetUseCase,
) {
    operator fun invoke(empire: Empire, result: BattleResultEnum, random: Random): ScoredTerritoryChange =
        when (result) {
            BattleResultEnum.WIN -> ScoredTerritoryChange(
                added = createNewPlanet(empire, chargeExpeditions = false).planets.last(),
            )
            BattleResultEnum.LOSE -> ScoredTerritoryChange(
                removed = empire.planets.filterNot { it.isInnerSpherePlanet }.randomOrNull(random),
            )
            BattleResultEnum.DRAW -> ScoredTerritoryChange()
        }
}
