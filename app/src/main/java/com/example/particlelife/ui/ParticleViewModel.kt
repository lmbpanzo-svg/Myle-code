package com.example.particlelife.ui

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.particlelife.data.ParticlePresets
import com.example.particlelife.data.PresetStorage
import com.example.particlelife.engine.ParticleEngine
import com.example.particlelife.engine.RenderSnapshot
import com.example.particlelife.model.ActiveSheet
import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.MatrixEditMode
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
import kotlin.math.min
import kotlin.math.roundToInt

class ParticleViewModel(application: Application) : AndroidViewModel(application) {

    val engine = ParticleEngine()
    private val presetStorage = PresetStorage(application.applicationContext)

    private var customPresets: List<MatrixPreset> = presetStorage.loadCustomPresets()
    private var removedBuiltInIds: Set<String> = presetStorage.loadRemovedBuiltInIds()

    private val _uiState = MutableStateFlow(
        ParticleLifeUiState(presets = buildCombinedPresets()),
    )
    val uiState: StateFlow<ParticleLifeUiState> = _uiState.asStateFlow()

    private var viewportWidthPx: Float = 1000f
    private var viewportHeightPx: Float = 1600f

    init {
        val initialPreset = _uiState.value.presets.firstOrNull() ?: ParticlePresets.all.first()
        applyPreset(initialPreset)
        startSimulationLoop()
    }

