package com.pedidosagua.app.flavors

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.pedidosagua.app.ui.components.FlavorAvatar
import androidx.compose.ui.text.input.KeyboardType

private val flavorColorPalette = listOf(
    "#0F66F4",
    "#E85C8B",
    "#F7A531",
    "#74C044",
    "#B56B3A",
    "#8A5CF6",
    "#18A999",
    "#D94841",
    "#CFA56A",
    "#5B708B"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlavorFormScreen(
    flavorId: Int,
    state: FlavorsState,
    onSave: (Int, String, Double, String, Boolean) -> Unit,
    onBack: () -> Unit
) {
    val currentFlavor = state.flavors.firstOrNull { it.id == flavorId }
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var name by remember(flavorId, currentFlavor?.name) { mutableStateOf(currentFlavor?.name.orEmpty()) }
    var price by remember(flavorId, currentFlavor?.price) {
        mutableStateOf(
            currentFlavor?.price?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }.orEmpty()
        )
    }
    var colorHex by remember(flavorId, currentFlavor?.colorHex) {
        mutableStateOf(currentFlavor?.colorHex ?: "#0F66F4")
    }
    val isValid = name.isNotBlank() && price.toDoubleOrNull() != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(onClick = onBack) { Text("Volver") }
        Text(
            if (flavorId == 0) "Agregar sabor" else "Editar sabor",
            style = MaterialTheme.typography.headlineSmall
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Vista previa",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlavorAvatar(
                    flavorName = if (name.isBlank()) "Agua fresca" else name,
                    colorHex = colorHex,
                    seasonal = false,
                    size = 54
                )
            }
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre del sabor") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = price,
            onValueChange = { value ->
                if (value.isEmpty() || value.matches(Regex("^\\d{0,6}(\\.\\d{0,2})?$"))) {
                    price = value
                }
            },
            label = { Text("Precio") },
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
            text = "Color del sabor",
            style = MaterialTheme.typography.titleSmall
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            flavorColorPalette.forEach { option ->
                FlavorColorOption(
                    colorHex = option,
                    selected = option == colorHex,
                    onClick = { colorHex = option }
                )
            }
        }
        Text(
            text = "Color seleccionado: $colorHex",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = {
                keyboardController?.hide()
                focusManager.clearFocus()
                onSave(flavorId, name.trim(), price.toDoubleOrNull() ?: 0.0, colorHex, false)
            },
            enabled = isValid,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar")
        }
    }
}

@Composable
private fun FlavorColorOption(
    colorHex: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val color = runCatching { Color(android.graphics.Color.parseColor(colorHex)) }
        .getOrDefault(Color(0xFF0F66F4))

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}
