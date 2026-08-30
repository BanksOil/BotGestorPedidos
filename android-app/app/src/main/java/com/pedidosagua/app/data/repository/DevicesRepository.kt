package com.pedidosagua.app.data.repository

import com.pedidosagua.app.data.model.RegisterDeviceRequest
import com.pedidosagua.app.data.remote.ApiService
import javax.inject.Inject

class DevicesRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun register(token: String, deviceToken: String) = executeApiCall {
        apiService.registerDevice("Bearer $token", RegisterDeviceRequest(deviceToken))
    }
}
