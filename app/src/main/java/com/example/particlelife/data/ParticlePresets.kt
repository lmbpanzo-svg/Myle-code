package com.example.particlelife.data

import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.MatrixPreset
import com.example.particlelife.model.SpawnPattern
import kotlin.math.roundToInt
import kotlin.random.Random

object ParticlePresets {

    val all: List<MatrixPreset> = listOf(
        MatrixPreset(
            id = "symbiosis",
            name = "Symbiosis",
            subtitle = "Self-organizing membranes, gliding cells, and orbital clusters",
            tag = "Asymmetric • Life-like",
            speciesCount = 6,
            particleCount = 900,
            rMax = 115f,
            beta = 0.30f,
            forceFactor = 12.5f,
            frictionHalfLife = 0.045f,
            spawnPattern = SpawnPattern.UNIFORM,
            boundaryMode = BoundaryMode.WRAP,
            symmetric = false,
            matrix = listOf(
                // 0: Coral, 1: Cyan, 2: Emerald, 3: Amber, 4: Violet, 5: Magenta
                 0.45f,  0.75f, -0.35f,  0.15f, -0.60f,  0.20f,
                -0.25f,  0.60f,  0.80f, -0.40f,  0.10f, -0.30f,
                 0.30f, -0.30f,  0.50f,  0.85f, -0.45f,  0.10f,
                -0.55f,  0.25f, -0.20f,  0.55f,  0.75f, -0.40f,
                 0.65f, -0.50f,  0.20f, -0.25f,  0.45f,  0.80f,
                -0.40f,  0.55f, -0.50f,  0.35f, -0.30f,  0.60f,
            ),
        ),
        MatrixPreset(
            id = "snakes",
            name = "Living Snakes",
            subtitle = "Each species chases the next in slithering cyclic chains",
            tag = "Cyclic Chain • Motile",
            speciesCount = 6,
            particleCount = 850,
            rMax = 120f,
            beta = 0.32f,
            forceFactor = 14.0f,
            frictionHalfLife = 0.038f,
            spawnPattern = SpawnPattern.RING,
            boundaryMode = BoundaryMode.WRAP,
            symmetric = false,
            matrix = buildSnakeMatrix(6),
        ),
        MatrixPreset(
            id = "mitosis",
            name = "Cellular Mitosis",
            subtitle = "Tight nuclei surrounded by protective pulsing shells that split",
            tag = "Nuclei • Division",
            speciesCount = 5,
            particleCount = 950,
            rMax = 110f,
            beta = 0.34f,
            forceFactor = 13.0f,
            frictionHalfLife = 0.048f,
            spawnPattern = SpawnPattern.CLUSTERS,
            boundaryMode = BoundaryMode.WRAP,
            symmetric = false,
            matrix = listOf(
                 0.85f,  0.60f, -0.50f, -0.70f,  0.25f,
                -0.45f,  0.30f,  0.75f, -0.40f, -0.60f,
                -0.30f, -0.55f,  0.70f,  0.65f, -0.40f,
                 0.55f, -0.30f, -0.60f,  0.40f,  0.80f,
                -0.65f,  0.50f,  0.15f, -0.45f,  0.65f,
            ),
        ),
        MatrixPreset(
            id = "predators",
            name = "Predator & Prey",
            subtitle = "Hunters pursue fleeing swarms in crisp asymmetric chases",
            tag = "Asymmetric • Swarm",
            speciesCount = 4,
            particleCount = 800,
            rMax = 130f,
            beta = 0.28f,
            forceFactor = 15.0f,
            frictionHalfLife = 0.035f,
            spawnPattern = SpawnPattern.UNIFORM,
            boundaryMode = BoundaryMode.WRAP,
            symmetric = false,
            matrix = listOf(
                 0.50f,  0.90f, -0.40f, -0.70f,
                -0.85f,  0.60f,  0.70f, -0.20f,
                 0.30f, -0.75f,  0.45f,  0.85f,
                 0.80f,  0.20f, -0.80f,  0.50f,
            ),
        ),
        MatrixPreset(
            id = "crystal",
            name = "Crystal Lattice",
            subtitle = "Balanced symmetric attraction and repulsion settles into geometric order",
            tag = "Symmetric • Lattice",
            speciesCount = 5,
            particleCount = 750,
            rMax = 105f,
            beta = 0.38f,
            forceFactor = 11.0f,
            frictionHalfLife = 0.055f,
            spawnPattern = SpawnPattern.BIG_BANG,
            boundaryMode = BoundaryMode.BOUNCE,
            symmetric = true,
            matrix = listOf(
                 0.70f, -0.35f,  0.45f, -0.60f,  0.20f,
                -0.35f,  0.75f, -0.30f,  0.50f, -0.45f,
                 0.45f, -0.30f,  0.70f, -0.35f,  0.55f,
                -0.60f,  0.50f, -0.35f,  0.75f, -0.30f,
                 0.20f, -0.45f,  0.55f, -0.30f,  0.70f,
            ),
        ),
        MatrixPreset(
            id = "chaos",
            name = "Nebula Storm",
            subtitle = "High-energy spiral turbulence with 7 interacting species",
            tag = "7 Species • High Energy",
            speciesCount = 7,
            particleCount = 1100,
            rMax = 110f,
            beta = 0.24f,
            forceFactor = 16.5f,
            frictionHalfLife = 0.032f,
            spawnPattern = SpawnPattern.SPIRAL,
            boundaryMode = BoundaryMode.WRAP,
            symmetric = false,
            matrix = randomMatrix(7, symmetric = false, random = Random(4242)),
        ),
        MatrixPreset(
            id = "rainbow",
            name = "Rainbow Spectrum",
            subtitle = "Similar rainbow hues attract while opposite colors repel",
            tag = "8 Colors • Spectrum",
            speciesCount = 8,
            particleCount = 1000,
            rMax = 125f,
            beta = 0.28f,
            forceFactor = 12.0f,
            frictionHalfLife = 0.045f,
            spawnPattern = SpawnPattern.UNIFORM,
            boundaryMode = BoundaryMode.WRAP,
            symmetric = true,
            matrix = buildRainbowMatrix(8),
            speciesColorArgbs = listOf(
                0xFFFF2A4D.toInt(),
                0xFFFF7A1A.toInt(),
                0xFFFFE61A.toInt(),
                0xFF22E55A.toInt(),
                0xFF00E5FF.toInt(),
                0xFF3B6BFF.toInt(),
                0xFF9B4DFF.toInt(),
                0xFFFF3EC8.toInt(),
            ),
        ),
        MatrixPreset(
            id = "bio_gliders",
            name = "Bio-Gliders",
            subtitle = "Self-propelled layered organisms with trailing arcs and twin blue cores",
            tag = "7 Species • Gliders",
            speciesCount = 7,
            particleCount = 1200,
            rMax = 115f,
            beta = 0.28f,
            forceFactor = 13.0f,
            frictionHalfLife = 0.045f,
            spawnPattern = SpawnPattern.UNIFORM,
            boundaryMode = BoundaryMode.WRAP,
            symmetric = false,
            speciesColorArgbs = listOf(
                0xFFFFFF00.toInt(), // 0: Yellow
                0xFFFF0000.toInt(), // 1: Red
                0xFF1CFD00.toInt(), // 2: Green
                0xFF01FEEA.toInt(), // 3: Cyan
                0xFFFFC8E2.toInt(), // 4: Pink
                0xFF3900FF.toInt(), // 5: Blue
                0xFFFF00FF.toInt(), // 6: Magenta
            ),
            matrix = listOf(
                // Y     R      G      C      P      B      M
                 1.00f,  0.10f,  0.40f, -0.65f,  0.80f, -0.15f, -0.85f, // Yellow
                 0.95f, -0.65f,  0.75f,  0.75f,  0.00f, -0.10f, -0.75f, // Red
                 0.70f, -1.00f,  0.35f, -0.15f,  0.25f, -0.10f, -0.40f, // Green
                 0.85f,  0.10f, -0.40f,  0.35f,  0.90f,  0.10f, -0.65f, // Cyan
                -0.95f, -0.60f, -0.50f,  0.05f,  0.85f, -1.00f, -0.60f, // Pink
                -0.15f,  0.35f, -0.05f,  0.70f,  0.05f, -0.75f,  0.10f, // Blue
                 0.65f, -0.50f, -0.85f, -0.25f, -0.35f, -0.05f,  0.60f, // Magenta
            ),
        ),
    )

