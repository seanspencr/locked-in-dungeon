package com.example.lockedindungeon.components

import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lockedindungeon.viewmodels.NfcUnlockDialogViewmodel

@Composable
fun NfcUnlockDialog(
    viewModel: NfcUnlockDialogViewmodel = viewModel(),
    onDismiss: () -> Unit,
    onDisableSuccess: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var inputDisableAttemptWord by remember { mutableStateOf("") }

    // how long the block stays off before SnoozeWorker turns it back on
    val snoozeIntervalOptions = listOf(1, 5, 10)
    var snoozeIntervalMinutes by remember { mutableStateOf(5) }
    var isSnoozeMenuOpen by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val vibrator: Vibrator? = remember(context) {
        context.getSystemService<VibratorManager>()?.defaultVibrator
    }

    val startVibrate = {
        vibrator?.vibrate(
            VibrationEffect.createWaveform(
                longArrayOf(0, 1000, 1000), 1
            )
        )
    }

    val stopVibrate = {
        vibrator?.cancel()
    }

    val isCoolingDown = state.cooldownSeconds > 0
    LaunchedEffect(isCoolingDown) {
        if (isCoolingDown) startVibrate() else stopVibrate()
    }

    DisposableEffect(Unit) {
        onDispose { stopVibrate() }
    }

    Dialog(
        onDismissRequest = {
            stopVibrate()
            onDismiss()
        },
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
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TitleBar(text = "Do me a favor")

                if (state.pastSelfMessage.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Here is a little note from your past self",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.secondaryContainer,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "\"${state.pastSelfMessage}\"",
                            style = MaterialTheme.typography.bodyLarge,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(20.dp))
                }

                Text(
                    text = "Please fill exactly like the hint",
                    textAlign = TextAlign.Center
                )

                state.disableAttemptMessage?.let { errorMsg ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = errorMsg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(16.dp))

                TextField(
                    value = inputDisableAttemptWord,
                    onValueChange = { inputDisableAttemptWord = it },
                    enabled = !isCoolingDown && !state.isReadyToUnblock,
                    placeholder = { Text(state.disableAttemptWord) },
                    label = { Text("For unblocking the apps i commited to block, I declare that I am a") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(20.dp))

                Box {
                    OutlinedButton(
                        onClick = { isSnoozeMenuOpen = true },
                        enabled = !isCoolingDown
                    ) {
                        Text("Reactivate blocking after ${intervalLabel(snoozeIntervalMinutes)}")
                    }

                    DropdownMenu(
                        expanded = isSnoozeMenuOpen,
                        onDismissRequest = { isSnoozeMenuOpen = false }
                    ) {
                        snoozeIntervalOptions.forEach { minutes ->
                            DropdownMenuItem(
                                text = { Text(intervalLabel(minutes)) },
                                onClick = {
                                    snoozeIntervalMinutes = minutes
                                    isSnoozeMenuOpen = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))

                when {
                    isCoolingDown -> {
                        Text(
                            text = "Slow down, will continue after timer runs out",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(8.dp))

                        // ticks down while the user is not allowed to continue
                        Slider(
                            value = state.cooldownSeconds.toFloat(),
                            onValueChange = {},
                            valueRange = 0f..NfcUnlockDialogViewmodel.DISABLE_COOLDOWN_SECONDS.toFloat(),
                            enabled = false,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "${state.cooldownSeconds}s left",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(12.dp))

                        TextButton(
                            onClick = {
                                stopVibrate()
                                onDismiss()
                            }
                        ) {
                            Text("Cancel")
                        }
                    }

                    state.isReadyToUnblock -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = {
                                    viewModel.confirmUnblock(
                                        snoozeIntervalMinutes = snoozeIntervalMinutes,
                                        onSuccess = onDisableSuccess
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Unblock")
                            }
                        }
                    }

                    else -> {
                        Button(
                            onClick = {
                                viewModel.submitDisableAttemptWord(inputAttempt = inputDisableAttemptWord)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Declare")
                        }

                        Spacer(Modifier.height(4.dp))

                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}

private fun intervalLabel(minutes: Int) = if (minutes == 1) "1 minute" else "$minutes minutes"
