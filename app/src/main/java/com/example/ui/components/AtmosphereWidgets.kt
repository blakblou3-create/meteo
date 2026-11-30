package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ActivityCondition
import com.example.domain.CurrentConditions
import com.example.domain.SuitabilityLevel
import com.example.domain.WindUnit
import com.example.domain.WindUtils
import com.example.ui.theme.TelemetryTextStyle
import com.example.ui.theme.WindCalmColor
import com.example.ui.theme.WindFreshColor
import com.example.ui.theme.WindLightColor
import com.example.ui.theme.WindModerateColor
import com.example.ui.theme.WindStormColor
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun BeaufortScaleCard(
    windSpeedKmh: Double,
    windDirectionDeg: Int,
    modifier: Modifier = Modifier,
) {
    val beaufort = WindUtils.beaufort(windSpeedKmh)
    val dirFull = WindUtils.cardinalName(windDirectionDeg)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(beaufort.color.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = "Échelle de Beaufort",
                            tint = beaufort.color,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Force ${beaufort.force} · ${beaufort.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Flux de $dirFull · ${beaufort.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                for (step in 1..12) {
                    val active = step <= beaufort.force
                    val segColor = when {
                        !active -> MaterialTheme.colorScheme.surfaceContainerHigh
                        step <= 3 -> WindCalmColor
                        step <= 5 -> WindModerateColor
                        step <= 7 -> WindFreshColor
                        else -> WindStormColor
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(segColor),
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherElementsSection(
    current: CurrentConditions,
    modifier: Modifier = Modifier,
) {
    val stormRisk = WindUtils.stormRisk(
        weatherCode = current.weatherCode,
        capeJkg = current.capeJkg,
        windGustsKmh = current.windGustsKmh,
    )
    val rainTotal = maxOf(current.precipitationMm, current.rainMm + current.showersMm)
    val rainValue = "${String.format(Locale.FRENCH, "%.1f", rainTotal)} mm"
    val rainSub = WindUtils.rainStatusLabel(rainTotal, current.rainProbNowPercent)
    val rainColor = if (rainTotal > 0.1 || current.rainProbNowPercent >= 50) {
        WindLightColor
    } else {
        WindCalmColor
    }

    val cloudValue = "${current.cloudCoverPercent} %"
    val cloudSub = WindUtils.cloudCoverLabel(current.cloudCoverPercent)

    val waveHeight = current.waveHeightMeters
    val waveValue = if (waveHeight != null) {
        "${String.format(Locale.FRENCH, "%.1f", waveHeight)} m"
    } else {
        "—"
    }
    val waveSub = if (waveHeight != null) {
        val periodTxt = current.wavePeriodSeconds?.let { " · ${it.roundToInt()} s" } ?: ""
        val dirTxt = current.waveDirectionDeg?.let { " · ${WindUtils.cardinalCode(it)}" } ?: ""
        "${WindUtils.seaStateLabel(waveHeight)}$periodTxt$dirTxt"
    } else {
        "Zone continentale"
    }
    val waveColor = when {
        waveHeight == null -> MaterialTheme.colorScheme.onSurfaceVariant
        waveHeight < 0.8 -> WindCalmColor
        waveHeight < 2.0 -> WindLightColor
        waveHeight < 3.5 -> WindFreshColor
        else -> WindStormColor
    }

    val visValue = WindUtils.formatVisibility(current.visibilityMeters)
    val visSub = when {
        current.visibilityMeters >= 10000 -> "Excellente"
        current.visibilityMeters >= 4000 -> "Bonne"
        current.visibilityMeters >= 1000 -> "Modérée"
        else -> "Réduite / Brouillard"
    }

    val humValue = "${current.humidityPercent} %"
    val humSub = when {
        current.humidityPercent < 35 -> "Air sec"
        current.humidityPercent <= 70 -> "Confortable"
        else -> "Air humide"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Pluie, Orage, Vagues & Ciel",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WeatherElementCard(
                title = "Pluie",
                value = rainValue,
                subtitle = rainSub,
                icon = Icons.Rounded.WaterDrop,
                accentColor = rainColor,
                modifier = Modifier.weight(1f),
            )
            WeatherElementCard(
                title = "Tonnerre & Orage",
                value = stormRisk.title,
                subtitle = stormRisk.detail,
                icon = if (stormRisk.isThunderActive) Icons.Rounded.Thunderstorm else Icons.Rounded.Bolt,
                accentColor = stormRisk.color,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WeatherElementCard(
                title = "Nuages",
                value = cloudValue,
                subtitle = cloudSub,
                icon = Icons.Rounded.Cloud,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            WeatherElementCard(
                title = "Vagues & Houle",
                value = waveValue,
                subtitle = waveSub,
                icon = Icons.Rounded.Waves,
                accentColor = waveColor,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WeatherElementCard(
                title = "Visibilité",
                value = visValue,
                subtitle = visSub,
                icon = Icons.Rounded.Visibility,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
            )
            WeatherElementCard(
                title = "Humidité",
                value = humValue,
                subtitle = humSub,
                icon = Icons.Rounded.Opacity,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WeatherElementCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ActivityReadinessSection(
    current: CurrentConditions,
    windUnit: WindUnit,
    modifier: Modifier = Modifier,
) {
    val activities = WindUtils.evaluateActivities(current, windUnit)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Conditions d'activités",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            activities.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { activity ->
                        ActivityCard(
                            activity = activity,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityCard(
    activity: ActivityCondition,
    modifier: Modifier = Modifier,
) {
    val badgeColor: Color = when (activity.level) {
        SuitabilityLevel.IDEAL -> WindModerateColor
        SuitabilityLevel.CORRECT -> MaterialTheme.colorScheme.primary
        SuitabilityLevel.PRUDENCE -> WindFreshColor
        SuitabilityLevel.DECONSEILLE -> WindStormColor
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = activity.icon,
                    contentDescription = activity.name,
                    tint = badgeColor,
                    modifier = Modifier.size(22.dp),
                )
                Surface(
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = activity.level.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = activity.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = activity.detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun AtmosphericTelemetryGrid(
    current: CurrentConditions,
    modifier: Modifier = Modifier,
) {
    val sunrise = WindUtils.formatHourFromIso(current.sunriseIso)
    val sunset = WindUtils.formatHourFromIso(current.sunsetIso)

    val items = listOf(
        Triple("Pression", "${current.pressureHpa.roundToInt()} hPa", Icons.Rounded.Compress),
        Triple("Indice UV", WindUtils.formatUvLabel(current.uvIndexMaxToday), Icons.Rounded.WbSunny),
        Triple("Lever / Coucher", "$sunrise / $sunset", Icons.Rounded.WbTwilight),
        Triple("Énergie CAPE", "${current.capeJkg.roundToInt()} J/kg", Icons.Rounded.Bolt),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Télémétrie atmosphérique",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        items.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { (label, value, icon) ->
                    TelemetryCard(
                        label = label,
                        value = value,
                        icon = icon,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = value,
                    style = TelemetryTextStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
