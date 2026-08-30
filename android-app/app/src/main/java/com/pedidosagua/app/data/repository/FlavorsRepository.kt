package com.pedidosagua.app.data.repository

import com.pedidosagua.app.data.model.UpdateFlavorRequest
import com.pedidosagua.app.data.model.UpdateFlavorStatusRequest
import com.pedidosagua.app.data.remote.ApiService
import javax.inject.Inject

class FlavorsRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getFlavors(token: String) = executeApiCall {
        apiService.getFlavors(token.asBearer())
    }

    suspend fun saveFlavor(
        token: String,
        flavorId: Int,
        name: String,
        price: Double,
        colorHex: String,
        seasonal: Boolean
    ) =
        executeApiCall {
            if (flavorId == 0) {
                apiService.createFlavor(token.asBearer(), UpdateFlavorRequest(name, price, colorHex, seasonal))
            } else {
                apiService.updateFlavor(token.asBearer(), flavorId, UpdateFlavorRequest(name, price, colorHex, seasonal))
            }
        }

    suspend fun updateStatus(token: String, flavorId: Int, active: Boolean) =
        executeApiCall {
            apiService.updateFlavorStatus(token.asBearer(), flavorId, UpdateFlavorStatusRequest(active))
        }

    suspend fun deleteFlavor(token: String, flavorId: Int) =
        executeApiCall {
            apiService.deleteFlavor(token.asBearer(), flavorId)
        }
}

private fun String.asBearer() = "Bearer $this"
