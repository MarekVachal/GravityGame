@file:JvmName("AndroidShipResources")

package com.marks2games.gravitygame.core.data.model

import androidx.annotation.StringRes
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.core.data.model.enum_class.ShipType
import com.marks2games.gravitygame.core.data.model.enum_class.nameNominative

@get:StringRes
val Ship.nameId: Int get() = type.nameNominative

val Ship.name: String get() = nameId.toString()

@get:StringRes
val Ship.descriptionId: Int
    get() = when (type) {
        ShipType.CRUISER -> R.string.cruiserInfo
        ShipType.DESTROYER -> R.string.destroyerInfo
        ShipType.GHOST -> R.string.ghostInfo
        ShipType.WARPER -> R.string.warperInfo
    }
