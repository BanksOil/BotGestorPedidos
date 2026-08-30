package com.pedidosagua.app.sales

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pedidosagua.app.data.model.DailySalesSummary
import com.pedidosagua.app.data.model.OrderSummary
import com.pedidosagua.app.orders.DeliveredSalesReport
import com.pedidosagua.app.orders.FlavorBottleSummary
import com.pedidosagua.app.orders.shareDeliveredSalesReportPdf
import java.time.Instant
import com.pedidosagua.app.ui.components.ErrorMessageCard
import java.text.NumberFormat
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SalesSummaryScreen(
    state: SalesSummaryState,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    var selectedReportDate by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedReport = selectedReportDate?.let { reportDate ->
        buildDeliveredSalesReport(
            orders = state.deliveredOrders,
            reportDate = reportDate
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEAF5FF),
                        Color(0xFFD6EAFF),
                        Color(0xFFF7F9FC)
                    )
                )
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SalesTopSummary(
                state = state,
                onRefresh = onRefresh
            )

            SalesReportActionsCard(
                selectedReportDate = selectedReportDate,
                onGenerateReportClick = {
                    val initialDate = selectedReportDate
                        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                        ?: LocalDate.now()
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            selectedReportDate = LocalDate.of(year, month + 1, dayOfMonth).toString()
                        },
                        initialDate.year,
                        initialDate.monthValue - 1,
                        initialDate.dayOfMonth
                    ).show()
                },
                onExportPdfClick = selectedReport?.let { report ->
                    {
                        shareDeliveredSalesReportPdf(context, report)
                            .onFailure { error ->
                                Toast.makeText(
                                    context,
                                    error.message ?: "No fue posible exportar el PDF",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }
                }
            )

            state.error?.let {
                ErrorMessageCard(
                    message = it,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    title = "No fue posible cargar ventas"
                )
            }

            if (selectedReport != null) {
                SalesReportPreviewCard(
                    report = selectedReport,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (!state.loading && state.summaries.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFEFF)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Text(
                        text = "Todavia no hay pedidos entregados para resumir.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.summaries) { summary ->
                        SalesDayCard(summary = summary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SalesReportActionsCard(
    selectedReportDate: String?,
    onGenerateReportClick: () -> Unit,
    onExportPdfClick: (() -> Unit)?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFEFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = "Reporte PDF por fecha",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = selectedReportDate?.let { "Fecha seleccionada: ${formatDate(it)}" }
                        ?: "Selecciona un dia para generar y exportar el reporte.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onGenerateReportClick) {
                    Text("Seleccionar fecha")
                }
                if (onExportPdfClick != null) {
                    OutlinedButton(onClick = onExportPdfClick) {
                        Text("Exportar PDF")
                    }
                }
            }
        }
    }
}

@Composable
private fun SalesTopSummary(
    state: SalesSummaryState,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFEFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Resumen de ventas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (state.loading) {
                            "Actualizando ventas..."
                        } else {
                            "${state.summaries.size} dias con entregas"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SalesSummaryChip(
                    icon = Icons.Filled.CheckCircle,
                    title = "Entregados",
                    value = state.totalOrders.toString(),
                    accent = Color(0xFF1E8E5A),
                    modifier = Modifier.weight(1f)
                )
                SalesSummaryChip(
                    icon = Icons.Filled.WaterDrop,
                    title = "Botellas",
                    value = state.totalBottles.toString(),
                    accent = Color(0xFF0F66F4),
                    modifier = Modifier.weight(1f)
                )
            }

            SalesRevenueHighlight(
                amount = state.totalAmount.toCurrency()
            )
        }
    }
}

