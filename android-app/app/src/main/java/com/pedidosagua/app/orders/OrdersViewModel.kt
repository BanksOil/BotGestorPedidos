package com.pedidosagua.app.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pedidosagua.app.data.model.AssignableUser
import com.pedidosagua.app.data.model.FlavorPreparationSummary
import com.pedidosagua.app.data.local.SessionStore
import com.pedidosagua.app.data.model.OrderSummary
import com.pedidosagua.app.data.model.RoutePoint
import com.pedidosagua.app.data.model.SuggestedRouteResponse
import com.pedidosagua.app.data.model.SuggestedRouteStop
import com.pedidosagua.app.data.repository.OrdersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class OrdersUiState(
    val loading: Boolean = false,
    val routeLoading: Boolean = false,
    val assignmentLoading: Boolean = false,
    val selectedTab: Int = 0,
    val newOrders: List<OrderSummary> = emptyList(),
    val deliveredOrders: List<OrderSummary> = emptyList(),
    val assignableUsers: List<AssignableUser> = emptyList(),
    val flavorPreparationSummaries: List<FlavorPreparationSummary> = emptyList(),
    val myFlavorPreparationSummaries: List<FlavorPreparationSummary> = emptyList(),
    val error: String? = null,
    val assignmentError: String? = null,
    val routeError: String? = null,
    val routePreview: SuggestedRouteResponse? = null
)

