package com.pedidosagua.app.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedidosagua.app.data.local.SessionStore
import com.pedidosagua.app.data.model.AdminUser
import com.pedidosagua.app.data.repository.UsersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class UsersState(
    val loading: Boolean = false,
    val users: List<AdminUser> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class UsersViewModel @Inject constructor(
    private val usersRepository: UsersRepository,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(UsersState())
    val state: StateFlow<UsersState> = _state.asStateFlow()

    init {
        refresh()
        startAutoRefresh()
    }

    fun refresh() {
        viewModelScope.launch {
            refreshInternal(showLoader = true)
        }
    }

    fun createUser(
        name: String,
        email: String,
        password: String,
        role: String,
        active: Boolean
    ) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            runCatching {
                usersRepository.createUser(token, name, email, password, role, active)
            }.onSuccess {
                refreshInternal(showLoader = false)
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No fue posible crear el usuario")
            }
        }
    }

    fun updateUser(
        id: Int,
        name: String,
        email: String,
        role: String,
        active: Boolean
    ) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            runCatching {
                usersRepository.updateUser(token, id, name, email, role, active)
            }.onSuccess {
                refreshInternal(showLoader = false)
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No fue posible actualizar el usuario")
            }
        }
    }

    fun resetPassword(id: Int, password: String) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            runCatching {
                usersRepository.resetPassword(token, id, password)
            }.onSuccess {
                refreshInternal(showLoader = false)
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No fue posible resetear la contrasena")
            }
        }
    }

    fun deleteUser(id: Int) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            runCatching {
                usersRepository.deleteUser(token, id)
            }.onSuccess {
                refreshInternal(showLoader = false)
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No fue posible eliminar el usuario")
            }
        }
    }

    private fun startAutoRefresh() {
        viewModelScope.launch {
            while (isActive) {
                delay(AUTO_REFRESH_INTERVAL_MS)
                refreshInternal(showLoader = false)
            }
        }
    }

    private suspend fun refreshInternal(showLoader: Boolean) {
        val token = sessionStore.token.firstOrNull().orEmpty()
        if (token.isBlank()) return
        if (_state.value.loading) return

        if (showLoader || _state.value.users.isEmpty()) {
            _state.value = _state.value.copy(loading = true, error = null)
        } else {
            _state.value = _state.value.copy(error = null)
        }

        runCatching {
            usersRepository.getUsers(token)
        }.onSuccess { users ->
            _state.value = _state.value.copy(
                loading = false,
                users = users,
                error = null
            )
        }.onFailure {
            _state.value = _state.value.copy(
                loading = false,
                error = it.message ?: "No fue posible cargar usuarios"
            )
        }
    }

    private companion object {
        const val AUTO_REFRESH_INTERVAL_MS = 20_000L
    }
}
