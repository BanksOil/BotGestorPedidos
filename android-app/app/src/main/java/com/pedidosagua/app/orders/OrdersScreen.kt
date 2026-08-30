package com.pedidosagua.app.orders

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pedidosagua.app.data.model.AssignableUser
import com.pedidosagua.app.data.model.FlavorPreparationSummary
import com.pedidosagua.app.data.model.OrderSummary
import com.pedidosagua.app.ui.components.ErrorMessageCard
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrdersScreen(
    state: OrdersUiState,
    currentUserRole: String?,
    currentUserEmail: String?,
    canManageAssignments: Boolean,
    assignmentOnlyMode: Boolean = false,
    onRefresh: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onSelectOrder: (Int) -> Unit,
    onUpdateFlavorPreparationAssignment: (Int, Int?) -> Unit,
    onOpenSuggestedRoute: (List<OrderSummary>, Double?, Double?) -> Unit,
    onDismissSuggestedRoute: () -> Unit
) {
    val context = LocalContext.current
    val showAssignedFlavorsTab = !assignmentOnlyMode &&
        (currentUserRole == "OPERADOR" || currentUserRole == "USER")
    val assignedFlavorsTabIndex = if (showAssignedFlavorsTab) 0 else -1
    val newOrdersTabIndex = if (showAssignedFlavorsTab) 1 else 0
    val deliveredOrdersTabIndex = if (showAssignedFlavorsTab) 2 else 1
    val activeTab = if (assignmentOnlyMode) 0 else state.selectedTab
    val orders = when (activeTab) {
        newOrdersTabIndex -> state.newOrders
        deliveredOrdersTabIndex -> state.deliveredOrders
        else -> emptyList()
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val origin = if (granted) getLastKnownRouteGeoPoint(context) else null
        onOpenSuggestedRoute(
            state.newOrders,
            origin?.latitude,
            origin?.longitude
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
            OrdersTopSummary(
                state = state,
                currentUserEmail = currentUserEmail,
                onRefresh = onRefresh,
                onRouteClick = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        val origin = getLastKnownRouteGeoPoint(context)
                        onOpenSuggestedRoute(
                            state.newOrders,
                            origin?.latitude,
                            origin?.longitude
                        )
                    } else {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    }
                }
            )

            if (!assignmentOnlyMode) {
                TabRow(
                    selectedTabIndex = state.selectedTab,
                    containerColor = Color.Transparent
                ) {
                    if (showAssignedFlavorsTab) {
                        Tab(
                            selected = state.selectedTab == assignedFlavorsTabIndex,
                            onClick = { onSelectTab(assignedFlavorsTabIndex) },
                            text = { Text("Sabores asignados") }
                        )
                    }
                    Tab(
                        selected = state.selectedTab == newOrdersTabIndex,
                        onClick = { onSelectTab(newOrdersTabIndex) },
                        text = { Text("Nuevos") }
                    )
                    Tab(
                        selected = state.selectedTab == deliveredOrdersTabIndex,
                        onClick = { onSelectTab(deliveredOrdersTabIndex) },
                        text = { Text("Entregados") }
                    )
                }
            }

            state.error?.let {
                ErrorMessageCard(
                    message = it,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    title = "No fue posible cargar pedidos"
                )
            }

            state.assignmentError?.let {
                ErrorMessageCard(
                    message = it,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    title = "No fue posible administrar asignaciones"
                )
            }

            state.routeError?.let {
                ErrorMessageCard(
                    message = it,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    title = "No fue posible generar la ruta"
                )
            }

            if (assignmentOnlyMode) {
                FlavorPreparationAssignmentsCard(
                    summaries = state.flavorPreparationSummaries,
                    assignableUsers = state.assignableUsers,
                    assignmentLoading = state.assignmentLoading,
                    canManageAssignments = canManageAssignments,
                    onAssignFlavor = onUpdateFlavorPreparationAssignment,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            } else if (showAssignedFlavorsTab && activeTab == assignedFlavorsTabIndex) {
                MyAssignedFlavorsTab(
                    summaries = state.myFlavorPreparationSummaries,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(orders) { order ->
                        OrderCard(
                            order = order,
                            onClick = { onSelectOrder(order.id) }
                        )
                    }
                }
            }
        }

        state.routePreview?.let { preview ->
            SuggestedRouteMapDialog(
                preview = preview,
                onDismiss = onDismissSuggestedRoute
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyAssignedFlavorsTab(
    summaries: List<FlavorPreparationSummary>,
    modifier: Modifier = Modifier
) {
    val totalBottles = summaries.sumOf { it.totalBottles }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 7.dp)
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFF8A00),
                            Color(0xFFFFB347),
                            Color(0xFFFFE4B8)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.22f),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sabores asignados para elaborar",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                        Text(
                            text = if (summaries.isEmpty()) {
                                "Aun no tienes sabores asignados."
                            } else {
                                "$totalBottles botellas en ${summaries.size} sabores asignados"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                if (summaries.isEmpty()) {
                    Text(
                        text = "Aqui veras solo los sabores que te fueron asignados para preparar, sin saturar las demas vistas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF4A2A00)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        summaries.forEach { summary ->
                            MyPreparationFlavorPill(summary = summary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyPreparationFlavorPill(summary: FlavorPreparationSummary) {
    val accent = parseFlavorColor(summary.colorHex)

    Surface(
        color = Color.White.copy(alpha = 0.88f),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.18f),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(7.dp)
                )
            }
            Column {
                Text(
                    text = summary.flavorName,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF402300),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${summary.totalBottles} botellas",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF7A4A00)
                )
            }
        }
    }
}

