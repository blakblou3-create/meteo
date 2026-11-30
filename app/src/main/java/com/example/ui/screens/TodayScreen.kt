package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.SavedSpot
import com.example.domain.TempUnit
import com.example.domain.WeatherSnapshot
import com.example.domain.WeatherUiState
import com.example.domain.WindUnit
import com.example.domain.WindUtils
import com.example.ui.MeteoUiState
import com.example.ui.components.ActivityReadinessSection
import com.example.ui.components.AtmosphericTelemetryGrid
import com.example.ui.components.BeaufortScaleCard
import com.example.ui.components.HourlyWindSection
import com.example.ui.components.WeatherElementsSection
import com.example.ui.components.WindCompassRose
import com.example.ui.theme.TelemetryTextStyle
import kotlinx.coroutines.delay

@Composable
fun TodayScreen(
    uiState: MeteoUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectSpot: (Long) -> Unit,
    onRefresh: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMap: () -> Unit,
    onSelectHour: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val windUnit = uiState.preferences.windUnit
    val tempUnit = uiState.preferences.tempUnit
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWide = maxWidth >= 700.dp

        Column(
            modifier = Modifier
                .widthIn(max = 920.dp)
                .fillMaxSize(),
        ) {
            SpotHeaderBar(
                savedSpots = uiState.savedSpots,
                activeSpotId = uiState.preferences.activeSpotId,
                isDarkTheme = isDarkTheme,
                isRefreshing = uiState.isRefreshing,
                isLocating = uiState.isLocating,
                onToggleTheme = onToggleTheme,
                onSelectSpot = onSelectSpot,
                onRefresh = onRefresh,
                onRequestLocation = onRequestLocation,
                onOpenSearch = onOpenSearch,
                onOpenMap = onOpenMap,
            )

            if (uiState.isRefreshing || uiState.isLocating) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                )
            }

            when (val state = uiState.weatherState) {
                WeatherUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Chargement des données vent & météo…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                is WeatherUiState.Error -> {
                    if (state.cachedSnapshot != null) {
                        TodayContentList(
                            snapshot = state.cachedSnapshot.copy(isFromOfflineCache = true),
                            nowMillis = nowMillis,
                            selectedHourIndex = uiState.selectedHourIndex,
                            windUnit = windUnit,
                            tempUnit = tempUnit,
                            isWide = isWide,
                            onSelectHour = onSelectHour,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = "Hors connexion",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(48.dp),
                                )
                                Text(
                                    text = "Connexion météo impossible",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = onRefresh,
                                    modifier = Modifier.testTag("retry_button"),
                                ) {
                                    Text("Réessayer")
                                }
                            }
                        }
                    }
                }

                is WeatherUiState.Success -> {
                    TodayContentList(
                        snapshot = state.snapshot,
                        nowMillis = nowMillis,
                        selectedHourIndex = uiState.selectedHourIndex,
                        windUnit = windUnit,
                        tempUnit = tempUnit,
                        isWide = isWide,
                        onSelectHour = onSelectHour,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotHeaderBar(
    savedSpots: List<SavedSpot>,
    activeSpotId: Long,
    isDarkTheme: Boolean,
    isRefreshing: Boolean,
    isLocating: Boolean,
    onToggleTheme: () -> Unit,
    onSelectSpot: (Long) -> Unit,
    onRefresh: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMap: () -> Unit,
) {
    val activeSpot = savedSpots.firstOrNull { it.id == activeSpotId } ?: savedSpots.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(onClick = onOpenSearch)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = "Spot actif",
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeSpot?.name ?: "météo24/24",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (activeSpot != null) {
                        val sub = listOf(activeSpot.region, activeSpot.country)
                            .filter { it.isNotBlank() }
                            .joinToString(", ")
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("theme_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Passer au thème clair" else "Passer au thème sombre",
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                }
                IconButton(
                    onClick = onOpenMap,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("header_map_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Map,
                        contentDescription = "Ouvrir la carte géographique",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("header_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Rechercher un spot",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onRequestLocation,
                    enabled = !isLocating,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("gps_location_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Ma position GPS",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_weather_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Actualiser la météo",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        if (savedSpots.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                items(savedSpots, key = { it.id }) { spot ->
                    val selected = spot.id == activeSpotId
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSpot(spot.id) },
                        label = {
                            val tempHint = spot.lastTempC?.let { " · ${it.toInt()}°" } ?: ""
                            Text(
                                text = if (spot.isCurrentLocation) "Position$tempHint" else "${spot.name}$tempHint",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        leadingIcon = if (spot.isCurrentLocation) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            null
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("spot_chip_${spot.id}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayContentList(
    snapshot: WeatherSnapshot,
    nowMillis: Long,
    selectedHourIndex: Int,
    windUnit: WindUnit,
    tempUnit: TempUnit,
    isWide: Boolean,
    onSelectHour: (Int) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (snapshot.isFromOfflineCache) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Mode hors ligne : dernières données enregistrées affichées.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        item {
            HeroWindWeatherCard(
                snapshot = snapshot,
                nowMillis = nowMillis,
                windUnit = windUnit,
                tempUnit = tempUnit,
                isWide = isWide,
            )
        }

        item {
            WeatherElementsSection(current = snapshot.current)
        }

        item {
            BeaufortScaleCard(
                windSpeedKmh = snapshot.current.windSpeedKmh,
                windDirectionDeg = snapshot.current.windDirectionDeg,
            )
        }

        item {
            HourlyWindSection(
                hourlyPoints = snapshot.hourlyNext24h,
                selectedIndex = selectedHourIndex,
                windUnit = windUnit,
                tempUnit = tempUnit,
                onSelectHour = onSelectHour,
            )
        }

        item {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ActivityReadinessSection(
                        current = snapshot.current,
                        windUnit = windUnit,
                        modifier = Modifier.weight(1f),
                    )
                    AtmosphericTelemetryGrid(
                        current = snapshot.current,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ActivityReadinessSection(
                        current = snapshot.current,
                        windUnit = windUnit,
                    )
                    AtmosphericTelemetryGrid(current = snapshot.current)
                }
            }
        }
    }
}

@Composable
private fun HeroWindWeatherCard(
    snapshot: WeatherSnapshot,
    nowMillis: Long,
    windUnit: WindUnit,
    tempUnit: TempUnit,
    isWide: Boolean,
) {
    val current = snapshot.current
    val today = snapshot.daily7Days.firstOrNull()
    val wmoDesc = WindUtils.wmoDescription(current.weatherCode)
    val (dateStr, timeStr) = WindUtils.formatSpotDateTime(snapshot.utcOffsetSeconds, nowMillis)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 4.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_coastal_wind_hero),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.24f),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.35f),
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Live Date & Time Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarToday,
                                contentDescription = "Date locale",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Heure locale",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = timeStr,
                                style = TelemetryTextStyle,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WeatherSummaryBlock(
                            current = current,
                            todayMinC = today?.tempMinC,
                            todayMaxC = today?.tempMaxC,
                            wmoDesc = wmoDesc,
                            tempUnit = tempUnit,
                            modifier = Modifier.weight(1f),
                        )
                        WindCompassRose(
                            windSpeedKmh = current.windSpeedKmh,
                            windGustsKmh = current.windGustsKmh,
                            windDirectionDeg = current.windDirectionDeg,
                            windUnit = windUnit,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        WeatherSummaryBlock(
                            current = current,
                            todayMinC = today?.tempMinC,
                            todayMaxC = today?.tempMaxC,
                            wmoDesc = wmoDesc,
                            tempUnit = tempUnit,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        WindCompassRose(
                            windSpeedKmh = current.windSpeedKmh,
                            windGustsKmh = current.windGustsKmh,
                            windDirectionDeg = current.windDirectionDeg,
                            windUnit = windUnit,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherSummaryBlock(
    current: com.example.domain.CurrentConditions,
    todayMinC: Double?,
    todayMaxC: Double?,
    wmoDesc: String,
    tempUnit: TempUnit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = WindUtils.formatTemp(current.temperatureC, tempUnit, withUnit = true),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = wmoDesc,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            val minMaxText = if (todayMinC != null && todayMaxC != null) {
                " · Min ${WindUtils.formatTemp(todayMinC, tempUnit)} / Max ${WindUtils.formatTemp(todayMaxC, tempUnit)}"
            } else {
                ""
            }
            Text(
                text = "Ressenti ${WindUtils.formatTemp(current.apparentTempC, tempUnit)}$minMaxText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.large,
        ) {
            Icon(
                imageVector = WindUtils.wmoIcon(current.weatherCode, current.isDay),
                contentDescription = wmoDesc,
                tint = if (current.weatherCode in 0..1 && current.isDay) {
                    Color(0xFFFBBF24)
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier
                    .padding(14.dp)
                    .size(40.dp),
            )
        }
    }
}
