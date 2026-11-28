package com.marks2games.gravitygame.core.domain.navigation


interface Destination {
    val route: String
}

object SelectArmy : Destination {
    override val route = "SelectArmy"
}

object Battle : Destination {
    override val route = "Battle"
}

object SelectMap : Destination {
    override val route = "SelectArmy"
}

object MainMenu: Destination {
    override val route = "MainMenu"
}

object Settings: Destination {
    override val route = "Settings"
}

object Account: Destination {
    override val route = "Account"
}

object GlobalStatistics : Destination { override val route = "GlobalStatistics" }

object Statistics: Destination {
    override val route = "Statistics"
}

object Achievements : Destination {
    override val route = "Achievements"
}

object Matchmaking: Destination {
    override val route = "Matchmaking"
    const val ROOM_ID_ARG = "roomId"
}

object ChooseAiDifficulty : Destination { override val route = "ChooseAiDifficulty" }

object ChooseGameType : Destination { override val route = "ChooseGameType" }

enum class Destinations(name: Destination?){
    SELECTARMY(name = SelectArmy),
    CHOOSE_GAME_TYPE(name = ChooseGameType),
    CHOOSE_AI_DIFFICULTY(name = ChooseAiDifficulty),
    BATTLEMAP(name = Battle),
    SELECTMAP(name = SelectMap),
    MAINMENU(name = MainMenu),
    SETTINGS(name = Settings),
    ACCOUNT(name = Account),
    STATISTICS(name = Statistics),
    GLOBAL_STATISTICS(name = GlobalStatistics),
    ACHIEVEMENTS(name = Achievements),
    MATCHMAKING(name = Matchmaking)
}