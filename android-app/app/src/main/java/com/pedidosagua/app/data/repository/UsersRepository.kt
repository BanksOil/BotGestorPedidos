package com.pedidosagua.app.data.repository

import com.pedidosagua.app.data.model.CreateUserRequest
import com.pedidosagua.app.data.model.ResetPasswordRequest
import com.pedidosagua.app.data.model.UpdateUserRequest
import com.pedidosagua.app.data.remote.ApiService
import javax.inject.Inject

class UsersRepository @Inject constructor(
    private val apiService: ApiService
) {
    suspend fun getUsers(token: String) = executeApiCall {
        apiService.getUsers("Bearer $token")
    }

    suspend fun createUser(
        token: String,
        name: String,
        email: String,
        password: String,
        role: String,
        active: Boolean
    ) = executeApiCall {
        apiService.createUser(
            "Bearer $token",
            CreateUserRequest(name, email, password, role, active)
        )
    }

    suspend fun updateUser(
        token: String,
        id: Int,
        name: String,
        email: String,
        role: String,
        active: Boolean
    ) = executeApiCall {
        apiService.updateUser(
            "Bearer $token",
            id,
            UpdateUserRequest(name, email, role, active)
        )
    }

    suspend fun resetPassword(
        token: String,
        id: Int,
        password: String
    ) = executeApiCall {
        apiService.resetUserPassword(
            "Bearer $token",
            id,
            ResetPasswordRequest(password)
        )
    }

    suspend fun deleteUser(token: String, id: Int) = executeApiCall {
        apiService.deleteUser("Bearer $token", id)
    }
}
