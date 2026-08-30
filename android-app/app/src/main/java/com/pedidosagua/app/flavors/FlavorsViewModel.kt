package com.pedidosagua.app.flavors

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedidosagua.app.data.local.SessionStore
import com.pedidosagua.app.data.model.Flavor
import com.pedidosagua.app.data.repository.FlavorsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FlavorsState(
    val loading: Boolean = false,
    val flavors: List<Flavor> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class FlavorsViewModel @Inject constructor(
    private val flavorsRepository: FlavorsRepository,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(FlavorsState())
    val state: StateFlow<FlavorsState> = _state.asStateFlow()

    init {
        refresh()
        startAutoRefresh()
    }

    fun refresh() {
        viewModelScope.launch {
            refreshInternal(showLoader = true)
        }
    }

    fun saveFlavor(
        flavorId: Int,
        name: String,
        price: Double,
        colorHex: String,
        seasonal: Boolean
    ) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            runCatching {
                flavorsRepository.saveFlavor(token, flavorId, name, price, colorHex, false)
            }.onSuccess {
                refreshInternal(showLoader = false)
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No fue posible guardar")
            }
        }
    }

    fun toggleStatus(flavor: Flavor) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            runCatching {
                flavorsRepository.updateStatus(token, flavor.id, !flavor.active)
            }.onSuccess {
                refreshInternal(showLoader = false)
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No fue posible actualizar")
            }
        }
    }

    fun deleteFlavor(flavor: Flavor) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            runCatching {
                flavorsRepository.deleteFlavor(token, flavor.id)
            }.onSuccess {
                refreshInternal(showLoader = false)
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No fue posible eliminar")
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

        if (showLoader || _state.value.flavors.isEmpty()) {
            _state.value = _state.value.copy(loading = true, error = null)
        } else {
            _state.value = _state.value.copy(error = null)
        }

        runCatching {
            flavorsRepository.getFlavors(token)
        }.onSuccess {
            _state.value = _state.value.copy(
                loading = false,
                flavors = it,
                error = null
            )
        }.onFailure {
            _state.value = _state.value.copy(
                loading = false,
                error = it.message ?: "No fue posible cargar sabores"
            )
        }
    }

    private companion object {
        const val AUTO_REFRESH_INTERVAL_MS = 20_000L
    }
}
