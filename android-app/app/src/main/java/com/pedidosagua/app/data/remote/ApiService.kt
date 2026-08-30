package com.pedidosagua.app.data.remote

import com.pedidosagua.app.data.model.AdminUser
import com.pedidosagua.app.data.model.AssignableUser
import com.pedidosagua.app.data.model.BottlePricingSettings
import com.pedidosagua.app.data.model.CreateUserRequest
import com.pedidosagua.app.data.model.Flavor
import com.pedidosagua.app.data.model.FlavorPreparationSummary
import com.pedidosagua.app.data.model.LoginRequest
import com.pedidosagua.app.data.model.LoginResponse
import com.pedidosagua.app.data.model.DailySalesSummary
import com.pedidosagua.app.data.model.OrderSummary
import com.pedidosagua.app.data.model.RegisterDeviceRequest
import com.pedidosagua.app.data.model.ResetPasswordRequest
import com.pedidosagua.app.data.model.SuggestedRouteRequest
import com.pedidosagua.app.data.model.SuggestedRouteResponse
import com.pedidosagua.app.data.model.UpdateBottlePricingSettingsRequest
import com.pedidosagua.app.data.model.UpdateCustomerPreferenceRequest
import com.pedidosagua.app.data.model.UpdateFlavorPreparationAssignmentRequest
import com.pedidosagua.app.data.model.UpdateOrderAssignmentRequest
import com.pedidosagua.app.data.model.UpdateUserRequest
import com.pedidosagua.app.data.model.UpdateFlavorRequest
import com.pedidosagua.app.data.model.UpdateFlavorStatusRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.DELETE
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("api/orders")
    suspend fun getOrders(
        @Header("Authorization") token: String,
        @Query("status") status: String
    ): List<OrderSummary>

    @GET("api/orders/{id}")
    suspend fun getOrder(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): OrderSummary

    @GET("api/orders/assignable-users")
    suspend fun getAssignableUsers(
        @Header("Authorization") token: String
    ): List<AssignableUser>

    @GET("api/orders/preparation/flavors")
    suspend fun getFlavorPreparationSummary(
        @Header("Authorization") token: String
    ): List<FlavorPreparationSummary>

    @GET("api/orders/preparation/flavors/mine")
    suspend fun getMyFlavorPreparationSummary(
        @Header("Authorization") token: String
    ): List<FlavorPreparationSummary>

    @PATCH("api/orders/{id}/assignment")
    suspend fun updateOrderAssignment(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: UpdateOrderAssignmentRequest
    ): OrderSummary

    @PATCH("api/orders/{id}/customer-preference")
    suspend fun updateCustomerPreference(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: UpdateCustomerPreferenceRequest
    ): OrderSummary

    @PATCH("api/orders/preparation/flavors/{flavorId}/assignment")
    suspend fun updateFlavorPreparationAssignment(
        @Header("Authorization") token: String,
        @Path("flavorId") flavorId: Int,
        @Body request: UpdateFlavorPreparationAssignmentRequest
    ): FlavorPreparationSummary

    @GET("api/orders/sales/daily")
    suspend fun getDailySalesSummary(
        @Header("Authorization") token: String
    ): List<DailySalesSummary>

    @GET("api/pricing/bottles")
    suspend fun getBottlePricingSettings(
        @Header("Authorization") token: String
    ): BottlePricingSettings

    @PATCH("api/pricing/bottles")
    suspend fun updateBottlePricingSettings(
        @Header("Authorization") token: String,
        @Body request: UpdateBottlePricingSettingsRequest
    ): BottlePricingSettings

    @PATCH("api/orders/{id}/deliver")
    suspend fun deliverOrder(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    ): OrderSummary

    @POST("api/routes/suggested")
    suspend fun getSuggestedRoute(
        @Header("Authorization") token: String,
        @Body request: SuggestedRouteRequest
    ): SuggestedRouteResponse

    @GET("api/flavors")
    suspend fun getFlavors(
        @Header("Authorization") token: String
    ): List<Flavor>

    @POST("api/flavors")
    suspend fun createFlavor(
        @Header("Authorization") token: String,
        @Body request: UpdateFlavorRequest
    ): Flavor

    @PATCH("api/flavors/{id}")
    suspend fun updateFlavor(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: UpdateFlavorRequest
    ): Flavor

    @PATCH("api/flavors/{id}/status")
    suspend fun updateFlavorStatus(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: UpdateFlavorStatusRequest
    ): Flavor

    @DELETE("api/flavors/{id}")
    suspend fun deleteFlavor(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    )

    @POST("api/devices/register")
    suspend fun registerDevice(
        @Header("Authorization") token: String,
        @Body request: RegisterDeviceRequest
    )

    @GET("api/users")
    suspend fun getUsers(
        @Header("Authorization") token: String
    ): List<AdminUser>

    @POST("api/users")
    suspend fun createUser(
        @Header("Authorization") token: String,
        @Body request: CreateUserRequest
    ): AdminUser

    @PATCH("api/users/{id}")
    suspend fun updateUser(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: UpdateUserRequest
    ): AdminUser

    @PATCH("api/users/{id}/password")
    suspend fun resetUserPassword(
        @Header("Authorization") token: String,
        @Path("id") id: Int,
        @Body request: ResetPasswordRequest
    ): AdminUser

    @DELETE("api/users/{id}")
    suspend fun deleteUser(
        @Header("Authorization") token: String,
        @Path("id") id: Int
    )
}
