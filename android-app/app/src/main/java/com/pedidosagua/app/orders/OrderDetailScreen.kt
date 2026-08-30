package com.pedidosagua.app.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pedidosagua.app.ui.components.ErrorMessageCard
import com.pedidosagua.app.ui.components.FlavorAvatar
import java.text.NumberFormat
import java.util.Locale

@Composable
fun OrderDetailScreen(
    state: OrderDetailState,
    canManageCustomerPricing: Boolean,
    onMarkDelivered: () -> Unit,
    onUpdateCustomerPreference: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val showDialog = remember { mutableStateOf(false) }
    val order = state.order
    val canFinishOrder = order?.status == "NEW"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEAF5FF),
                        Color(0xFFD4EDFF),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedButton(onClick = onBack) { Text("Volver") }
            }
            state.error?.let {
                item {
                    ErrorMessageCard(message = it, title = "No fue posible cargar el pedido")
                }
            }

            if (order == null) {
                item {
                    Text(if (state.loading) "Cargando pedido..." else "Pedido no disponible")
                }
            } else {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(order.orderNumber ?: "Sin numero", style = MaterialTheme.typography.headlineSmall)
                            Text("Cliente: ${order.customerName}")
                            Text("Estado: ${if (order.status == "NEW") "Nuevo" else "Entregado"}")
                            Text("Fecha: ${order.createdAt}")
                            Text("Total de botellas: ${order.totalBottles}")
                            order.appliedBottlePrice?.let {
                                Text("Precio por botella: ${it.toCurrency()}")
                            }
                            order.totalAmount?.let {
                                Text("Total del pedido: ${it.toCurrency()}")
                            }
                            if (!order.deliveryAddress.isNullOrBlank()) {
                                Text("Ubicacion: ${order.deliveryAddress}")
                            } else if (order.deliveryLatitude != null && order.deliveryLongitude != null) {
                                Text("Ubicacion: ${order.deliveryLatitude}, ${order.deliveryLongitude}")
                            } else {
                                Text("Ubicacion: no compartida")
                            }
                        }
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canManageCustomerPricing) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Checkbox(
                                        checked = order.customerPreferentialPricing,
                                        onCheckedChange = {
                                            if (!state.updatingCustomerPreference) {
                                                onUpdateCustomerPreference(it)
                                            }
                                        },
                                        enabled = !state.updatingCustomerPreference
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Cliente preferencial",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (state.updatingCustomerPreference) {
                                                "Actualizando precio del cliente..."
                                            } else {
                                                "Si esta marcado, este cliente recibira el precio preferencial en pedidos futuros y en este pedido si aun sigue en estado Nuevo."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text("Detalle del pedido", style = MaterialTheme.typography.titleMedium)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                order.items.forEach {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        FlavorAvatar(
                                            flavorName = it.flavorNameSnapshot,
                                            colorHex = null,
                                            seasonal = false,
                                            size = 38
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = it.flavorNameSnapshot,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${it.quantity} botellas",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (!order.deliveryAddress.isNullOrBlank() ||
                    (order.deliveryLatitude != null && order.deliveryLongitude != null)
                ) {
                    item {
                        OutlinedButton(
                            onClick = { openOrderInMap(context, order) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ABRIR EN MAPA")
                        }
                    }
                }
                if (canFinishOrder) {
                    item {
                        Spacer(modifier = Modifier.padding(bottom = 96.dp))
                    }
                }
            }
        }

        if (canFinishOrder) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Listo para cerrar este pedido",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Cuando confirmes, el pedido pasara a entregado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showDialog.value = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("FINALIZAR PEDIDO")
                    }
                }
            }
        }
    }

    if (showDialog.value) {
        AlertDialog(
            onDismissRequest = { showDialog.value = false },
            confirmButton = {
                Button(
                    onClick = {
                        showDialog.value = false
                        onMarkDelivered()
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDialog.value = false }) { Text("Cancelar") }
            },
            title = { Text("Confirmacion") },
            text = { Text("Confirmas que el pedido fue entregado?") }
        )
    }
}

private fun Double.toCurrency(): String {
    return NumberFormat.getCurrencyInstance(Locale("es", "MX")).format(this)
}
