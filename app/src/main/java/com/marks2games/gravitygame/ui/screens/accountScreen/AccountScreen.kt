package com.marks2games.gravitygame.ui.screens.accountScreen

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import com.marks2games.gravitygame.ui.theme.ConsolePanel as Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog
import com.marks2games.gravitygame.ui.theme.ConsoleBackButton
import com.marks2games.gravitygame.core.ui.utils.DeleteAccountDialog

@Composable
fun AccountScreen (
    modifier: Modifier = Modifier,
    onStatisticButtonClick: () -> Unit,
    onAchievementsButtonClick: () -> Unit,
    onBackButtonClick: () -> Unit,
    accountModel: AccountViewModel,
    context: Context
){
    val accountUiState by accountModel.accountUiState.collectAsState()

    LaunchedEffect(accountModel) { accountModel.refreshProfile() }

    Image(
        painter = painterResource(id = R.drawable.main_menu_back),
        contentDescription = "Background for main menu",
        contentScale = ContentScale.FillBounds,
        modifier = modifier.fillMaxSize()
    )

    DeleteAccountDialog(
        modifier = modifier,
        accountModel = accountModel,
        toShow = accountUiState.showDeleteAccountDialog,
        context = context
    )

    if (accountUiState.renamePlayerState != RenamePlayerState.CLOSED) {
        RenamePlayerDialog(
            currentName = accountUiState.userName,
            renameState = accountUiState.renamePlayerState,
            onSave = accountModel::renamePlayer,
            onDismiss = accountModel::dismissRenamePlayerDialog,
        )
    }

    Row(
        modifier = modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround
    ){
        Card (
            modifier = modifier.wrapContentSize()
        ) {
            Column (
                modifier = modifier.padding(12.dp),
                horizontalAlignment = Alignment.Start
            ){
                Text(
                    text = "${stringResource(R.string.userEmail)}: " +
                        (accountUiState.userEmail ?: stringResource(
                            if (accountUiState.signedIn) R.string.userNoEmail else R.string.userLogout,
                        ))
                )
                Spacer(modifier.size(4.dp))
                Text(
                    text = "${stringResource(R.string.displayName)}: " + when {
                        !accountUiState.signedIn -> stringResource(R.string.userLogout)
                        else -> accountUiState.userName ?: stringResource(
                            if (accountUiState.guest) R.string.guest else R.string.userNoName,
                        )
                    }
                )
                Spacer(modifier.size(4.dp))
                if (accountUiState.signedIn) {
                    Button(onClick = accountModel::showRenamePlayerDialog) {
                        Text(stringResource(R.string.renamePlayer))
                    }
                    Spacer(modifier.size(4.dp))
                }
                Button(
                    onClick = {
                        accountModel.setClickOnButton(context = context)
                    }
                ) {
                    Text(
                        text = stringResource(when {
                            !accountUiState.signedIn -> R.string.login
                            accountUiState.guest -> R.string.createAccount
                            else -> R.string.logOut
                        })
                    )
                }
                Spacer(modifier.size(4.dp))
                if (accountUiState.signedIn && !accountUiState.guest) {
                    Button(
                        onClick = { accountModel.updateShowDeleteAccountDialog(true) }
                    ) {
                        Text(
                            text = stringResource(R.string.deleteAccount)
                        )
                    }
                }

            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onStatisticButtonClick) {
                Text(stringResource(R.string.statisticTitle))
            }
            Button(onClick = onAchievementsButtonClick) {
                Text(stringResource(R.string.achievementsTitle))
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        ConsoleBackButton(onClick = onBackButtonClick, modifier = Modifier.align(Alignment.BottomStart))
        Button(
            onClick = { accountModel.openPrivacyPolicyLink(context) },
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Text(stringResource(R.string.privacyPolicy))
        }
    }
}

@Composable
private fun RenamePlayerDialog(
    currentName: String?,
    renameState: RenamePlayerState,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(currentName.orEmpty()) }
    val saving = renameState == RenamePlayerState.SAVING
    val failed = renameState == RenamePlayerState.FAILED
    val newName = name.trim()

    ConsoleAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.renamePlayer)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                enabled = !saving,
                isError = failed,
                singleLine = true,
                label = { Text(stringResource(R.string.displayName)) },
                supportingText = {
                    Text(stringResource(if (failed) R.string.renamePlayerFailed else R.string.renamePlayerHint))
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(newName) },
                enabled = !saving && newName.isNotEmpty() && newName != currentName,
            ) {
                Text(stringResource(if (saving) R.string.renamePlayerSaving else R.string.renamePlayerSave))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
