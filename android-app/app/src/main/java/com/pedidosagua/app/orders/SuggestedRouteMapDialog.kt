package com.pedidosagua.app.orders

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.pedidosagua.app.BuildConfig
import com.pedidosagua.app.data.model.RoutePoint
import com.pedidosagua.app.data.model.SuggestedRouteResponse
import com.pedidosagua.app.data.model.SuggestedRouteStop
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SuggestedRouteMapDialog(
    preview: SuggestedRouteResponse,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val previewPoints = remember(preview) { preview.toPreviewPoints() }
    val googleMapsEnabled = BuildConfig.MAPS_API_KEY.isNotBlank() &&
        BuildConfig.MAPS_API_KEY != "YOUR_MAPS_API_KEY"

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RouteHeader(
                preview = preview,
                onDismiss = onDismiss,
                onOpenExternalMap = { openSuggestedRouteInExternalMap(context, preview) }
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                if (googleMapsEnabled) {
                    InteractiveGoogleRouteMap(preview = preview)
                } else {
                    RouteCanvasPreview(
                        points = previewPoints,
                        stops = preview.stops,
                        hasOrigin = preview.originIncluded
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = if (googleMapsEnabled) Color(0xFFEAF3FF) else Color(0xFFFFF4E5)
            ) {
                Text(
                    text = if (googleMapsEnabled) {
                        "Mapa interactivo de Google Maps activo dentro de la app."
                    } else {
                        "Configura MAPS_API_KEY en android-app/local.properties para activar Google Maps interactivo."
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Orden sugerido de entregas",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 250.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(preview.stops) { stop ->
                    RouteStopCard(stop = stop)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RouteHeader(
    preview: SuggestedRouteResponse,
    onDismiss: () -> Unit,
    onOpenExternalMap: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        tonalElevation = 2.dp,
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ruta sugerida",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Vista operativa para planear la entrega",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = Color.White.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = "${preview.stops.size} paradas",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RouteMetricPill(
                    title = "Distancia",
                    value = preview.totalDistanceMeters.toKilometers().toDistanceText(),
                    accent = Color(0xFF0F66F4)
                )
                RouteMetricPill(
                    title = "Tiempo",
                    value = preview.totalDurationSeconds.toDurationText(),
                    accent = Color(0xFF1E8E5A)
                )
                RouteMetricPill(
                    title = "Botellas",
                    value = preview.stops.sumOf { it.totalBottles }.toString(),
                    accent = Color(0xFFE58A00)
                )
            }

            if (preview.originIncluded) {
                Text(
                    text = "La ruta inicia desde tu ubicacion aproximada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (preview.omittedOrders > 0) {
                Text(
                    text = "Se omitieron ${preview.omittedOrders} pedidos sin coordenadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenExternalMap,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Abrir mapa")
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cerrar")
                }
            }
        }
    }
}

@Composable
private fun InteractiveGoogleRouteMap(preview: SuggestedRouteResponse) {
    val context = LocalContext.current
    val mapView = remember(context) { createGoogleMapView(context) }

    DisposableEffect(mapView) {
        mapView.onStart()
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = Modifier.fillMaxSize(),
        update = { view ->
            renderGoogleRouteMap(view, preview)
        }
    )
}

private fun createGoogleMapView(context: Context): MapView {
    MapsInitializer.initialize(context, MapsInitializer.Renderer.LATEST, null)
    return MapView(context).apply {
        id = android.view.View.generateViewId()
        layoutParams = android.view.ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
        onCreate(Bundle())
    }
}

private fun renderGoogleRouteMap(
    mapView: MapView,
    preview: SuggestedRouteResponse
) {
    mapView.getMapAsync { googleMap ->
        googleMap.clear()
        googleMap.uiSettings.isCompassEnabled = true
        googleMap.uiSettings.isZoomControlsEnabled = false
        googleMap.uiSettings.isMapToolbarEnabled = true
        googleMap.uiSettings.isRotateGesturesEnabled = true
        googleMap.uiSettings.isScrollGesturesEnabled = true
        googleMap.uiSettings.isTiltGesturesEnabled = true
        googleMap.uiSettings.isZoomGesturesEnabled = true
        googleMap.isBuildingsEnabled = true

        googleMap.setMapStyle(
            MapStyleOptions(
                """
                [
                  {"featureType":"poi","stylers":[{"visibility":"off"}]},
                  {"featureType":"transit","stylers":[{"visibility":"off"}]},
                  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#ffffff"}]},
                  {"featureType":"road","elementType":"labels.text.fill","stylers":[{"color":"#45607a"}]},
                  {"featureType":"water","stylers":[{"color":"#cfe8ff"}]},
                  {"featureType":"landscape","stylers":[{"color":"#eef6ff"}]}
                ]
                """.trimIndent()
            )
        )

        val polylinePoints = preview.toLatLngPoints()
        if (polylinePoints.size > 1) {
            googleMap.addPolyline(
                PolylineOptions()
                    .addAll(polylinePoints)
                    .color(android.graphics.Color.parseColor("#0F66F4"))
                    .width(14f)
            )
        }

        if (preview.originIncluded && polylinePoints.isNotEmpty()) {
            googleMap.addMarker(
                MarkerOptions()
                    .position(polylinePoints.first())
                    .title("Inicio")
                    .snippet("Ubicacion actual aproximada")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE))
            )
        }

        preview.stops.forEachIndexed { index, stop ->
            val position = stop.toLatLngOrNull() ?: return@forEachIndexed
            googleMap.addMarker(
                MarkerOptions()
                    .position(position)
                    .title("${index + 1}. ${stop.customerName}")
                    .snippet(stop.deliveryAddress ?: "${stop.deliveryLatitude}, ${stop.deliveryLongitude}")
                    .icon(
                        BitmapDescriptorFactory.defaultMarker(
                            if (index == preview.stops.lastIndex) BitmapDescriptorFactory.HUE_RED
                            else BitmapDescriptorFactory.HUE_AZURE
                        )
                    )
            )
        }

        val boundsPoints = if (polylinePoints.isNotEmpty()) {
            polylinePoints
        } else {
            preview.stops.mapNotNull { it.toLatLngOrNull() }
        }

        if (boundsPoints.isNotEmpty()) {
            googleMap.setOnMapLoadedCallback {
                if (boundsPoints.size == 1) {
                    googleMap.moveCamera(
                        CameraUpdateFactory.newLatLngZoom(boundsPoints.first(), 14f)
                    )
                } else {
                    val boundsBuilder = LatLngBounds.Builder()
                    boundsPoints.forEach(boundsBuilder::include)
                    googleMap.moveCamera(
                        CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 120)
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteCanvasPreview(
    points: List<RouteCanvasPoint>,
    stops: List<SuggestedRouteStop>,
    hasOrigin: Boolean
) {
    if (points.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF7F9FC)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No hay coordenadas suficientes para dibujar la ruta.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF9FCFF),
                        Color(0xFFE8F2FC),
                        Color(0xFFDCEBFA)
                    )
                )
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            val minX = points.minOf { it.longitude }
            val maxX = points.maxOf { it.longitude }
            val minY = points.minOf { it.latitude }
            val maxY = points.maxOf { it.latitude }
            val widthRange = (maxX - minX).takeIf { it > 0.0 } ?: 0.01
            val heightRange = (maxY - minY).takeIf { it > 0.0 } ?: 0.01

            fun project(point: RouteCanvasPoint): Offset {
                val normalizedX = ((point.longitude - minX) / widthRange).toFloat()
                val normalizedY = ((point.latitude - minY) / heightRange).toFloat()
                val x = 26f + normalizedX * (size.width - 52f)
                val y = size.height - 26f - normalizedY * (size.height - 52f)
                return Offset(x, y)
            }

            drawRoundRect(
                color = Color.White.copy(alpha = 0.58f),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f, 28f),
                style = Fill
            )

            repeat(4) { index ->
                val y = 24f + index * ((size.height - 48f) / 3f)
                drawLine(
                    color = Color(0xFFD3E4F7),
                    start = Offset(24f, y),
                    end = Offset(size.width - 24f, y),
                    strokeWidth = 2f
                )
            }

            repeat(4) { index ->
                val x = 24f + index * ((size.width - 48f) / 3f)
                drawLine(
                    color = Color(0xFFD3E4F7),
                    start = Offset(x, 24f),
                    end = Offset(x, size.height - 24f),
                    strokeWidth = 2f
                )
            }

            val projected = points.map(::project)
            if (projected.size > 1) {
                val path = Path().apply {
                    moveTo(projected.first().x, projected.first().y)
                    projected.drop(1).forEach { point -> lineTo(point.x, point.y) }
                }
                drawPath(
                    path = path,
                    color = Color(0x552E7BEF),
                    style = Stroke(width = 16f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = path,
                    color = Color(0xFF0F66F4),
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
            }

            projected.forEachIndexed { index, offset ->
                val isOrigin = hasOrigin && index == 0
                val markerColor = if (isOrigin) Color(0xFFE58A00) else Color(0xFF1E8E5A)
                drawCircle(
                    color = Color(0x22000000),
                    radius = 17f,
                    center = Offset(offset.x + 2f, offset.y + 3f)
                )
                drawCircle(color = Color.White, radius = 18f, center = offset)
                drawCircle(color = markerColor, radius = 13f, center = offset)
                drawContext.canvas.nativeCanvas.apply {
                    val label = if (isOrigin) "I" else index.toString()
                    val paint = android.graphics.Paint().apply {
                        isAntiAlias = true
                        textAlign = android.graphics.Paint.Align.CENTER
                        textSize = 24f
                        color = android.graphics.Color.WHITE
                        typeface = android.graphics.Typeface.create(
                            android.graphics.Typeface.DEFAULT,
                            android.graphics.Typeface.BOLD
                        )
                    }
                    drawText(label, offset.x, offset.y + 8f, paint)
                }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
            color = Color.White.copy(alpha = 0.94f),
            shape = MaterialTheme.shapes.medium,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Vista ejecutiva",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (hasOrigin) "I = inicio  1..n = entregas" else "1..n = entregas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(14.dp),
            color = Color.White.copy(alpha = 0.95f),
            shape = MaterialTheme.shapes.medium,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasOrigin) "Salida" else "Primera parada",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (hasOrigin) "Ubicacion actual" else (stops.firstOrNull()?.customerName ?: "Sin dato"),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "Ultima parada",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stops.lastOrNull()?.customerName ?: "Sin dato",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteStopCard(stop: SuggestedRouteStop) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color(0xFFE8F1FF),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "P${stop.sequence}",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.customerName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stop.deliveryAddress ?: "${stop.deliveryLatitude}, ${stop.deliveryLongitude}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = Color(0xFFF1F6FB),
                shape = MaterialTheme.shapes.small
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${stop.totalBottles}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "bot.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RouteMetricPill(
    title: String,
    value: String,
    accent: Color
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun SuggestedRouteResponse.toLatLngPoints(): List<LatLng> {
    val geometryPoints = geometry.mapNotNull { point ->
        point.latitude.takeIf { it.isFinite() }?.let { lat ->
            point.longitude.takeIf { it.isFinite() }?.let { lng ->
                LatLng(lat, lng)
            }
        }
    }
    if (geometryPoints.isNotEmpty()) {
        return geometryPoints
    }
    return stops.mapNotNull { it.toLatLngOrNull() }
}

private fun SuggestedRouteResponse.toPreviewPoints(): List<RouteCanvasPoint> {
    val geometryPoints = geometry.mapNotNull { point ->
        point.latitude.takeIf { it.isFinite() }?.let { lat ->
            point.longitude.takeIf { it.isFinite() }?.let { lng ->
                RouteCanvasPoint(lat, lng)
            }
        }
    }
    if (geometryPoints.isNotEmpty()) {
        return geometryPoints
    }
    return stops.mapNotNull { stop ->
        stop.deliveryLatitude?.takeIf { it.isFinite() }?.let { lat ->
            stop.deliveryLongitude?.takeIf { it.isFinite() }?.let { lng ->
                RouteCanvasPoint(lat, lng)
            }
        }
    }
}

private fun SuggestedRouteStop.toLatLngOrNull(): LatLng? {
    val latitude = deliveryLatitude ?: return null
    val longitude = deliveryLongitude ?: return null
    if (!latitude.isFinite() || !longitude.isFinite()) return null
    return LatLng(latitude, longitude)
}

private fun openSuggestedRouteInExternalMap(
    context: Context,
    preview: SuggestedRouteResponse
) {
    val url = buildSuggestedRouteExternalUrl(preview) ?: return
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

private fun buildSuggestedRouteExternalUrl(preview: SuggestedRouteResponse): String? {
    val stops = preview.stops.filter { it.deliveryLatitude != null && it.deliveryLongitude != null }
    if (stops.isEmpty()) return null
    if (stops.size == 1) {
        val point = "${stops.first().deliveryLatitude},${stops.first().deliveryLongitude}"
        return "https://www.google.com/maps/search/?api=1&query=${Uri.encode(point)}"
    }

    val origin = "${stops.first().deliveryLatitude},${stops.first().deliveryLongitude}"
    val destination = "${stops.last().deliveryLatitude},${stops.last().deliveryLongitude}"
    val waypoints = stops.drop(1).dropLast(1)
        .take(8)
        .joinToString("|") { "${it.deliveryLatitude},${it.deliveryLongitude}" }

    return buildString {
        append("https://www.google.com/maps/dir/?api=1")
        append("&travelmode=driving")
        append("&origin=").append(Uri.encode(origin))
        append("&destination=").append(Uri.encode(destination))
        if (waypoints.isNotBlank()) {
            append("&waypoints=").append(Uri.encode(waypoints))
        }
    }
}

private data class RouteCanvasPoint(
    val latitude: Double,
    val longitude: Double
)

private fun Double.toKilometers(): Double = this / 1000.0

private fun Double.toDistanceText(): String {
    return NumberFormat.getNumberInstance(Locale("es", "MX")).apply {
        maximumFractionDigits = 1
        minimumFractionDigits = 1
    }.format(this) + " km"
}

private fun Double.toDurationText(): String {
    val totalMinutes = (this / 60.0).toInt().coerceAtLeast(0)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 -> "${hours} h ${minutes} min"
        else -> "$minutes min"
    }
}