    fun buildRainbowMatrix(speciesCount: Int = 8): List<Float> {
        val out = MutableList(speciesCount * speciesCount) { 0f }
        val half = speciesCount / 2.0
        for (i in 0 until speciesCount) {
            for (j in 0 until speciesCount) {
                val rawDiff = kotlin.math.abs(i - j)
                val ringDist = kotlin.math.min(rawDiff, speciesCount - rawDiff)
                val value = when {
                    ringDist == 0 -> 0.85f
                    ringDist == 1 -> 0.60f
                    ringDist.toDouble() == half -> -0.90f
                    ringDist < half * 0.55 -> 0.05f
                    else -> {
                        val theta = (2.0 * kotlin.math.PI * ringDist) / speciesCount
                        (((kotlin.math.cos(theta) * 0.85) * 20.0).roundToInt() / 20f).toFloat().coerceIn(-0.90f, 0.85f)
                    }
                }
                out[i * speciesCount + j] = value
            }
        }
        return out
    }

    fun buildSnakeMatrix(speciesCount: Int): List<Float> {
        val out = MutableList(speciesCount * speciesCount) { 0f }
        for (i in 0 until speciesCount) {
            val next = (i + 1) % speciesCount
            val prev = (i - 1 + speciesCount) % speciesCount
            for (j in 0 until speciesCount) {
                val value = when (j) {
                    i -> 0.85f
                    next -> 0.55f
                    prev -> -0.35f
                    else -> -0.25f
                }
                out[i * speciesCount + j] = value
            }
        }
        return out
    }

