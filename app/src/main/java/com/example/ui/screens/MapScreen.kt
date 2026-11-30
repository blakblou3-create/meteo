package com.example.ui.screens

import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.TempUnit
import com.example.domain.WeatherSnapshot
import com.example.domain.WeatherUiState
import com.example.domain.WindUnit
import com.example.domain.WindUtils
import com.example.ui.MeteoUiState
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.util.Locale

@Composable
fun MapScreen(
    uiState: MeteoUiState,
    isDarkTheme: Boolean,
    onInspectCoordinates: (Double, Double) -> Unit,
    onClearInspection: () -> Unit,
    onSaveInspectedSpot: () -> Unit,
    onSelectSpot: (Long) -> Unit,
    onRequestLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activeSpot = uiState.savedSpots.firstOrNull { it.id == uiState.preferences.activeSpotId }
        ?: uiState.savedSpots.firstOrNull()

    val windUnit = uiState.preferences.windUnit
    val tempUnit = uiState.preferences.tempUnit

    // Configure osmdroid user agent safely without deprecated PreferenceManager
    remember(context) {
        Configuration.getInstance().load(
            context,
            context.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE),
        )
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    DisposableEffect(lifecycleOwner, mapViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Recenter smoothly when active spot changes
    LaunchedEffect(activeSpot?.id, activeSpot?.latitude, activeSpot?.longitude) {
        if (activeSpot != null && uiState.mapInspection == null) {
            mapViewRef?.controller?.animateTo(
                GeoPoint(activeSpot.latitude, activeSpot.longitude),
            )
        }
    }

    val activeSnapshot: WeatherSnapshot? = when (val ws = uiState.weatherState) {
        is WeatherUiState.Success -> ws.snapshot
        is WeatherUiState.Error -> ws.cachedSnapshot
        WeatherUiState.Loading -> null
    }
    val inspected = uiState.mapInspection

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("geographic_map_view"),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(8.5)
                    val initialLat = activeSpot?.latitude ?: 43.2965
                    val initialLon = activeSpot?.longitude ?: 5.3698
                    controller.setCenter(GeoPoint(initialLat, initialLon))

                    val tapOverlay = MapEventsOverlay(
                        object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                p?.let { onInspectCoordinates(it.latitude, it.longitude) }
                                return true
                            }

                            override fun longPressHelper(p: GeoPoint?): Boolean = false
                        },
                    )
                    overlays.add(0, tapOverlay)
                    mapViewRef = this
                }
            },
            update = { mapView ->
                // Apply comfortable low-glare nocturnal filter on map tiles in dark mode
                if (isDarkTheme) {
                    val nightMatrix = ColorMatrix(
                        floatArrayOf(
                            -0.88f, 0f, 0f, 0f, 232f,
                            0f, -0.84f, 0f, 0f, 236f,
                            0f, 0f, -0.74f, 0f, 245f,
                            0f, 0f, 0f, 1f, 0f,
                        ),
                    )
                    mapView.overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(nightMatrix))
                } else {
                    mapView.overlayManager.tilesOverlay.setColorFilter(null)
                }

                // Preserve tap overlay at index 0 and refresh markers cleanly
                val tapOverlay = mapView.overlays.firstOrNull { it is MapEventsOverlay }
                mapView.overlays.clear()
                if (tapOverlay != null) {
                    mapView.overlays.add(tapOverlay)
                }

                uiState.savedSpots.forEach { spot ->
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(spot.latitude, spot.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = spot.name
                        val windTxt = spot.lastWindKmh?.let { WindUtils.formatWind(it, windUnit) } ?: ""
                        val tempTxt = spot.lastTempC?.let { WindUtils.formatTemp(it, tempUnit, true) } ?: ""
                        snippet = listOf(tempTxt, windTxt).filter { it.isNotBlank() }.joinToString(" · ")
                        setOnMarkerClickListener { m, _ ->
                            m.showInfoWindow()
                            onSelectSpot(spot.id)
                            true
                        }
                    }
                    mapView.overlays.add(marker)
                }

                if (inspected != null) {
                    val inspectMarker = Marker(mapView).apply {
                        position = GeoPoint(inspected.latitude, inspected.longitude)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        title = String.format(Locale.FRENCH, "%.2f°, %.2f°", inspected.latitude, inspected.longitude)
                        showInfoWindow()
                    }
                    mapView.overlays.add(inspectMarker)
                }
                mapView.invalidate()
            },
        )

        // Top Instruction & Location Header
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            tonalElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Carte géographique météo & vent",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Touchez n'importe où sur la carte pour analyser vent, pluie, orage et vagues",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Right-side Map Controls (Zoom + Center + GPS)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalIconButton(
                onClick = { mapViewRef?.controller?.zoomIn() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("map_zoom_in"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Zoom avant")
            }
            FilledTonalIconButton(
                onClick = { mapViewRef?.controller?.zoomOut() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("map_zoom_out"),
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Zoom arrière")
            }
            FilledTonalIconButton(
                onClick = {
                    onClearInspection()
                    activeSpot?.let {
                        mapViewRef?.controller?.animateTo(GeoPoint(it.latitude, it.longitude))
                    }
                    onRequestLocation()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("map_gps_button"),
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = "Centrer sur ma position")
            }
        }

        // Bottom Weather Overlay Card (Inspected point OR Active Spot)
        val displaySnapshot = inspected?.snapshot ?: activeSnapshot
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(14.dp)
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            tonalElevation = 8.dp,
        ) {
            when {
                inspected?.isLoading == true -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            text = "Analyse météo & houle en cours…",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                inspected?.errorMessage != null -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = inspected.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onClearInspection) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                        }
                    }
                }

                displaySnapshot != null -> {
                    MapWeatherSummaryCard(
                        snapshot = displaySnapshot,
                        isCustomPoint = inspected != null,
                        windUnit = windUnit,
                        tempUnit = tempUnit,
                        onSaveSpot = onSaveInspectedSpot,
                        onClearInspection = onClearInspection,
                    )
                }
            }
        }
    }
}

