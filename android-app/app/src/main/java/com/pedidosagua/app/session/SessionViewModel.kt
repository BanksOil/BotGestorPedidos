package com.pedidosagua.app.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedidosagua.app.data.local.SessionStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val sessionStore: SessionStore
) : ViewModel() {
    val token: StateFlow<String?> = sessionStore.token.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val isAuthenticated: StateFlow<Boolean> = token
        .map { !it.isNullOrBlank() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val userRole: StateFlow<String?> = sessionStore.userRole.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val isAdmin: StateFlow<Boolean> = userRole
        .map { it == "ADMIN" }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val isManager: StateFlow<Boolean> = userRole
        .map { it == "ADMIN" || it == "OPERADOR" }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false
        )

    val displayName: StateFlow<String?> = sessionStore.userName.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val userEmail: StateFlow<String?> = sessionStore.userEmail.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    fun saveSession(token: String, name: String, email: String, role: String) {
        viewModelScope.launch {
            sessionStore.saveSession(token, name, email, role)
        }
    }

    fun logout() {
        viewModelScope.launch {
            sessionStore.clear()
        }
    }
}
