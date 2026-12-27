package com.example.particlelife.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.SimulationConfig
import com.example.particlelife.model.SpawnPattern
import com.example.ui.theme.LabAmber
import com.example.ui.theme.LabCyan
import com.example.ui.theme.LabEmerald
import com.example.ui.theme.LabTextPrimary
import com.example.ui.theme.LabTextSecondary
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpeciesNames
import com.example.ui.theme.SpeciesPalette
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PhysicsControlSheet(
    config: SimulationConfig,
    speciesColors: List<Color>,
    onParticleCountChange: (Int) -> Unit,
    onSpeciesCountChange: (Int) -> Unit,
    onSpeciesColorChange: (Int, Color) -> Unit,
    onResetSpeciesColors: () -> Unit,
    onRMaxChange: (Float) -> Unit,
    onRMinChange: (Float) -> Unit,
    onBetaChange: (Float) -> Unit,
    onForceFactorChange: (Float) -> Unit,
    onFrictionHalfLifeChange: (Float) -> Unit,
    onTimeScaleChange: (Float) -> Unit,
    onBoundaryModeChange: (BoundaryMode) -> Unit,
    onToggleWrapGhosts: () -> Unit = {},
    onWrapGhostSaturationChange: (Float) -> Unit = {},
    onWrapGhostBrightnessChange: (Float) -> Unit = {},
    onWrapGhostFadeFractionChange: (Float) -> Unit = {},
    onRespawnWithPattern: (SpawnPattern) -> Unit,
    onParticleRadiusChange: (Float) -> Unit,
    onToggleGlow: () -> Unit,
    onToggleTrails: () -> Unit,
    onTrailPersistenceChange: (Float) -> Unit,
    onToggleCrowdRepulsion: () -> Unit,
    onCrowdThresholdChange: (Int) -> Unit,
    onCrowdStrengthChange: (Float) -> Unit,
    onCrowdRadiusFactorChange: (Float) -> Unit,
    onWorldScaleChange: (Float) -> Unit,
    onPcModeChange: (Boolean) -> Unit,
    gpuModeEnabled: Boolean = false,
    onGpuModeChange: (Boolean) -> Unit = {},
    gpuStatusNote: String = "",
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPcWarning by remember { mutableStateOf(false) }

    if (showPcWarning) {
        AlertDialog(
            onDismissRequest = { showPcWarning = false },
            containerColor = ObsidianElevated,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = LabAmber,
                )
            },
            title = {
                Text("Enable PC Mode?", color = LabTextPrimary)
            },
            text = {
                Text(
                    text = "PC Mode unlocks up to 250,000 particles and a 10× larger simulation area. " +
                        "On mobile phones and tablets, high particle counts can cause heavy lag, " +
                        "overheating, battery drain, or out-of-memory crashes. Continue?",
                    color = LabTextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPcWarning = false
                        onPcModeChange(true)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LabAmber,
                        contentColor = ObsidianVoid,
                    ),
                    modifier = Modifier.testTag("confirm_pc_mode_button"),
                ) {
                    Text("Enable PC Mode")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPcWarning = false },
                    modifier = Modifier.testTag("cancel_pc_mode_button"),
                ) {
                    Text("Cancel", color = LabTextSecondary)
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.panel_physics_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = LabTextPrimary,
                )
                Text(
                    text = "Tune particle population, force law, medium drag & rendering",
                    style = MaterialTheme.typography.bodySmall,
                    color = LabTextSecondary,
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_physics_sheet"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    tint = LabTextSecondary,
                )
            }
        }

        // Population Section
        SectionCard(title = "Population") {
            val maxParticles = if (config.pcModeEnabled) 250_000f else 4_000f
            LabeledSlider(
                label = "Particles",
                valueText = String.format(Locale.US, "%,d", config.particleCount),
                value = config.particleCount.toFloat().coerceIn(100f, maxParticles),
                range = 100f..maxParticles,
                onValueChange = { onParticleCountChange(it.roundToInt()) },
                testTag = "slider_particle_count",
            )
            if (config.pcModeEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(20_000 to "20k", 50_000 to "50k", 100_000 to "100k", 200_000 to "200k", 250_000 to "250k").forEach { (presetCount, lbl) ->
                        FilterChip(
                            selected = config.particleCount == presetCount,
                            onClick = { onParticleCountChange(presetCount) },
                            label = { Text(lbl) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LabAmber.copy(alpha = 0.24f),
                                selectedLabelColor = LabAmber,
                                containerColor = ObsidianVoid,
                                labelColor = LabTextSecondary,
                            ),
                            modifier = Modifier.testTag("pc_count_$lbl"),
                        )
                    }
                }
            }
            LabeledSlider(
                label = "Species (Colors)",
                valueText = "${config.speciesCount}",
                value = config.speciesCount.toFloat(),
                range = 1f..8f,
                steps = 6,
                onValueChange = { onSpeciesCountChange(it.roundToInt()) },
                testTag = "slider_species_count",
            )

            // Standalone GPU Acceleration Switch (works with or without PC Mode)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (gpuModeEnabled) LabEmerald.copy(alpha = 0.14f) else ObsidianVoid)
                    .border(
                        width = 1.dp,
                        color = if (gpuModeEnabled) LabEmerald.copy(alpha = 0.6f) else ObsidianOutline,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "GPU Acceleration (GLES 3.1)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (gpuModeEnabled) LabEmerald else LabTextPrimary,
                    )
                    Text(
                        text = if (gpuStatusNote.isNotEmpty()) {
                            gpuStatusNote
                        } else if (gpuModeEnabled) {
                            "Compute shader physics & rendering active"
                        } else {
                            "Run physics on GPU anytime (no PC Mode required)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = when {
                            gpuStatusNote.contains("fail", ignoreCase = true) ||
                                gpuStatusNote.contains("error", ignoreCase = true) ||
                                gpuStatusNote.contains("not supported", ignoreCase = true) -> LabAmber
                            gpuModeEnabled -> LabEmerald.copy(alpha = 0.85f)
                            else -> LabTextSecondary
                        },
                    )
                }
                Switch(
                    checked = gpuModeEnabled,
                    onCheckedChange = onGpuModeChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = LabEmerald,
                    ),
                    modifier = Modifier.testTag("switch_gpu_mode"),
                )
            }

            // PC Mode Switch with Mobile Warning
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (config.pcModeEnabled) LabAmber.copy(alpha = 0.14f) else ObsidianVoid)
                    .border(
                        width = 1.dp,
                        color = if (config.pcModeEnabled) LabAmber.copy(alpha = 0.6f) else ObsidianOutline,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "PC Mode (200k+ & Big Area)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (config.pcModeEnabled) LabAmber else LabTextPrimary,
                    )
                    Text(
                        text = if (config.pcModeEnabled) {
                            "Active: up to 250,000 particles & 10× area. May lag on mobile."
                        } else {
                            "Warning: built for desktop/PC hardware"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (config.pcModeEnabled) LabAmber.copy(alpha = 0.85f) else LabTextSecondary,
                    )
                }
                Switch(
                    checked = config.pcModeEnabled,
                    onCheckedChange = { wantOn ->
                        if (wantOn) showPcWarning = true else onPcModeChange(false)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = LabAmber,
                    ),
                    modifier = Modifier.testTag("switch_pc_mode"),
                )
            }
        }

        // Force Law Section
        SectionCard(title = "Force Law & Medium") {
            InteractionRadiusDiagram(
                rMin = config.rMin,
                rMax = config.rMax,
                particleRadiusPx = config.particleRadius,
                worldScale = config.worldScale,
                maxRange = 220f,
                modifier = Modifier.testTag("physics_radius_diagram"),
            )
            LabeledSlider(
                label = "Max Radius (r_max)",
                valueText = "${config.rMax.roundToInt()} u",
                value = config.rMax,
                range = 45f..220f,
                onValueChange = onRMaxChange,
                testTag = "slider_rmax",
            )
            LabeledSlider(
                label = "Min Radius (r_min)",
                valueText = "${config.rMin.roundToInt()} u",
                value = config.rMin.coerceIn(5f, (config.rMax * 0.85f).coerceAtLeast(10f)),
                range = 5f..(config.rMax * 0.85f).coerceAtLeast(10f),
                onValueChange = onRMinChange,
                testTag = "slider_rmin",
            )
            LabeledSlider(
                label = "Core Repulsion (β)",
                valueText = String.format(Locale.US, "%.2f", config.beta),
                value = config.beta,
                range = 0.05f..0.75f,
                onValueChange = onBetaChange,
                testTag = "slider_beta",
            )
            LabeledSlider(
                label = "Force Factor",
                valueText = String.format(Locale.US, "%.1f", config.forceFactor),
                value = config.forceFactor,
                range = 1f..35f,
                onValueChange = onForceFactorChange,
                testTag = "slider_force_factor",
            )
            LabeledSlider(
                label = "Friction Half-Life (τ½)",
                valueText = "${(config.frictionHalfLife * 1000f).roundToInt()} ms",
                value = config.frictionHalfLife,
                range = 0.005f..0.20f,
                onValueChange = onFrictionHalfLifeChange,
                testTag = "slider_friction",
            )
            LabeledSlider(
                label = "Simulation Speed",
                valueText = String.format(Locale.US, "%.2fx", config.timeScale),
                value = config.timeScale,
                range = 0.1f..2.5f,
                onValueChange = onTimeScaleChange,
                testTag = "slider_time_scale",
            )
        }

        // Overcrowding Repulsion Section
        SectionCard(title = "Overcrowding Repulsion") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Anti-Clumping Pressure",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LabTextPrimary,
                    )
                    Text(
                        text = "Repel particles when too many gather in one place",
                        style = MaterialTheme.typography.bodySmall,
                        color = LabTextSecondary,
                    )
                }
                Switch(
                    checked = config.crowdRepulsionEnabled,
                    onCheckedChange = { onToggleCrowdRepulsion() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = LabCyan,
                    ),
                    modifier = Modifier.testTag("switch_crowd_repulsion"),
                )
            }
            if (config.crowdRepulsionEnabled) {
                LabeledSlider(
                    label = "Max Crowd Density",
                    valueText = "${config.crowdThreshold} neighbors",
                    value = config.crowdThreshold.toFloat(),
                    range = 4f..60f,
                    onValueChange = { onCrowdThresholdChange(it.roundToInt()) },
                    testTag = "slider_crowd_threshold",
                )
                LabeledSlider(
                    label = "Repulsion Strength",
                    valueText = String.format(Locale.US, "%.1fx", config.crowdStrength),
                    value = config.crowdStrength,
                    range = 0.2f..5.0f,
                    onValueChange = onCrowdStrengthChange,
                    testTag = "slider_crowd_strength",
                )
                LabeledSlider(
                    label = "Crowd Check Radius",
                    valueText = "${(config.crowdRadiusFactor * 100f).roundToInt()}% r_max",
                    value = config.crowdRadiusFactor,
                    range = 0.25f..1.0f,
                    onValueChange = onCrowdRadiusFactorChange,
                    testTag = "slider_crowd_radius",
                )
            }
        }

        // Boundary & Spawn Section
        SectionCard(title = "Space & Spawn") {
            val maxAreaScale = if (config.pcModeEnabled) 10.0f else 3.0f
            LabeledSlider(
                label = "Area Size",
                valueText = String.format(Locale.US, "%.1fx", config.worldScale),
                value = config.worldScale.coerceIn(0.5f, maxAreaScale),
                range = 0.5f..maxAreaScale,
                onValueChange = onWorldScaleChange,
                testTag = "slider_world_scale",
            )
            val estArea = (1000f * config.worldScale) * (1600f * config.worldScale)
            val estNeighbors = config.particleCount * (kotlin.math.PI.toFloat() * config.rMax * config.rMax / estArea.coerceAtLeast(1f))
            if (estNeighbors < 4.0f) {
                Text(
                    text = String.format(
                        Locale.US,
                        "Sparse area (~%.1f neighbors/particle if spread out). Existing clusters stay intact when resizing — raise Particles or Max Radius to fill the space.",
                        estNeighbors,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = LabAmber,
                )
            }
            Text(
                text = "Boundary Condition",
                style = MaterialTheme.typography.bodySmall,
                color = LabTextSecondary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BoundaryMode.entries.forEach { mode ->
                    val selected = config.boundaryMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onBoundaryModeChange(mode) },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LabCyan.copy(alpha = 0.22f),
                            selectedLabelColor = LabCyan,
                            containerColor = ObsidianVoid,
                            labelColor = LabTextSecondary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("boundary_${mode.name.lowercase()}"),
                    )
                }
            }
            if (config.boundaryMode == BoundaryMode.WRAP) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wrap Edge Ghosts",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LabTextPrimary,
                        )
                        Text(
                            text = "Faded low-saturation preview past the border",
                            style = MaterialTheme.typography.bodySmall,
                            color = LabTextSecondary,
                        )
                    }
                    Switch(
                        checked = config.wrapGhostsEnabled,
                        onCheckedChange = { onToggleWrapGhosts() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianVoid,
                            checkedTrackColor = LabCyan,
                        ),
                        modifier = Modifier.testTag("switch_wrap_ghosts"),
                    )
                }
                if (config.wrapGhostsEnabled) {
                    LabeledSlider(
                        label = "Ghost Saturation",
                        valueText = "${(config.wrapGhostSaturation * 100f).roundToInt()}%",
                        value = config.wrapGhostSaturation,
                        range = 0.0f..1.0f,
                        onValueChange = onWrapGhostSaturationChange,
                        testTag = "slider_ghost_saturation",
                    )
                    LabeledSlider(
                        label = "Ghost Brightness",
                        valueText = "${(config.wrapGhostBrightness * 100f).roundToInt()}%",
                        value = config.wrapGhostBrightness,
                        range = 0.20f..1.0f,
                        onValueChange = onWrapGhostBrightnessChange,
                        testTag = "slider_ghost_brightness",
                    )
                    LabeledSlider(
                        label = "Ghost Fade Distance",
                        valueText = "${(config.wrapGhostFadeFraction * 100f).roundToInt()}%",
                        value = config.wrapGhostFadeFraction,
                        range = 0.15f..1.0f,
                        onValueChange = onWrapGhostFadeFractionChange,
                        testTag = "slider_ghost_fade",
                    )
                }
            }

            Text(
                text = "Initial Spawn Pattern",
                style = MaterialTheme.typography.bodySmall,
                color = LabTextSecondary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SpawnPattern.entries.forEach { pattern ->
                    val selected = config.spawnPattern == pattern
                    FilterChip(
                        selected = selected,
                        onClick = { onRespawnWithPattern(pattern) },
                        label = { Text(pattern.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LabEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = LabEmerald,
                            containerColor = ObsidianVoid,
                            labelColor = LabTextSecondary,
                        ),
                        modifier = Modifier.testTag("spawn_${pattern.name.lowercase()}"),
                    )
                }
            }

            Button(
                onClick = { onRespawnWithPattern(config.spawnPattern) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = LabCyan.copy(alpha = 0.18f),
                    contentColor = LabCyan,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("respawn_now_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Text(
                    text = "  Respawn Particles (${config.spawnPattern.label})",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // Visual Rendering Section
        SectionCard(title = "Visuals") {
            LabeledSlider(
                label = "Particle Radius",
                valueText = String.format(Locale.US, "%.1f px", config.particleRadius),
                value = config.particleRadius,
                range = 2.0f..9.0f,
                onValueChange = onParticleRadiusChange,
                testTag = "slider_particle_radius",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Bioluminescent Glow",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LabTextPrimary,
                )
                Switch(
                    checked = config.glowEnabled,
                    onCheckedChange = { onToggleGlow() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = LabAmber,
                    ),
                    modifier = Modifier.testTag("switch_glow"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Motion Trails",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LabTextPrimary,
                )
                Switch(
                    checked = config.trailsEnabled,
                    onCheckedChange = { onToggleTrails() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = LabCyan,
                    ),
                    modifier = Modifier.testTag("switch_trails"),
                )
            }
            if (config.trailsEnabled) {
                LabeledSlider(
                    label = "Trail Length",
                    valueText = "${(config.trailPersistence * 100f).roundToInt()}%",
                    value = config.trailPersistence,
                    range = 0.40f..0.95f,
                    onValueChange = onTrailPersistenceChange,
                    testTag = "slider_trail_length",
                )
            }
        }

        // Species Color Customizer Section
        SpeciesColorSection(
            speciesCount = config.speciesCount,
            speciesColors = speciesColors,
            onSpeciesColorChange = onSpeciesColorChange,
            onResetSpeciesColors = onResetSpeciesColors,
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

private val QuickColorSwatches = listOf(
    Color(0xFFFF4D6D), // Coral
    Color(0xFFFF6B35), // Ember Orange
    Color(0xFFFFB703), // Solar Amber
    Color(0xFFFDE047), // Electric Yellow
    Color(0xFFA3E635), // Lime Neon
    Color(0xFF22E58A), // Bio Emerald
    Color(0xFF14B8A6), // Teal
    Color(0xFF00E5FF), // Electric Cyan
    Color(0xFF3B82F6), // Azure Cobalt
    Color(0xFFA855F7), // Ion Violet
    Color(0xFFFF5CA8), // Magenta Pulse
    Color(0xFFF8FAFC), // Starlight White
)

@Composable
private fun SpeciesColorSection(
    speciesCount: Int,
    speciesColors: List<Color>,
    onSpeciesColorChange: (Int, Color) -> Unit,
    onResetSpeciesColors: () -> Unit,
) {
    var selectedSpecies by remember { mutableIntStateOf(0) }
    val safeIndex = selectedSpecies.coerceIn(0, (speciesCount - 1).coerceAtLeast(0))
    val currentColor = speciesColors.getOrElse(safeIndex) { SpeciesPalette[safeIndex % SpeciesPalette.size] }

    val hsv = remember(currentColor) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(currentColor.toArgb(), it) }
    }
    val hexLabel = remember(currentColor) {
        String.format(Locale.US, "#%06X", currentColor.toArgb() and 0xFFFFFF)
    }

    SectionCard(title = "Species Colors") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Tap a species to customize its color",
                style = MaterialTheme.typography.bodySmall,
                color = LabTextSecondary,
            )
            TextButton(
                onClick = onResetSpeciesColors,
                modifier = Modifier.testTag("reset_species_colors_button"),
            ) {
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelMedium,
                    color = LabCyan,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (s in 0 until speciesCount) {
                val c = speciesColors.getOrElse(s) { SpeciesPalette[s % SpeciesPalette.size] }
                val isSelected = s == safeIndex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) ObsidianVoid else Color.Transparent)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) LabCyan else ObsidianOutline,
                            shape = CircleShape,
                        )
                        .clickable { selectedSpecies = s }
                        .padding(5.dp)
                        .testTag("select_species_color_$s"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(c),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(currentColor)
                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                )
                val baseName = SpeciesNames.getOrElse(safeIndex) { "Species ${safeIndex + 1}" }
                val title = if (currentColor == SpeciesPalette.getOrNull(safeIndex)) {
                    "Species ${safeIndex + 1} ($baseName)"
                } else {
                    "Species ${safeIndex + 1}"
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LabTextPrimary,
                )
            }
            Text(
                text = hexLabel,
                style = MaterialTheme.typography.labelMedium,
                color = LabCyan,
            )
        }

        // Quick Swatch Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickColorSwatches.forEachIndexed { idx, swatch ->
                val isMatch = currentColor.toArgb() == swatch.toArgb()
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (isMatch) 2.5.dp else 1.dp,
                            color = if (isMatch) Color.White else ObsidianOutline,
                            shape = CircleShape,
                        )
                        .clickable { onSpeciesColorChange(safeIndex, swatch) }
                        .testTag("color_swatch_$idx"),
                )
            }
        }

        // Colorful Rainbow Hue Bar + Saturation & Brightness Sliders
        HueGradientSlider(
            hue = hsv[0],
            onHueChange = { newHue ->
                val sat = hsv[1].coerceAtLeast(0.25f)
                val valB = hsv[2].coerceAtLeast(0.35f)
                onSpeciesColorChange(
                    safeIndex,
                    Color(android.graphics.Color.HSVToColor(floatArrayOf(newHue.coerceIn(0f, 360f), sat, valB))),
                )
            },
            testTag = "slider_species_hue",
        )
        LabeledSlider(
            label = "Saturation",
            valueText = "${(hsv[1] * 100f).roundToInt()}%",
            value = hsv[1],
            range = 0f..1f,
            onValueChange = { newSat ->
                onSpeciesColorChange(
                    safeIndex,
                    Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], newSat.coerceIn(0f, 1f), hsv[2]))),
                )
            },
            testTag = "slider_species_saturation",
        )
        LabeledSlider(
            label = "Brightness",
            valueText = "${(hsv[2] * 100f).roundToInt()}%",
            value = hsv[2],
            range = 0.2f..1f,
            onValueChange = { newVal ->
                onSpeciesColorChange(
                    safeIndex,
                    Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], hsv[1], newVal.coerceIn(0.2f, 1f)))),
                )
            },
            testTag = "slider_species_brightness",
        )
    }
}

