package com.example.lockedindungeon.components

import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.getSystemService
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lockedindungeon.viewmodels.NfcUnlockDialogStateEnum
import com.example.lockedindungeon.viewmodels.NfcUnlockDialogViewmodel

@Composable
fun NfcUnlockDialog(
    viewModel: NfcUnlockDialogViewmodel = viewModel(),
    onDismiss: () -> Unit,
    onDisableSuccess: () -> Unit
) {

    val state by viewModel.state.collectAsStateWithLifecycle()

    var inputPassword by remember { mutableStateOf("") }
    var inputDisableAttemptWord by remember { mutableStateOf("") }

    // how long the block stays off before SnoozeWorker turns it back on
    val snoozeIntervalOptions = listOf(1, 5, 10)
    var snoozeIntervalMinutes by remember { mutableStateOf(5) }
    var isSnoozeMenuOpen by remember { mutableStateOf(false) }

    var context = LocalContext.current
    var vibrator : Vibrator? = context.getSystemService<VibratorManager>()?.defaultVibrator

    var startVibrate = {
        vibrator?.vibrate(
            VibrationEffect.createWaveform(
                longArrayOf(0, 1000, 1000), 1
            )
        )
    }

    var stopVibrate = {
        vibrator?.cancel()
    }
    Dialog(
        onDismissRequest = onDismiss,
        DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .padding(16.dp),
            shape = RoundedCornerShape(32.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                Arrangement.Center,
                Alignment.CenterHorizontally
            ) {

                when(state.state){
                    NfcUnlockDialogStateEnum.INPUT_PASSWORD -> {

                        Text(
                            "Please enter your password",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        state.passwordInputMessage?.let {
                            Text(it, textAlign = TextAlign.Center)
                        }

                        Spacer(Modifier.height(24.dp))

                        TextField(
                            value = inputPassword,
                            onValueChange = { inputPassword = it },
                            label = { Text("Password") }
                        )

                        Spacer(Modifier.height(24.dp))

                        Box {
                            OutlinedButton(onClick = { isSnoozeMenuOpen = true }) {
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

                        Spacer(Modifier.height(24.dp))

                        Button({
                            viewModel.submitPassword(
                                inputPassword = inputPassword,
                                onSuccess = {
                                    // blocking goes off now, SnoozeWorker brings it back after the interval
                                    viewModel.scheduleSnooze(snoozeIntervalMinutes)
                                    viewModel.continueState(onDisableSuccess)
                                }
                            )
                        }) {
                            Text("Submit")
                        }



                    }
                    NfcUnlockDialogStateEnum.INPUT_DISABLE_ATTEMPT_WORD -> {
                        TitleBar(text = "Do me a favor")


                        Text(
                            "Please fill exactly like the hint",
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        state.disableAttemptMessage?.let {
                            Text(it, textAlign = TextAlign.Center)
                        }

                        Spacer(Modifier.height(24.dp))

                        TextField(
                            value = inputDisableAttemptWord,
                            onValueChange = { inputDisableAttemptWord = it },
                            placeholder = { state.disableAttemptWord?.let { Text(it) } },
                            label = {Text("For unblocking the apps i commited to block, I declare that I am a")},
                        )

                        Spacer(Modifier.height(24.dp))

                        if (state.cooldownSeconds > 0) {



                            Text(
                                "Slow down, will continue after timer runs out",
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
                                "${state.cooldownSeconds}s left",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        } else {

                            Button({
                                viewModel.submitDisableAttemptWord(
                                    inputAttempt = inputDisableAttemptWord,
                                    onSuccess = {
                                        stopVibrate()
                                        viewModel.continueState(onDismiss)
                                    }

                                )

                                startVibrate()
                            }) {
                                Text("Declare")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun intervalLabel(minutes : Int) = if (minutes == 1) "1 minute" else "$minutes minutes"