@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val ordersRepository: OrdersRepository,
    private val sessionStore: SessionStore
) : ViewModel() {
    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    init {
        refresh()
        startAutoRefresh()
    }

    fun refresh() {
        viewModelScope.launch {
            refreshInternal(showLoader = true)
        }
    }

    fun selectTab(index: Int) {
        _state.value = _state.value.copy(selectedTab = index)
    }

    fun updateAssignment(orderId: Int, userId: Int?) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            if (token.isBlank()) return@launch

            _state.value = _state.value.copy(assignmentLoading = true, assignmentError = null)

            runCatching {
                ordersRepository.updateOrderAssignment(token, orderId, userId)
            }.onSuccess {
                refreshInternal(showLoader = false)
                _state.value = _state.value.copy(assignmentLoading = false)
            }.onFailure {
                _state.value = _state.value.copy(
                    assignmentLoading = false,
                    assignmentError = it.message ?: "No fue posible actualizar la asignacion"
                )
            }
        }
    }

    fun updateFlavorPreparationAssignment(flavorId: Int, userId: Int?) {
        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            if (token.isBlank()) return@launch

            _state.value = _state.value.copy(assignmentLoading = true, assignmentError = null)

            runCatching {
                ordersRepository.updateFlavorPreparationAssignment(token, flavorId, userId)
            }.onSuccess { updatedSummary ->
                _state.value = _state.value.copy(
                    assignmentLoading = false,
                    flavorPreparationSummaries = _state.value.flavorPreparationSummaries.map { summary ->
                        if (summary.flavorId == updatedSummary.flavorId) {
                            updatedSummary
                        } else {
                            summary
                        }
                    }
                )
                refreshInternal(showLoader = false)
            }.onFailure {
                _state.value = _state.value.copy(
                    assignmentLoading = false,
                    assignmentError = it.message ?: "No fue posible actualizar la asignacion de elaboracion"
                )
            }
        }
    }

    fun loadSuggestedRoute(
        orders: List<OrderSummary>,
        originLatitude: Double?,
        originLongitude: Double?
    ) {
        val orderIds = orders.mapNotNull { order ->
            if (order.deliveryLatitude != null && order.deliveryLongitude != null) {
                order.id.toLong()
            } else {
                null
            }
        }

        if (orderIds.isEmpty()) {
            _state.value = _state.value.copy(
                routeError = "No hay pedidos con ubicacion valida para generar la ruta.",
                routePreview = null
            )
            return
        }

        viewModelScope.launch {
            val token = sessionStore.token.firstOrNull().orEmpty()
            if (token.isBlank()) return@launch

            _state.value = _state.value.copy(
                routeLoading = true,
                routeError = null,
                routePreview = null
            )

            runCatching {
                withTimeout(20_000) {
                    ordersRepository.getSuggestedRoute(
                        token = token,
                        orderIds = orderIds,
                        originLatitude = originLatitude,
                        originLongitude = originLongitude
                    )
                }
            }.onSuccess { route ->
                _state.value = _state.value.copy(
                    routeLoading = false,
                    routePreview = route
                )
            }.onFailure { exception ->
                val fallbackRoute = buildLocalSuggestedRoute(
                    orders = orders,
                    originLatitude = originLatitude,
                    originLongitude = originLongitude
                )

                if (fallbackRoute != null) {
                    _state.value = _state.value.copy(
                        routeLoading = false,
                        routePreview = fallbackRoute,
                        routeError = if (exception is TimeoutCancellationException) {
                            "Se mostro una ruta estimada local porque el servidor tardó demasiado."
                        } else {
                            "Se mostro una ruta estimada local porque el servidor no respondió."
                        }
                    )
                } else {
                    val message = if (exception is TimeoutCancellationException) {
                        "La ruta tardó demasiado en responder. Revisa si el backend y el servicio de mapas están activos."
                    } else {
                        exception.message ?: "No fue posible generar la ruta."
                    }
                    _state.value = _state.value.copy(
                        routeLoading = false,
                        routeError = message
                    )
                }
            }
        }
    }

    fun dismissRoutePreview() {
        _state.value = _state.value.copy(routePreview = null, routeError = null)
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
        if (_state.value.loading || _state.value.routeLoading || _state.value.assignmentLoading) return

        if (showLoader || (_state.value.newOrders.isEmpty() && _state.value.deliveredOrders.isEmpty())) {
            _state.value = _state.value.copy(loading = true, error = null, assignmentError = null)
        } else {
            _state.value = _state.value.copy(error = null, assignmentError = null)
        }

        runCatching {
            val role = sessionStore.userRole.firstOrNull().orEmpty()
            val currentUserEmail = sessionStore.userEmail.firstOrNull().orEmpty()
            val newOrders = ordersRepository.getOrders(token, "NEW")
            val deliveredOrders = ordersRepository.getOrders(token, "DELIVERED")
            val assignableUsers = if (role == "ADMIN" || role == "OPERADOR") {
                runCatching { ordersRepository.getAssignableUsers(token) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val flavorPreparationSummaries = if (role == "ADMIN" || role == "OPERADOR") {
                runCatching { ordersRepository.getFlavorPreparationSummary(token) }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val myFlavorPreparationSummaries = if (role == "OPERADOR" || role == "USER") {
                val remoteSummaries = runCatching {
                    ordersRepository.getMyFlavorPreparationSummary(token)
                }.getOrDefault(emptyList())

                if (remoteSummaries.isNotEmpty() || role != "OPERADOR" || currentUserEmail.isBlank()) {
                    remoteSummaries
                } else {
                    flavorPreparationSummaries.filter { summary ->
                        summary.assignedUserEmail?.equals(currentUserEmail, ignoreCase = true) == true
                    }
                }
            } else {
                emptyList()
            }
            Quintuple(
                newOrders,
                deliveredOrders,
                assignableUsers,
                flavorPreparationSummaries,
                myFlavorPreparationSummaries
            )
        }.onSuccess { (newOrders, deliveredOrders, assignableUsers, flavorPreparationSummaries, myFlavorPreparationSummaries) ->
            _state.value = _state.value.copy(
                loading = false,
                newOrders = newOrders,
                deliveredOrders = deliveredOrders,
                assignableUsers = assignableUsers,
                flavorPreparationSummaries = flavorPreparationSummaries,
                myFlavorPreparationSummaries = myFlavorPreparationSummaries,
                error = null
            )
        }.onFailure {
            _state.value = _state.value.copy(
                loading = false,
                error = it.message ?: "No fue posible cargar pedidos"
            )
        }
    }

    private companion object {
        const val AUTO_REFRESH_INTERVAL_MS = 15_000L
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

private fun buildLocalSuggestedRoute(
    orders: List<OrderSummary>,
    originLatitude: Double?,
    originLongitude: Double?
): SuggestedRouteResponse? {
    val routableOrders = orders.filter {
        it.deliveryLatitude != null && it.deliveryLongitude != null
    }

    if (routableOrders.isEmpty()) return null

    val originPoint = if (originLatitude != null && originLongitude != null) {
        RouteNode(originLatitude, originLongitude)
    } else {
        null
    }

    val remaining = routableOrders.toMutableList()
    val ordered = mutableListOf<OrderSummary>()
    var currentPoint = originPoint

    while (remaining.isNotEmpty()) {
        val next = if (currentPoint == null) {
            remaining.first()
        } else {
            remaining.minBy { order ->
                haversineDistanceMeters(
                    currentPoint.latitude,
                    currentPoint.longitude,
                    order.deliveryLatitude ?: currentPoint.latitude,
                    order.deliveryLongitude ?: currentPoint.longitude
                )
            }
        }
        ordered += next
        currentPoint = RouteNode(next.deliveryLatitude!!, next.deliveryLongitude!!)
        remaining.remove(next)
    }

    val geometry = buildList {
        originPoint?.let {
            add(RoutePoint(it.latitude, it.longitude))
        }
        ordered.forEach { order ->
            add(
                RoutePoint(
                    order.deliveryLatitude ?: return@forEach,
                    order.deliveryLongitude ?: return@forEach
                )
            )
        }
    }

    var totalDistanceMeters = 0.0
    for (index in 1 until geometry.size) {
        totalDistanceMeters += haversineDistanceMeters(
            geometry[index - 1].latitude,
            geometry[index - 1].longitude,
            geometry[index].latitude,
            geometry[index].longitude
        )
    }

    val averageSpeedMetersPerSecond = 9.72
    val totalDurationSeconds = if (totalDistanceMeters > 0) {
        totalDistanceMeters / averageSpeedMetersPerSecond
    } else {
        0.0
    }

    return SuggestedRouteResponse(
        originIncluded = originPoint != null,
        requestedOrders = orders.size,
        routableOrders = ordered.size,
        omittedOrders = orders.size - ordered.size,
        totalDistanceMeters = totalDistanceMeters,
        totalDurationSeconds = totalDurationSeconds,
        geometry = geometry,
        stops = ordered.mapIndexed { index, order ->
            SuggestedRouteStop(
                sequence = index + 1,
                orderId = order.id.toLong(),
                orderNumber = order.orderNumber,
                customerName = order.customerName,
                deliveryAddress = order.deliveryAddress,
                deliveryLatitude = order.deliveryLatitude,
                deliveryLongitude = order.deliveryLongitude,
                totalBottles = order.totalBottles
            )
        }
    )
}

private data class RouteNode(
    val latitude: Double,
    val longitude: Double
)

private fun haversineDistanceMeters(
    latitude1: Double,
    longitude1: Double,
    latitude2: Double,
    longitude2: Double
): Double {
    val earthRadiusMeters = 6_371_000.0
    val latitudeDistance = Math.toRadians(latitude2 - latitude1)
    val longitudeDistance = Math.toRadians(longitude2 - longitude1)
    val a = sin(latitudeDistance / 2).pow(2) +
        cos(Math.toRadians(latitude1)) *
        cos(Math.toRadians(latitude2)) *
        sin(longitudeDistance / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusMeters * c
}