private val RainbowHueColors = listOf(
    Color(0xFFFF0000),
    Color(0xFFFFFF00),
    Color(0xFF00FF00),
    Color(0xFF00FFFF),
    Color(0xFF0000FF),
    Color(0xFFFF00FF),
    Color(0xFFFF0000),
)

@Composable
private fun HueGradientSlider(
    hue: Float,
    onHueChange: (Float) -> Unit,
    testTag: String,
) {
    val safeHue = hue.coerceIn(0f, 360f)
    val thumbColor = remember(safeHue) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(safeHue, 1f, 1f)))
    }
    var trackWidthPx by remember { mutableIntStateOf(1) }
    val density = LocalDensity.current
    val thumbSizeDp = 24.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Hue",
                style = MaterialTheme.typography.bodyMedium,
                color = LabTextPrimary,
            )
            Text(
                text = "${safeHue.roundToInt()}°",
                style = MaterialTheme.typography.labelMedium,
                color = thumbColor,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                        onHueChange(frac * 360f)
                    }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                        onHueChange(frac * 360f)
                    }
                }
                .testTag(testTag),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(RainbowHueColors))
                    .border(1.dp, ObsidianOutline, RoundedCornerShape(999.dp)),
            )
            val usablePx = (trackWidthPx - thumbSizePx).coerceAtLeast(1f)
            val offsetX = ((safeHue / 360f) * usablePx).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, 0) }
                    .size(thumbSizeDp)
                    .clip(CircleShape)
                    .background(thumbColor)
                    .border(2.5.dp, Color.White, CircleShape),
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianElevated)
            .border(1.dp, ObsidianOutline, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = LabCyan,
        )
        content()
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    steps: Int = 0,
    testTag: String,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = LabTextPrimary,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = LabCyan,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = LabCyan,
                activeTrackColor = LabCyan,
                inactiveTrackColor = ObsidianOutline,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
