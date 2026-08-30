package com.pedidosagua.app.data.repository

import com.pedidosagua.app.data.model.UpdateBottlePricingSettingsRequest
import com.pedidosagua.app.data.remote.ApiService
import javax.inject.Inject

class PricingRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getBottlePricingSettings(token: String) = executeApiCall {
        apiService.getBottlePricingSettings(token.asBearer())
    }

    suspend fun updateBottlePricingSettings(
        token: String,
        normalBottlePrice: Double,
        preferentialBottlePrice: Double
    ) = executeApiCall {
        apiService.updateBottlePricingSettings(
            token.asBearer(),
            UpdateBottlePricingSettingsRequest(
                normalBottlePrice = normalBottlePrice,
                preferentialBottlePrice = preferentialBottlePrice
            )
        )
    }
}

private fun String.asBearer() = "Bearer $this"
