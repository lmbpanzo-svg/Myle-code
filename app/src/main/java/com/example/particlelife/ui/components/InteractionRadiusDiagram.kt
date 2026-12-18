package com.example.particlelife.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LabCoral
import com.example.ui.theme.LabCyan
import com.example.ui.theme.LabTextPrimary
import com.example.ui.theme.LabTextSecondary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import kotlin.math.roundToInt

private val InteractionRingBlue = Color(0xFF2B8CFF)

@Composable
fun InteractionRadiusDiagram(
    rMin: Float,
    rMax: Float,
    modifier: Modifier = Modifier,
    maxRange: Float = 220f,
    centerColor: Color = LabCoral,
    bandColor: Color = InteractionRingBlue,
    showLegend: Boolean = true,
) {
    val safeMax = rMax.coerceAtLeast(30f)
    val safeMin = rMin.coerceIn(4f, safeMax * 0.90f)
    val scaleMax = maxRange.coerceAtLeast(safeMax).coerceAtLeast(45f)

    if (showLegend) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianVoid)
                .border(1.dp, ObsidianOutline.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics {
                    contentDescription =
                        "Interaction radius diagram: core repulsion below ${safeMin.roundToInt()} units, active interaction zone from ${safeMin.roundToInt()} to ${safeMax.roundToInt()} units."
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RadiusRingCanvas(
                safeMin = safeMin,
                safeMax = safeMax,
                scaleMax = scaleMax,
                centerColor = centerColor,
                bandColor = bandColor,
                modifier = Modifier.size(110.dp),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Interaction Radius Zone",
                    style = MaterialTheme.typography.labelLarge,
                    color = LabTextPrimary,
                )
                LegendItem(
                    swatch = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(centerColor),
                        )
                    },
                    text = "Particle Center (0 u)",
                )
                LegendItem(
                    swatch = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(ObsidianVoid)
                                .border(1.5.dp, bandColor, CircleShape),
                        )
                    },
                    text = "Core Repel (< ${safeMin.roundToInt()} u)",
                )
                LegendItem(
                    swatch = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(bandColor.copy(alpha = 0.42f))
                                .border(1.5.dp, bandColor, CircleShape),
                        )
                    },
                    text = "Interact Zone (${safeMin.roundToInt()}–${safeMax.roundToInt()} u)",
                )
                Text(
                    text = "Blue ring = active force band; inner gap pushes particles apart.",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 13.sp),
                    color = LabTextSecondary,
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianVoid)
                .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                .padding(6.dp)
                .semantics {
                    contentDescription =
                        "Interaction rings: inner core ${safeMin.roundToInt()} units, outer radius ${safeMax.roundToInt()} units."
                },
            contentAlignment = Alignment.Center,
        ) {
            RadiusRingCanvas(
                safeMin = safeMin,
                safeMax = safeMax,
                scaleMax = scaleMax,
                centerColor = centerColor,
                bandColor = bandColor,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun RadiusRingCanvas(
    safeMin: Float,
    safeMax: Float,
    scaleMax: Float,
    centerColor: Color,
    bandColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val center = Offset(cx, cy)
        val maxAvail = (size.minDimension * 0.46f).coerceAtLeast(16f)

        val outerR = ((safeMax / scaleMax) * maxAvail).coerceIn(14f, maxAvail)
        val rawInnerR = (safeMin / safeMax) * outerR
        val dotR = (size.minDimension * 0.085f).coerceIn(3.5f, 9f)
        val innerR = rawInnerR.coerceIn((dotR + 3.5f).coerceAtMost(outerR - 3f), outerR - 2.5f)
        val effectiveDotR = dotR.coerceAtMost((innerR - 2.5f).coerceAtLeast(2.5f))

        // Subtle outer reference ring showing slider ceiling
        drawCircle(
            color = ObsidianOutline.copy(alpha = 0.55f),
            radius = maxAvail,
            center = center,
            style = Stroke(
                width = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
            ),
        )

        // Concentric blue shaded interaction annulus (r_min -> r_max)
        drawCircle(
            color = bandColor.copy(alpha = 0.36f),
            radius = outerR,
            center = center,
        )
        drawCircle(
            color = ObsidianVoid,
            radius = innerR,
            center = center,
        )

        // Crisp outer (r_max) & inner (r_min) boundary circles
        drawCircle(
            color = bandColor,
            radius = outerR,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = bandColor.copy(alpha = 0.92f),
            radius = innerR,
            center = center,
            style = Stroke(width = 1.75.dp.toPx()),
        )

        // Subtle horizontal radius guide ticks from center to r_min and r_max
        drawLine(
            color = LabCyan.copy(alpha = 0.45f),
            start = center,
            end = Offset(cx + outerR, cy),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f)),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = 1.8.dp.toPx(),
            center = Offset(cx + innerR, cy),
        )
        drawCircle(
            color = LabCyan,
            radius = 2.dp.toPx(),
            center = Offset(cx + outerR, cy),
        )

        // Center particle glow + core dot
        drawCircle(
            color = centerColor.copy(alpha = 0.25f),
            radius = effectiveDotR * 1.45f,
            center = center,
        )
        drawCircle(
            color = centerColor,
            radius = effectiveDotR,
            center = center,
        )
    }
}

@Composable
private fun LegendItem(
    swatch: @Composable () -> Unit,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        swatch()
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
            color = LabTextPrimary,
        )
    }
}
