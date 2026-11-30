package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.WindUnit
import com.example.domain.WindUtils
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class WindParticle(val laneOffset: Float, val phase: Float, val lengthFactor: Float)

@Composable
fun WindCompassRose(
    windSpeedKmh: Double,
    windGustsKmh: Double,
    windDirectionDeg: Int,
    windUnit: WindUnit,
    modifier: Modifier = Modifier,
) {
    val beaufort = WindUtils.beaufort(windSpeedKmh)
    val accentColor = beaufort.color
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val ringColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val gustColor = MaterialTheme.colorScheme.tertiary

    val animatedAngle by animateFloatAsState(
        targetValue = windDirectionDeg.toFloat(),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "wind_compass_angle",
    )

    val streamSpeedMs = (3600 - (windSpeedKmh * 32).toInt()).coerceIn(900, 3200)
    val infiniteTransition = rememberInfiniteTransition(label = "wind_particles")
    val particleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = streamSpeedMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "particle_flow",
    )

    val particles = remember {
        listOf(
            WindParticle(-0.46f, 0.05f, 0.22f),
            WindParticle(-0.22f, 0.42f, 0.28f),
            WindParticle(0.0f, 0.72f, 0.24f),
            WindParticle(0.24f, 0.20f, 0.26f),
            WindParticle(0.48f, 0.58f, 0.20f),
        )
    }

    val cardinal = WindUtils.cardinalCode(windDirectionDeg)
    val compassDescription =
        "Boussole du vent : ${WindUtils.formatWind(windSpeedKmh, windUnit)}, direction $cardinal ($windDirectionDeg degrés), rafales ${WindUtils.formatWind(windGustsKmh, windUnit)}"

    Column(
        modifier = modifier.semantics { contentDescription = compassDescription },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension * 0.45f

                // Subtle radial backdrop
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.16f),
                            surfaceColor.copy(alpha = 0.55f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius * 1.08f,
                    ),
                    radius = radius * 1.05f,
                    center = center,
                )

                // Outer & inner compass rings
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.25f),
                    radius = radius * 0.74f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // 36 degree ticks around circumference
                for (deg in 0 until 360 step 10) {
                    val rad = (deg - 90) * PI / 180.0
                    val isCardinal = deg % 90 == 0
                    val isIntercardinal = deg % 45 == 0
                    val innerR = when {
                        isCardinal -> radius * 0.84f
                        isIntercardinal -> radius * 0.89f
                        else -> radius * 0.93f
                    }
                    val start = Offset(
                        center.x + (innerR * cos(rad)).toFloat(),
                        center.y + (innerR * sin(rad)).toFloat(),
                    )
                    val end = Offset(
                        center.x + (radius * cos(rad)).toFloat(),
                        center.y + (radius * sin(rad)).toFloat(),
                    )
                    drawLine(
                        color = if (isCardinal) primaryColor else ringColor,
                        start = start,
                        end = end,
                        strokeWidth = if (isCardinal) 2.5.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Animated wind streamline particles flowing FROM windDirectionDeg TOWARD opposite
                val flowAngleDeg = animatedAngle + 180f
                rotate(degrees = flowAngleDeg, pivot = center) {
                    particles.forEach { p ->
                        val t = (particleProgress + p.phase) % 1f
                        val x = center.x + p.laneOffset * radius * 1.3f
                        val travelSpan = radius * 1.6f
                        val headY = (center.y - travelSpan * 0.5f) + t * travelSpan
                        val tailY = headY - (radius * p.lengthFactor)
                        val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f) * 0.42f
                        drawLine(
                            color = accentColor.copy(alpha = alpha),
                            start = Offset(x, tailY),
                            end = Offset(x, headY),
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }

                // Wind direction pointer (meteorological convention: arrow indicates direction wind blows FROM on ring, pointing inward)
                rotate(degrees = animatedAngle, pivot = center) {
                    val tipY = center.y - radius * 0.96f
                    val baseY = center.y - radius * 0.66f
                    val pointerPath = Path().apply {
                        moveTo(center.x, baseY)
                        lineTo(center.x - 10.dp.toPx(), tipY)
                        lineTo(center.x, tipY + 5.dp.toPx())
                        lineTo(center.x + 10.dp.toPx(), tipY)
                        close()
                    }
                    drawPath(path = pointerPath, color = accentColor)

                    // Opposite tail indicator
                    val tailY = center.y + radius * 0.88f
                    drawCircle(
                        color = accentColor.copy(alpha = 0.7f),
                        radius = 4.dp.toPx(),
                        center = Offset(center.x, tailY),
                    )
                }
            }

            // Cardinal letters positioned cleanly
            Text(
                text = "N",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp),
            )
            Text(
                text = "S",
                style = MaterialTheme.typography.labelMedium,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
            )
            Text(
                text = "O",
                style = MaterialTheme.typography.labelMedium,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 2.dp),
            )
            Text(
                text = "E",
                style = MaterialTheme.typography.labelMedium,
                color = labelColor,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 2.dp),
            )

            // Center readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = WindUtils.formatWindValue(windSpeedKmh, windUnit),
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 38.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = windUnit.shortUnit,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$cardinal · ${windDirectionDeg}°",
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = gustColor.copy(alpha = 0.16f),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = "Rafales ${WindUtils.formatWind(windGustsKmh, windUnit)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = gustColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            Surface(
                color = accentColor.copy(alpha = 0.16f),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = "Force ${beaufort.force} · ${beaufort.title}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}
