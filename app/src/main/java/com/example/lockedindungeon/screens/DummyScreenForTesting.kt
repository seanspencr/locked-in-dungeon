package com.example.lockedindungeon.screens

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.getSystemService
import androidx.core.view.HapticFeedbackConstantsCompat


@Composable
fun DummyScreenForTesting(){

    val context = LocalContext.current
    val vibratorManager : VibratorManager = context.getSystemService<VibratorManager>() ?: throw Exception("cant retrieve vibratorr manager")
    val vibrator = vibratorManager.defaultVibrator
    Column(
        Modifier.verticalScroll(rememberScrollState())
    ) {
        HapticFeedbackType.values().map {
            it -> TextAndHapticButton(name = it.toString(), type = it)
        }


//
        Text("vibration")



        OutlinedButton(
            onClick = {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        1000, 10
                    )
                )
            }
        ) {
            Text(text = "Oneshot Vibration")
        }

        OutlinedButton(
            onClick = {
                vibrator.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 500, 300), 1
                    )
                )
            }
        ) {
            Text(text = "Waveform Vibration")
        }

    }

}

@Composable
fun TextAndHapticButton(
    name : String, type : HapticFeedbackType
){
    val haptic = LocalHapticFeedback.current
    Column() {
        Text(text = name)
        Button(onClick = {
            haptic.performHapticFeedback(type)
        }) {
            Text(text = name)
        }
    }
}
