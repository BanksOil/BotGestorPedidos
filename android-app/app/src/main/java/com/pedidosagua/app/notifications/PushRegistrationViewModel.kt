package com.pedidosagua.app.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class PushRegistrationViewModel @Inject constructor(
    private val pushTokenSyncer: PushTokenSyncer
) : ViewModel() {
    fun syncToken(deviceToken: String) {
        viewModelScope.launch {
            pushTokenSyncer.sync(deviceToken)
        }
    }

    fun syncStoredToken() {
        viewModelScope.launch {
            pushTokenSyncer.sync()
        }
    }
}
