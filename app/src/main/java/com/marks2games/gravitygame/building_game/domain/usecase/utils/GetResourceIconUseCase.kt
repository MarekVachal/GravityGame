package com.marks2games.gravitygame.building_game.domain.usecase.utils

import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.building_game.data.model.Resource
import javax.inject.Inject

class GetResourceIconUseCase @Inject constructor() {
    operator fun invoke(resource: Resource): Int{
        return when(resource){
            Resource.ARMY -> R.drawable.warship_material_icon_detail
            Resource.BIOMASS -> R.drawable.biomass_icon_detail
            Resource.METAL -> R.drawable.metal_icon_detail
            Resource.ORGANIC_SEDIMENTS -> R.drawable.organic_sediments_icon_detail
            Resource.INFRASTRUCTURE -> R.drawable.infrastructure_icon_detail
            Resource.ROCKET_MATERIALS -> R.drawable.rocket_material_icon_detail
            Resource.PROGRESS -> R.drawable.progress_icon_detail
            Resource.DEVELOPMENT -> R.drawable.development_icon_detail
            Resource.INFLUENCE -> R.drawable.influence_icon_detail
            Resource.RESEARCH -> R.drawable.research_icon_detail
            Resource.TRADE_POWER -> R.drawable.tradepower_icon_detail
            Resource.CREDITS -> R.drawable.money_icon_detail
            else -> R.drawable.cruiser
        }
    }
}