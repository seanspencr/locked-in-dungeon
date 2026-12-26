package com.example.lockedindungeon.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds


@HiltViewModel
class MainViewmodel @Inject constructor() : ViewModel() {
//    cuma dipake utk state isLoading (splashScreen)

    private val _isReady = MutableStateFlow(false)
    public val isReady = _isReady

    init {
        viewModelScope.launch {
            delay(800.milliseconds)
            _isReady.value = true
        }
    }
}