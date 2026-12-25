package com.example.lockedindungeon.viewmodels

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.lockedindungeon.data.local.repositories.AppDatastoreRepository
import com.example.lockedindungeon.workers.SnoozeWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.Duration
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

data class NfcUnlockDialogState(
    val pastSelfMessage: String = "",
    val disableAttemptMessage: String? = null,
    val disableAttemptWord: String = "",
    /** Seconds left of the "slow down" wait after the attempt word matched, 0 when not waiting. */
    val cooldownSeconds: Int = 0,
    /** True once the cooldown finishes and the user can explicitly confirm Unblock. */
    val isReadyToUnblock: Boolean = false
)

@HiltViewModel
class NfcUnlockDialogViewmodel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val datastoreRepository: AppDatastoreRepository
) : ViewModel() {

    private val _state: MutableStateFlow<NfcUnlockDialogState> = MutableStateFlow(
        NfcUnlockDialogState(
            disableAttemptWord = datastoreRepository.settings.value.disableAttemptWord
        )
    )
    val state: StateFlow<NfcUnlockDialogState> = _state

    private val tag: String = "NfcUnlockDialogViewmodel"

    companion object {
        const val SNOOZE_WORK_NAME = "reactivate_blocking_after_snooze"

        /** How long the user has to wait after typing the disable attempt word correctly. */
        const val DISABLE_COOLDOWN_SECONDS = 30
    }

    private var cooldownJob: Job? = null

    init {
        viewModelScope.launch {
            datastoreRepository.settings.collect { setting ->
                _state.value = _state.value.copy(disableAttemptWord = setting.disableAttemptWord)
            }
        }
    }

    fun openWithMessage(pastSelfMessage: String) {
        cooldownJob?.cancel()
        _state.value = NfcUnlockDialogState(
            pastSelfMessage = pastSelfMessage,
            disableAttemptWord = datastoreRepository.settings.value.disableAttemptWord
        )
    }

    fun reset() {
        cooldownJob?.cancel()
        _state.value = NfcUnlockDialogState(
            disableAttemptWord = datastoreRepository.settings.value.disableAttemptWord
        )
    }

    fun scheduleSnooze(durationMinute: Int = 5) {
        Log.d(tag, "Scheduling snooze : $durationMinute")
        val request: OneTimeWorkRequest = OneTimeWorkRequestBuilder<SnoozeWorker>()
            .setInitialDelay(Duration.ofMinutes(durationMinute.toLong()))
            .build()

        WorkManager.getInstance(appContext).enqueue(request)
    }

    fun submitDisableAttemptWord(inputAttempt: String) {
        if (inputAttempt != _state.value.disableAttemptWord) {
            _state.value = _state.value.copy(
                disableAttemptMessage = "Make sure to type \"${_state.value.disableAttemptWord}\" exactly"
            )
            return
        }

        // matched: make the user wait before revealing the final Unblock button
        startDisableCooldown()
    }

    fun confirmUnblock(snoozeIntervalMinutes: Int, onSuccess: () -> Unit) {
        if (!_state.value.isReadyToUnblock) return
        scheduleSnooze(snoozeIntervalMinutes)
        onSuccess()
    }

    private fun startDisableCooldown() {
        cooldownJob?.cancel()
        Log.d(tag, "disable attempt word matched, cooling down for $DISABLE_COOLDOWN_SECONDS s")

        _state.value = _state.value.copy(
            disableAttemptMessage = null,
            cooldownSeconds = DISABLE_COOLDOWN_SECONDS,
            isReadyToUnblock = false
        )

        cooldownJob = viewModelScope.launch {
            for (remaining in DISABLE_COOLDOWN_SECONDS downTo 1) {
                _state.value = _state.value.copy(cooldownSeconds = remaining)
                delay(1000.milliseconds)
            }

            _state.value = _state.value.copy(
                cooldownSeconds = 0,
                isReadyToUnblock = true
            )
            Log.d(tag, "cooldown finished, waiting for final unblock confirmation")
        }
    }
}
