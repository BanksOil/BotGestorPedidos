package com.pedidosagua.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object OrdersNotificationChannels {
    const val ORDER_CHANNEL_ID = "nuevos_pedidos"
    const val ASSIGNMENT_CHANNEL_ID = "asignaciones_elaboracion"

    fun ensureCreated(context: Context) {
        val orderChannel = NotificationChannel(
            ORDER_CHANNEL_ID,
            "Nuevos pedidos",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Canal para pedidos nuevos"
        }

        val assignmentChannel = NotificationChannel(
            ASSIGNMENT_CHANNEL_ID,
            "Asignaciones de elaboracion",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Canal para asignaciones de elaboracion"
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannels(listOf(orderChannel, assignmentChannel))
    }
}