@Composable
private fun SalesRevenueHighlight(amount: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Color(0xFFFFF4E5)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = Color(0xFFFFE2B8),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Filled.AttachMoney,
                    contentDescription = "Total vendido",
                    tint = Color(0xFFE58A00),
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Total vendido",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = amount,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color(0xFFAA6400),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SalesSummaryChip(
    icon: ImageVector,
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.10f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SalesDayCard(summary: DailySalesSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFEFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ventas del dia",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatDate(summary.deliveryDate),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                DateBadge(rawDate = summary.deliveryDate)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SalesMiniPill(
                    icon = Icons.Filled.CheckCircle,
                    text = "${summary.deliveredOrders} entregados"
                )
                SalesMiniPill(
                    icon = Icons.Filled.Inventory2,
                    text = "${summary.totalBottles} botellas"
                )
                SalesMiniPill(
                    icon = Icons.Filled.AttachMoney,
                    text = summary.totalAmount.toCurrency()
                )
            }

            SalesDetailLine(
                icon = Icons.Filled.CheckCircle,
                title = "Pedidos entregados",
                value = summary.deliveredOrders.toString()
            )
            SalesDetailLine(
                icon = Icons.Filled.WaterDrop,
                title = "Botellas vendidas",
                value = summary.totalBottles.toString()
            )
            SalesDetailLine(
                icon = Icons.Filled.AttachMoney,
                title = "Total vendido",
                value = summary.totalAmount.toCurrency()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SalesReportPreviewCard(
    report: DeliveredSalesReport,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFEFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Vista previa del reporte",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatDate(report.reportDate),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DateBadge(rawDate = report.reportDate)
            }

            if (report.orders.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = Color(0xFFF5F7FA)
                ) {
                    Text(
                        text = "No hay pedidos entregados para la fecha seleccionada.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                return@Column
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SalesMiniPill(
                    icon = Icons.Filled.CheckCircle,
                    text = "${report.totalOrders} entregados"
                )
                SalesMiniPill(
                    icon = Icons.Filled.Inventory2,
                    text = "${report.totalBottles} botellas"
                )
                SalesMiniPill(
                    icon = Icons.Filled.AttachMoney,
                    text = report.totalAmount.toCurrency()
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                report.flavorTotals.forEach { summary ->
                    SalesFlavorPill(summary = summary)
                }
            }
        }
    }
}

@Composable
private fun SalesFlavorPill(summary: FlavorBottleSummary) {
    Surface(
        color = Color(0xFFEAF3FF),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = Color(0xFF0F66F4)
            )
            Column {
                Text(
                    text = summary.flavorName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${summary.totalBottles} botellas",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DateBadge(rawDate: String) {
    Surface(
        color = Color(0xFFE8F1FF),
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = "Fecha",
                tint = Color(0xFF0F66F4)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = rawDate.takeLast(2),
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF0F66F4),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SalesMiniPill(
    icon: ImageVector,
    text: String
) {
    Surface(
        color = Color(0xFFF1F6FB),
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SalesDetailLine(
    icon: ImageVector,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatDate(rawDate: String): String {
    return runCatching {
        LocalDate.parse(rawDate).format(
            DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("es", "MX"))
        )
    }.getOrDefault(rawDate)
}

private fun Double.toCurrency(): String {
    return NumberFormat.getCurrencyInstance(Locale("es", "MX")).format(this)
}

private fun buildDeliveredSalesReport(
    orders: List<OrderSummary>,
    reportDate: String
): DeliveredSalesReport {
    val filteredOrders = orders
        .filter { order -> order.deliveredAt.toLocalDateString() == reportDate }
        .sortedByDescending { it.deliveredAt ?: "" }

    val flavorTotals = filteredOrders
        .flatMap { it.items }
        .groupBy { item -> item.flavorNameSnapshot.trim().ifBlank { "Sin sabor" } }
        .map { (flavorName, items) ->
            FlavorBottleSummary(
                flavorName = flavorName,
                totalBottles = items.sumOf { it.quantity }
            )
        }
        .sortedWith(
            compareByDescending<FlavorBottleSummary> { it.totalBottles }
                .thenBy { it.flavorName.lowercase(Locale.ROOT) }
        )

    return DeliveredSalesReport(
        reportDate = reportDate,
        totalOrders = filteredOrders.size,
        totalBottles = filteredOrders.sumOf { it.totalBottles },
        totalAmount = filteredOrders.sumOf { order ->
            order.items.sumOf { item -> (item.unitPriceSnapshot ?: 0.0) * item.quantity }
        },
        flavorTotals = flavorTotals,
        orders = filteredOrders
    )
}

private fun String?.toLocalDateString(): String? {
    if (this.isNullOrBlank()) return null
    return runCatching {
        Instant.parse(this)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()
    }.getOrNull()
}
