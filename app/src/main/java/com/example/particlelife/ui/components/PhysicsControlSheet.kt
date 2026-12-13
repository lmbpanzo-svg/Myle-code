package com.example.particlelife.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PhysicsControlSheet(
    config: SimulationConfig,
    onParticleCountChange: (Int) -> Unit,
    onSpeciesCountChange: (Int) -> Unit,
    onRMaxChange: (Float) -> Unit,
    onBetaChange: (Float) -> Unit,
    onForceFactorChange: (Float) -> Unit,
    onFrictionHalfLifeChange: (Float) -> Unit,
    onTimeScaleChange: (Float) -> Unit,
    onBoundaryModeChange: (BoundaryMode) -> Unit,
    onRespawnWithPattern: (SpawnPattern) -> Unit,
    onParticleRadiusChange: (Float) -> Unit,
    onToggleGlow: () -> Unit,
    onToggleTrails: () -> Unit,
    onTrailPersistenceChange: (Float) -> Unit,
    onToggleCrowdRepulsion: () -> Unit,
    onCrowdThresholdChange: (Int) -> Unit,
    onCrowdStrengthChange: (Float) -> Unit,
    onCrowdRadiusFactorChange: (Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            Column {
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
            LabeledSlider(
                label = "Particles",
                valueText = "${config.particleCount}",
                value = config.particleCount.toFloat(),
                range = 100f..2500f,
                onValueChange = { onParticleCountChange(it.roundToInt()) },
                testTag = "slider_particle_count",
            )
            LabeledSlider(
                label = "Species (Colors)",
                valueText = "${config.speciesCount}",
                value = config.speciesCount.toFloat(),
                range = 2f..8f,
                steps = 5,
                onValueChange = { onSpeciesCountChange(it.roundToInt()) },
                testTag = "slider_species_count",
            )
        }

        // Force Law Section
        SectionCard(title = "Force Law & Medium") {
            LabeledSlider(
                label = "Max Radius (r_max)",
                valueText = "${config.rMax.roundToInt()} u",
                value = config.rMax,
                range = 45f..220f,
                onValueChange = onRMaxChange,
                testTag = "slider_rmax",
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

        Spacer(modifier = Modifier.height(6.dp))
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
