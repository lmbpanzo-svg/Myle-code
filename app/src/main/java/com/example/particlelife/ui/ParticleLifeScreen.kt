package com.example.particlelife.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cyclone
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.particlelife.model.ActiveSheet
import com.example.particlelife.model.ParticleLifeUiState
import com.example.particlelife.model.TouchTool
import androidx.compose.ui.platform.LocalContext
import com.example.particlelife.ui.components.GpuParticleSurface
import com.example.particlelife.ui.components.MatrixEditorSheet
import com.example.particlelife.ui.components.ParticleCanvas
import com.example.particlelife.ui.components.PhysicsControlSheet
import com.example.particlelife.ui.components.PresetsSheet
import com.example.particlelife.ui.components.isGles31Supported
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
import kotlin.math.roundToInt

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
        val isLandscape = maxWidth > maxHeight
        val isCompactHeight = maxHeight < 520.dp
        val sheetOpen = state.activeSheet != ActiveSheet.NONE
        val sideSheetWidth = (maxWidth * 0.47f).coerceIn(300.dp, 440.dp)
        val maxPanelHeight = (maxHeight * 0.58f).coerceAtMost((maxHeight - 172.dp).coerceAtLeast(210.dp))
        val landscapeBottomClearance = if (isCompactHeight) 74.dp else 86.dp

        val context = LocalContext.current
        val gles31Supported = remember(context) { isGles31Supported(context) }
        val useGpu = state.gpuModeEnabled && gles31Supported &&
            !state.gpuStatusNote.contains("fail", ignoreCase = true) &&
            !state.gpuStatusNote.contains("error", ignoreCase = true)
        val toggleGpu: () -> Unit = {
            if (state.gpuModeEnabled) {
                viewModel.setGpuModeEnabled(false)
            } else if (gles31Supported) {
                viewModel.setGpuModeEnabled(true)
            } else {
                viewModel.reportGpuUnsupported()
            }
        }

        if (useGpu) {
            GpuParticleSurface(
                engine = viewModel.engine,
                config = state.config,
                speciesColors = state.speciesColors,
                matrix = state.matrix,
                maxRadiusMatrix = state.maxRadiusMatrix,
                minRadiusMatrix = state.minRadiusMatrix,
                isPlaying = state.isPlaying,
                activeTool = state.activeTool,
                cameraZoom = state.cameraZoom,
                cameraPanX = state.cameraPanX,
                cameraPanY = state.cameraPanY,
                syncVersion = state.gpuSyncVersion,
                onGpuStatus = viewModel::updateGpuStatus,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Full-bleed simulation canvas (transparent gesture/ring overlay when GPU compute is active)
        ParticleCanvas(
            engine = viewModel.engine,
            config = state.config,
            speciesColors = state.speciesColors,
            isPlaying = state.isPlaying,
            activeTool = state.activeTool,
            cameraZoom = state.cameraZoom,
            cameraPanX = state.cameraPanX,
            cameraPanY = state.cameraPanY,
            showBrushPreview = state.brushSettingsOpen && !sheetOpen,
            transparentOverlay = useGpu && state.gpuActive,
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
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(
                    start = 12.dp,
                    top = if (isCompactHeight) 6.dp else 8.dp,
                    end = if (isLandscape && sheetOpen) sideSheetWidth + 20.dp else 12.dp,
                    bottom = 6.dp,
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            AnimatedVisibility(
                visible = state.showHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 8.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    TelemetryPill(
                        fps = state.fps,
                        particleCount = state.config.particleCount,
                        speciesCount = state.config.speciesCount,
                        speciesColors = state.speciesColors,
                        isPlaying = state.isPlaying,
                        gpuActive = state.gpuActive,
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                        modifier = Modifier.padding(start = 6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.credits_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.25.sp,
                            ),
                            color = LabTextSecondary.copy(alpha = 0.78f),
                            modifier = Modifier.testTag("credits_label"),
                        )
                        Text(
                            text = stringResource(R.string.credits_email),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                letterSpacing = 0.2.sp,
                            ),
                            color = LabTextSecondary.copy(alpha = 0.72f),
                            modifier = Modifier.testTag("credits_email"),
                        )
                        Text(
                            text = stringResource(R.string.credits_ai),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.sp,
                                letterSpacing = 0.3.sp,
                            ),
                            color = LabTextSecondary.copy(alpha = 0.68f),
                            modifier = Modifier.testTag("credits_ai"),
                        )
                    }
                }
            }

            if (!state.showHud) {
                Spacer(modifier = Modifier.size(1.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = state.showHud,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GpuToggleChip(
                            enabled = state.gpuModeEnabled,
                            active = state.gpuActive,
                            failed = state.gpuStatusNote.contains("fail", ignoreCase = true) ||
                                state.gpuStatusNote.contains("not supported", ignoreCase = true),
                            onClick = toggleGpu,
                        )
                        FrostedIconChip(
                            icon = Icons.Rounded.BlurOn,
                            contentDescription = stringResource(R.string.cd_toggle_trails),
                            active = state.config.trailsEnabled,
                            onClick = viewModel::toggleTrails,
                            testTag = "toggle_trails_button",
                        )
                    }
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

        // Landscape Right-Side Parameter Sheet (keeps left canvas wide open!)
        if (isLandscape) {
            AnimatedVisibility(
                visible = sheetOpen,
                enter = slideInHorizontally(initialOffsetX = { it / 2 }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom))
                    .padding(
                        top = if (isCompactHeight) 6.dp else 10.dp,
                        end = 12.dp,
                        bottom = if (state.showHud) landscapeBottomClearance else 12.dp,
                    ),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurface.copy(alpha = 0.94f),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .width(sideSheetWidth)
                        .heightIn(max = (maxHeight - 86.dp).coerceAtLeast(220.dp))
                        .border(1.dp, ObsidianOutline, RoundedCornerShape(22.dp)),
                ) {
                    ActiveSheetContent(state = state, viewModel = viewModel)
                }
            }
        }

        // Bottom Controls & Portrait Sheet Container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 6.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!isLandscape) {
                // Live-view frosted parameter sheet in Portrait (keeps upper simulation visible!)
                AnimatedVisibility(
                    visible = sheetOpen,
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
                        ActiveSheetContent(state = state, viewModel = viewModel)
                    }
                }
            }

            // Floating Brush Editor Card (radius + color to add)
            AnimatedVisibility(
                visible = state.showHud && state.brushSettingsOpen && !sheetOpen,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            ) {
                BrushEditorCard(
                    state = state,
                    compact = isCompactHeight,
                    onRadiusChange = viewModel::setBrushRadius,
                    onSelectSpawnSpecies = { idx ->
                        viewModel.setSpawnSpeciesIndex(idx)
                        if (state.activeTool != TouchTool.SPAWN) {
                            viewModel.selectTouchTool(TouchTool.SPAWN)
                        }
                    },
                    onClose = viewModel::closeBrushSettings,
                    modifier = Modifier
                        .widthIn(max = if (isLandscape) 480.dp else 560.dp)
                        .fillMaxWidth(),
                )
            }

            // Touch Tool Strip + Bottom Action Dock (hidden in Zen HUD-off mode)
            AnimatedVisibility(
                visible = state.showHud,
                enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
            ) {
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TouchToolStrip(
                            state = state,
                            viewModel = viewModel,
                            compact = isCompactHeight,
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryActionDock(
                            state = state,
                            viewModel = viewModel,
                            compact = isCompactHeight,
                            modifier = Modifier.widthIn(max = if (isCompactHeight) 390.dp else 440.dp),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.widthIn(max = 560.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TouchToolStrip(
                            state = state,
                            viewModel = viewModel,
                            compact = false,
                        )
                        PrimaryActionDock(
                            state = state,
                            viewModel = viewModel,
                            compact = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSheetContent(
    state: ParticleLifeUiState,
    viewModel: ParticleViewModel,
) {
    val context = LocalContext.current
    val gles31Supported = remember(context) { isGles31Supported(context) }
    when (state.activeSheet) {
        ActiveSheet.MATRIX -> MatrixEditorSheet(
            speciesCount = state.config.speciesCount,
            speciesColors = state.speciesColors,
            matrixEditMode = state.matrixEditMode,
            symmetricMatrix = state.config.symmetricMatrix,
            matrix = state.matrix,
            maxRadiusMatrix = state.maxRadiusMatrix,
            minRadiusMatrix = state.minRadiusMatrix,
            globalRMax = state.config.rMax,
            globalRMin = state.config.rMin,
            particleRadius = state.config.particleRadius,
            worldScale = state.config.worldScale,
            customPresets = state.presets.filter { it.isCustom },
            selectedRow = state.selectedCellRow,
            selectedCol = state.selectedCellCol,
            onMatrixEditModeChange = viewModel::setMatrixEditMode,
            onSelectCell = viewModel::selectMatrixCell,
            onUpdateCell = viewModel::updateMatrixCell,
            onToggleSymmetry = viewModel::toggleSymmetry,
            onRandomizeActive = viewModel::randomizeActiveMatrix,
            onApplySnake = viewModel::applySnakeMatrix,
            onApplyCluster = viewModel::applyClusterMatrix,
            onZeroAll = viewModel::zeroMatrix,
            onResetRadiusToGlobal = viewModel::resetActiveRadiusMatrixToGlobal,
            onSaveCustomPreset = { name -> viewModel.saveCustomPreset(name) },
            onSelectCustomPreset = viewModel::applyPreset,
            onRemoveCustomPreset = viewModel::removePreset,
            randomForceMin = state.config.randomForceMin,
            randomForceMax = state.config.randomForceMax,
            randomRMaxMin = state.config.randomRMaxMin,
            randomRMaxMax = state.config.randomRMaxMax,
            randomRMinMin = state.config.randomRMinMin,
            randomRMinMax = state.config.randomRMinMax,
            randomizeRadiiWithRules = state.config.randomizeRadiiWithRules,
            onRandomForceRangeChange = viewModel::setRandomForceRange,
            onRandomRMaxRangeChange = viewModel::setRandomRMaxRange,
            onRandomRMinRangeChange = viewModel::setRandomRMinRange,
            onToggleRandomizeRadiiWithRules = viewModel::toggleRandomizeRadiiWithRules,
            onResetRandomizerLimits = viewModel::resetRandomizerLimits,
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
            onRMinChange = viewModel::setRMin,
            onBetaChange = viewModel::setBeta,
            onForceFactorChange = viewModel::setForceFactor,
            onFrictionHalfLifeChange = viewModel::setFrictionHalfLife,
            onTimeScaleChange = viewModel::setTimeScale,
            onBoundaryModeChange = viewModel::setBoundaryMode,
            onToggleWrapGhosts = viewModel::toggleWrapGhosts,
            onWrapGhostSaturationChange = viewModel::setWrapGhostSaturation,
            onWrapGhostBrightnessChange = viewModel::setWrapGhostBrightness,
            onWrapGhostFadeFractionChange = viewModel::setWrapGhostFadeFraction,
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
            onPcModeChange = viewModel::setPcModeEnabled,
            gpuModeEnabled = state.gpuModeEnabled,
            onGpuModeChange = { wantOn ->
                if (wantOn && !gles31Supported) {
                    viewModel.reportGpuUnsupported()
                } else {
                    viewModel.setGpuModeEnabled(wantOn)
                }
            },
            gpuStatusNote = state.gpuStatusNote,
            onClose = viewModel::closeSheet,
        )
        ActiveSheet.PRESETS -> PresetsSheet(
            presets = state.presets,
            activePresetId = state.activePresetId,
            speciesColors = state.speciesColors,
            hasRemovedBuiltIns = viewModel.hasRemovedBuiltIns(),
            onSelectPreset = {
                viewModel.applyPreset(it)
            },
            onSaveCustomPreset = { name -> viewModel.saveCustomPreset(name) },
            onRemovePreset = viewModel::removePreset,
            onRestoreDefaults = viewModel::restoreDefaultPresets,
            onClose = viewModel::closeSheet,
        )
        ActiveSheet.NONE -> Unit
    }
}

@Composable
private fun TouchToolStrip(
    state: ParticleLifeUiState,
    viewModel: ParticleViewModel,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TouchToolPill(
            label = TouchTool.ATTRACT.label,
            icon = Icons.Rounded.CenterFocusStrong,
            selected = state.activeTool == TouchTool.ATTRACT,
            accent = LabCyan,
            compact = compact,
            onClick = { viewModel.selectTouchTool(TouchTool.ATTRACT) },
            testTag = "tool_attract",
        )
        TouchToolPill(
            label = TouchTool.REPEL.label,
            icon = Icons.Rounded.Waves,
            selected = state.activeTool == TouchTool.REPEL,
            accent = LabCoral,
            compact = compact,
            onClick = { viewModel.selectTouchTool(TouchTool.REPEL) },
            testTag = "tool_repel",
        )
        TouchToolPill(
            label = TouchTool.VORTEX.label,
            icon = Icons.Rounded.Cyclone,
            selected = state.activeTool == TouchTool.VORTEX,
            accent = LabAmber,
            compact = compact,
            onClick = { viewModel.selectTouchTool(TouchTool.VORTEX) },
            testTag = "tool_vortex",
        )
        TouchToolPill(
            label = TouchTool.SPAWN.label,
            icon = Icons.Rounded.AddCircleOutline,
            selected = state.activeTool == TouchTool.SPAWN,
            accent = LabEmerald,
            compact = compact,
            onClick = { viewModel.selectTouchTool(TouchTool.SPAWN) },
            testTag = "tool_add",
        )
        TouchToolPill(
            label = TouchTool.PAN_ZOOM.label,
            icon = Icons.Rounded.PanTool,
            selected = state.activeTool == TouchTool.PAN_ZOOM,
            accent = LabCyan,
            compact = compact,
            onClick = { viewModel.selectTouchTool(TouchTool.PAN_ZOOM) },
            testTag = "tool_pan",
        )

        if (state.cameraZoom != 1f || state.cameraPanX != 0f || state.cameraPanY != 0f) {
            TouchToolPill(
                label = String.format(Locale.US, "%.1fx", state.cameraZoom),
                icon = Icons.Rounded.ZoomOutMap,
                selected = true,
                accent = LabCyan,
                compact = compact,
                onClick = viewModel::resetCamera,
                testTag = "reset_camera_button",
            )
        }

        val selectedColor = state.config.spawnSpeciesIndex
            .takeIf { it in 0 until state.config.speciesCount }
            ?.let { state.speciesColors.getOrElse(it) { SpeciesPalette[it % SpeciesPalette.size] } }
        val brushLabel = "${state.config.brushRadius.roundToInt()}u"
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (state.brushSettingsOpen) LabEmerald.copy(alpha = 0.22f) else ObsidianSurface.copy(alpha = 0.84f),
                )
                .border(
                    width = 1.dp,
                    color = if (state.brushSettingsOpen) LabEmerald else ObsidianOutline,
                    shape = RoundedCornerShape(16.dp),
                )
                .clickable(onClick = viewModel::toggleBrushSettings)
                .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 8.dp)
                .testTag("tool_brush_settings"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
        ) {
            if (selectedColor != null) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(selectedColor)
                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = "Edit brush radius and color",
                    tint = if (state.brushSettingsOpen) LabEmerald else LabTextSecondary,
                    modifier = Modifier.size(if (compact) 15.dp else 16.dp),
                )
            }
            Text(
                text = brushLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (state.brushSettingsOpen) LabEmerald else LabTextPrimary,
            )
        }
    }
}