    private fun buildCombinedPresets(): List<MatrixPreset> =
        ParticlePresets.all.filter { it.id !in removedBuiltInIds } + customPresets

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
                            state.copy(
                                config = state.config.copy(particleCount = newCount),
                                gpuSyncVersion = state.gpuSyncVersion + 1L,
                            )
                        } else state
                    }
                }

                val curState = _uiState.value
                val playing = curState.isPlaying
                if (!playing || curState.gpuActive) {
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

    private fun applyWorldBounds(worldScale: Float, rescalePositions: Boolean = true) {
        val maxScale = if (_uiState.value.config.pcModeEnabled) {
            ParticleEngine.MAX_WORLD_SCALE_PC
        } else {
            ParticleEngine.MAX_WORLD_SCALE_STANDARD
        }
        val safeScale = worldScale.coerceIn(0.5f, maxScale)
        val w = viewportWidthPx.coerceAtLeast(1f)
        val h = viewportHeightPx.coerceAtLeast(1f)
        val minWorld = 1000f * safeScale
        val normalizedW: Float
        val normalizedH: Float
        if (w >= h) {
            val aspect = (w / h).coerceIn(1f, 3.2f)
            normalizedH = minWorld
            normalizedW = minWorld * aspect
        } else {
            val aspect = (h / w).coerceIn(1f, 3.2f)
            normalizedW = minWorld
            normalizedH = minWorld * aspect
        }
        engine.setWorldBounds(normalizedW, normalizedH, rescalePositions = rescalePositions)
        engine.touchRadius = engine.effectiveTouchRadiusWorld()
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
        _uiState.update {
            it.copy(
                activeTool = tool,
                brushSettingsOpen = if (tool == TouchTool.PAN_ZOOM) false else it.brushSettingsOpen,
            )
        }
    }

    fun toggleBrushSettings() {
        _uiState.update { state ->
            val nextOpen = !state.brushSettingsOpen
            val nextTool = if (!nextOpen) TouchTool.PAN_ZOOM else state.activeTool
            if (!nextOpen) engine.touchTool = TouchTool.PAN_ZOOM
            state.copy(brushSettingsOpen = nextOpen, activeTool = nextTool)
        }
    }

    fun closeBrushSettings() {
        engine.touchTool = TouchTool.PAN_ZOOM
        _uiState.update { it.copy(brushSettingsOpen = false, activeTool = TouchTool.PAN_ZOOM) }
    }

    fun setBrushRadius(radius: Float) {
        val safe = radius.coerceIn(30f, 360f)
        val maxScale = if (_uiState.value.config.pcModeEnabled) {
            ParticleEngine.MAX_WORLD_SCALE_PC
        } else {
            ParticleEngine.MAX_WORLD_SCALE_STANDARD
        }
        val safeScale = _uiState.value.config.worldScale.coerceIn(0.5f, maxScale)
        updateConfig { it.copy(brushRadius = safe) }
        engine.touchRadius = engine.effectiveTouchRadiusWorld()
    }

    fun setSpawnSpeciesIndex(speciesIndex: Int) {
        val sCount = _uiState.value.config.speciesCount.coerceIn(1, ParticleEngine.MAX_SPECIES)
        val clamped = if (speciesIndex in 0 until sCount) speciesIndex else -1
        updateConfig { it.copy(spawnSpeciesIndex = clamped) }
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
                state.copy(
                    config = state.config.copy(particleCount = newCount),
                    gpuSyncVersion = state.gpuSyncVersion + 1L,
                )
            } else state
        }
    }

    fun updateCamera(zoom: Float, panX: Float, panY: Float) {
        val pc = _uiState.value.config.pcModeEnabled
        val minZoom = if (pc) 0.15f else 0.5f
        val maxZoom = if (pc) 16.0f else 6.0f
        val clampedZoom = zoom.coerceIn(minZoom, maxZoom)
        engine.cameraZoom = clampedZoom
        engine.touchRadius = engine.effectiveTouchRadiusWorld()
        _uiState.update {
            it.copy(
                cameraZoom = clampedZoom,
                cameraPanX = panX,
                cameraPanY = panY,
            )
        }
    }

    fun resetCamera() {
        engine.cameraZoom = 1f
        engine.touchRadius = engine.effectiveTouchRadiusWorld()
        _uiState.update { it.copy(cameraZoom = 1f, cameraPanX = 0f, cameraPanY = 0f) }
    }

    fun respawnParticles(pattern: SpawnPattern = _uiState.value.config.spawnPattern) {
        updateConfig { it.copy(spawnPattern = pattern) }
        engine.respawnParticles(pattern)
        _uiState.update { it.copy(gpuSyncVersion = it.gpuSyncVersion + 1L) }
    }

    fun toggleGpuMode() {
        setGpuModeEnabled(!_uiState.value.gpuModeEnabled)
    }

    fun setGpuModeEnabled(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                gpuModeEnabled = enabled,
                gpuActive = if (enabled) state.gpuActive else false,
                gpuStatusNote = if (enabled) "Starting GLES 3.1…" else "",
                gpuSyncVersion = state.gpuSyncVersion + 1L,
            )
        }
    }

    fun reportGpuUnsupported() {
        _uiState.update { state ->
            state.copy(
                gpuModeEnabled = false,
                gpuActive = false,
                gpuStatusNote = "OpenGL ES 3.1 not supported — using CPU",
            )
        }
    }

    fun updateGpuStatus(active: Boolean, fps: Int, note: String) {
        _uiState.update { state ->
            val effectiveActive = active && state.gpuModeEnabled
            val keepNote = state.gpuModeEnabled ||
                note.contains("not supported", ignoreCase = true) ||
                note.contains("fail", ignoreCase = true) ||
                note.contains("error", ignoreCase = true)
            state.copy(
                gpuActive = effectiveActive,
                fps = if (effectiveActive && fps > 0) fps else state.fps,
                gpuStatusNote = if (keepNote) note else "",
            )
        }
    }

    fun applyPreset(preset: MatrixPreset) {
        val maxScale = if (_uiState.value.config.pcModeEnabled) {
            ParticleEngine.MAX_WORLD_SCALE_PC
        } else {
            ParticleEngine.MAX_WORLD_SCALE_STANDARD
        }
        val safeRMax = preset.rMax.coerceIn(45f, 220f)
        val safeRMin = preset.rMin.coerceIn(5f, (safeRMax * 0.85f).coerceAtLeast(10f))
        val safeScale = preset.worldScale.coerceIn(0.5f, maxScale)
        val curSpawnSp = _uiState.value.config.spawnSpeciesIndex
        val newConfig = _uiState.value.config.copy(
            speciesCount = preset.speciesCount,
            particleCount = preset.particleCount,
            rMax = safeRMax,
            rMin = safeRMin,
            beta = (safeRMin / safeRMax).coerceIn(0.05f, 0.85f),
            forceFactor = preset.forceFactor,
            frictionHalfLife = preset.frictionHalfLife,
            spawnPattern = preset.spawnPattern,
            boundaryMode = preset.boundaryMode,
            symmetricMatrix = preset.symmetric,
            worldScale = safeScale,
            spawnSpeciesIndex = if (curSpawnSp in 0 until preset.speciesCount) curSpawnSp else -1,
        )
        val expectedLen = preset.speciesCount * preset.speciesCount
        val maxMat = preset.maxRadiusMatrix?.takeIf { it.size == expectedLen }
            ?: ParticlePresets.uniformMatrix(preset.speciesCount, safeRMax)
        val minMat = preset.minRadiusMatrix?.takeIf { it.size == expectedLen }
            ?: ParticlePresets.uniformMatrix(preset.speciesCount, safeRMin)
        val nextColors = preset.speciesColorArgbs?.let { argbs ->
            SpeciesPalette.mapIndexed { idx, fallback ->
                argbs.getOrNull(idx)?.let(::Color) ?: fallback
            }
        } ?: _uiState.value.speciesColors

        engine.setMatrix(preset.matrix, preset.speciesCount)
        engine.setMaxRadiusMatrix(maxMat, preset.speciesCount)
        engine.setMinRadiusMatrix(minMat, preset.speciesCount)
        engine.updateConfig(newConfig, respawnIfCountChanged = false)
        applyWorldBounds(safeScale)
        engine.respawnParticles(preset.spawnPattern)
        _uiState.update {
            it.copy(
                config = newConfig,
                matrix = preset.matrix,
                maxRadiusMatrix = maxMat,
                minRadiusMatrix = minMat,
                speciesColors = nextColors,
                activePresetId = preset.id,
                selectedCellRow = 0,
                gpuSyncVersion = it.gpuSyncVersion + 1L,
                selectedCellCol = 1.coerceAtMost(preset.speciesCount - 1),
            )
        }
    }

    fun saveCustomPreset(name: String): MatrixPreset {
        val state = _uiState.value
        val cfg = state.config
        val trimmed = name.trim().ifEmpty { "Custom ${customPresets.size + 1}" }
        val preset = MatrixPreset(
            id = "custom_${System.currentTimeMillis()}",
            name = trimmed,
            subtitle = "Custom matrix & radius rules (${cfg.speciesCount} species)",
            tag = "Custom • ${cfg.speciesCount}sp",
            speciesCount = cfg.speciesCount,
            particleCount = cfg.particleCount,
            rMax = cfg.rMax,
            rMin = cfg.rMin,
            beta = cfg.beta,
            forceFactor = cfg.forceFactor,
            frictionHalfLife = cfg.frictionHalfLife,
            spawnPattern = cfg.spawnPattern,
            boundaryMode = cfg.boundaryMode,
            symmetric = cfg.symmetricMatrix,
            matrix = state.matrix.toList(),
            maxRadiusMatrix = state.maxRadiusMatrix.toList(),
            minRadiusMatrix = state.minRadiusMatrix.toList(),
            worldScale = cfg.worldScale,
            speciesColorArgbs = state.speciesColors.map { it.toArgb() },
            isCustom = true,
        )
        customPresets = customPresets + preset
        presetStorage.saveCustomPresets(customPresets)
        _uiState.update {
            it.copy(
                presets = buildCombinedPresets(),
                activePresetId = preset.id,
            )
        }
        return preset
    }

    fun removePreset(presetId: String) {
        val isCustom = customPresets.any { it.id == presetId }
        if (isCustom) {
            customPresets = customPresets.filterNot { it.id == presetId }
            presetStorage.saveCustomPresets(customPresets)
        } else {
            removedBuiltInIds = removedBuiltInIds + presetId
            presetStorage.saveRemovedBuiltInIds(removedBuiltInIds)
        }
        _uiState.update {
            it.copy(
                presets = buildCombinedPresets(),
                activePresetId = if (it.activePresetId == presetId) null else it.activePresetId,
            )
        }
    }

    fun restoreDefaultPresets() {
        removedBuiltInIds = emptySet()
        presetStorage.saveRemovedBuiltInIds(removedBuiltInIds)
        _uiState.update { it.copy(presets = buildCombinedPresets()) }
    }

    fun hasRemovedBuiltIns(): Boolean = removedBuiltInIds.isNotEmpty()

    fun setMatrixEditMode(mode: MatrixEditMode) {
        _uiState.update { it.copy(matrixEditMode = mode) }
    }

    fun randomizeMatrix() {
        val state = _uiState.value
        val cfg = state.config
        val newMatrix = ParticlePresets.randomMatrix(
            speciesCount = cfg.speciesCount,
            symmetric = cfg.symmetricMatrix,
            minVal = cfg.randomForceMin,
            maxVal = cfg.randomForceMax,
        )
        engine.setMatrix(newMatrix, cfg.speciesCount)
        if (cfg.randomizeRadiiWithRules) {
            val nextMax = ParticlePresets.randomRadiusMatrix(
                speciesCount = cfg.speciesCount,
                minVal = cfg.randomRMaxMin,
                maxVal = cfg.randomRMaxMax,
                symmetric = cfg.symmetricMatrix,
            )
            val rawMin = ParticlePresets.randomRadiusMatrix(
                speciesCount = cfg.speciesCount,
                minVal = cfg.randomRMinMin,
                maxVal = cfg.randomRMinMax,
                symmetric = cfg.symmetricMatrix,
            )
            val nextMin = rawMin.mapIndexed { idx, minVal ->
                val maxVal = nextMax.getOrElse(idx) { cfg.rMax }
                minVal.coerceAtMost((maxVal * 0.85f).coerceAtLeast(10f))
            }
            engine.setMaxRadiusMatrix(nextMax, cfg.speciesCount)
            engine.setMinRadiusMatrix(nextMin, cfg.speciesCount)
            _uiState.update {
                it.copy(
                    matrix = newMatrix,
                    maxRadiusMatrix = nextMax,
                    minRadiusMatrix = nextMin,
                    activePresetId = null,
                )
            }
        } else {
            _uiState.update { it.copy(matrix = newMatrix, activePresetId = null) }
        }
    }

    fun randomizeActiveMatrix() {
        val state = _uiState.value
        val cfg = state.config
        when (state.matrixEditMode) {
            MatrixEditMode.FORCE -> randomizeMatrix()
            MatrixEditMode.MAX_RADIUS -> {
                val nextMax = ParticlePresets.randomRadiusMatrix(
                    speciesCount = cfg.speciesCount,
                    minVal = cfg.randomRMaxMin,
                    maxVal = cfg.randomRMaxMax,
                    symmetric = cfg.symmetricMatrix,
                )
                val nextMin = state.minRadiusMatrix.mapIndexed { idx, minVal ->
                    val maxVal = nextMax.getOrElse(idx) { cfg.rMax }
                    minVal.coerceAtMost((maxVal * 0.85f).coerceAtLeast(10f))
                }
                engine.setMaxRadiusMatrix(nextMax, cfg.speciesCount)
                engine.setMinRadiusMatrix(nextMin, cfg.speciesCount)
                _uiState.update {
                    it.copy(maxRadiusMatrix = nextMax, minRadiusMatrix = nextMin, activePresetId = null)
                }
            }
            MatrixEditMode.MIN_RADIUS -> {
                val rawMin = ParticlePresets.randomRadiusMatrix(
                    speciesCount = cfg.speciesCount,
                    minVal = cfg.randomRMinMin,
                    maxVal = cfg.randomRMinMax,
                    symmetric = cfg.symmetricMatrix,
                )
                val nextMin = rawMin.mapIndexed { idx, minVal ->
                    val maxVal = state.maxRadiusMatrix.getOrElse(idx) { cfg.rMax }
                    minVal.coerceAtMost((maxVal * 0.85f).coerceAtLeast(10f))
                }
                engine.setMinRadiusMatrix(nextMin, cfg.speciesCount)
                _uiState.update { it.copy(minRadiusMatrix = nextMin, activePresetId = null) }
            }
        }
    }

    fun setRandomForceRange(minVal: Float, maxVal: Float) {
        val lo = ((minVal * 20f).roundToInt() / 20f).coerceIn(-1f, 1f)
        val hi = ((maxVal * 20f).roundToInt() / 20f).coerceIn(lo, 1f)
        updateConfig { it.copy(randomForceMin = lo, randomForceMax = hi) }
    }

    fun setRandomRMaxRange(minVal: Float, maxVal: Float) {
        val lo = minVal.roundToInt().toFloat().coerceIn(30f, 240f)
        val hi = maxVal.roundToInt().toFloat().coerceIn(lo, 240f)
        updateConfig { it.copy(randomRMaxMin = lo, randomRMaxMax = hi) }
    }

    fun setRandomRMinRange(minVal: Float, maxVal: Float) {
        val lo = minVal.roundToInt().toFloat().coerceIn(5f, 180f)
        val hi = maxVal.roundToInt().toFloat().coerceIn(lo, 180f)
        updateConfig { it.copy(randomRMinMin = lo, randomRMinMax = hi) }
    }

    fun toggleRandomizeRadiiWithRules() {
        updateConfig { it.copy(randomizeRadiiWithRules = !it.randomizeRadiiWithRules) }
    }

    fun resetRandomizerLimits() {
        updateConfig {
            it.copy(
                randomForceMin = -1.0f,
                randomForceMax = 1.0f,
                randomRMaxMin = 55f,
                randomRMaxMax = 210f,
                randomRMinMin = 10f,
                randomRMinMax = 85f,
                randomizeRadiiWithRules = false,
            )
        }
    }

    fun resetActiveRadiusMatrixToGlobal() {
        val state = _uiState.value
        val cfg = state.config
        when (state.matrixEditMode) {
            MatrixEditMode.MAX_RADIUS -> {
                val nextMax = ParticlePresets.uniformMatrix(cfg.speciesCount, cfg.rMax)
                val nextMin = state.minRadiusMatrix.map { it.coerceAtMost((cfg.rMax * 0.85f).coerceAtLeast(10f)) }
                engine.setMaxRadiusMatrix(nextMax, cfg.speciesCount)
                engine.setMinRadiusMatrix(nextMin, cfg.speciesCount)
                _uiState.update {
                    it.copy(maxRadiusMatrix = nextMax, minRadiusMatrix = nextMin, activePresetId = null)
                }
            }
            MatrixEditMode.MIN_RADIUS -> {
                val nextMin = state.maxRadiusMatrix.map { maxVal ->
                    cfg.rMin.coerceIn(5f, (maxVal * 0.85f).coerceAtLeast(10f))
                }
                engine.setMinRadiusMatrix(nextMin, cfg.speciesCount)
                _uiState.update { it.copy(minRadiusMatrix = nextMin, activePresetId = null) }
            }
            MatrixEditMode.FORCE -> zeroMatrix()
        }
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
        val state = _uiState.value
        val cfg = state.config
        val s = cfg.speciesCount
        val nextMatrix = if (symmetric) ParticlePresets.symmetrizeMatrix(state.matrix, s) else state.matrix
        val nextMax = if (symmetric) symmetrizeFloatMatrix(state.maxRadiusMatrix, s) else state.maxRadiusMatrix
        val nextMin = if (symmetric) symmetrizeFloatMatrix(state.minRadiusMatrix, s) else state.minRadiusMatrix
        val nextConfig = cfg.copy(symmetricMatrix = symmetric)
        engine.setMatrix(nextMatrix, s)
        engine.setMaxRadiusMatrix(nextMax, s)
        engine.setMinRadiusMatrix(nextMin, s)
        engine.updateConfig(nextConfig)
        _uiState.update {
            it.copy(
                config = nextConfig,
                matrix = nextMatrix,
                maxRadiusMatrix = nextMax,
                minRadiusMatrix = nextMin,
                activePresetId = null,
            )
        }
    }

    private fun symmetrizeFloatMatrix(mat: List<Float>, s: Int): List<Float> {
        if (mat.size != s * s) return mat
        val arr = mat.toFloatArray()
        for (i in 0 until s) {
            for (j in i + 1 until s) {
                val avg = ((arr[i * s + j] + arr[j * s + i]) * 0.5f).roundToInt().toFloat()
                arr[i * s + j] = avg
                arr[j * s + i] = avg
            }
        }
        return arr.toList()
    }

    fun selectMatrixCell(row: Int, col: Int) {
        _uiState.update { it.copy(selectedCellRow = row, selectedCellCol = col) }
    }

    fun updateMatrixCell(row: Int, col: Int, value: Float) {
        val state = _uiState.value
        val s = state.config.speciesCount
        if (row !in 0 until s || col !in 0 until s) return
        val idx = row * s + col
        val symIdx = col * s + row
        val symmetric = state.config.symmetricMatrix

        when (state.matrixEditMode) {
            MatrixEditMode.FORCE -> {
                val snapped = ((value * 20f).roundToInt() / 20f).coerceIn(-1f, 1f)
                val mutable = state.matrix.toMutableList()
                if (mutable.size != s * s) return
                mutable[idx] = snapped
                if (symmetric) mutable[symIdx] = snapped
                engine.setMatrix(mutable, s)
                _uiState.update { it.copy(matrix = mutable, activePresetId = null) }
            }
            MatrixEditMode.MAX_RADIUS -> {
                val snapped = value.roundToInt().toFloat().coerceIn(30f, 240f)
                val mutableMax = state.maxRadiusMatrix.toMutableList()
                val mutableMin = state.minRadiusMatrix.toMutableList()
                if (mutableMax.size != s * s || mutableMin.size != s * s) return
                mutableMax[idx] = snapped
                mutableMin[idx] = mutableMin[idx].coerceAtMost((snapped * 0.85f).coerceAtLeast(10f))
                if (symmetric) {
                    mutableMax[symIdx] = snapped
                    mutableMin[symIdx] = mutableMin[symIdx].coerceAtMost((snapped * 0.85f).coerceAtLeast(10f))
                }
                engine.setMaxRadiusMatrix(mutableMax, s)
                engine.setMinRadiusMatrix(mutableMin, s)
                _uiState.update {
                    it.copy(maxRadiusMatrix = mutableMax, minRadiusMatrix = mutableMin, activePresetId = null)
                }
            }
            MatrixEditMode.MIN_RADIUS -> {
                val mutableMax = state.maxRadiusMatrix
                val mutableMin = state.minRadiusMatrix.toMutableList()
                if (mutableMax.size != s * s || mutableMin.size != s * s) return
                val cap = (mutableMax[idx] * 0.85f).coerceAtLeast(10f)
                val snapped = value.roundToInt().toFloat().coerceIn(5f, cap)
                mutableMin[idx] = snapped
                if (symmetric) {
                    val symCap = (mutableMax[symIdx] * 0.85f).coerceAtLeast(10f)
                    mutableMin[symIdx] = snapped.coerceAtMost(symCap)
                }
                engine.setMinRadiusMatrix(mutableMin, s)
                _uiState.update { it.copy(minRadiusMatrix = mutableMin, activePresetId = null) }
            }
        }
    }

    fun setSpeciesCount(count: Int) {
        val clamped = count.coerceIn(1, ParticleEngine.MAX_SPECIES)
        val state = _uiState.value
        val oldCount = state.config.speciesCount
        if (clamped == oldCount) return
        val resizedForce = ParticlePresets.resizeMatrix(
            current = state.matrix,
            oldCount = oldCount,
            newCount = clamped,
            symmetric = state.config.symmetricMatrix,
        )
        val resizedMax = ParticlePresets.resizeRadiusMatrix(
            current = state.maxRadiusMatrix,
            oldCount = oldCount,
            newCount = clamped,
            defaultValue = state.config.rMax,
            symmetric = state.config.symmetricMatrix,
        )
        val resizedMin = ParticlePresets.resizeRadiusMatrix(
            current = state.minRadiusMatrix,
            oldCount = oldCount,
            newCount = clamped,
            defaultValue = state.config.rMin,
            symmetric = state.config.symmetricMatrix,
        )
        val nextSpawnSp = if (state.config.spawnSpeciesIndex in 0 until clamped) state.config.spawnSpeciesIndex else -1
        val nextConfig = state.config.copy(speciesCount = clamped, spawnSpeciesIndex = nextSpawnSp)
        engine.setMatrix(resizedForce, clamped)
        engine.setMaxRadiusMatrix(resizedMax, clamped)
        engine.setMinRadiusMatrix(resizedMin, clamped)
        engine.updateConfig(nextConfig)
        _uiState.update {
            it.copy(
                config = nextConfig,
                matrix = resizedForce,
                maxRadiusMatrix = resizedMax,
                minRadiusMatrix = resizedMin,
                selectedCellRow = it.selectedCellRow.coerceAtMost(clamped - 1),
                selectedCellCol = it.selectedCellCol.coerceAtMost(clamped - 1),
                activePresetId = null,
                gpuSyncVersion = it.gpuSyncVersion + 1L,
            )
        }
    }

    fun setParticleCount(count: Int) {
        val pc = _uiState.value.config.pcModeEnabled
        val maxParticles = if (pc) ParticleEngine.PC_MAX_PARTICLES else ParticleEngine.MAX_PARTICLES
        val snapped = when {
            count > 50_000 -> (count / 2500) * 2500
            count > 4_000 -> (count / 500) * 500
            else -> (count / 50) * 50
        }.coerceIn(100, maxParticles)
        updateConfig { it.copy(particleCount = snapped) }
        _uiState.update { it.copy(gpuSyncVersion = it.gpuSyncVersion + 1L) }
    }

    fun setPcModeEnabled(enabled: Boolean) {
        val state = _uiState.value
        val nextCount = if (enabled) {
            state.config.particleCount
        } else {
            state.config.particleCount.coerceAtMost(ParticleEngine.MAX_PARTICLES)
        }
        val nextScale = if (enabled) {
            state.config.worldScale
        } else {
            state.config.worldScale.coerceAtMost(ParticleEngine.MAX_WORLD_SCALE_STANDARD)
        }
        val nextConfig = state.config.copy(
            pcModeEnabled = enabled,
            particleCount = nextCount,
            worldScale = nextScale,
        )
        engine.updateConfig(nextConfig)
        applyWorldBounds(nextScale, rescalePositions = false)
        val clampedZoom = if (enabled) {
            state.cameraZoom
        } else {
            state.cameraZoom.coerceIn(0.5f, 6.0f)
        }
        engine.cameraZoom = clampedZoom
        _uiState.update {
            it.copy(
                config = nextConfig,
                cameraZoom = clampedZoom,
                gpuModeEnabled = if (enabled) true else it.gpuModeEnabled,
                gpuActive = if (enabled || it.gpuModeEnabled) it.gpuActive else false,
                gpuStatusNote = if (enabled || it.gpuModeEnabled) it.gpuStatusNote else "",
                gpuSyncVersion = it.gpuSyncVersion + 1L,
            )
        }
    }

    fun setRMax(rMax: Float) {
        val safeMax = rMax.coerceIn(45f, 220f)
        val state = _uiState.value
        val safeMin = min(state.config.rMin, safeMax * 0.85f).coerceAtLeast(5f)
        val nextBeta = (safeMin / safeMax).coerceIn(0.05f, 0.85f)
        val s = state.config.speciesCount
        val uniformMax = ParticlePresets.uniformMatrix(s, safeMax)
        val clampedMin = state.minRadiusMatrix.map { it.coerceAtMost((safeMax * 0.85f).coerceAtLeast(10f)) }
        engine.setMaxRadiusMatrix(uniformMax, s)
        engine.setMinRadiusMatrix(clampedMin, s)
        val nextCfg = state.config.copy(rMax = safeMax, rMin = safeMin, beta = nextBeta)
        engine.updateConfig(nextCfg)
        _uiState.update {
            it.copy(
                config = nextCfg,
                maxRadiusMatrix = uniformMax,
                minRadiusMatrix = clampedMin,
                activePresetId = null,
            )
        }
    }

    fun setRMin(rMin: Float) {
        val state = _uiState.value
        val safeMax = state.config.rMax.coerceIn(45f, 220f)
        val maxAllowed = (safeMax * 0.85f).coerceAtLeast(10f)
        val safeMin = rMin.coerceIn(5f, maxAllowed)
        val nextBeta = (safeMin / safeMax).coerceIn(0.05f, 0.85f)
        val s = state.config.speciesCount
        val nextMinMatrix = state.maxRadiusMatrix.map { pairMax ->
            safeMin.coerceAtMost((pairMax * 0.85f).coerceAtLeast(10f))
        }
        engine.setMinRadiusMatrix(nextMinMatrix, s)
        val nextCfg = state.config.copy(rMin = safeMin, beta = nextBeta)
        engine.updateConfig(nextCfg)
        _uiState.update {
            it.copy(
                config = nextCfg,
                minRadiusMatrix = nextMinMatrix,
                activePresetId = null,
            )
        }
    }

    fun setBeta(beta: Float) {
        val safeBeta = beta.coerceIn(0.05f, 0.75f)
        val state = _uiState.value
        val safeMin = (state.config.rMax * safeBeta).coerceIn(5f, (state.config.rMax * 0.85f).coerceAtLeast(10f))
        val s = state.config.speciesCount
        val nextMinMatrix = state.maxRadiusMatrix.map { pairMax ->
            safeMin.coerceAtMost((pairMax * 0.85f).coerceAtLeast(10f))
        }
        engine.setMinRadiusMatrix(nextMinMatrix, s)
        val nextCfg = state.config.copy(beta = safeBeta, rMin = safeMin)
        engine.updateConfig(nextCfg)
        _uiState.update {
            it.copy(
                config = nextCfg,
                minRadiusMatrix = nextMinMatrix,
                activePresetId = null,
            )
        }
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

    fun toggleWrapGhosts() {
        updateConfig { it.copy(wrapGhostsEnabled = !it.wrapGhostsEnabled) }
    }

    fun setWrapGhostSaturation(saturation: Float) {
        updateConfig { it.copy(wrapGhostSaturation = saturation.coerceIn(0.0f, 1.0f)) }
    }

    fun setWrapGhostBrightness(brightness: Float) {
        updateConfig { it.copy(wrapGhostBrightness = brightness.coerceIn(0.20f, 1.0f)) }
    }

    fun setWrapGhostFadeFraction(fraction: Float) {
        updateConfig { it.copy(wrapGhostFadeFraction = fraction.coerceIn(0.15f, 1.0f)) }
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
        val maxScale = if (_uiState.value.config.pcModeEnabled) {
            ParticleEngine.MAX_WORLD_SCALE_PC
        } else {
            ParticleEngine.MAX_WORLD_SCALE_STANDARD
        }
        val clamped = ((scale * 10f).roundToInt() / 10f).coerceIn(0.5f, maxScale)
        updateConfig { it.copy(worldScale = clamped) }
        applyWorldBounds(clamped, rescalePositions = false)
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
