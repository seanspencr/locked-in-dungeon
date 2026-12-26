package com.example.lockedindungeon.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lockedindungeon.viewmodels.WriteTagDialogState
import com.example.lockedindungeon.viewmodels.WriteTagViewModel

@Composable
fun WriteTagMessageDialog(
    onDismiss: () -> Unit,
    viewModel: WriteTagViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val dismissAndReset = {
        viewModel.reset()
        onDismiss()
    }

    Dialog(
        onDismissRequest = dismissAndReset,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.dp),
            shape = RoundedCornerShape(32.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (state.writeTagDialogState) {
                    WriteTagDialogState.INPUT_MESSAGE -> {
                        Text(
                            text = "Message for future me",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "This note will be shown to you whenever you try to unblock your apps with your card.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(20.dp))

                        OutlinedTextField(
                            value = state.messageInput,
                            onValueChange = { viewModel.onMessageChanged(it) },
                            label = { Text("Message for future me") },
                            placeholder = { Text(WriteTagViewModel.DEFAULT_FUTURE_MESSAGE) },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )

                        state.errorMessage?.let { error ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(20.dp))

                        Button(
                            onClick = { viewModel.onMessageSubmit() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Continue")
                        }
                    }

                    WriteTagDialogState.WRITE_TAG -> {
                        Text(
                            text = "Register your card",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))

                        if (state.isTagDetected) {
                            Text(
                                text = state.statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (state.isWriteSuccess) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(20.dp))

                            if (state.isWriteSuccess) {
                                Button(
                                    onClick = dismissAndReset,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Done")
                                }
                            } else {
                                TextButton(onClick = { viewModel.backToInput() }) {
                                    Text("Edit message")
                                }
                            }
                        } else {
                            Text(
                                text = "Please tap your NFC card to save your message",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(16.dp))

                            TextButton(onClick = { viewModel.backToInput() }) {
                                Text("Edit message")
                            }
                        }
                    }
                }
            }
        }
    }
}
