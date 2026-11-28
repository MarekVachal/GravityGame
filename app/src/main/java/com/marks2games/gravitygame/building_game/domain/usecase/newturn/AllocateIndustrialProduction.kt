package com.marks2games.gravitygame.building_game.domain.usecase.newturn

import kotlin.math.ceil
import kotlin.math.floor

internal data class IndustrialCapacity(val base: Int, val bonus: Int, val maximum: Boolean)

internal data class IndustrialProduction(val produced: Int, val baseUsed: Int)

// MAXIMUM districts run first. USAGE districts only cover unmet demand and
// share the remaining resource budget. A district must run to earn its bonus.
internal fun allocateIndustrialProduction(
    districts: List<IndustrialCapacity>,
    baseBudget: Int,
    demand: Int,
    diversity: Float,
    onAllocation: ((index: Int, produced: Int, baseUsed: Int) -> Unit)? = null,
): IndustrialProduction {
    if (diversity <= 0f) return IndustrialProduction(0, 0)

    var rawProduction = 0
    var baseUsed = 0
    var produced = 0
    for ((index, district) in districts.withIndex().sortedByDescending { it.value.maximum }) {
        val capacity = minOf(district.base, baseBudget - baseUsed)
        if (capacity <= 0 || (!district.maximum && produced >= demand)) continue

        val required = ceil(demand.toDouble() / diversity).toInt() - rawProduction - district.bonus
        val base = if (district.maximum) capacity else required.coerceIn(1, capacity)
        baseUsed += base
        rawProduction += base + district.bonus
        val total = floor(rawProduction * diversity).toInt()
        val before = produced
        produced = if (district.maximum) total else minOf(total, demand)
        onAllocation?.invoke(index, produced - before, base)
    }
    return IndustrialProduction(produced, baseUsed)
}
