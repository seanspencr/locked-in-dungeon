package com.example.lockedindungeon.components

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Shows [message] as a toast once, then asks the view model to clear it so a recomposition does not
 * replay the same message. Used for both errors and confirmations.
 */
@Composable
fun MessageToast(message : String?, onShown : () -> Unit) {
    val context = LocalContext.current

    LaunchedEffect(message) {
        if (message != null) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            onShown()
        }
    }
}
