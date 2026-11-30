package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DailyForecast
import com.example.domain.TempUnit
import com.example.domain.WeatherUiState
import com.example.domain.WindUnit
import com.example.domain.WindUtils
import com.example.ui.MeteoUiState

@Composable
fun ForecastScreen(
    uiState: MeteoUiState,
    modifier: Modifier = Modifier,
) {
    val windUnit = uiState.preferences.windUnit
    val tempUnit = uiState.preferences.tempUnit
    var expandedDayIndex by rememberSaveable { mutableIntStateOf(0) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 860.dp)
                .fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = "Prévisions sur 7 jours",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                val spotName = when (val s = uiState.weatherState) {
                    is WeatherUiState.Success -> s.snapshot.spot.name
                    is WeatherUiState.Error -> s.cachedSnapshot?.spot?.name ?: "Spot actif"
                    WeatherUiState.Loading -> "Chargement…"
                }
                Text(
                    text = "$spotName · Tendances vent, rafales et températures",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when (val state = uiState.weatherState) {
                WeatherUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is WeatherUiState.Error -> {
                    val days = state.cachedSnapshot?.daily7Days.orEmpty()
                    if (days.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Aucune prévision disponible hors ligne.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        ForecastList(
                            days = days,
                            windUnit = windUnit,
                            tempUnit = tempUnit,
                            expandedIndex = expandedDayIndex,
                            onToggleExpand = { idx ->
                                expandedDayIndex = if (expandedDayIndex == idx) -1 else idx
                            },
                        )
                    }
                }

                is WeatherUiState.Success -> {
                    ForecastList(
                        days = state.snapshot.daily7Days,
                        windUnit = windUnit,
                        tempUnit = tempUnit,
                        expandedIndex = expandedDayIndex,
                        onToggleExpand = { idx ->
                            expandedDayIndex = if (expandedDayIndex == idx) -1 else idx
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ForecastList(
    days: List<DailyForecast>,
    windUnit: WindUnit,
    tempUnit: TempUnit,
    expandedIndex: Int,
    onToggleExpand: (Int) -> Unit,
) {
    val weekMin = days.minOfOrNull { it.tempMinC } ?: 0.0
    val weekMax = days.maxOfOrNull { it.tempMaxC } ?: 30.0

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(days, key = { _, d -> d.dateIso }) { index, day ->
            DayForecastCard(
                day = day,
                weekMinC = weekMin,
                weekMaxC = weekMax,
                windUnit = windUnit,
                tempUnit = tempUnit,
                expanded = index == expandedIndex,
                onClick = { onToggleExpand(index) },
                modifier = Modifier.testTag("forecast_day_$index"),
            )
        }
    }
}

@Composable
private fun DayForecastCard(
    day: DailyForecast,
    weekMinC: Double,
    weekMaxC: Double,
    windUnit: WindUnit,
    tempUnit: TempUnit,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val beaufort = WindUtils.beaufort(day.windSpeedMaxKmh)
    val span = (weekMaxC - weekMinC).coerceAtLeast(1.0)
    val startFraction = ((day.tempMinC - weekMinC) / span).toFloat().coerceIn(0f, 1f)
    val endFraction = ((day.tempMaxC - weekMinC) / span).toFloat().coerceIn(startFraction, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = if (expanded) 4.dp else 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.width(102.dp)) {
                    Text(
                        text = day.dayName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = day.shortDate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = WindUtils.wmoIcon(day.weatherCode),
                        contentDescription = WindUtils.wmoDescription(day.weatherCode),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    if (day.precipProbMax >= 15) {
                        Text(
                            text = "${day.precipProbMax}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                // Wind pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = WindUtils.cardinalCode(day.windDirDominantDeg),
                        tint = beaufort.color,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate((day.windDirDominantDeg + 180).toFloat()),
                    )
                    Text(
                        text = WindUtils.formatWind(day.windSpeedMaxKmh, windUnit),
                        style = MaterialTheme.typography.labelLarge,
                        color = beaufort.color,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "${WindUtils.formatTemp(day.tempMinC, tempUnit)}/${WindUtils.formatTemp(day.tempMaxC, tempUnit)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Réduire" else "Détails",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Temperature Range Visual Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (startFraction > 0.01f) {
                        Spacer(modifier = Modifier.weight(startFraction))
                    }
                    val barWeight = (endFraction - startFraction).coerceAtLeast(0.08f)
                    Box(
                        modifier = Modifier
                            .weight(barWeight)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary,
                                    ),
                                ),
                            ),
                    )
                    val remain = (1f - startFraction - barWeight).coerceAtLeast(0f)
                    if (remain > 0.01f) {
                        Spacer(modifier = Modifier.weight(remain))
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "${WindUtils.wmoDescription(day.weatherCode)} · Force ${beaufort.force} (${beaufort.title})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DetailChip(
                            icon = Icons.Rounded.Air,
                            label = "Rafales max",
                            value = "${WindUtils.formatWind(day.windGustsMaxKmh, windUnit)} (${WindUtils.cardinalCode(day.windDirDominantDeg)})",
                        )
                        DetailChip(
                            icon = Icons.Rounded.WaterDrop,
                            label = "Pluie / Précipitations",
                            value = "${day.precipProbMax} % · ${String.format(java.util.Locale.FRENCH, "%.1f", day.rainSumMm)} mm",
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        DetailChip(
                            icon = Icons.Rounded.WbSunny,
                            label = "UV Max",
                            value = WindUtils.formatUvLabel(day.uvIndexMax),
                        )
                        DetailChip(
                            icon = Icons.Rounded.WbTwilight,
                            label = "Soleil",
                            value = "${WindUtils.formatHourFromIso(day.sunriseIso)} - ${WindUtils.formatHourFromIso(day.sunsetIso)}",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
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
}
