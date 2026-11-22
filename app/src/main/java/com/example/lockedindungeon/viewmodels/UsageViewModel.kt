package com.example.lockedindungeon.viewmodels

import androidx.compose.runtime.State
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lockedindungeon.data.local.repositories.AppUsageRepository
import com.example.lockedindungeon.data.local.repositories.UsageStatsMinute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject


data class UsageViewmodelState(
    public val appUsage : List<UsageStatsMinute> = listOf()
)

@HiltViewModel
class UsageViewModel @Inject constructor (
    val appUsageRepository : AppUsageRepository
) : ViewModel(){

    private val _state : MutableState<UsageViewmodelState> = mutableStateOf(UsageViewmodelState(listOf()))
    public val state : State<UsageViewmodelState> = _state

    init {
        // UsageStatsManager queries block, the repository hops to its io dispatcher
        viewModelScope.launch {
            appUsageRepository.getUsageStats()?.let {
                _state.value = _state.value.copy(appUsage = it)
            }
        }
    }





}
