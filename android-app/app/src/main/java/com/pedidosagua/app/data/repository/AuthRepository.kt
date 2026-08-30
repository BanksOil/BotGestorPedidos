package com.pedidosagua.app.data.repository

import com.pedidosagua.app.data.model.LoginRequest
import com.pedidosagua.app.data.remote.ApiService
import javax.inject.Inject

class AuthRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun login(email: String, password: String) = executeApiCall {
        apiService.login(LoginRequest(email, password))
    }
}
