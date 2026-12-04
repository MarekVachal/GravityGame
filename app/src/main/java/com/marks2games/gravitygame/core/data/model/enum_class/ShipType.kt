package com.marks2games.gravitygame.core.data.model.enum_class

import androidx.annotation.StringRes
import com.marks2games.gravitygame.R
import io.sentry.Sentry

@get:StringRes
val ShipType.nameNominative: Int
    get() = when (this) {
        ShipType.CRUISER -> R.string.cruiser
        ShipType.DESTROYER -> R.string.destroyer
        ShipType.GHOST -> R.string.ghost
        ShipType.WARPER -> R.string.warper
    }

fun String.toShipType(): ShipType? {
    return try {
        ShipType.valueOf(this)
    } catch (e: IllegalArgumentException) {
        Sentry.captureException(e)
        null
    }
}

