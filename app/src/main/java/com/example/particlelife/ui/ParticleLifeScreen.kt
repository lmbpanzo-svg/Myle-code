package com.example.particlelife.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.particlelife.model.ActiveSheet
import com.example.particlelife.model.TouchTool
import com.example.particlelife.ui.components.MatrixEditorSheet
import com.example.particlelife.ui.components.ParticleCanvas
import com.example.particlelife.ui.components.PhysicsControlSheet
import com.example.particlelife.ui.components.PresetsSheet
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
import com.example.ui.theme.SpeciesPalette
import java.util.Locale

@Composable
fun ParticleLifeApp(
    viewModel: ParticleViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.activeSheet != ActiveSheet.NONE) {
        viewModel.closeSheet()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        val maxPanelHeight = (maxHeight * 0.58f).coerceAtLeast(280.dp)

        // Full-bleed high-FPS simulation canvas
        ParticleCanvas(
            engine = viewModel.engine,
            config = state.config,
            speciesColors = state.speciesColors,
            isPlaying = state.isPlaying,
            activeTool = state.activeTool,
            cameraZoom = state.cameraZoom,
            cameraPanX = state.cameraPanX,
            cameraPanY = state.cameraPanY,
            onWorldSizeChanged = viewModel::onWorldSizeChanged,
            onTouchPointer = viewModel::updateTouchPointer,
            onSpawnAt = { wx, wy -> viewModel.spawnParticlesAt(wx, wy, 10) },
            onCameraChanged = viewModel::updateCamera,
            modifier = Modifier
                .fillMaxSize()
                .testTag("particle_canvas"),
        )

        // Top Telemetry & Quick Toggles Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AnimatedVisibility(
                visible = state.showHud,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                TelemetryPill(
                    fps = state.fps,
                    particleCount = state.config.particleCount,
                    speciesCount = state.config.speciesCount,
                    speciesColors = state.speciesColors,
                    isPlaying = state.isPlaying,
                )
            }

            if (!state.showHud) {
                Spacer(modifier = Modifier.size(1.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = state.showHud,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    FrostedIconChip(
                        icon = Icons.Rounded.BlurOn,
                        contentDescription = stringResource(R.string.cd_toggle_trails),
                        active = state.config.trailsEnabled,
                        onClick = viewModel::toggleTrails,
                        testTag = "toggle_trails_button",
                    )
                }

                FrostedIconChip(
                    icon = if (state.showHud) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = stringResource(R.string.cd_toggle_hud),
                    active = !state.showHud,
                    onClick = viewModel::toggleHud,
                    testTag = "toggle_hud_button",
                )
            }
        }

        // Bottom Controls & Sheet Container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Live-view frosted parameter sheet (keeps upper simulation visible while editing!)
            AnimatedVisibility(
                visible = state.activeSheet != ActiveSheet.NONE,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianSurface.copy(alpha = 0.94f),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxPanelHeight)
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(24.dp)),
                ) {
                    when (state.activeSheet) {
                        ActiveSheet.MATRIX -> MatrixEditorSheet(
                            speciesCount = state.config.speciesCount,
                            speciesColors = state.speciesColors,
                            beta = state.config.beta,
                            symmetricMatrix = state.config.symmetricMatrix,
                            matrix = state.matrix,
                            selectedRow = state.selectedCellRow,
                            selectedCol = state.selectedCellCol,
                            onSelectCell = viewModel::selectMatrixCell,
                            onUpdateCell = viewModel::updateMatrixCell,
                            onToggleSymmetry = viewModel::toggleSymmetry,
                            onRandomize = viewModel::randomizeMatrix,
                            onApplySnake = viewModel::applySnakeMatrix,
                            onApplyCluster = viewModel::applyClusterMatrix,
                            onZeroAll = viewModel::zeroMatrix,
                            onClose = viewModel::closeSheet,
                        )
                        ActiveSheet.PHYSICS -> PhysicsControlSheet(
                            config = state.config,
                            speciesColors = state.speciesColors,
                            onParticleCountChange = viewModel::setParticleCount,
                            onSpeciesCountChange = viewModel::setSpeciesCount,
                            onSpeciesColorChange = viewModel::setSpeciesColor,
                            onResetSpeciesColors = viewModel::resetSpeciesColors,
                            onRMaxChange = viewModel::setRMax,
                            onBetaChange = viewModel::setBeta,
                            onForceFactorChange = viewModel::setForceFactor,
                            onFrictionHalfLifeChange = viewModel::setFrictionHalfLife,
                            onTimeScaleChange = viewModel::setTimeScale,
                            onBoundaryModeChange = viewModel::setBoundaryMode,
                            onRespawnWithPattern = viewModel::respawnParticles,
                            onParticleRadiusChange = viewModel::setParticleRadius,
                            onToggleGlow = viewModel::toggleGlow,
                            onToggleTrails = viewModel::toggleTrails,
                            onTrailPersistenceChange = viewModel::setTrailPersistence,
                            onToggleCrowdRepulsion = viewModel::toggleCrowdRepulsion,
                            onCrowdThresholdChange = viewModel::setCrowdThreshold,
                            onCrowdStrengthChange = viewModel::setCrowdStrength,
                            onCrowdRadiusFactorChange = viewModel::setCrowdRadiusFactor,
                            onWorldScaleChange = viewModel::setWorldScale,
                            onClose = viewModel::closeSheet,
                        )
                        ActiveSheet.PRESETS -> PresetsSheet(
                            activePresetId = state.activePresetId,
                            speciesColors = state.speciesColors,
                            onSelectPreset = {
                                viewModel.applyPreset(it)
                            },
                            onClose = viewModel::closeSheet,
                        )
                        ActiveSheet.NONE -> Unit
                    }
                }
            }

            // Touch Tool Strip + Bottom Action Dock (hidden in Zen HUD-off mode)
            AnimatedVisibility(
                visible = state.showHud,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 560.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Touch Force Tools + Reset Camera Pill
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TouchToolPill(
                            label = TouchTool.ATTRACT.label,
                            icon = Icons.Rounded.CenterFocusStrong,
                            selected = state.activeTool == TouchTool.ATTRACT,
                            accent = LabCyan,
                            onClick = { viewModel.selectTouchTool(TouchTool.ATTRACT) },
                            testTag = "tool_attract",
                        )
                        TouchToolPill(
                            label = TouchTool.REPEL.label,
                            icon = Icons.Rounded.Waves,
                            selected = state.activeTool == TouchTool.REPEL,
                            accent = LabCoral,
                            onClick = { viewModel.selectTouchTool(TouchTool.REPEL) },
                            testTag = "tool_repel",
                        )
                        TouchToolPill(
                            label = TouchTool.VORTEX.label,
                            icon = Icons.Rounded.Cyclone,
                            selected = state.activeTool == TouchTool.VORTEX,
                            accent = LabAmber,
                            onClick = { viewModel.selectTouchTool(TouchTool.VORTEX) },
                            testTag = "tool_vortex",
                        )
                        TouchToolPill(
                            label = TouchTool.SPAWN.label,
                            icon = Icons.Rounded.AddCircleOutline,
                            selected = state.activeTool == TouchTool.SPAWN,
                            accent = LabEmerald,
                            onClick = { viewModel.selectTouchTool(TouchTool.SPAWN) },
                            testTag = "tool_add",
                        )
                        TouchToolPill(
                            label = TouchTool.PAN_ZOOM.label,
                            icon = Icons.Rounded.PanTool,
                            selected = state.activeTool == TouchTool.PAN_ZOOM,
                            accent = LabCyan,
                            onClick = { viewModel.selectTouchTool(TouchTool.PAN_ZOOM) },
                            testTag = "tool_pan",
                        )

                        if (state.cameraZoom != 1f || state.cameraPanX != 0f || state.cameraPanY != 0f) {
                            TouchToolPill(
                                label = String.format(Locale.US, "%.1fx", state.cameraZoom),
                                icon = Icons.Rounded.ZoomOutMap,
                                selected = true,
                                accent = LabCyan,
                                onClick = viewModel::resetCamera,
                                testTag = "reset_camera_button",
                            )
                        }
                    }

                    // Primary Action Dock
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(ObsidianSurface.copy(alpha = 0.90f))
                            .border(1.dp, ObsidianOutline, RoundedCornerShape(22.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Play / Pause Primary Pill
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (state.isPlaying) LabCyan else LabEmerald)
                                .clickable(onClick = viewModel::togglePlayPause)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("play_pause_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = ObsidianVoid,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        DockActionButton(
                            icon = Icons.Rounded.Refresh,
                            label = "Spawn",
                            contentDescription = stringResource(R.string.cd_reset_particles),
                            active = false,
                            onClick = { viewModel.respawnParticles() },
                            testTag = "respawn_button",
                        )

                        DockActionButton(
                            icon = Icons.Rounded.Casino,
                            label = "Rules",
                            contentDescription = stringResource(R.string.cd_randomize_rules),
                            active = false,
                            onClick = viewModel::randomizeMatrix,
                            testTag = "randomize_rules_button",
                        )

                        DockActionButton(
                            icon = Icons.Rounded.GridOn,
                            label = "Matrix",
                            contentDescription = stringResource(R.string.cd_matrix_editor),
                            active = state.activeSheet == ActiveSheet.MATRIX,
                            onClick = { viewModel.openSheet(ActiveSheet.MATRIX) },
                            testTag = "open_matrix_button",
                        )

                        DockActionButton(
                            icon = Icons.Rounded.Tune,
                            label = "Physics",
                            contentDescription = stringResource(R.string.cd_physics_controls),
                            active = state.activeSheet == ActiveSheet.PHYSICS,
                            onClick = { viewModel.openSheet(ActiveSheet.PHYSICS) },
                            testTag = "open_physics_button",
                        )

                        DockActionButton(
                            icon = Icons.Rounded.AutoAwesome,
                            label = "Presets",
                            contentDescription = stringResource(R.string.cd_presets),
                            active = state.activeSheet == ActiveSheet.PRESETS,
                            onClick = { viewModel.openSheet(ActiveSheet.PRESETS) },
                            testTag = "open_presets_button",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    fps: Int,
    particleCount: Int,
    speciesCount: Int,
    speciesColors: List<Color>,
    isPlaying: Boolean,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianSurface.copy(alpha = 0.84f))
            .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("telemetry_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (s in 0 until speciesCount.coerceAtMost(6)) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(speciesColors.getOrElse(s) { SpeciesPalette[s] }),
                )
            }
        }
        Text(
            text = if (isPlaying) "$fps FPS • $particleCount" else "PAUSED • $particleCount",
            style = MaterialTheme.typography.labelMedium,
            color = if (isPlaying) LabTextPrimary else LabAmber,
        )
    }
}

@Composable
private fun FrostedIconChip(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                if (active) LabCyan.copy(alpha = 0.20f) else ObsidianSurface.copy(alpha = 0.84f),
            )
            .border(
                width = 1.dp,
                color = if (active) LabCyan else ObsidianOutline,
                shape = CircleShape,
            )
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) LabCyan else LabTextPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun TouchToolPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (selected) accent.copy(alpha = 0.22f) else ObsidianSurface.copy(alpha = 0.84f),
            )
            .border(
                width = 1.dp,
                color = if (selected) accent else ObsidianOutline,
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else LabTextSecondary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else LabTextPrimary,
        )
    }
}

@Composable
private fun DockActionButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) ObsidianElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) LabCyan else LabTextPrimary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) LabCyan else LabTextSecondary,
        )
    }
}
