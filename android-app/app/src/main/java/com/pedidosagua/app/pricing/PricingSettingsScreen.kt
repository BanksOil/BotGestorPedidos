package com.pedidosagua.app.pricing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pedidosagua.app.ui.components.ErrorMessageCard

@Composable
fun PricingSettingsScreen(
    state: PricingSettingsState,
    onSave: (Double, Double) -> Unit,
    onBack: () -> Unit
) {
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var normalPrice by remember(state.settings?.normalBottlePrice) {
        mutableStateOf(state.settings?.normalBottlePrice.toEditablePrice())
    }
    var preferentialPrice by remember(state.settings?.preferentialBottlePrice) {
        mutableStateOf(state.settings?.preferentialBottlePrice.toEditablePrice())
    }
    val isValid = normalPrice.toDoubleOrNull() != null && preferentialPrice.toDoubleOrNull() != null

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
                .verticalScroll(scrollState)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onBack) { Text("Volver") }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                tonalElevation = 3.dp,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Precios generales por botella",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "El operador define aqui el precio normal y el preferencial. El cliente del bot no ve esta configuracion.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            state.error?.let {
                ErrorMessageCard(
                    message = it,
                    title = "No fue posible administrar los precios"
                )
            }

            if (state.loading && state.settings == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    tonalElevation = 1.dp
                ) {
                    Text(
                        text = "Cargando configuracion...",
                        modifier = Modifier.padding(18.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            OutlinedTextField(
                value = normalPrice,
                onValueChange = { value ->
                    if (value.isEmpty() || value.matches(Regex("^\\d{0,6}(\\.\\d{0,2})?$"))) {
                        normalPrice = value
                    }
                },
                label = { Text("Precio normal por botella") },
                prefix = { Text("$") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = preferentialPrice,
                onValueChange = { value ->
                    if (value.isEmpty() || value.matches(Regex("^\\d{0,6}(\\.\\d{0,2})?$"))) {
                        preferentialPrice = value
                    }
                },
                label = { Text("Precio preferencial por botella") },
                prefix = { Text("$") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Activa el cliente preferencial desde el detalle del pedido cuando corresponda.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onSave(
                        normalPrice.toDoubleOrNull() ?: 0.0,
                        preferentialPrice.toDoubleOrNull() ?: 0.0
                    )
                },
                enabled = isValid && !state.saving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (state.saving) "Guardando..." else "Guardar")
            }
        }
    }
}

private fun Double?.toEditablePrice(): String {
    return this?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
    }.orEmpty()
}