@Composable
private fun FlavorPreparationAssignmentsCard(
    summaries: List<FlavorPreparationSummary>,
    assignableUsers: List<AssignableUser>,
    assignmentLoading: Boolean,
    canManageAssignments: Boolean,
    onAssignFlavor: (Int, Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    var flavorToAssign by remember { mutableStateOf<FlavorPreparationSummary?>(null) }

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFEFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Asignacion de elaboracion",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (summaries.isEmpty()) {
                            "No hay botellas nuevas por elaborar."
                        } else {
                            "${summaries.sumOf { it.totalBottles }} botellas en ${summaries.size} sabores"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (summaries.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = Color(0xFFF5F7FA)
                ) {
                    Text(
                        text = "Cuando entren pedidos nuevos, aqui aparecera el total por sabor para repartir la elaboracion.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = summaries,
                        key = { summary -> summary.flavorId ?: summary.flavorName }
                    ) { summary ->
                        FlavorPreparationAssignmentRow(
                            summary = summary,
                            canManageAssignments = canManageAssignments,
                            assignmentLoading = assignmentLoading,
                            onAssignClick = {
                                if (summary.flavorId != null) {
                                    flavorToAssign = summary
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    flavorToAssign?.let { summary ->
        FlavorAssignmentDialog(
            summary = summary,
            assignableUsers = assignableUsers,
            assignmentLoading = assignmentLoading,
            onDismiss = { flavorToAssign = null },
            onAssign = { userId ->
                val flavorId = summary.flavorId ?: return@FlavorAssignmentDialog
                onAssignFlavor(flavorId, userId)
                flavorToAssign = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrdersTopSummary(
    state: OrdersUiState,
    currentUserEmail: String?,
    onRefresh: () -> Unit,
    onRouteClick: () -> Unit
) {
    val newOrders = state.newOrders.size
    val deliveredOrders = state.deliveredOrders.size
    val routableOrders = state.newOrders.count {
        it.deliveryLatitude != null && it.deliveryLongitude != null
    }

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
                        text = "Panel de pedidos",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!currentUserEmail.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = "Usuario logueado: $currentUserEmail",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = if (state.loading) {
                            "Actualizando..."
                        } else {
                            "${newOrders + deliveredOrders} pedidos en total"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledIconButton(
                    onClick = onRouteClick,
                    enabled = hasAnyRoutableOrder(state.newOrders) && !state.routeLoading
                ) {
                    Icon(
                        imageVector = Icons.Filled.Route,
                        contentDescription = if (state.routeLoading) "Generando ruta" else "Ruta sugerida"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SummaryChip(
                    icon = Icons.Filled.Inventory2,
                    title = "Nuevos",
                    value = newOrders.toString(),
                    accent = Color(0xFF0F66F4),
                    modifier = Modifier.weight(1f)
                )
                SummaryChip(
                    icon = Icons.Filled.CheckCircle,
                    title = "Entregados",
                    value = deliveredOrders.toString(),
                    accent = Color(0xFF1E8E5A),
                    modifier = Modifier.weight(1f)
                )
                SummaryChip(
                    icon = Icons.Filled.Route,
                    title = "Con ruta",
                    value = routableOrders.toString(),
                    accent = Color(0xFFE58A00),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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

@Composable
private fun FlavorPreparationRow(
    summary: FlavorPreparationSummary,
    modifier: Modifier = Modifier
) {
    val accent = parseFlavorColor(summary.colorHex)

    Surface(
        modifier = modifier,
        color = Color(0xFFF1F6FB),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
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
                if (!summary.assignedUserName.isNullOrBlank()) {
                    Text(
                        text = "Asignado a ${summary.assignedUserName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
private fun FlavorPreparationAssignmentRow(
    summary: FlavorPreparationSummary,
    canManageAssignments: Boolean,
    assignmentLoading: Boolean,
    onAssignClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FBFF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlavorPreparationRow(
                summary = summary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = summary.assignedUserName ?: "Sin responsable",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = summary.assignedUserEmail ?: "Pendiente",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    enabled = canManageAssignments && !assignmentLoading && summary.flavorId != null,
                    onClick = onAssignClick
                ) {
                    Text(if (summary.assignedUserId == null) "Asignar" else "Cambiar")
                }
            }
        }
    }
}

@Composable
private fun PreparationUserRow(
    user: AssignableUser,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val accent = when (user.role) {
        "OPERADOR" -> Color(0xFF1E8E5A)
        else -> Color(0xFF0F66F4)
    }

    Surface(
        color = if (selected) accent.copy(alpha = 0.15f) else Color(0xFFFDFEFF),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.15f),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = user.email,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = user.role.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            if (selected) {
                Text(
                    text = "Activo",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FlavorAssignmentDialog(
    summary: FlavorPreparationSummary,
    assignableUsers: List<AssignableUser>,
    assignmentLoading: Boolean,
    onDismiss: () -> Unit,
    onAssign: (Int?) -> Unit
) {
    var query by remember(summary.flavorId) { mutableStateOf("") }
    val filteredUsers = assignableUsers.filter { user ->
        query.isBlank() ||
            user.name.contains(query, ignoreCase = true) ||
            user.email.contains(query, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Asignar elaboracion")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${summary.flavorName} • ${summary.totalBottles} botellas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Buscar usuario") }
                )
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color(0xFFF6F9FD)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (summary.assignedUserId != null) {
                            TextButton(
                                enabled = !assignmentLoading,
                                onClick = { onAssign(null) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Quitar asignacion")
                            }
                        }
                        filteredUsers.forEach { user ->
                            PreparationUserRow(
                                user = user,
                                selected = user.id == summary.assignedUserId,
                                enabled = !assignmentLoading,
                                onClick = { onAssign(user.id) }
                            )
                        }
                        if (filteredUsers.isEmpty()) {
                            Text(
                                text = "No hay coincidencias para la busqueda.",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderCard(
    order: OrderSummary,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
                        text = order.orderNumber ?: "Pedido sin folio",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusBadge(status = order.status)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniInfoPill(
                    icon = Icons.Filled.WaterDrop,
                    text = "${order.totalBottles} botellas"
                )
                MiniInfoPill(
                    icon = Icons.Filled.Person,
                    text = "${order.items.size} sabores"
                )
                if (order.deliveryLatitude != null && order.deliveryLongitude != null) {
                    MiniInfoPill(
                        icon = Icons.Filled.Route,
                        text = "Ruta disponible"
                    )
                }
            }

            DetailLine(
                icon = Icons.Filled.LocationOn,
                title = "Ubicacion",
                value = when {
                    !order.deliveryAddress.isNullOrBlank() -> order.deliveryAddress
                    order.deliveryLatitude != null && order.deliveryLongitude != null -> "Coordenadas compartidas por WhatsApp"
                    else -> "Sin ubicacion compartida"
                }
            )

            DetailLine(
                icon = Icons.Filled.Schedule,
                title = if (order.status == "DELIVERED") "Entregado" else "Creado",
                value = if (order.status == "DELIVERED") {
                    order.deliveredAt.toFriendlyDateTime()
                } else {
                    order.createdAt.toFriendlyDateTime()
                }
            )
        }
    }
}

@Composable
private fun StatusBadge(status: String) {
    val isNew = status == "NEW"
    val background = if (isNew) Color(0xFFE8F1FF) else Color(0xFFE9F8EF)
    val content = if (isNew) Color(0xFF0F66F4) else Color(0xFF1E8E5A)

    Surface(
        color = background,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = if (isNew) "Nuevo" else "Entregado",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            color = content,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun MiniInfoPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
private fun DetailLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun parseFlavorColor(colorHex: String?): Color {
    return runCatching {
        if (colorHex.isNullOrBlank()) {
            Color(0xFF0F66F4)
        } else {
            Color(AndroidColor.parseColor(colorHex))
        }
    }.getOrDefault(Color(0xFF0F66F4))
}

private fun String?.toFriendlyDateTime(): String {
    if (this.isNullOrBlank()) return "Sin fecha"
    return runCatching {
        val instant = Instant.parse(this)
        val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale("es", "MX"))
            .withZone(ZoneId.systemDefault())
        formatter.format(instant)
    }.getOrElse { this }
}

data class FlavorBottleSummary(
    val flavorName: String,
    val totalBottles: Int
)

data class DeliveredSalesReport(
    val reportDate: String,
    val totalOrders: Int,
    val totalBottles: Int,
    val totalAmount: Double,
    val flavorTotals: List<FlavorBottleSummary>,
    val orders: List<OrderSummary>
)

internal fun OrderSummary.toOrderTotalAmount(): Double {
    return items.sumOf { item ->
        (item.unitPriceSnapshot ?: 0.0) * item.quantity
    }
}
