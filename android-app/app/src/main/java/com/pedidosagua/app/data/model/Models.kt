package com.pedidosagua.app.data.model

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val user: User
)

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val role: String
)

data class AdminUser(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    val active: Boolean,
    val createdAt: String,
    val updatedAt: String
)

data class CreateUserRequest(
    val name: String,
    val email: String,
    val password: String,
    val role: String,
    val active: Boolean
)

data class UpdateUserRequest(
    val name: String,
    val email: String,
    val role: String,
    val active: Boolean
)

data class ResetPasswordRequest(
    val password: String
)

data class OrderSummary(
    val id: Int,
    val orderNumber: String?,
    val customerName: String,
    val status: String,
    val totalBottles: Int,
    val customerPreferentialPricing: Boolean = false,
    val appliedBottlePrice: Double? = null,
    val totalAmount: Double? = null,
    val assignedUserId: Int? = null,
    val assignedUserName: String? = null,
    val assignedUserEmail: String? = null,
    val deliveryAddress: String? = null,
    val deliveryLatitude: Double? = null,
    val deliveryLongitude: Double? = null,
    val deliveryLocationSource: String? = null,
    val createdAt: String,
    val deliveredAt: String?,
    val items: List<OrderItem>
)

data class OrderItem(
    val id: Int,
    val flavorId: Int?,
    val flavorNameSnapshot: String,
    val quantity: Int,
    val unitPriceSnapshot: Double? = null
)

data class Flavor(
    val id: Int,
    val name: String,
    val active: Boolean,
    val price: Double,
    val colorHex: String? = null,
    val seasonal: Boolean = false
)

data class AssignableUser(
    val id: Int,
    val name: String,
    val email: String,
    val role: String
)

data class FlavorPreparationSummary(
    val flavorId: Int?,
    val flavorName: String,
    val colorHex: String? = null,
    val totalBottles: Int,
    val assignedUserId: Int? = null,
    val assignedUserName: String? = null,
    val assignedUserEmail: String? = null,
    val assignedUserRole: String? = null
)

data class DailySalesSummary(
    val deliveryDate: String,
    val deliveredOrders: Long,
    val totalBottles: Long,
    val totalAmount: Double
)

data class SuggestedRouteRequest(
    val orderIds: List<Long>,
    val originLatitude: Double? = null,
    val originLongitude: Double? = null
)

data class RoutePoint(
    val latitude: Double,
    val longitude: Double
)

data class SuggestedRouteStop(
    val sequence: Int,
    val orderId: Long,
    val orderNumber: String?,
    val customerName: String,
    val deliveryAddress: String?,
    val deliveryLatitude: Double?,
    val deliveryLongitude: Double?,
    val totalBottles: Int
)

data class SuggestedRouteResponse(
    val originIncluded: Boolean,
    val requestedOrders: Int,
    val routableOrders: Int,
    val omittedOrders: Int,
    val totalDistanceMeters: Double,
    val totalDurationSeconds: Double,
    val geometry: List<RoutePoint>,
    val stops: List<SuggestedRouteStop>
)

data class RegisterDeviceRequest(
    val token: String,
    val platform: String = "android"
)

data class UpdateFlavorRequest(
    val name: String,
    val price: Double,
    val colorHex: String,
    val seasonal: Boolean
)

data class UpdateFlavorStatusRequest(
    val active: Boolean
)

data class UpdateOrderAssignmentRequest(
    val userId: Int?
)

data class UpdateCustomerPreferenceRequest(
    val preferentialPricing: Boolean
)

data class UpdateFlavorPreparationAssignmentRequest(
    val userId: Int?
)

data class BottlePricingSettings(
    val normalBottlePrice: Double? = null,
    val preferentialBottlePrice: Double? = null
)

data class UpdateBottlePricingSettingsRequest(
    val normalBottlePrice: Double,
    val preferentialBottlePrice: Double
)

data class ApiErrorResponse(
    val status: Int? = null,
    val error: String? = null,
    val path: String? = null,
    val timestamp: String? = null,
    val message: String? = null,
    val debugMessage: String? = null
)
