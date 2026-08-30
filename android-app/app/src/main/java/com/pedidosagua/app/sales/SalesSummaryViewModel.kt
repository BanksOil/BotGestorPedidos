package com.pedidosagua.app.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedidosagua.app.data.local.SessionStore
import com.pedidosagua.app.data.model.DailySalesSummary
import com.pedidosagua.app.data.model.OrderSummary
import com.pedidosagua.app.data.repository.OrdersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SalesSummaryState(
    val loading: Boolean = false,
    val summaries: List<DailySalesSummary> = emptyList(),
    val deliveredOrders: List<OrderSummary> = emptyList(),
    val error: String? = null
) {
    val totalOrders: Long
        get() = summaries.sumOf { it.deliveredOrders }

    val totalBottles: Long
        get() = summaries.sumOf { it.totalBottles }

    val totalAmount: Double
        get() = summaries.sumOf { it.totalAmount }
}

@HiltViewModel
class SalesSummaryViewModel @Inject constructor(
    private val ordersRepository: OrdersRepository,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(SalesSummaryState())
    val state: StateFlow<SalesSummaryState> = _state.asStateFlow()

    init {
        refresh()
        startAutoRefresh()
    }

    fun refresh() {
        viewModelScope.launch {
            refreshInternal(showLoader = true)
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

        if (showLoader || _state.value.summaries.isEmpty()) {
            _state.value = _state.value.copy(loading = true, error = null)
        } else {
            _state.value = _state.value.copy(error = null)
        }

        runCatching {
            Pair(
                ordersRepository.getDailySalesSummary(token),
                ordersRepository.getOrders(token, "DELIVERED")
            )
        }.onSuccess { (summaries, deliveredOrders) ->
            _state.value = _state.value.copy(
                loading = false,
                summaries = summaries,
                deliveredOrders = deliveredOrders,
                error = null
            )
        }.onFailure {
            _state.value = _state.value.copy(
                loading = false,
                error = it.message ?: "No fue posible cargar las ventas"
            )
        }
    }

    private companion object {
        const val AUTO_REFRESH_INTERVAL_MS = 20_000L
    }
}
