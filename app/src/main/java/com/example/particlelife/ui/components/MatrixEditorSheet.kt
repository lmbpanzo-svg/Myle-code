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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LayersClear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.particlelife.model.MatrixEditMode
import com.example.particlelife.model.MatrixPreset
import com.example.ui.theme.LabAmber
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
import kotlin.math.roundToInt

@Composable
fun MatrixEditorSheet(
    speciesCount: Int,
    speciesColors: List<Color>,
    matrixEditMode: MatrixEditMode,
    symmetricMatrix: Boolean,
    matrix: List<Float>,
    maxRadiusMatrix: List<Float>,
    minRadiusMatrix: List<Float>,
    globalRMax: Float,
    globalRMin: Float,
    particleRadius: Float,
    worldScale: Float,
    customPresets: List<MatrixPreset>,
    selectedRow: Int,
    selectedCol: Int,
    onMatrixEditModeChange: (MatrixEditMode) -> Unit,
    onSelectCell: (Int, Int) -> Unit,
    onUpdateCell: (Int, Int, Float) -> Unit,
    onToggleSymmetry: (Boolean) -> Unit,
    onRandomizeActive: () -> Unit,
    onApplySnake: () -> Unit,
    onApplyCluster: () -> Unit,
    onZeroAll: () -> Unit,
    onResetRadiusToGlobal: () -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onSelectCustomPreset: (MatrixPreset) -> Unit,
    onRemoveCustomPreset: (String) -> Unit,
    randomForceMin: Float,
    randomForceMax: Float,
    randomRMaxMin: Float,
    randomRMaxMax: Float,
    randomRMinMin: Float,
    randomRMinMax: Float,
    randomizeRadiiWithRules: Boolean,
    onRandomForceRangeChange: (Float, Float) -> Unit,
    onRandomRMaxRangeChange: (Float, Float) -> Unit,
    onRandomRMinRangeChange: (Float, Float) -> Unit,
    onToggleRandomizeRadiiWithRules: () -> Unit,
    onResetRandomizerLimits: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeRow = selectedRow.coerceIn(0, speciesCount - 1)
    val safeCol = selectedCol.coerceIn(0, speciesCount - 1)
    val pairIdx = safeRow * speciesCount + safeCol

    val pairAttraction = matrix.getOrElse(pairIdx) { 0f }
    val pairRMax = maxRadiusMatrix.getOrElse(pairIdx) { globalRMax }.coerceIn(30f, 240f)
    val pairRMin = minRadiusMatrix.getOrElse(pairIdx) { globalRMin }.coerceIn(5f, (pairRMax * 0.85f).coerceAtLeast(10f))

    var showCustomPresetDialog by remember { mutableStateOf(false) }
    var showRandomizerLimits by remember { mutableStateOf(false) }

    if (showCustomPresetDialog) {
        MatrixCustomPresetDialog(
            customPresets = customPresets,
            onDismiss = { showCustomPresetDialog = false },
            onSave = { name ->
                onSaveCustomPreset(name)
                showCustomPresetDialog = false
            },
            onApply = { preset ->
                onSelectCustomPreset(preset)
                showCustomPresetDialog = false
            },
            onRemove = onRemoveCustomPreset,
        )
    }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.panel_matrix_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = LabTextPrimary,
                )
                Text(
                    text = when (matrixEditMode) {
                        MatrixEditMode.FORCE -> "Row species force toward column species"
                        MatrixEditMode.MAX_RADIUS -> "Per-pair maximum interaction radius (u)"
                        MatrixEditMode.MIN_RADIUS -> "Per-pair core repulsion radius (u)"
                    },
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

        // Matrix Mode Selector: Force | Max R | Min R
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MatrixEditMode.entries.forEach { mode ->
                val selected = matrixEditMode == mode
                val accent = when (mode) {
                    MatrixEditMode.FORCE -> LabEmerald
                    MatrixEditMode.MAX_RADIUS -> LabCyan
                    MatrixEditMode.MIN_RADIUS -> LabAmber
                }
                FilterChip(
                    selected = selected,
                    onClick = { onMatrixEditModeChange(mode) },
                    label = {
                        Text(
                            text = when (mode) {
                                MatrixEditMode.FORCE -> "Force"
                                MatrixEditMode.MAX_RADIUS -> "Max Radius"
                                MatrixEditMode.MIN_RADIUS -> "Min Radius"
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.22f),
                        selectedLabelColor = accent,
                        containerColor = ObsidianElevated,
                        labelColor = LabTextSecondary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("matrix_mode_${mode.name.lowercase()}"),
                )
            }
        }

        // Quick Matrix Action Bar (including Custom Preset button)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = false,
                onClick = { showCustomPresetDialog = true },
                label = { Text("Custom Preset") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        tint = LabEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = LabEmerald.copy(alpha = 0.16f),
                    labelColor = LabEmerald,
                ),
                modifier = Modifier.testTag("matrix_custom_preset_chip"),
            )
            FilterChip(
                selected = false,
                onClick = onRandomizeActive,
                label = { Text("Randomize") },
                leadingIcon = {
                    Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                colors = chipColors(),
                modifier = Modifier.testTag("matrix_randomize_chip"),
            )
            FilterChip(
                selected = showRandomizerLimits,
                onClick = { showRandomizerLimits = !showRandomizerLimits },
                label = { Text("Limits") },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = if (showRandomizerLimits) LabAmber else LabTextSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = LabAmber.copy(alpha = 0.22f),
                    selectedLabelColor = LabAmber,
                    containerColor = ObsidianElevated,
                    labelColor = LabTextPrimary,
                ),
                modifier = Modifier.testTag("matrix_randomizer_limits_chip"),
            )
            if (matrixEditMode == MatrixEditMode.FORCE) {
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
            } else {
                FilterChip(
                    selected = false,
                    onClick = onResetRadiusToGlobal,
                    label = {
                        Text(
                            if (matrixEditMode == MatrixEditMode.MAX_RADIUS) {
                                "Match Global (${globalRMax.roundToInt()}u)"
                            } else {
                                "Match Global (${globalRMin.roundToInt()}u)"
                            },
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    colors = chipColors(),
                    modifier = Modifier.testTag("matrix_reset_radius_chip"),
                )
            }
        }

        if (showRandomizerLimits) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, LabAmber.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("randomizer_limits_card"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Randomizer Limits",
                        style = MaterialTheme.typography.titleSmall,
                        color = LabAmber,
                    )
                    TextButton(
                        onClick = onResetRandomizerLimits,
                        modifier = Modifier.testTag("reset_randomizer_limits"),
                    ) {
                        Text("Reset", color = LabCyan, style = MaterialTheme.typography.labelSmall)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Force Range", style = MaterialTheme.typography.bodySmall, color = LabTextSecondary)
                    Text(
                        text = String.format(Locale.US, "%+.2f to %+.2f", randomForceMin, randomForceMax),
                        style = MaterialTheme.typography.labelSmall,
                        color = LabEmerald,
                    )
                }
                RangeSlider(
                    value = randomForceMin.coerceIn(-1f, 1f)..randomForceMax.coerceIn(randomForceMin.coerceIn(-1f, 1f), 1f),
                    onValueChange = { range -> onRandomForceRangeChange(range.start, range.endInclusive) },
                    valueRange = -1f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = LabEmerald,
                        activeTrackColor = LabEmerald,
                        inactiveTrackColor = ObsidianOutline,
                    ),
                    modifier = Modifier.testTag("slider_random_force_range"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Max Radius Range", style = MaterialTheme.typography.bodySmall, color = LabTextSecondary)
                    Text(
                        text = "${randomRMaxMin.roundToInt()}–${randomRMaxMax.roundToInt()} u",
                        style = MaterialTheme.typography.labelSmall,
                        color = LabCyan,
                    )
                }
                RangeSlider(
                    value = randomRMaxMin.coerceIn(30f, 240f)..randomRMaxMax.coerceIn(randomRMaxMin.coerceIn(30f, 240f), 240f),
                    onValueChange = { range -> onRandomRMaxRangeChange(range.start, range.endInclusive) },
                    valueRange = 30f..240f,
                    colors = SliderDefaults.colors(
                        thumbColor = LabCyan,
                        activeTrackColor = LabCyan,
                        inactiveTrackColor = ObsidianOutline,
                    ),
                    modifier = Modifier.testTag("slider_random_rmax_range"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Min Radius Range", style = MaterialTheme.typography.bodySmall, color = LabTextSecondary)
                    Text(
                        text = "${randomRMinMin.roundToInt()}–${randomRMinMax.roundToInt()} u",
                        style = MaterialTheme.typography.labelSmall,
                        color = LabAmber,
                    )
                }
                RangeSlider(
                    value = randomRMinMin.coerceIn(5f, 180f)..randomRMinMax.coerceIn(randomRMinMin.coerceIn(5f, 180f), 180f),
                    onValueChange = { range -> onRandomRMinRangeChange(range.start, range.endInclusive) },
                    valueRange = 5f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = LabAmber,
                        activeTrackColor = LabAmber,
                        inactiveTrackColor = ObsidianOutline,
                    ),
                    modifier = Modifier.testTag("slider_random_rmin_range"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Also randomize radii on Rules tap",
                        style = MaterialTheme.typography.bodySmall,
                        color = LabTextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = randomizeRadiiWithRules,
                        onCheckedChange = { onToggleRandomizeRadiiWithRules() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = LabAmber,
                        ),
                        modifier = Modifier.testTag("switch_randomize_radii_rules"),
                    )
                }
            }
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
                    text = if (symmetricMatrix) "Mutual forces & radii" else "Asymmetric forces & radii per direction",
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
                            val idx = row * speciesCount + col
                            val isSelected = row == safeRow && col == safeCol

                            val cellText: String
                            val cellColor: Color
                            val textColor: Color

                            when (matrixEditMode) {
                                MatrixEditMode.FORCE -> {
                                    val value = matrix.getOrElse(idx) { 0f }
                                    cellColor = matrixCellBackground(value)
                                    cellText = formatShortMatrixValue(value)
                                    textColor = if (abs(value) > 0.45f) Color.White else LabTextPrimary
                                }
                                MatrixEditMode.MAX_RADIUS -> {
                                    val value = maxRadiusMatrix.getOrElse(idx) { globalRMax }
                                    val frac = ((value - 30f) / 210f).coerceIn(0f, 1f)
                                    cellColor = LabCyan.copy(alpha = 0.10f + frac * 0.48f)
                                    cellText = "${value.roundToInt()}"
                                    textColor = if (frac > 0.55f) Color.White else LabTextPrimary
                                }
                                MatrixEditMode.MIN_RADIUS -> {
                                    val value = minRadiusMatrix.getOrElse(idx) { globalRMin }
                                    val frac = ((value - 5f) / 140f).coerceIn(0f, 1f)
                                    cellColor = LabAmber.copy(alpha = 0.10f + frac * 0.48f)
                                    cellText = "${value.roundToInt()}"
                                    textColor = if (frac > 0.55f) Color.White else LabTextPrimary
                                }
                            }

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
                                    text = cellText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = if (speciesCount >= 7) 9.sp else 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = textColor,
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

                when (matrixEditMode) {
                    MatrixEditMode.FORCE -> {
                        val valueColor = when {
                            pairAttraction > 0.05f -> LabEmerald
                            pairAttraction < -0.05f -> LabCoral
                            else -> LabTextSecondary
                        }
                        Text(
                            text = String.format(Locale.US, "%+.2f", pairAttraction),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = valueColor,
                        )
                    }
                    MatrixEditMode.MAX_RADIUS -> {
                        Text(
                            text = "Max ${pairRMax.roundToInt()} u",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = LabCyan,
                        )
                    }
                    MatrixEditMode.MIN_RADIUS -> {
                        Text(
                            text = "Min ${pairRMin.roundToInt()} u",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = LabAmber,
                        )
                    }
                }
            }

            // Live 2D Interaction Rings + Piecewise Force Curve Plot using exact pair attraction, r_min, and r_max
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pairRowColor = speciesColors.getOrElse(safeRow) { SpeciesPalette[safeRow] }
                InteractionRadiusDiagram(
                    rMin = pairRMin,
                    rMax = pairRMax,
                    particleRadiusPx = particleRadius,
                    worldScale = worldScale,
                    maxRange = 240f,
                    centerColor = pairRowColor,
                    showLegend = false,
                    modifier = Modifier
                        .size(92.dp)
                        .testTag("matrix_radius_diagram"),
                )
                ForceCurvePlot(
                    attraction = pairAttraction,
                    rMin = pairRMin,
                    rMax = pairRMax,
                    modifier = Modifier
                        .weight(1f)
                        .height(92.dp),
                )
            }

            when (matrixEditMode) {
                MatrixEditMode.FORCE -> {
                    Slider(
                        value = pairAttraction,
                        onValueChange = { onUpdateCell(safeRow, safeCol, it) },
                        valueRange = -1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = LabCyan,
                            activeTrackColor = if (pairAttraction >= 0f) LabEmerald else LabCoral,
                            inactiveTrackColor = ObsidianOutline,
                        ),
                        modifier = Modifier.testTag("matrix_value_slider"),
                    )
                    QuickValueRow(
                        values = listOf(-1.0f, -0.5f, 0.0f, 0.5f, 1.0f),
                        current = pairAttraction,
                        tolerance = 0.03f,
                        formatLabel = { if (it > 0) "+$it" else "$it" },
                        onSelect = { onUpdateCell(safeRow, safeCol, it) },
                    )
                }
                MatrixEditMode.MAX_RADIUS -> {
                    Slider(
                        value = pairRMax,
                        onValueChange = { onUpdateCell(safeRow, safeCol, it) },
                        valueRange = 30f..240f,
                        colors = SliderDefaults.colors(
                            thumbColor = LabCyan,
                            activeTrackColor = LabCyan,
                            inactiveTrackColor = ObsidianOutline,
                        ),
                        modifier = Modifier.testTag("matrix_value_slider"),
                    )
                    QuickValueRow(
                        values = listOf(60f, 90f, 120f, 160f, 220f),
                        current = pairRMax,
                        tolerance = 2f,
                        formatLabel = { "${it.roundToInt()}u" },
                        onSelect = { onUpdateCell(safeRow, safeCol, it) },
                    )
                }
                MatrixEditMode.MIN_RADIUS -> {
                    val maxAllowed = (pairRMax * 0.85f).coerceAtLeast(10f)
                    Slider(
                        value = pairRMin.coerceIn(5f, maxAllowed),
                        onValueChange = { onUpdateCell(safeRow, safeCol, it) },
                        valueRange = 5f..maxAllowed,
                        colors = SliderDefaults.colors(
                            thumbColor = LabAmber,
                            activeTrackColor = LabAmber,
                            inactiveTrackColor = ObsidianOutline,
                        ),
                        modifier = Modifier.testTag("matrix_value_slider"),
                    )
                    QuickValueRow(
                        values = listOf(10f, 25f, 40f, 65f, 90f).filter { it <= maxAllowed + 0.5f },
                        current = pairRMin,
                        tolerance = 2f,
                        formatLabel = { "${it.roundToInt()}u" },
                        onSelect = { onUpdateCell(safeRow, safeCol, it) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun QuickValueRow(
    values: List<Float>,
    current: Float,
    tolerance: Float,
    formatLabel: (Float) -> String,
    onSelect: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        values.forEach { quickVal ->
            val selected = abs(current - quickVal) < tolerance
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) LabCyan.copy(alpha = 0.22f) else ObsidianSurface)
                    .border(
                        width = 1.dp,
                        color = if (selected) LabCyan else ObsidianOutline,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { onSelect(quickVal) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = formatLabel(quickVal),
                    style = MaterialTheme.typography.labelSmall,
                    color = LabTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun MatrixCustomPresetDialog(
    customPresets: List<MatrixPreset>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onApply: (MatrixPreset) -> Unit,
    onRemove: (String) -> Unit,
) {
    var presetName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = LabTextPrimary,
        textContentColor = LabTextSecondary,
        title = {
            Text(
                text = "Custom Presets",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Save your current Force, Max Radius & Min Radius matrices, colors, and physics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LabTextSecondary,
                )
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    singleLine = true,
                    placeholder = { Text("Preset name (e.g. Solar Rings)") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LabCyan,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedTextColor = LabTextPrimary,
                        unfocusedTextColor = LabTextPrimary,
                        cursorColor = LabCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("matrix_custom_preset_input"),
                )

                if (customPresets.isNotEmpty()) {
                    Text(
                        text = "Saved Custom Presets",
                        style = MaterialTheme.typography.labelMedium,
                        color = LabCyan,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        customPresets.forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianElevated)
                                    .border(1.dp, ObsidianOutline, RoundedCornerShape(10.dp))
                                    .clickable { onApply(preset) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LabTextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onRemove(preset.id) },
                                    modifier = Modifier.testTag("dialog_remove_preset_${preset.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove ${preset.name}",
                                        tint = LabCoral,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(presetName) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LabEmerald,
                    contentColor = ObsidianVoid,
                ),
                modifier = Modifier.testTag("matrix_save_custom_preset_button"),
            ) {
                Text("Add Preset")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LabTextSecondary)
            }
        },
    )
}

@Composable
fun ForceCurvePlot(
    attraction: Float,
    rMin: Float,
    rMax: Float,
    modifier: Modifier = Modifier,
) {
    val safeMax = rMax.coerceAtLeast(30f)
    val safeMin = rMin.coerceIn(4f, safeMax * 0.90f)
    val beta = (safeMin / safeMax).coerceIn(0.05f, 0.90f)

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

            // r_min core repulsion threshold vertical dashed line
            val minX = beta * w
            drawLine(
                color = LabCoral.copy(alpha = 0.55f),
                start = Offset(minX, 0f),
                end = Offset(minX, h),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )

            // Core repulsion path (0 -> r_min)
            val corePath = Path().apply {
                moveTo(0f, midY + amp)
                lineTo(minX, midY)
            }
            drawPath(
                path = corePath,
                color = LabCoral,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
            )

            // Matrix attraction/repulsion zone (r_min -> r_max)
            val peakX = ((1f + beta) * 0.5f) * w
            val peakY = midY - ParticleEngine.computePairForce(
                dist = (safeMin + safeMax) * 0.5f,
                attraction = attraction,
                rMin = safeMin,
                rMax = safeMax,
            ) * amp
            val outerPath = Path().apply {
                moveTo(minX, midY)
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
            Text("0 (Repel)", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = LabCoral)
            Text("r_min=${safeMin.roundToInt()}u", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = LabAmber)
            Text("r_max=${safeMax.roundToInt()}u", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = LabCyan)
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
