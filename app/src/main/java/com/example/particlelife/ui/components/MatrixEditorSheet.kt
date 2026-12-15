package com.example.particlelife.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.particlelife.engine.ParticleEngine
import com.example.ui.theme.LabCoral
import com.example.ui.theme.LabCyan
import com.example.ui.theme.LabEmerald
import com.example.ui.theme.LabTextPrimary
import com.example.ui.theme.LabTextSecondary
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpeciesNames
import com.example.ui.theme.SpeciesPalette
import java.util.Locale
import kotlin.math.abs

@Composable
fun MatrixEditorSheet(
    speciesCount: Int,
    speciesColors: List<Color>,
    beta: Float,
    symmetricMatrix: Boolean,
    matrix: List<Float>,
    selectedRow: Int,
    selectedCol: Int,
    onSelectCell: (Int, Int) -> Unit,
    onUpdateCell: (Int, Int, Float) -> Unit,
    onToggleSymmetry: (Boolean) -> Unit,
    onRandomize: () -> Unit,
    onApplySnake: () -> Unit,
    onApplyCluster: () -> Unit,
    onZeroAll: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeRow = selectedRow.coerceIn(0, speciesCount - 1)
    val safeCol = selectedCol.coerceIn(0, speciesCount - 1)
    val selectedValue = matrix.getOrElse(safeRow * speciesCount + safeCol) { 0f }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.panel_matrix_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = LabTextPrimary,
                )
                Text(
                    text = "Row species force toward column species",
                    style = MaterialTheme.typography.bodySmall,
                    color = LabTextSecondary,
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_matrix_sheet"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    tint = LabTextSecondary,
                )
            }
        }

        // Quick Matrix Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = false,
                onClick = onRandomize,
                label = { Text("Randomize") },
                leadingIcon = {
                    Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = chipColors(),
                modifier = Modifier.testTag("matrix_randomize_chip"),
            )
            FilterChip(
                selected = false,
                onClick = onApplySnake,
                label = { Text("Snakes") },
                leadingIcon = {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = chipColors(),
                modifier = Modifier.testTag("matrix_snake_chip"),
            )
            FilterChip(
                selected = false,
                onClick = onApplyCluster,
                label = { Text("Clusters") },
                leadingIcon = {
                    Icon(Icons.Rounded.Hub, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = chipColors(),
                modifier = Modifier.testTag("matrix_cluster_chip"),
            )
            FilterChip(
                selected = false,
                onClick = onZeroAll,
                label = { Text("Zero") },
                leadingIcon = {
                    Icon(Icons.Rounded.LayersClear, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = chipColors(),
                modifier = Modifier.testTag("matrix_zero_chip"),
            )
        }

        // Symmetry toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianElevated)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Symmetric Matrix (Aᵢⱼ = Aⱼᵢ)",
                    style = MaterialTheme.typography.titleSmall,
                    color = LabTextPrimary,
                )
                Text(
                    text = if (symmetricMatrix) "Mutual forces (stable clusters)" else "Asymmetric forces enable chasing & self-propulsion",
                    style = MaterialTheme.typography.bodySmall,
                    color = LabTextSecondary,
                )
            }
            Switch(
                checked = symmetricMatrix,
                onCheckedChange = onToggleSymmetry,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianVoid,
                    checkedTrackColor = LabCyan,
                ),
                modifier = Modifier.testTag("matrix_symmetry_switch"),
            )
        }

        // Interactive N x N Matrix Grid
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianVoid)
                .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp))
                .padding(10.dp),
        ) {
            val cellSize = ((maxWidth - 28.dp) / (speciesCount + 1)).coerceIn(28.dp, 48.dp)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Column Headers
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(cellSize))
                    for (col in 0 until speciesCount) {
                        Box(
                            modifier = Modifier.size(cellSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(speciesColors.getOrElse(col) { SpeciesPalette[col] }),
                            )
                        }
                    }
                }

                // Rows
                for (row in 0 until speciesCount) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Row species indicator
                        Box(
                            modifier = Modifier.size(cellSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(speciesColors.getOrElse(row) { SpeciesPalette[row] }),
                            )
                        }

                        for (col in 0 until speciesCount) {
                            val value = matrix.getOrElse(row * speciesCount + col) { 0f }
                            val isSelected = row == safeRow && col == safeCol
                            val cellColor = matrixCellBackground(value)

                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellColor)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) LabCyan else ObsidianOutline.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable { onSelectCell(row, col) }
                                    .testTag("matrix_cell_${row}_${col}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = formatShortMatrixValue(value),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (speciesCount >= 7) 9.sp else 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (abs(value) > 0.45f) Color.White else LabTextPrimary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected Pair Precision Editor + Live Force Curve
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianElevated)
                .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val rowColor = speciesColors.getOrElse(safeRow) { SpeciesPalette[safeRow] }
                    val colColor = speciesColors.getOrElse(safeCol) { SpeciesPalette[safeCol] }
                    val rowLabel = if (rowColor == SpeciesPalette[safeRow]) SpeciesNames[safeRow] else "Species ${safeRow + 1}"
                    val colLabel = if (colColor == SpeciesPalette[safeCol]) SpeciesNames[safeCol] else "Species ${safeCol + 1}"
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(rowColor),
                    )
                    Text(
                        text = "$rowLabel → $colLabel",
                        style = MaterialTheme.typography.titleSmall,
                        color = LabTextPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(colColor),
                    )
                }

                val valueColor = when {
                    selectedValue > 0.05f -> LabEmerald
                    selectedValue < -0.05f -> LabCoral
                    else -> LabTextSecondary
                }
                Text(
                    text = String.format(Locale.US, "%+.2f", selectedValue),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = valueColor,
                )
            }

            // Live Piecewise Force Curve Plot f(r)
            ForceCurvePlot(
                attraction = selectedValue,
                beta = beta,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
            )

            Slider(
                value = selectedValue,
                onValueChange = { onUpdateCell(safeRow, safeCol, it) },
                valueRange = -1f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = LabCyan,
                    activeTrackColor = if (selectedValue >= 0f) LabEmerald else LabCoral,
                    inactiveTrackColor = ObsidianOutline,
                ),
                modifier = Modifier.testTag("matrix_value_slider"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(-1.0f, -0.5f, 0.0f, 0.5f, 1.0f).forEach { quickVal ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (abs(selectedValue - quickVal) < 0.03f) {
                                    LabCyan.copy(alpha = 0.22f)
                                } else {
                                    ObsidianSurface
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (abs(selectedValue - quickVal) < 0.03f) LabCyan else ObsidianOutline,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onUpdateCell(safeRow, safeCol, quickVal) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (quickVal > 0) "+$quickVal" else "$quickVal",
                            style = MaterialTheme.typography.labelSmall,
                            color = LabTextPrimary,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun ForceCurvePlot(
    attraction: Float,
    beta: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianVoid)
            .border(1.dp, ObsidianOutline.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val midY = h * 0.5f
            val amp = h * 0.42f

            // Zero force horizontal axis
            drawLine(
                color = ObsidianOutline,
                start = Offset(0f, midY),
                end = Offset(w, midY),
                strokeWidth = 1.dp.toPx(),
            )

            // Beta core repulsion threshold vertical dashed line
            val betaX = beta.coerceIn(0.05f, 0.9f) * w
            drawLine(
                color = LabCoral.copy(alpha = 0.55f),
                start = Offset(betaX, 0f),
                end = Offset(betaX, h),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )

            // Core repulsion path (0 -> beta)
            val corePath = Path().apply {
                moveTo(0f, midY + amp) // f(0) = -1 -> bottom (+amp in y-down)
                lineTo(betaX, midY)    // f(beta) = 0
            }
            drawPath(
                path = corePath,
                color = LabCoral,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )

            // Matrix attraction/repulsion zone (beta -> 1)
            val peakX = ((1f + beta) * 0.5f) * w
            val peakY = midY - ParticleEngine.computeNormalizedForce((1f + beta) * 0.5f, attraction, beta) * amp
            val outerPath = Path().apply {
                moveTo(betaX, midY)
                lineTo(peakX, peakY)
                lineTo(w, midY)
            }
            val zoneColor = when {
                attraction > 0.05f -> LabEmerald
                attraction < -0.05f -> LabCoral
                else -> LabTextSecondary
            }
            drawPath(
                path = outerPath,
                color = zoneColor,
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            // Peak dot
            drawCircle(
                color = zoneColor,
                radius = 3.5.dp.toPx(),
                center = Offset(peakX, peakY),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("0 (Core Repel)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = LabCoral)
            Text("β=${String.format(Locale.US, "%.2f", beta)}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = LabTextSecondary)
            Text("r_max", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = LabTextSecondary)
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = ObsidianElevated,
    labelColor = LabTextPrimary,
    iconColor = LabCyan,
)

private fun matrixCellBackground(value: Float): Color {
    val mag = abs(value).coerceIn(0f, 1f)
    return when {
        value > 0.03f -> LabEmerald.copy(alpha = 0.14f + mag * 0.52f)
        value < -0.03f -> LabCoral.copy(alpha = 0.14f + mag * 0.52f)
        else -> ObsidianSurface
    }
}

private fun formatShortMatrixValue(value: Float): String {
    if (abs(value) < 0.025f) return "0"
    val tenths = String.format(Locale.US, "%.1f", value)
    return if (value > 0) "+$tenths" else tenths
}