@Composable
private fun BrushEditorCard(
    state: ParticleLifeUiState,
    compact: Boolean,
    onRadiusChange: (Float) -> Unit,
    onSelectSpawnSpecies: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeAccent = when (state.activeTool) {
        TouchTool.ATTRACT -> LabCyan
        TouchTool.REPEL -> LabCoral
        TouchTool.VORTEX -> LabAmber
        TouchTool.SPAWN -> state.config.spawnSpeciesIndex
            .takeIf { it in 0 until state.config.speciesCount }
            ?.let { state.speciesColors.getOrElse(it) { SpeciesPalette[it % SpeciesPalette.size] } }
            ?: LabEmerald
        TouchTool.PAN_ZOOM -> LabCyan
    }
    val brushTitle = when (state.activeTool) {
        TouchTool.ATTRACT -> "Attract Brush"
        TouchTool.REPEL -> "Repel Brush"
        TouchTool.VORTEX -> "Vortex Brush"
        TouchTool.SPAWN -> "Add Brush"
        TouchTool.PAN_ZOOM -> "Brush Settings"
    }
    val viewScale = (state.config.worldScale / state.cameraZoom.coerceAtLeast(0.15f)).coerceIn(0.15f, 32f)
    val effectiveRadius = (state.config.brushRadius * viewScale).roundToInt()
    val radiusLabel = if (state.activeTool == TouchTool.SPAWN) {
        "${(effectiveRadius * 0.35f).roundToInt()} u spray ($effectiveRadius u)"
    } else if (kotlin.math.abs(viewScale - 1f) > 0.08f) {
        "$effectiveRadius u (base ${state.config.brushRadius.roundToInt()})"
    } else {
        "${state.config.brushRadius.roundToInt()} u"
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ObsidianSurface.copy(alpha = 0.94f))
            .border(1.dp, ObsidianOutline, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 10.dp)
            .testTag("brush_editor_card"),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = brushTitle,
                style = MaterialTheme.typography.titleSmall,
                color = LabTextPrimary,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = radiusLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = activeAccent,
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_brush_editor"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_sheet),
                        tint = LabTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Slider(
            value = state.config.brushRadius.coerceIn(30f, 360f),
            onValueChange = onRadiusChange,
            valueRange = 30f..360f,
            colors = SliderDefaults.colors(
                thumbColor = activeAccent,
                activeTrackColor = activeAccent,
                inactiveTrackColor = ObsidianOutline,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("slider_brush_radius"),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Add Color:",
                style = MaterialTheme.typography.labelSmall,
                color = LabTextSecondary,
            )
            val mixSelected = state.config.spawnSpeciesIndex < 0
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (mixSelected) LabEmerald.copy(alpha = 0.22f) else ObsidianElevated)
                    .border(
                        width = 1.dp,
                        color = if (mixSelected) LabEmerald else ObsidianOutline,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable { onSelectSpawnSpecies(-1) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("brush_color_mix"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Mix",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mixSelected) LabEmerald else LabTextPrimary,
                )
            }

            for (s in 0 until state.config.speciesCount) {
                val c = state.speciesColors.getOrElse(s) { SpeciesPalette[s % SpeciesPalette.size] }
                val selected = state.config.spawnSpeciesIndex == s
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (selected) ObsidianVoid else Color.Transparent)
                        .border(
                            width = if (selected) 2.2.dp else 1.dp,
                            color = if (selected) Color.White else ObsidianOutline,
                            shape = CircleShape,
                        )
                        .clickable { onSelectSpawnSpecies(s) }
                        .padding(4.dp)
                        .testTag("brush_color_$s"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(c),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryActionDock(
    state: ParticleLifeUiState,
    viewModel: ParticleViewModel,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 18.dp else 22.dp))
            .background(ObsidianSurface.copy(alpha = 0.90f))
            .border(1.dp, ObsidianOutline, RoundedCornerShape(if (compact) 18.dp else 22.dp))
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 4.dp else 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(if (compact) 14.dp else 16.dp))
                .background(if (state.isPlaying) LabCyan else LabEmerald)
                .clickable(onClick = viewModel::togglePlayPause)
                .padding(horizontal = if (compact) 11.dp else 14.dp, vertical = if (compact) 8.dp else 10.dp)
                .testTag("play_pause_button"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(R.string.cd_play_pause),
                tint = ObsidianVoid,
                modifier = Modifier.size(if (compact) 20.dp else 22.dp),
            )
        }

        DockActionButton(
            icon = Icons.Rounded.Refresh,
            label = "Spawn",
            contentDescription = stringResource(R.string.cd_reset_particles),
            active = false,
            compact = compact,
            onClick = { viewModel.respawnParticles() },
            testTag = "respawn_button",
        )

        DockActionButton(
            icon = Icons.Rounded.Casino,
            label = "Rules",
            contentDescription = stringResource(R.string.cd_randomize_rules),
            active = false,
            compact = compact,
            onClick = viewModel::randomizeMatrix,
            testTag = "randomize_rules_button",
        )

        DockActionButton(
            icon = Icons.Rounded.GridOn,
            label = "Matrix",
            contentDescription = stringResource(R.string.cd_matrix_editor),
            active = state.activeSheet == ActiveSheet.MATRIX,
            compact = compact,
            onClick = { viewModel.openSheet(ActiveSheet.MATRIX) },
            testTag = "open_matrix_button",
        )

        DockActionButton(
            icon = Icons.Rounded.Tune,
            label = "Physics",
            contentDescription = stringResource(R.string.cd_physics_controls),
            active = state.activeSheet == ActiveSheet.PHYSICS,
            compact = compact,
            onClick = { viewModel.openSheet(ActiveSheet.PHYSICS) },
            testTag = "open_physics_button",
        )

        DockActionButton(
            icon = Icons.Rounded.AutoAwesome,
            label = "Presets",
            contentDescription = stringResource(R.string.cd_presets),
            active = state.activeSheet == ActiveSheet.PRESETS,
            compact = compact,
            onClick = { viewModel.openSheet(ActiveSheet.PRESETS) },
            testTag = "open_presets_button",
        )
    }
}

