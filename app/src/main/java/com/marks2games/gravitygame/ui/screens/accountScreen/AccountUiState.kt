package com.marks2games.gravitygame.ui.screens.accountScreen

data class AccountUiState(
    val userEmail: String? = null,
    val userName: String? = null,
    val signedIn: Boolean = false,
    val guest: Boolean = false,
    val showDeleteAccountDialog: Boolean = false,
    val renamePlayerState: RenamePlayerState = RenamePlayerState.CLOSED,
)

enum class RenamePlayerState {
    CLOSED, EDITING, SAVING, FAILED,
}
