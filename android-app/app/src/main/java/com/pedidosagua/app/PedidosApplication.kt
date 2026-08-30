package com.pedidosagua.app

import android.app.Application
import com.pedidosagua.app.notifications.OrdersNotificationChannels
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PedidosApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        OrdersNotificationChannels.ensureCreated(this)
    }
}
