package com.example.lockedindungeon.screens

 import android.util.Log
 import androidx.compose.foundation.layout.Arrangement
 import androidx.compose.foundation.layout.Box
 import androidx.compose.foundation.layout.Column
 import androidx.compose.foundation.layout.fillMaxSize
 import androidx.compose.foundation.layout.padding
 import androidx.compose.material3.Button
 import androidx.compose.material3.MaterialTheme
 import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
 import androidx.compose.runtime.remember
 import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.LaunchedEffect
 import androidx.compose.runtime.mutableStateOf
 import androidx.compose.runtime.setValue
 import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
 import androidx.compose.ui.text.style.TextAlign
 import androidx.lifecycle.compose.collectAsStateWithLifecycle
 import com.dotlottie.dlplayer.OpenUrlPolicy
 import com.lottiefiles.dotlottie.core.compose.runtime.DotLottieController
 import com.example.lockedindungeon.components.MessageToast
 import com.example.lockedindungeon.components.NfcUnlockDialog
import com.example.lockedindungeon.components.NotificationRequestDialog
import com.example.lockedindungeon.components.WriteTagPasswordDialog
 import com.example.lockedindungeon.utils.auth.IdentityManager
 import com.example.lockedindungeon.viewmodels.HomeViewModel
 import com.example.lockedindungeon.viewmodels.NfcUnlockDialogViewmodel
 import com.example.lockedindungeon.viewmodels.WriteTagViewModel
 import com.google.firebase.Firebase
 import com.google.firebase.crashlytics.crashlytics
 import com.lottiefiles.dotlottie.core.util.DotLottieEventListener

@Composable
fun HomeScreen(
    modifier : Modifier = Modifier,
    viewModel : HomeViewModel = hiltViewModel(),
    writeTagViewModel : WriteTagViewModel = hiltViewModel(),
    nfcUnlockDialogViewmodel: NfcUnlockDialogViewmodel = hiltViewModel(),
    isNotificationEnabled : Boolean = true,
    onRequestNotificationPermission : () -> Unit = {},
    onNavigateToLogin : () -> Unit = {}
    )
{
    val controller = remember { DotLottieController() }
    var isAnimationLoaded by remember { mutableStateOf(false) }
    var isStateMachineStarted by remember { mutableStateOf(false) }
    val lottieOnLoadListener = remember {
        object : DotLottieEventListener {
            override fun onLoad() { isAnimationLoaded = true }
        }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isLoggedIn by IdentityManager.isLoggedIn.collectAsStateWithLifecycle()
    var isWriteTagDialogOpen by rememberSaveable { mutableStateOf(false) }

    MessageToast(message = state.errorMessage, onShown = viewModel::clearError)
    LaunchedEffect(isAnimationLoaded) {
        if (isAnimationLoaded) {
             val loaded = controller.stateMachineLoad("StateMachine1")
           Log.d("HomeScreen", "Statemachine loaded : ${loaded.toString()}")
            if (loaded) {
                val started = controller.stateMachineStart(
                    OpenUrlPolicy(requireUserInteraction = false, whitelist = listOf("*"))
                )
                Log.d("HomeScreen", "Started: $started") // check this specifically
                isStateMachineStarted = started
            }
        }
    }

    LaunchedEffect(isStateMachineStarted, state.isBlockActive) {
        if (isStateMachineStarted) {
            controller.stateMachineSetBooleanInput("is_active", viewModel.state.value.isBlockActive)
            Log.d("HomeScreen", "Statemachine toggled")
        }
    }


    Column(
        Modifier.padding(48.dp).fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if(!IdentityManager.username.isNullOrEmpty()){
            Text(text = "Hello ${IdentityManager.username}")
        }

        Text(text = "${state.currentDayStreak}", modifier = modifier, style = MaterialTheme.typography.displayMedium, textAlign = TextAlign.Center)
        Text(text = "Day Streak", modifier = modifier, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall)


        Box(
            Modifier.fillMaxSize().weight(1f),
            Alignment.Center
        ){

//            DotLottieAnimation(
//                source = DotLottieSource.Asset("switch-toggle.lottie"),
//                controller = controller,
//                eventListeners = listOf(lottieOnLoadListener),
//                modifier = Modifier
//                    .size(100.dp)
//                    .clickable(onClick = { viewModel.toggleBlockActive() })
//            )
            Text(text = when(state.isBlockActive){
                true -> "Tap card to disable"
                false -> "Tap card to enable"
            }, modifier = modifier)

        }


        Button(onClick = {
            writeTagViewModel.reset()
            isWriteTagDialogOpen = true
        }) {
            Text(text = "Reset / Register new card")
        }

//        Button(
//            onClick = {
//                Firebase.crashlytics.log("Crashed")
//                throw RuntimeException("testing crash")
//            }
//        ){
//            Text(text = "test crash")
//        }

        if (!isLoggedIn) {
            TextButton(onClick = onNavigateToLogin) {
                Text(text = "Sign in")
            }
        }

        if(state.isNfcDialogOpen){
            NfcUnlockDialog(
                viewModel = nfcUnlockDialogViewmodel,
                onDismiss = {
                    viewModel.dismissNfcDialog()
                    nfcUnlockDialogViewmodel.reset()
                },
                onDisableSuccess = {
                    viewModel.dismissNfcDialog()
                    nfcUnlockDialogViewmodel.reset()
                    viewModel.toggleBlockActive()
                }
            )
        }

        if(isWriteTagDialogOpen) {
            WriteTagPasswordDialog(
                viewModel = writeTagViewModel,
                onDismiss = { isWriteTagDialogOpen = false }
            )
        }

        if(!isNotificationEnabled && !state.isNotificationDialogDismissed){
            NotificationRequestDialog(
                onDismiss = { viewModel.dismissNotificationDialog() },
                onAccept = { accepted ->
                    viewModel.dismissNotificationDialog()
                    if (accepted) onRequestNotificationPermission()
                }
            )
        }
    }

}

@Preview(showBackground = true)
@Composable
fun HomePreview(){
    HomeScreen()
}