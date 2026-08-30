package com.pedidosagua.app.users

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.pedidosagua.app.data.model.AdminUser
import com.pedidosagua.app.ui.components.ErrorMessageCard

private data class UserEditorState(
    val id: Int = 0,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val role: String = "OPERADOR",
    val active: Boolean = true
)

@Composable
fun UsersScreen(
    state: UsersState,
    isAdmin: Boolean,
    currentUserEmail: String?,
    onRefresh: () -> Unit,
    onCreateUser: (String, String, String, String, Boolean) -> Unit,
    onUpdateUser: (Int, String, String, String, Boolean) -> Unit,
    onResetPassword: (Int, String) -> Unit,
    onDeleteUser: (Int) -> Unit
) {
    var createDialogVisible by remember { mutableStateOf(false) }
    var userToEdit by remember { mutableStateOf<AdminUser?>(null) }
    var userToReset by remember { mutableStateOf<AdminUser?>(null) }
    var userToDelete by remember { mutableStateOf<AdminUser?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF3F8FF),
                        Color(0xFFE0ECFF),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.People,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Administracion de usuarios",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.users.size} usuarios registrados",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        enabled = isAdmin
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refrescar usuarios"
                        )
                    }
                    FilledIconButton(
                        onClick = { createDialogVisible = true },
                        enabled = isAdmin,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Agregar usuario"
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (!isAdmin) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Acceso restringido",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Solo los usuarios con rol ADMIN pueden administrar usuarios.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                state.error?.let {
                    ErrorMessageCard(
                        message = it,
                        title = "No fue posible administrar usuarios"
                    )
                }

                if (state.loading && state.users.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp
                    ) {
                        Text(
                            text = "Cargando usuarios...",
                            modifier = Modifier.padding(18.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (!state.loading && state.users.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp
                    ) {
                        Text(
                            text = "No hay usuarios registrados.",
                            modifier = Modifier.padding(18.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.users, key = { it.id }) { user ->
                            UserCard(
                                user = user,
                                isCurrentUser = user.email.equals(currentUserEmail, ignoreCase = true),
                                onEdit = { userToEdit = user },
                                onResetPassword = { userToReset = user },
                                onDelete = { userToDelete = user }
                            )
                        }
                    }
                }
            }
        }

        if (createDialogVisible) {
            UserEditorDialog(
                title = "Nuevo usuario",
                includePassword = true,
                initialState = UserEditorState(),
                onDismiss = { createDialogVisible = false },
                onConfirm = { form ->
                    onCreateUser(form.name, form.email, form.password, form.role, form.active)
                    createDialogVisible = false
                }
            )
        }

        userToEdit?.let { user ->
            UserEditorDialog(
                title = "Editar usuario",
                includePassword = false,
                initialState = UserEditorState(
                    id = user.id,
                    name = user.name,
                    email = user.email,
                    role = user.role,
                    active = user.active
                ),
                onDismiss = { userToEdit = null },
                onConfirm = { form ->
                    onUpdateUser(form.id, form.name, form.email, form.role, form.active)
                    userToEdit = null
                }
            )
        }

        userToReset?.let { user ->
            ResetPasswordDialog(
                user = user,
                onDismiss = { userToReset = null },
                onConfirm = { password ->
                    onResetPassword(user.id, password)
                    userToReset = null
                }
            )
        }

        userToDelete?.let { user ->
            AlertDialog(
                onDismissRequest = { userToDelete = null },
                title = { Text("Eliminar usuario") },
                text = {
                    Text("Se eliminara el acceso de ${user.email}. Esta accion no se puede deshacer.")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteUser(user.id)
                            userToDelete = null
                        }
                    ) {
                        Text("Eliminar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { userToDelete = null }) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun UserCard(
    user: AdminUser,
    isCurrentUser: Boolean,
    onEdit: () -> Unit,
    onResetPassword: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RoleBadge(role = user.role)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (user.active) Color(0xFFE4F7EA) else Color(0xFFF5E4E4)
                ) {
                    Text(
                        text = if (user.active) "Activo" else "Inactivo",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (user.active) Color(0xFF1E8E5A) else Color(0xFFB3261E)
                    )
                }
                if (isCurrentUser) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Tu sesion",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar usuario")
                }
                IconButton(onClick = onResetPassword) {
                    Icon(Icons.Filled.Key, contentDescription = "Resetear contrasena")
                }
                IconButton(
                    onClick = onDelete,
                    enabled = !isCurrentUser
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Eliminar usuario",
                        tint = if (isCurrentUser) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleBadge(role: String) {
    val badgeColor = when (role) {
        "ADMIN" -> Color(0xFFE8F1FF)
        "OPERADOR" -> Color(0xFFE9F8EF)
        else -> Color(0xFFF1F3F4)
    }
    val contentColor = when (role) {
        "ADMIN" -> Color(0xFF0F66F4)
        "OPERADOR" -> Color(0xFF1E8E5A)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = badgeColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Badge,
                contentDescription = null,
                tint = contentColor
            )
            Text(
                text = role,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun UserEditorDialog(
    title: String,
    includePassword: Boolean,
    initialState: UserEditorState,
    onDismiss: () -> Unit,
    onConfirm: (UserEditorState) -> Unit
) {
    var form by remember(initialState) { mutableStateOf(initialState) }
    val isValid = form.name.isNotBlank() &&
        form.email.isNotBlank() &&
        (!includePassword || form.password.length >= 8)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { form = form.copy(name = it) },
                    label = { Text("Nombre") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.email,
                    onValueChange = { form = form.copy(email = it) },
                    label = { Text("Correo") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (includePassword) {
                    OutlinedTextField(
                        value = form.password,
                        onValueChange = { form = form.copy(password = it) },
                        label = { Text("Contrasena") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = "Rol",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = form.role == "ADMIN",
                        onClick = { form = form.copy(role = "ADMIN") },
                        label = { Text("ADMIN") }
                    )
                    FilterChip(
                        selected = form.role == "OPERADOR",
                        onClick = { form = form.copy(role = "OPERADOR") },
                        label = { Text("OPERADOR") }
                    )
                    FilterChip(
                        selected = form.role == "USER",
                        onClick = { form = form.copy(role = "USER") },
                        label = { Text("USER") }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = form.active,
                        onCheckedChange = { checked -> form = form.copy(active = checked) }
                    )
                    Text("Usuario activo")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = {
                    onConfirm(
                        form.copy(
                            name = form.name.trim(),
                            email = form.email.trim()
                        )
                    )
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun ResetPasswordDialog(
    user: AdminUser,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    val isValid = password.length >= 8

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Resetear contrasena") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ingresa la nueva contrasena para ${user.email}.")
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Nueva contrasena") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = isValid,
                onClick = { onConfirm(password) }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
