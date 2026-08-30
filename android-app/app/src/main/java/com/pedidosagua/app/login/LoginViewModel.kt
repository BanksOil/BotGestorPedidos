package com.pedidosagua.app.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedidosagua.app.data.local.SessionStore
import com.pedidosagua.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginState(
    val email: String = "admin@pedidos.local",
    val password: String = "Admin12345!",
    val loading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun onEmailChange(value: String) {
        _state.value = _state.value.copy(email = value, error = null)
    }

    fun onPasswordChange(value: String) {
        _state.value = _state.value.copy(password = value, error = null)
    }

    fun login() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching {
                authRepository.login(_state.value.email, _state.value.password)
            }.onSuccess { response ->
                sessionStore.saveSession(
                    token = response.token,
                    name = response.user.name,
                    email = response.user.email,
                    role = response.user.role
                )
                _state.value = _state.value.copy(loading = false)
            }.onFailure {
                _state.value = _state.value.copy(
                    loading = false,
                    error = it.message ?: "No fue posible iniciar sesion"
                )
            }
        }
    }
}
