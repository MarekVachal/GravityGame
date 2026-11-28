package com.marks2games.gravitygame.core.ui.utils

import android.content.Context
import com.marks2games.gravitygame.ui.theme.ConsoleAlertDialog as AlertDialog
import com.marks2games.gravitygame.ui.theme.ConsoleButton as Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.ui.screens.accountScreen.AccountViewModel


@Composable
fun DeleteAccountDialog(
    modifier: Modifier,
    accountModel: AccountViewModel,
    toShow: Boolean,
    context: Context
) {
    if (toShow) {
        AlertDialog(
            onDismissRequest = { accountModel.updateShowDeleteAccountDialog(false) },
            confirmButton = {
                Button(
                    onClick = { accountModel.deleteUserAccount(context) }
                ) {
                    Text(
                        text = stringResource(R.string.deleteAccount)
                    )
                }
            },
            dismissButton = {
                Button(
                    onClick = { accountModel.updateShowDeleteAccountDialog(false) }
                ) {
                    Text(
                        text = stringResource(R.string.cancel)
                    )
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.deleteAccount)
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.deleteAccountText)
                )
            },
            modifier = modifier
        )
    }
}