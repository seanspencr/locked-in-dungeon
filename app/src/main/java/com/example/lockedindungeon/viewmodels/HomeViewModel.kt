package com.example.lockedindungeon.viewmodels

import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lockedindungeon.data.local.repositories.AppDatastoreRepository
import com.example.lockedindungeon.data.model.ApiResult
import com.example.lockedindungeon.data.remote.AuthRepository
import com.example.lockedindungeon.dto.MeResponse
import com.example.lockedindungeon.utils.nfc.decryptNfcMessage
import com.example.lockedindungeon.utils.nfc.parseNdefIntent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeState (
    public val message : String = "Test Home State",
    public val isBlockActive : Boolean = false,
    public val currentDayStreak : Int = 0,
    public val isNfcDialogOpen : Boolean = false,
    public val isWriteTagDialogOpen : Boolean = false,
    public val isNotificationDialogDismissed : Boolean = false,
    /** Last network or NFC failure, shown once by the screen and then cleared. */
    public val errorMessage : String? = null,
    /** Short one-shot feedback (e.g. blocking enabled), shown once and then cleared. */
    public val statusMessage : String? = null
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val stateRepository: AppDatastoreRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _state: MutableStateFlow<HomeState> = MutableStateFlow(HomeState())
    public val state : StateFlow<HomeState> = _state

    init {
        viewModelScope.launch {
            stateRepository.isActive.collect { active ->
                _state.value = _state.value.copy(isBlockActive = active)
            }
        }

        viewModelScope.launch {
            stateRepository.currentDayStreak.collect { streak ->
                _state.value = _state.value.copy(currentDayStreak = streak)
            }
        }

        hydrateUser()
    }

    /**
     * Entry point for a card tapped outside the register-a-card step:
     * - Blocking OFF + valid encrypted note on card -> enable blocking immediately.
     * - Blocking OFF + no valid note yet (first time / unregistered card) -> prompt for "Message for future me".
     * - Blocking ON  + valid encrypted note on card -> open unlock dialog showing the past-self note.
     * - Blocking ON  + unrecognized card -> reject without disabling blocking.
     */
    public fun onNdefIntent(
        intent: Intent,
        onOpenUnlockDialog: (pastSelfMessage: String) -> Unit,
        onRequireCardSetup: () -> Unit
    ) {
        val rawPayload = parseNdefIntent(intent)?.firstOrNull()?.firstOrNull()
        val pastSelfMessage = rawPayload?.let { decryptNfcMessage(it) }
        val isActive = stateRepository.isActive.value

        when {
            !isActive && pastSelfMessage != null -> {
                viewModelScope.launch {
                    stateRepository.setActive(true)
                }
                _state.value = _state.value.copy(statusMessage = "Blocking enabled")
            }
            !isActive -> {
                onRequireCardSetup()
                _state.value = _state.value.copy(isWriteTagDialogOpen = true)
            }
            pastSelfMessage != null -> {
                onOpenUnlockDialog(pastSelfMessage)
                _state.value = _state.value.copy(isNfcDialogOpen = true)
            }
            else -> {
                _state.value = _state.value.copy(
                    errorMessage = "Unrecognized card. Tap your registered card to unblock."
                )
            }
        }
    }

    public fun toggleBlockActive(){
        viewModelScope.launch {
            stateRepository.setActive(!stateRepository.isActive.value)
        }
    }

    public fun disableBlocking() {
        viewModelScope.launch {
            stateRepository.setActive(false)
        }
    }

    // ---------------------------------------------------------------- Dialogs

    public fun dismissNfcDialog(){
        _state.value = _state.value.copy(
            isNfcDialogOpen = false
        )
    }

    public fun openWriteTagDialog() {
        _state.value = _state.value.copy(
            isWriteTagDialogOpen = true
        )
    }

    public fun dismissWriteTagDialog() {
        _state.value = _state.value.copy(
            isWriteTagDialogOpen = false
        )
    }

    // -------------------------------------------------------- NotificationDialog

    /** Hides the "turn on notifications" prompt after the user answered it. */
    public fun dismissNotificationDialog(){
        _state.value = _state.value.copy(
            isNotificationDialogDismissed = true
        )
    }

    public fun hydrateUser(){
        viewModelScope.launch(Dispatchers.IO) {
            val userInfo = authRepository.tryGetUserInfo();
            when(userInfo) {
                is ApiResult.Error -> {
                    Log.d("HomeViewModel", "hydrateUser failed: ${userInfo.message}")
                    _state.value = _state.value.copy(errorMessage = userInfo.message)
                }
                is ApiResult.Success<MeResponse> -> {
                    setMessage("Hello ${userInfo.component2().username}")
                }
            }
        }
    }

    public fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    public fun clearStatus() {
        _state.value = _state.value.copy(statusMessage = null)
    }

    public fun setMessage(message : String) {
        _state.value = _state.value.copy(
            message = message
        )
    }
}