@Composable
private fun MapWeatherSummaryCard(
    snapshot: WeatherSnapshot,
    isCustomPoint: Boolean,
    windUnit: WindUnit,
    tempUnit: TempUnit,
    onSaveSpot: () -> Unit,
    onClearInspection: () -> Unit,
) {
    val cur = snapshot.current
    val storm = WindUtils.stormRisk(cur.weatherCode, cur.capeJkg, cur.windGustsKmh)
    val (_, timeStr) = WindUtils.formatSpotDateTime(snapshot.utcOffsetSeconds)
    val waveText = cur.waveHeightMeters?.let {
        "${String.format(Locale.FRENCH, "%.1f", it)} m"
    } ?: "Intérieur"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${snapshot.spot.name} · $timeStr",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${WindUtils.formatTemp(cur.temperatureC, tempUnit, true)} · ${WindUtils.wmoDescription(cur.weatherCode)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (isCustomPoint) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onSaveSpot,
                        modifier = Modifier.testTag("map_save_spot_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLocationAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Enregistrer")
                    }
                    IconButton(onClick = onClearInspection) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fermer")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MapMetricBadge(
                label = "Vent",
                value = "${WindUtils.formatWind(cur.windSpeedKmh, windUnit)} ${WindUtils.cardinalCode(cur.windDirectionDeg)}",
            )
            MapMetricBadge(
                label = "Pluie",
                value = "${String.format(Locale.FRENCH, "%.1f", maxOf(cur.precipitationMm, cur.rainMm))} mm",
            )
            MapMetricBadge(
                label = "Nuages",
                value = "${cur.cloudCoverPercent} %",
            )
            MapMetricBadge(
                label = "Vagues",
                value = waveText,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MapMetricBadge(
                label = "Orage / Tonnerre",
                value = storm.title,
            )
            MapMetricBadge(
                label = "Visibilité",
                value = WindUtils.formatVisibility(cur.visibilityMeters),
            )
            MapMetricBadge(
                label = "Humidité",
                value = "${cur.humidityPercent} %",
            )
        }
    }
}

@Composable
private fun MapMetricBadge(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
