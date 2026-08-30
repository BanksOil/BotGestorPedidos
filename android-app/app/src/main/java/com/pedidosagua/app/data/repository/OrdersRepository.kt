package com.pedidosagua.app.data.repository

import com.pedidosagua.app.data.remote.ApiService
import javax.inject.Inject

class OrdersRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getOrders(token: String, status: String) = executeApiCall {
        apiService.getOrders(token.asBearer(), status)
    }

    suspend fun getOrder(token: String, orderId: Int) = executeApiCall {
        apiService.getOrder(token.asBearer(), orderId)
    }

    suspend fun getAssignableUsers(token: String) = executeApiCall {
        apiService.getAssignableUsers(token.asBearer())
    }

    suspend fun getFlavorPreparationSummary(token: String) = executeApiCall {
        apiService.getFlavorPreparationSummary(token.asBearer())
    }

    suspend fun getMyFlavorPreparationSummary(token: String) = executeApiCall {
        apiService.getMyFlavorPreparationSummary(token.asBearer())
    }

    suspend fun updateOrderAssignment(token: String, orderId: Int, userId: Int?) = executeApiCall {
        apiService.updateOrderAssignment(
            token.asBearer(),
            orderId,
            com.pedidosagua.app.data.model.UpdateOrderAssignmentRequest(userId)
        )
    }

    suspend fun updateCustomerPreference(token: String, orderId: Int, preferentialPricing: Boolean) = executeApiCall {
        apiService.updateCustomerPreference(
            token.asBearer(),
            orderId,
            com.pedidosagua.app.data.model.UpdateCustomerPreferenceRequest(preferentialPricing)
        )
    }

    suspend fun updateFlavorPreparationAssignment(token: String, flavorId: Int, userId: Int?) = executeApiCall {
        apiService.updateFlavorPreparationAssignment(
            token.asBearer(),
            flavorId,
            com.pedidosagua.app.data.model.UpdateFlavorPreparationAssignmentRequest(userId)
        )
    }

    suspend fun getDailySalesSummary(token: String) = executeApiCall {
        apiService.getDailySalesSummary(token.asBearer())
    }

    suspend fun deliverOrder(token: String, orderId: Int) = executeApiCall {
        apiService.deliverOrder(token.asBearer(), orderId)
    }

    suspend fun getSuggestedRoute(
        token: String,
        orderIds: List<Long>,
        originLatitude: Double?,
        originLongitude: Double?
    ) = executeApiCall {
        apiService.getSuggestedRoute(
            token.asBearer(),
            com.pedidosagua.app.data.model.SuggestedRouteRequest(
                orderIds = orderIds,
                originLatitude = originLatitude,
                originLongitude = originLongitude
            )
        )
    }
}

private fun String.asBearer() = "Bearer $this"