@Composable
private fun TelemetryPill(
    fps: Int,
    particleCount: Int,
    speciesCount: Int,
    speciesColors: List<Color>,
    isPlaying: Boolean,
    gpuActive: Boolean = false,
) {
    val formattedCount = String.format(Locale.US, "%,d", particleCount)
    val suffix = if (gpuActive) " • GPU" else ""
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
            text = if (isPlaying) "$fps FPS • $formattedCount$suffix" else "PAUSED • $formattedCount$suffix",
            style = MaterialTheme.typography.labelMedium,
            color = if (isPlaying) LabTextPrimary else LabAmber,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GpuToggleChip(
    enabled: Boolean,
    active: Boolean,
    failed: Boolean,
    onClick: () -> Unit,
) {
    val accent = when {
        failed -> LabAmber
        active -> LabEmerald
        enabled -> LabCyan
        else -> LabTextPrimary
    }
    val bgColor = when {
        failed -> LabAmber.copy(alpha = 0.18f)
        active -> LabEmerald.copy(alpha = 0.20f)
        enabled -> LabCyan.copy(alpha = 0.18f)
        else -> ObsidianSurface.copy(alpha = 0.84f)
    }
    val borderColor = if (enabled || failed) accent else ObsidianOutline
    val cd = stringResource(R.string.cd_toggle_gpu)

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(24.dp))
            .clickable(role = Role.Switch, onClick = onClick)
            .semantics { contentDescription = cd }
            .padding(horizontal = 10.dp)
            .testTag("toggle_gpu_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Memory,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = if (enabled) "GPU" else "CPU",
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1,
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
    compact: Boolean,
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
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else LabTextSecondary,
            modifier = Modifier.size(if (compact) 15.dp else 16.dp),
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
    compact: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) ObsidianElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 4.dp else 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) LabCyan else LabTextPrimary,
            modifier = Modifier.size(if (compact) 18.dp else 20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) LabCyan else LabTextSecondary,
        )
    }
}
