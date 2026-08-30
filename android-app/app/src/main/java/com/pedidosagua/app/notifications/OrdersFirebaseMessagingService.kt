package com.pedidosagua.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.pedidosagua.app.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@AndroidEntryPoint
class OrdersFirebaseMessagingService : FirebaseMessagingService() {
    @Inject
    lateinit var pushTokenSyncer: PushTokenSyncer

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(message: RemoteMessage) {
        OrdersNotificationChannels.ensureCreated(this)
        val type = message.data["type"].orEmpty()
        val title = message.notification?.title ?: when (type) {
            "FLAVOR_ASSIGNMENT" -> "Elaboracion asignada"
            else -> "Nuevo pedido"
        }
        val body = message.notification?.body ?: when (type) {
            "FLAVOR_ASSIGNMENT" -> {
                val flavorName = message.data["flavorName"].orEmpty().ifBlank { "un sabor" }
                val totalBottles = message.data["totalBottles"].orEmpty().ifBlank { "0" }
                "Prepara $totalBottles botellas de $flavorName"
            }
            else -> "Hay un nuevo pedido disponible"
        }
        val orderId = message.data["orderId"]?.toIntOrNull() ?: 0
        val flavorId = message.data["flavorId"]?.toIntOrNull() ?: 0
        val notificationId = when {
            orderId > 0 -> orderId
            flavorId > 0 -> 100_000 + flavorId
            else -> System.currentTimeMillis().toInt()
        }
        val channelId = when (type) {
            "FLAVOR_ASSIGNMENT" -> OrdersNotificationChannels.ASSIGNMENT_CHANNEL_ID
            else -> OrdersNotificationChannels.ORDER_CHANNEL_ID
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            putExtra("orderId", orderId)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        serviceScope.launch {
            pushTokenSyncer.sync(token)
        }
    }
}