    fun buildClusterMatrix(speciesCount: Int): List<Float> {
        val out = MutableList(speciesCount * speciesCount) { 0f }
        for (i in 0 until speciesCount) {
            for (j in 0 until speciesCount) {
                out[i * speciesCount + j] = if (i == j) 0.85f else -0.55f
            }
        }
        return out
    }

    fun zeroMatrix(speciesCount: Int): List<Float> = List(speciesCount * speciesCount) { 0f }

    fun randomMatrix(
        speciesCount: Int,
        symmetric: Boolean,
        minVal: Float = -1f,
        maxVal: Float = 1f,
        random: Random = Random.Default,
    ): List<Float> {
        val lo = minVal.coerceIn(-1f, 1f)
        val hi = maxVal.coerceIn(lo, 1f)
        val arr = FloatArray(speciesCount * speciesCount)
        for (i in 0 until speciesCount) {
            for (j in 0 until speciesCount) {
                if (symmetric && j < i) {
                    arr[i * speciesCount + j] = arr[j * speciesCount + i]
                } else {
                    val v = lo + random.nextFloat() * (hi - lo)
                    arr[i * speciesCount + j] = ((v * 20f).roundToInt() / 20f).coerceIn(lo, hi)
                }
            }
        }
        return arr.toList()
    }

    fun symmetrizeMatrix(matrix: List<Float>, speciesCount: Int): List<Float> {
        val arr = matrix.toFloatArray()
        for (i in 0 until speciesCount) {
            for (j in i + 1 until speciesCount) {
                val avg = (arr[i * speciesCount + j] + arr[j * speciesCount + i]) * 0.5f
                val snapped = ((avg * 20f).roundToInt() / 20f).coerceIn(-1f, 1f)
                arr[i * speciesCount + j] = snapped
                arr[j * speciesCount + i] = snapped
            }
        }
        return arr.toList()
    }

    fun resizeMatrix(
        current: List<Float>,
        oldCount: Int,
        newCount: Int,
        symmetric: Boolean,
        random: Random = Random.Default,
    ): List<Float> {
        val arr = FloatArray(newCount * newCount)
        for (i in 0 until newCount) {
            for (j in 0 until newCount) {
                if (i < oldCount && j < oldCount && i * oldCount + j < current.size) {
                    arr[i * newCount + j] = current[i * oldCount + j]
                } else if (symmetric && j < i) {
                    arr[i * newCount + j] = arr[j * newCount + i]
                } else {
                    val v = (random.nextFloat() * 2f - 1f)
                    arr[i * newCount + j] = ((v * 20f).roundToInt() / 20f).coerceIn(-1f, 1f)
                }
            }
        }
        return arr.toList()
    }

    fun uniformMatrix(speciesCount: Int, value: Float): List<Float> =
        List(speciesCount * speciesCount) { value }

    fun randomRadiusMatrix(
        speciesCount: Int,
        minVal: Float,
        maxVal: Float,
        symmetric: Boolean,
        random: Random = Random.Default,
    ): List<Float> {
        val arr = FloatArray(speciesCount * speciesCount)
        for (i in 0 until speciesCount) {
            for (j in 0 until speciesCount) {
                if (symmetric && j < i) {
                    arr[i * speciesCount + j] = arr[j * speciesCount + i]
                } else {
                    val v = minVal + random.nextFloat() * (maxVal - minVal)
                    arr[i * speciesCount + j] = v.roundToInt().toFloat().coerceIn(minVal, maxVal)
                }
            }
        }
        return arr.toList()
    }

    fun resizeRadiusMatrix(
        current: List<Float>,
        oldCount: Int,
        newCount: Int,
        defaultValue: Float,
        symmetric: Boolean,
    ): List<Float> {
        val arr = FloatArray(newCount * newCount)
        for (i in 0 until newCount) {
            for (j in 0 until newCount) {
                if (i < oldCount && j < oldCount && i * oldCount + j < current.size) {
                    arr[i * newCount + j] = current[i * oldCount + j]
                } else if (symmetric && j < i) {
                    arr[i * newCount + j] = arr[j * newCount + i]
                } else {
                    arr[i * newCount + j] = defaultValue
                }
            }
        }
        return arr.toList()
    }
}
