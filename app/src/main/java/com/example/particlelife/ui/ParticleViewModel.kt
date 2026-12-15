package com.example.particlelife.ui

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.particlelife.data.ParticlePresets
import com.example.particlelife.engine.ParticleEngine
import com.example.particlelife.engine.RenderSnapshot
import com.example.particlelife.model.ActiveSheet
import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.MatrixPreset
import com.example.particlelife.model.ParticleLifeUiState
import com.example.particlelife.model.SimulationConfig
import com.example.particlelife.model.SpawnPattern
import com.example.particlelife.model.TouchTool
import com.example.ui.theme.SpeciesPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ParticleViewModel : ViewModel() {

    val engine = ParticleEngine()

    private val _uiState = MutableStateFlow(ParticleLifeUiState())
    val uiState: StateFlow<ParticleLifeUiState> = _uiState.asStateFlow()

    private var viewportWidthPx: Float = 1000f
    private var viewportHeightPx: Float = 1600f

    init {
        // Initialize with Symbiosis preset
        applyPreset(ParticlePresets.all.first())
        startSimulationLoop()
    }

    private fun startSimulationLoop() {
        viewModelScope.launch(Dispatchers.Default) {
            var lastTimeNs = System.nanoTime()
            var fpsWindowStartNs = lastTimeNs
            var lastSpawnNs = 0L
            var frameCounter = 0

            while (isActive) {
                val nowNs = System.nanoTime()
                if (engine.touchActive && engine.touchTool == TouchTool.SPAWN && nowNs - lastSpawnNs >= 55_000_000L) {
                    lastSpawnNs = nowNs
                    val newCount = engine.spawnParticlesAt(engine.touchWorldX, engine.touchWorldY, 4)
                    _uiState.update { state ->
                        if (state.config.particleCount != newCount) {
                            state.copy(config = state.config.copy(particleCount = newCount))
                        } else state
                    }
                }

                val playing = _uiState.value.isPlaying
                if (!playing) {
                    delay(40L)
                    lastTimeNs = System.nanoTime()
                    fpsWindowStartNs = lastTimeNs
                    frameCounter = 0
                    continue
                }

                val elapsedSec = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
                lastTimeNs = nowNs

                engine.stepParallel(elapsedSec)

                frameCounter++
                val windowElapsed = nowNs - fpsWindowStartNs
                if (windowElapsed >= 500_000_000L) {
                    val measuredFps = ((frameCounter * 1_000_000_000.0) / windowElapsed).roundToInt()
                    _uiState.update { it.copy(fps = measuredFps.coerceIn(1, 120)) }
                    fpsWindowStartNs = nowNs
                    frameCounter = 0
                }

                // Yield/pace slightly only if running faster than ~65Hz to save battery & stay buttery smooth
                val stepDurationMs = (System.nanoTime() - nowNs) / 1_000_000L
                if (stepDurationMs < 14L) {
                    delay(14L - stepDurationMs)
                }
            }
        }
    }

    fun copySnapshot(dest: RenderSnapshot) {
        engine.copyLatestSnapshot(dest)
    }

    fun onWorldSizeChanged(width: Float, height: Float) {
        if (width > 0f && height > 0f) {
            viewportWidthPx = width
            viewportHeightPx = height
            applyWorldBounds(_uiState.value.config.worldScale)
        }
    }

    private fun applyWorldBounds(worldScale: Float) {
        val safeScale = worldScale.coerceIn(0.5f, 3.0f)
        val normalizedW = 1000f * safeScale
        val aspect = (viewportHeightPx / viewportWidthPx.coerceAtLeast(1f)).coerceIn(0.4f, 3.0f)
        val normalizedH = normalizedW * aspect
        engine.touchRadius = 170f * safeScale
        engine.setWorldBounds(normalizedW, normalizedH)
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun toggleHud() {
        _uiState.update { it.copy(showHud = !it.showHud) }
    }

    fun openSheet(sheet: ActiveSheet) {
        _uiState.update {
            val next = if (it.activeSheet == sheet) ActiveSheet.NONE else sheet
            it.copy(activeSheet = next)
        }
    }

    fun closeSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
    }

    fun selectTouchTool(tool: TouchTool) {
        engine.touchTool = tool
        _uiState.update { it.copy(activeTool = tool) }
    }

    fun updateTouchPointer(active: Boolean, worldX: Float = 0f, worldY: Float = 0f) {
        engine.touchWorldX = worldX
        engine.touchWorldY = worldY
        engine.touchActive = active
    }

    fun spawnParticlesAt(worldX: Float, worldY: Float, burstCount: Int = 10) {
        val newCount = engine.spawnParticlesAt(worldX, worldY, burstCount)
        _uiState.update { state ->
            if (state.config.particleCount != newCount) {
                state.copy(config = state.config.copy(particleCount = newCount))
            } else state
        }
    }

    fun updateCamera(zoom: Float, panX: Float, panY: Float) {
        _uiState.update {
            it.copy(
                cameraZoom = zoom.coerceIn(0.5f, 4.5f),
                cameraPanX = panX,
                cameraPanY = panY,
            )
        }
    }

    fun resetCamera() {
        _uiState.update { it.copy(cameraZoom = 1f, cameraPanX = 0f, cameraPanY = 0f) }
    }

    fun respawnParticles(pattern: SpawnPattern = _uiState.value.config.spawnPattern) {
        updateConfig { it.copy(spawnPattern = pattern) }
        engine.respawnParticles(pattern)
    }

    fun applyPreset(preset: MatrixPreset) {
        val newConfig = _uiState.value.config.copy(
            speciesCount = preset.speciesCount,
            particleCount = preset.particleCount,
            rMax = preset.rMax,
            beta = preset.beta,
            forceFactor = preset.forceFactor,
            frictionHalfLife = preset.frictionHalfLife,
            spawnPattern = preset.spawnPattern,
            boundaryMode = preset.boundaryMode,
            symmetricMatrix = preset.symmetric,
        )
        engine.setMatrix(preset.matrix, preset.speciesCount)
        engine.updateConfig(newConfig, respawnIfCountChanged = false)
        engine.respawnParticles(preset.spawnPattern)
        _uiState.update {
            it.copy(
                config = newConfig,
                matrix = preset.matrix,
                activePresetId = preset.id,
                selectedCellRow = 0,
                selectedCellCol = 1.coerceAtMost(preset.speciesCount - 1),
            )
        }
    }

    fun randomizeMatrix() {
        val cfg = _uiState.value.config
        val newMatrix = ParticlePresets.randomMatrix(cfg.speciesCount, cfg.symmetricMatrix)
        engine.setMatrix(newMatrix, cfg.speciesCount)
        _uiState.update { it.copy(matrix = newMatrix, activePresetId = null) }
    }

    fun applySnakeMatrix() {
        val cfg = _uiState.value.config
        val newMatrix = ParticlePresets.buildSnakeMatrix(cfg.speciesCount)
        val updatedCfg = cfg.copy(symmetricMatrix = false)
        engine.setMatrix(newMatrix, cfg.speciesCount)
        engine.updateConfig(updatedCfg)
        _uiState.update { it.copy(config = updatedCfg, matrix = newMatrix, activePresetId = null) }
    }

    fun applyClusterMatrix() {
        val cfg = _uiState.value.config
        val newMatrix = ParticlePresets.buildClusterMatrix(cfg.speciesCount)
        val updatedCfg = cfg.copy(symmetricMatrix = true)
        engine.setMatrix(newMatrix, cfg.speciesCount)
        engine.updateConfig(updatedCfg)
        _uiState.update { it.copy(config = updatedCfg, matrix = newMatrix, activePresetId = null) }
    }

    fun zeroMatrix() {
        val cfg = _uiState.value.config
        val newMatrix = ParticlePresets.zeroMatrix(cfg.speciesCount)
        engine.setMatrix(newMatrix, cfg.speciesCount)
        _uiState.update { it.copy(matrix = newMatrix, activePresetId = null) }
    }

    fun toggleSymmetry(symmetric: Boolean) {
        val cfg = _uiState.value.config
        val currentMatrix = _uiState.value.matrix
        val nextMatrix = if (symmetric) {
            ParticlePresets.symmetrizeMatrix(currentMatrix, cfg.speciesCount)
        } else {
            currentMatrix
        }
        val nextConfig = cfg.copy(symmetricMatrix = symmetric)
        engine.setMatrix(nextMatrix, cfg.speciesCount)
        engine.updateConfig(nextConfig)
        _uiState.update { it.copy(config = nextConfig, matrix = nextMatrix, activePresetId = null) }
    }

    fun selectMatrixCell(row: Int, col: Int) {
        _uiState.update { it.copy(selectedCellRow = row, selectedCellCol = col) }
    }

    fun updateMatrixCell(row: Int, col: Int, value: Float) {
        val state = _uiState.value
        val s = state.config.speciesCount
        if (row !in 0 until s || col !in 0 until s) return
        val snapped = ((value * 20f).roundToInt() / 20f).coerceIn(-1f, 1f)
        val mutable = state.matrix.toMutableList()
        if (mutable.size != s * s) return
        mutable[row * s + col] = snapped
        if (state.config.symmetricMatrix) {
            mutable[col * s + row] = snapped
        }
        engine.setMatrix(mutable, s)
        _uiState.update { it.copy(matrix = mutable, activePresetId = null) }
    }

    fun setSpeciesCount(count: Int) {
        val clamped = count.coerceIn(2, ParticleEngine.MAX_SPECIES)
        val state = _uiState.value
        val oldCount = state.config.speciesCount
        if (clamped == oldCount) return
        val resized = ParticlePresets.resizeMatrix(
            current = state.matrix,
            oldCount = oldCount,
            newCount = clamped,
            symmetric = state.config.symmetricMatrix,
        )
        val nextConfig = state.config.copy(speciesCount = clamped)
        engine.setMatrix(resized, clamped)
        engine.updateConfig(nextConfig)
        _uiState.update {
            it.copy(
                config = nextConfig,
                matrix = resized,
                selectedCellRow = it.selectedCellRow.coerceAtMost(clamped - 1),
                selectedCellCol = it.selectedCellCol.coerceAtMost(clamped - 1),
                activePresetId = null,
            )
        }
    }

    fun setParticleCount(count: Int) {
        val clamped = (count / 50 * 50).coerceIn(100, ParticleEngine.MAX_PARTICLES)
        updateConfig { it.copy(particleCount = clamped) }
    }

    fun setRMax(rMax: Float) {
        updateConfig { it.copy(rMax = rMax.coerceIn(45f, 220f)) }
    }

    fun setBeta(beta: Float) {
        updateConfig { it.copy(beta = beta.coerceIn(0.05f, 0.75f)) }
    }

    fun setForceFactor(forceFactor: Float) {
        updateConfig { it.copy(forceFactor = forceFactor.coerceIn(1f, 35f)) }
    }

    fun setFrictionHalfLife(halfLife: Float) {
        updateConfig { it.copy(frictionHalfLife = halfLife.coerceIn(0.005f, 0.20f)) }
    }

    fun setTimeScale(scale: Float) {
        updateConfig { it.copy(timeScale = scale.coerceIn(0.1f, 2.5f)) }
    }

    fun setBoundaryMode(mode: BoundaryMode) {
        updateConfig { it.copy(boundaryMode = mode) }
    }

    fun toggleTrails() {
        updateConfig { it.copy(trailsEnabled = !it.trailsEnabled) }
    }

    fun setTrailPersistence(persistence: Float) {
        updateConfig { it.copy(trailPersistence = persistence.coerceIn(0.40f, 0.96f)) }
    }

    fun toggleGlow() {
        updateConfig { it.copy(glowEnabled = !it.glowEnabled) }
    }

    fun setParticleRadius(radius: Float) {
        updateConfig { it.copy(particleRadius = radius.coerceIn(2.0f, 9.0f)) }
    }

    fun toggleCrowdRepulsion() {
        updateConfig { it.copy(crowdRepulsionEnabled = !it.crowdRepulsionEnabled) }
    }

    fun setCrowdThreshold(threshold: Int) {
        updateConfig { it.copy(crowdThreshold = threshold.coerceIn(4, 60)) }
    }

    fun setCrowdStrength(strength: Float) {
        updateConfig { it.copy(crowdStrength = strength.coerceIn(0.2f, 5.0f)) }
    }

    fun setCrowdRadiusFactor(factor: Float) {
        updateConfig { it.copy(crowdRadiusFactor = factor.coerceIn(0.25f, 1.0f)) }
    }

    fun setWorldScale(scale: Float) {
        val clamped = ((scale * 10f).roundToInt() / 10f).coerceIn(0.5f, 3.0f)
        updateConfig { it.copy(worldScale = clamped) }
        applyWorldBounds(clamped)
    }

    fun setSpeciesColor(speciesIndex: Int, color: Color) {
        _uiState.update { state ->
            if (speciesIndex !in state.speciesColors.indices) return@update state
            val updated = state.speciesColors.toMutableList()
            updated[speciesIndex] = color
            state.copy(speciesColors = updated)
        }
    }

    fun resetSpeciesColors() {
        _uiState.update { it.copy(speciesColors = SpeciesPalette) }
    }

    private fun updateConfig(transform: (SimulationConfig) -> SimulationConfig) {
        val next = transform(_uiState.value.config)
        engine.updateConfig(next)
        _uiState.update { it.copy(config = next) }
    }
}
