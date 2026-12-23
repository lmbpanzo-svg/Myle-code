package com.example.particlelife.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SpeciesPalette

enum class BoundaryMode(val label: String) {
    WRAP("Wraparound"),
    BOUNCE("Bounce Walls"),
}

enum class SpawnPattern(val label: String) {
    UNIFORM("Uniform"),
    RING("Ring"),
    CLUSTERS("Clusters"),
    BIG_BANG("Big Bang"),
    SPIRAL("Spiral"),
}

enum class TouchTool(val label: String) {
    ATTRACT("Attract"),
    REPEL("Repel"),
    VORTEX("Vortex"),
    SPAWN("Add"),
    PAN_ZOOM("Pan"),
}

enum class ActiveSheet {
    NONE,
    MATRIX,
    PHYSICS,
    PRESETS,
}

enum class MatrixEditMode(val label: String) {
    FORCE("Force"),
    MAX_RADIUS("Max R"),
    MIN_RADIUS("Min R"),
}

@Immutable
data class SimulationConfig(
    val particleCount: Int = 850,
    val speciesCount: Int = 6,
    val rMax: Float = 115f,
    val rMin: Float = 34.5f,
    val beta: Float = 0.30f,
    val forceFactor: Float = 12.0f,
    val frictionHalfLife: Float = 0.045f,
    val timeScale: Float = 1.0f,
    val boundaryMode: BoundaryMode = BoundaryMode.WRAP,
    val wrapGhostsEnabled: Boolean = true,
    val wrapGhostSaturation: Float = 0.60f,
    val wrapGhostBrightness: Float = 0.68f,
    val wrapGhostFadeFraction: Float = 0.45f,
    val spawnPattern: SpawnPattern = SpawnPattern.UNIFORM,
    val trailsEnabled: Boolean = false,
    val trailPersistence: Float = 0.80f,
    val glowEnabled: Boolean = true,
    val particleRadius: Float = 4.2f,
    val symmetricMatrix: Boolean = false,
    val crowdRepulsionEnabled: Boolean = true,
    val crowdThreshold: Int = 18,
    val crowdStrength: Float = 1.6f,
    val crowdRadiusFactor: Float = 0.65f,
    val worldScale: Float = 1.0f,
    val brushRadius: Float = 170f,
    val spawnSpeciesIndex: Int = -1,
    val randomForceMin: Float = -1.0f,
    val randomForceMax: Float = 1.0f,
    val randomRMaxMin: Float = 55f,
    val randomRMaxMax: Float = 210f,
    val randomRMinMin: Float = 10f,
    val randomRMinMax: Float = 85f,
    val randomizeRadiiWithRules: Boolean = false,
    val pcModeEnabled: Boolean = false,
)

@Immutable
data class MatrixPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val tag: String,
    val speciesCount: Int,
    val particleCount: Int,
    val rMax: Float,
    val beta: Float,
    val rMin: Float = (rMax * beta).coerceIn(5f, rMax * 0.85f),
    val forceFactor: Float,
    val frictionHalfLife: Float,
    val spawnPattern: SpawnPattern,
    val boundaryMode: BoundaryMode,
    val symmetric: Boolean,
    val matrix: List<Float>,
    val maxRadiusMatrix: List<Float>? = null,
    val minRadiusMatrix: List<Float>? = null,
    val worldScale: Float = 1.0f,
    val speciesColorArgbs: List<Int>? = null,
    val isCustom: Boolean = false,
)

@Immutable
data class ParticleLifeUiState(
    val config: SimulationConfig = SimulationConfig(),
    val matrix: List<Float> = emptyList(),
    val maxRadiusMatrix: List<Float> = emptyList(),
    val minRadiusMatrix: List<Float> = emptyList(),
    val matrixEditMode: MatrixEditMode = MatrixEditMode.FORCE,
    val presets: List<MatrixPreset> = emptyList(),
    val speciesColors: List<Color> = SpeciesPalette,
    val isPlaying: Boolean = true,
    val activeTool: TouchTool = TouchTool.ATTRACT,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val brushSettingsOpen: Boolean = false,
    val selectedCellRow: Int = 0,
    val selectedCellCol: Int = 1,
    val showHud: Boolean = true,
    val fps: Int = 60,
    val activePresetId: String? = "symbiosis",
    val cameraZoom: Float = 1f,
    val cameraPanX: Float = 0f,
    val cameraPanY: Float = 0f,
    val gpuModeEnabled: Boolean = false,
    val gpuActive: Boolean = false,
    val gpuStatusNote: String = "",
    val gpuSyncVersion: Long = 0L,
)
