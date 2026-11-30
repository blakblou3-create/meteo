package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.HourlyPoint
import com.example.domain.TempUnit
import com.example.domain.WindUnit
import com.example.domain.WindUtils
import kotlin.math.roundToInt

@Composable
fun HourlyWindSection(
    hourlyPoints: List<HourlyPoint>,
    selectedIndex: Int,
    windUnit: WindUnit,
    tempUnit: TempUnit,
    onSelectHour: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (hourlyPoints.isEmpty()) return

    val safeIndex = selectedIndex.coerceIn(0, hourlyPoints.lastIndex)
    val selected = hourlyPoints[safeIndex]

    val windColor = MaterialTheme.colorScheme.primary
    val gustColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val onSurface = MaterialTheme.colorScheme.onSurface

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
                Column {
                    Text(
                        text = "Évolution du vent (24h)",
                        style = MaterialTheme.typography.titleMedium,
                        color = onSurface,
                    )
                    Text(
                        text = "${selected.hourLabel} · Vent ${WindUtils.formatWind(selected.windSpeedKmh, windUnit)} · Rafales ${WindUtils.formatWind(selected.windGustsKmh, windUnit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(color = windColor, label = "Vent")
                    LegendDot(color = gustColor, label = "Rafales")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Smooth Bezier Wind & Gust Chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .pointerInput(hourlyPoints) {
                        detectTapGestures { offset ->
                            if (hourlyPoints.size > 1) {
                                val stepX = size.width / (hourlyPoints.size - 1).toFloat()
                                val tapped = (offset.x / stepX).roundToInt()
                                    .coerceIn(0, hourlyPoints.lastIndex)
                                onSelectHour(tapped)
                            }
                        }
                    },
            ) {
                val maxGust = hourlyPoints.maxOfOrNull { maxOf(it.windGustsKmh, it.windSpeedKmh) }
                    ?.coerceAtLeast(25.0) ?: 30.0
                val topPadding = 16.dp.toPx()
                val bottomPadding = 12.dp.toPx()
                val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(10f)
                val stepX = if (hourlyPoints.size > 1) {
                    size.width / (hourlyPoints.size - 1).toFloat()
                } else {
                    size.width
                }

                // Horizontal reference grid lines
                listOf(0.25f, 0.5f, 0.75f, 1.0f).forEach { fraction ->
                    val y = topPadding + chartHeight * (1f - fraction)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                val windPts = hourlyPoints.mapIndexed { idx, p ->
                    val x = idx * stepX
                    val ratio = (p.windSpeedKmh / maxGust).toFloat().coerceIn(0f, 1f)
                    val y = topPadding + chartHeight * (1f - ratio)
                    Offset(x, y)
                }

                val gustPts = hourlyPoints.mapIndexed { idx, p ->
                    val x = idx * stepX
                    val ratio = (p.windGustsKmh / maxGust).toFloat().coerceIn(0f, 1f)
                    val y = topPadding + chartHeight * (1f - ratio)
                    Offset(x, y)
                }

                // Fill gradient under sustained wind curve
                val windPath = buildSmoothPath(windPts)
                val fillPath = Path().apply {
                    addPath(windPath)
                    lineTo(windPts.last().x, size.height)
                    lineTo(windPts.first().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            windColor.copy(alpha = 0.34f),
                            windColor.copy(alpha = 0.02f),
                        ),
                    ),
                )

                // Gust dashed curve
                val gustPath = buildSmoothPath(gustPts)
                drawPath(
                    path = gustPath,
                    color = gustColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    ),
                )

                // Sustained wind curve
                drawPath(
                    path = windPath,
                    color = windColor,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                )

                // Selected hour marker line & dots
                val selWind = windPts[safeIndex]
                val selGust = gustPts[safeIndex]
                drawLine(
                    color = onSurface.copy(alpha = 0.3f),
                    start = Offset(selWind.x, 0f),
                    end = Offset(selWind.x, size.height),
                    strokeWidth = 1.5.dp.toPx(),
                )
                drawCircle(
                    color = gustColor,
                    radius = 4.5.dp.toPx(),
                    center = selGust,
                )
                drawCircle(
                    color = windColor,
                    radius = 5.5.dp.toPx(),
                    center = selWind,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hourly cards strip
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp),
            ) {
                itemsIndexed(hourlyPoints) { index, point ->
                    val isSelected = index == safeIndex
                    val cardBg = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                    }
                    val borderCol = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        Color.Transparent
                    }

                    Column(
                        modifier = Modifier
                            .width(68.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(cardBg)
                            .border(1.dp, borderCol, MaterialTheme.shapes.small)
                            .clickable { onSelectHour(index) }
                            .padding(vertical = 10.dp, horizontal = 6.dp)
                            .testTag("hourly_item_$index"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = point.hourLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Icon(
                            imageVector = WindUtils.wmoIcon(point.weatherCode),
                            contentDescription = WindUtils.wmoDescription(point.weatherCode),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = WindUtils.formatTemp(point.temperatureC, tempUnit),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = "Direction ${WindUtils.cardinalCode(point.windDirectionDeg)}",
                            tint = WindUtils.windColor(point.windSpeedKmh),
                            modifier = Modifier
                                .size(16.dp)
                                .rotate((point.windDirectionDeg + 180).toFloat()),
                        )
                        Text(
                            text = WindUtils.formatWindValue(point.windSpeedKmh, windUnit),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = WindUtils.windColor(point.windSpeedKmh),
                        )
                        if (point.precipProbPercent > 0) {
                            Text(
                                text = "${point.precipProbPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun buildSmoothPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
    }
    return path
}
