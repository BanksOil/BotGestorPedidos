package com.pedidosagua.app.orders

import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.pedidosagua.app.data.model.OrderSummary

data class RouteGeoPoint(val latitude: Double, val longitude: Double)

fun openOrderInMap(context: Context, order: OrderSummary) {
    val mapUrl = buildSingleOrderMapUrl(order) ?: run {
        Toast.makeText(context, "Este pedido no tiene ubicacion disponible.", Toast.LENGTH_SHORT).show()
        return
    }
    launchMapIntent(context, mapUrl)
}

fun hasAnyRoutableOrder(orders: List<OrderSummary>): Boolean {
    return orders.any { it.deliveryLatitude != null && it.deliveryLongitude != null }
}

private fun buildSingleOrderMapUrl(order: OrderSummary): String? {
    return when {
        order.deliveryLatitude != null && order.deliveryLongitude != null ->
            "https://www.google.com/maps/search/?api=1&query=" +
                    Uri.encode("${order.deliveryLatitude},${order.deliveryLongitude}")
        !order.deliveryAddress.isNullOrBlank() ->
            "https://www.google.com/maps/search/?api=1&query=" + Uri.encode(order.deliveryAddress)
        else -> null
    }
}

private fun launchMapIntent(context: Context, url: String) {
    val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        setPackage("com.google.android.apps.maps")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val intent = if (appIntent.resolveActivity(context.packageManager) != null) appIntent else fallbackIntent
    ContextCompat.startActivity(context, intent, null)
}

fun getLastKnownRouteGeoPoint(context: Context): RouteGeoPoint? {
    val manager = context.getSystemService(LocationManager::class.java) ?: return null
    val providers = manager.getProviders(true)
    val location = providers.mapNotNull { provider ->
        runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
    }.maxByOrNull { it.time }
    return location?.let { RouteGeoPoint(it.latitude, it.longitude) }
}
