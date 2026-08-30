package com.pedidosagua.app.pricing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedidosagua.app.data.local.SessionStore
import com.pedidosagua.app.data.model.BottlePricingSettings
import com.pedidosagua.app.data.repository.PricingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

data class PricingSettingsState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val settings: BottlePricingSettings? = null,
    val error: String? = null
)

@HiltViewModel
class PricingSettingsViewModel @Inject constructor(
    private val pricingRepository: PricingRepository,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(PricingSettingsState())
    val state: StateFlow<PricingSettingsState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching {
                pricingRepository.getBottlePricingSettings(token)
            }.onSuccess {
                _state.value = _state.value.copy(
                    loading = false,
                    settings = it
                )
            }.onFailure {
                _state.value = _state.value.copy(
                    loading = false,
                    error = it.message ?: "No fue posible cargar la configuracion de precios"
                )
            }
        }
    }

    fun save(normalBottlePrice: Double, preferentialBottlePrice: Double) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            _state.value = _state.value.copy(saving = true, error = null)
            runCatching {
                pricingRepository.updateBottlePricingSettings(
                    token = token,
                    normalBottlePrice = normalBottlePrice,
                    preferentialBottlePrice = preferentialBottlePrice
                )
            }.onSuccess {
                _state.value = _state.value.copy(
                    saving = false,
                    settings = it
                )
            }.onFailure {
                _state.value = _state.value.copy(
                    saving = false,
                    error = it.message ?: "No fue posible guardar la configuracion de precios"
                )
            }
        }
    }
}
