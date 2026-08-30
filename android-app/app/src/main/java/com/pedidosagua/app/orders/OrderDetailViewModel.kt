package com.pedidosagua.app.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedidosagua.app.data.local.SessionStore
import com.pedidosagua.app.data.model.OrderSummary
import com.pedidosagua.app.data.repository.OrdersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

data class OrderDetailState(
    val loading: Boolean = false,
    val order: OrderSummary? = null,
    val updatingCustomerPreference: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val ordersRepository: OrdersRepository,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(OrderDetailState())
    val state: StateFlow<OrderDetailState> = _state.asStateFlow()

    fun load(orderId: Int) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            _state.value = _state.value.copy(loading = true, error = null)
            runCatching {
                ordersRepository.getOrder(token, orderId)
            }.onSuccess {
                _state.value = _state.value.copy(loading = false, order = it)
            }.onFailure {
                _state.value = _state.value.copy(
                    loading = false,
                    error = it.message ?: "No fue posible cargar el pedido"
                )
            }
        }
    }

    fun markDelivered() {
        val orderId = _state.value.order?.id ?: return
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            runCatching {
                ordersRepository.deliverOrder(token, orderId)
            }.onSuccess {
                _state.value = _state.value.copy(order = it)
            }.onFailure {
                _state.value = _state.value.copy(error = it.message ?: "No fue posible entregar")
            }
        }
    }

    fun updateCustomerPreference(preferentialPricing: Boolean) {
        val orderId = _state.value.order?.id ?: return
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            _state.value = _state.value.copy(updatingCustomerPreference = true, error = null)
            runCatching {
                ordersRepository.updateCustomerPreference(token, orderId, preferentialPricing)
            }.onSuccess {
                _state.value = _state.value.copy(
                    order = it,
                    updatingCustomerPreference = false
                )
            }.onFailure {
                _state.value = _state.value.copy(
                    updatingCustomerPreference = false,
                    error = it.message ?: "No fue posible actualizar el cliente preferencial"
                )
            }
        }
    }
}
