package com.pedidosagua.app.notifications

import com.pedidosagua.app.data.local.SessionStore
import com.pedidosagua.app.data.repository.DevicesRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.firstOrNull

@Singleton
class PushTokenSyncer @Inject constructor(
    private val sessionStore: SessionStore,
    private val devicesRepository: DevicesRepository
) {
    suspend fun sync(token: String? = null) {
        val resolvedToken = token?.trim().orEmpty()
        if (resolvedToken.isNotBlank()) {
            sessionStore.saveDeviceToken(resolvedToken)
        }

        val deviceToken = resolvedToken.ifBlank {
            sessionStore.deviceToken.firstOrNull().orEmpty()
        }
        if (deviceToken.isBlank()) return

        val authToken = sessionStore.token.firstOrNull().orEmpty()
        if (authToken.isBlank()) return

        runCatching {
            devicesRepository.register(authToken, deviceToken)
        }
    }
}
