package com.marks2games.gravitygame.ui.screens.accountScreen

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import com.marks2games.gravitygame.R
import com.marks2games.gravitygame.core.domain.usecases.authentication.DeleteUserUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import io.sentry.Sentry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.core.net.toUri
import com.marks2games.gravitygame.core.domain.usecases.authentication.LinkQuestWithGoogleUseCase
import com.marks2games.gravitygame.core.domain.usecases.authentication.LogoutUseCase
import com.marks2games.gravitygame.core.domain.usecases.authentication.SignInWithGoogleUseCase

@HiltViewModel
class
AccountViewModel @Inject constructor(
    private val auth: FirebaseAuth,
    private val deleteUserUseCase: DeleteUserUseCase,
    private val signInWithGoogleUseCase: SignInWithGoogleUseCase,
    private val linkQuestWithGoogleUseCase: LinkQuestWithGoogleUseCase,
    private val logoutUseCase: LogoutUseCase
): ViewModel() {

    private val _accountUiState = MutableStateFlow(AccountUiState())
    val accountUiState: StateFlow<AccountUiState> = _accountUiState.asStateFlow()

    fun updateShowDeleteAccountDialog(toShow: Boolean){
        _accountUiState.update { state ->
            state.copy(
                showDeleteAccountDialog = toShow
            )
        }
    }

    private val authListener = FirebaseAuth.IdTokenListener { updateProfile() }

    init {
        updateProfile()
        auth.addIdTokenListener(authListener)
    }

    override fun onCleared() {
        auth.removeIdTokenListener(authListener)
        super.onCleared()
    }

    fun deleteUserAccount(context: Context) {
        viewModelScope.launch {
            deleteUserUseCase.invoke()
            updateProfile()
        }
        updateShowDeleteAccountDialog(false)
    }

    fun refreshProfile() {
        updateProfile()
        val user = auth.currentUser?.takeUnless { it.isAnonymous } ?: return
        if (accountUiState.value.userName != null && accountUiState.value.userEmail != null) return
        viewModelScope.launch {
            try {
                user.reload().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Sentry.captureException(e)
            }
            updateProfile()
        }
    }

    private fun updateProfile() {
        val user = auth.currentUser
        val google = user?.providerData?.firstOrNull { it.providerId == GoogleAuthProvider.PROVIDER_ID }
        _accountUiState.update {
            it.copy(
                signedIn = user != null,
                guest = user?.isAnonymous == true,
                userEmail = user?.email?.takeIf(String::isNotBlank) ?: google?.email?.takeIf(String::isNotBlank),
                userName = user?.displayName?.trim()?.takeIf(String::isNotEmpty)
                    ?: google?.displayName?.trim()?.takeIf(String::isNotEmpty),
                renamePlayerState = if (user == null) RenamePlayerState.CLOSED else it.renamePlayerState,
            )
        }
    }

    fun showRenamePlayerDialog() {
        if (auth.currentUser != null) {
            _accountUiState.update { it.copy(renamePlayerState = RenamePlayerState.EDITING) }
        }
    }

    fun dismissRenamePlayerDialog() {
        _accountUiState.update {
            if (it.renamePlayerState == RenamePlayerState.SAVING) it
            else it.copy(renamePlayerState = RenamePlayerState.CLOSED)
        }
    }

    fun renamePlayer(input: String) {
        val user = auth.currentUser ?: return
        val name = input.trim()
        val state = accountUiState.value
        if (name.isEmpty() || name == state.userName ||
            state.renamePlayerState !in listOf(RenamePlayerState.EDITING, RenamePlayerState.FAILED)
        ) return

        _accountUiState.update { it.copy(renamePlayerState = RenamePlayerState.SAVING) }
        viewModelScope.launch {
            val result = try {
                val profile = UserProfileChangeRequest.Builder().setDisplayName(name).build()
                user.updateProfile(profile).await()
                RenamePlayerState.CLOSED
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Sentry.captureException(e)
                RenamePlayerState.FAILED
            }
            if (auth.currentUser?.uid == user.uid) {
                updateProfile()
                _accountUiState.update { it.copy(renamePlayerState = result) }
            }
        }
    }

    fun openPrivacyPolicyLink(context: Context){
        val privacyPolicyUri = context.getString(R.string.privacyPolicyLink)
        val intent = Intent(Intent.ACTION_VIEW, privacyPolicyUri.toUri())
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.errorToOpenLink), Toast.LENGTH_LONG).show()
            if (e !is ActivityNotFoundException) Sentry.captureException(e)
        }
    }

    fun setClickOnButton(context: Context) {
        viewModelScope.launch {
            val user = auth.currentUser
            try {
                when {
                    user == null -> signInWithGoogleUseCase.invoke()
                    user.isAnonymous -> linkQuestWithGoogleUseCase.invoke(onUserUpdated = ::updateProfile)
                    else -> logoutUseCase.invoke()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, R.string.googleSignInFailed, Toast.LENGTH_LONG).show()
            } finally {
                updateProfile()
            }
        }
    }
}
