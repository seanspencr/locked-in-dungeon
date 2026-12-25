package com.example.lockedindungeon.viewmodels

import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lockedindungeon.data.local.repositories.AppDatastoreRepository
import com.example.lockedindungeon.utils.nfc.WriteTagResult
import com.example.lockedindungeon.utils.nfc.encryptNfcMessage
import com.example.lockedindungeon.utils.nfc.writeToTag
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class WriteTagDialogState {
    INPUT_MESSAGE,
    WRITE_TAG,
}

data class WriteTagState(
    val writeTagDialogState: WriteTagDialogState = WriteTagDialogState.INPUT_MESSAGE,
    val messageInput: String = "",
    val isTagDetected: Boolean = false,
    val isWriteSuccess: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    /** True when triggered by tapping an unregistered card to start blocking for the first time. */
    val enableBlockingOnSuccess: Boolean = false,
)

/**
 * State of the register-a-card flow shown by [com.example.lockedindungeon.components.WriteTagMessageDialog].
 * Used from both the home and the settings screen, so a single instance is hoisted in
 * NavigationParent and MainActivity hands tapped cards to it.
 */
@HiltViewModel
class WriteTagViewModel @Inject constructor(
    private val datastoreRepository: AppDatastoreRepository,
    private val ioDispatcher: CoroutineDispatcher
) : ViewModel() {

    companion object {
        const val DEFAULT_FUTURE_MESSAGE =
            "I believe my future self will stay mindful with device and app usage"
    }

    private val _state: MutableStateFlow<WriteTagState> = MutableStateFlow(WriteTagState())
    val state: StateFlow<WriteTagState> = _state

    /** Clears the flow, called when the dialog gets opened or dismissed. */
    fun reset(enableBlockingOnSuccess: Boolean = false) {
        _state.value = WriteTagState(enableBlockingOnSuccess = enableBlockingOnSuccess)
    }

    fun onMessageChanged(newStr: String) {
        _state.value = _state.value.copy(
            messageInput = newStr,
            errorMessage = null
        )
    }

    fun onMessageSubmit() {
        _state.value = _state.value.copy(
            writeTagDialogState = WriteTagDialogState.WRITE_TAG,
            isTagDetected = false,
            isWriteSuccess = false,
            statusMessage = null,
            errorMessage = null
        )
    }

    fun backToInput() {
        _state.value = _state.value.copy(
            writeTagDialogState = WriteTagDialogState.INPUT_MESSAGE,
            isTagDetected = false,
            isWriteSuccess = false,
            statusMessage = null
        )
    }

    /**
     * Hands a tapped card to the dialog while the user is waiting on the write step. Returns true
     * when the card write was handled, false when no card is being registered right now, so the
     * caller can route the card somewhere else.
     */
    fun onNdefIntent(intent: Intent): Boolean {
        val current = _state.value
        if (current.writeTagDialogState != WriteTagDialogState.WRITE_TAG) return false
        if (current.isWriteSuccess) return true

        viewModelScope.launch(ioDispatcher) {
            writeTag(intent)
        }
        return true
    }

    private suspend fun writeTag(intent: Intent) {
        val current = _state.value
        val plaintext = current.messageInput.trim().ifEmpty { DEFAULT_FUTURE_MESSAGE }
        val tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)

        if (tag == null) {
            _state.value = _state.value.copy(
                isTagDetected = true,
                isWriteSuccess = false,
                statusMessage = "Failed to detect tag, please try again"
            )
            return
        }

        val encrypted = runCatching { encryptNfcMessage(plaintext) }.getOrNull()
        if (encrypted == null) {
            _state.value = _state.value.copy(
                isTagDetected = true,
                isWriteSuccess = false,
                statusMessage = "Failed to encrypt message, please try again"
            )
            return
        }

        when (val result = writeToTag(tag, encrypted)) {
            WriteTagResult.Success -> {
                if (current.enableBlockingOnSuccess) {
                    datastoreRepository.setActive(true)
                }
                _state.value = _state.value.copy(
                    isTagDetected = true,
                    isWriteSuccess = true,
                    statusMessage = if (current.enableBlockingOnSuccess) {
                        "Message saved to card and blocking is now active"
                    } else {
                        "Message successfully written to card"
                    }
                )
            }
            is WriteTagResult.TooLarge -> {
                _state.value = _state.value.copy(
                    isTagDetected = true,
                    isWriteSuccess = false,
                    statusMessage = "Message is too long for this card (${result.requiredBytes}/${result.maxBytes} bytes). Go back and shorten it."
                )
            }
            WriteTagResult.NotWritable -> {
                _state.value = _state.value.copy(
                    isTagDetected = true,
                    isWriteSuccess = false,
                    statusMessage = "This NFC card is read-only"
                )
            }
            WriteTagResult.Error -> {
                _state.value = _state.value.copy(
                    isTagDetected = true,
                    isWriteSuccess = false,
                    statusMessage = "Failed to write to card, please try again"
                )
            }
        }
    }
}
