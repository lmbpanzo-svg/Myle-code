package com.example.particlelife.engine

import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.SimulationConfig
import com.example.particlelife.model.SpawnPattern
import com.example.particlelife.model.TouchTool
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.Arrays
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class RenderSnapshot(
    initialMaxParticles: Int,
    private val maxSpecies: Int,
) {
    var capacity: Int = initialMaxParticles
        private set
    var speciesPoints: Array<FloatArray> = Array(maxSpecies) { FloatArray(initialMaxParticles * 2) }
        private set
    val speciesCounts: IntArray = IntArray(maxSpecies)
    var worldWidth: Float = 1000f
    var worldHeight: Float = 1600f
    var speciesCount: Int = 6
    var totalParticles: Int = 0

    fun ensureCapacity(minParticles: Int) {
        if (minParticles <= capacity) return
        val nextCap = minParticles
        speciesPoints = Array(maxSpecies) { FloatArray(nextCap * 2) }
        capacity = nextCap
    }

    fun shrinkTo(maxParticles: Int) {
        if (capacity <= maxParticles) return
        speciesPoints = Array(maxSpecies) { FloatArray(maxParticles * 2) }
        capacity = maxParticles
    }
}

class ParticleEngine(
    private val random: Random = Random.Default,
) {
    companion object {
        const val MAX_PARTICLES = 4000
        const val PC_MAX_PARTICLES = 250_000
        const val MAX_WORLD_SCALE_STANDARD = 3.0f
        const val MAX_WORLD_SCALE_PC = 10.0f
        const val MAX_SPECIES = 8
        private const val PARALLEL_THRESHOLD = 450
        private const val HIGH_COUNT_NEIGHBOR_CAP = 42
        private const val HIGH_COUNT_THRESHOLD = 12_000
        private const val MAX_GRID_CELLS = 262_144

        /**
         * Canonical Tom Mohr Particle Life piecewise force curve.
         * @param r Normalized distance d / rMax in [0, 1)
         * @param attraction Interaction matrix value in [-1, 1]
         * @param beta Core repulsion radius fraction in (0, 1)
         */
        fun computeNormalizedForce(r: Float, attraction: Float, beta: Float): Float {
            if (r <= 0f || r >= 1f) return 0f
            return if (r < beta) {
                r / beta - 1f
            } else {
                val denom = (1f - beta).coerceAtLeast(0.001f)
                attraction * (1f - abs(2f * r - 1f - beta) / denom)
            }
        }

        fun computePairForce(dist: Float, attraction: Float, rMin: Float, rMax: Float): Float {
            if (dist <= 0f || dist >= rMax || rMax <= 0f) return 0f
            val safeMin = rMin.coerceIn(1f, rMax * 0.90f)
            return if (dist < safeMin) {
                dist / safeMin - 1f
            } else {
                val span = (rMax - safeMin).coerceAtLeast(1f)
                attraction * (1f - abs(2f * dist - rMax - safeMin) / span)
            }
        }
    }

    // Struct-of-Arrays (SoA) particle state — lazily resized only when PC Mode is enabled
    private var arrayCapacity: Int = MAX_PARTICLES
    private var posX = FloatArray(MAX_PARTICLES)
    private var posY = FloatArray(MAX_PARTICLES)
    private var velX = FloatArray(MAX_PARTICLES)
    private var velY = FloatArray(MAX_PARTICLES)
    private var types = IntArray(MAX_PARTICLES)
    private var prevDensity = IntArray(MAX_PARTICLES)
    private var nextDensity = IntArray(MAX_PARTICLES)

    // Flat spatial hash grid linked list
    private var gridHead = IntArray(4096)
    private var gridNext = IntArray(MAX_PARTICLES)

    // Flattened interaction matrices (MAX_SPECIES x MAX_SPECIES)
    private val matrix = FloatArray(MAX_SPECIES * MAX_SPECIES)
    private val maxRadiusMatrix = FloatArray(MAX_SPECIES * MAX_SPECIES) { 115f }
    private val minRadiusMatrix = FloatArray(MAX_SPECIES * MAX_SPECIES) { 34.5f }

    // Active configuration & world state
    private var config = SimulationConfig()
    private var worldW: Float = 1000f
    private var worldH: Float = 1600f
    private var particleCount: Int = config.particleCount
    private var nextSpawnSpecies: Int = 0

    // Touch force state (updated from UI thread)
    @Volatile var touchActive: Boolean = false
    @Volatile var touchWorldX: Float = 0f
    @Volatile var touchWorldY: Float = 0f
    @Volatile var touchTool: TouchTool = TouchTool.ATTRACT
    @Volatile var touchRadius: Float = 170f
    @Volatile var cameraZoom: Float = 1f

    fun effectiveBrushScale(): Float =
        (config.worldScale / cameraZoom.coerceAtLeast(0.15f)).coerceIn(0.15f, 32f)

    fun effectiveTouchRadiusWorld(): Float =
        config.brushRadius.coerceIn(30f, 360f) * effectiveBrushScale()

    // Synchronized render snapshot (copied in ~2 microseconds with zero allocation in standard mode)
    private val renderLock = Any()
    private val backSnapshot = RenderSnapshot(MAX_PARTICLES, MAX_SPECIES)
    val snapshotVersion = AtomicLong(0L)

    private val workerCount = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)

    init {
        respawnParticles(config.spawnPattern)
    }

    private fun maxAllowedParticles(cfg: SimulationConfig = config): Int =
        if (cfg.pcModeEnabled) PC_MAX_PARTICLES else MAX_PARTICLES

    private fun maxAllowedWorldScale(cfg: SimulationConfig = config): Float =
        if (cfg.pcModeEnabled) MAX_WORLD_SCALE_PC else MAX_WORLD_SCALE_STANDARD

    private fun ensureCapacity(required: Int) {
        if (required <= arrayCapacity) return
        val newCap = maxOf(required, (arrayCapacity * 2).coerceAtMost(PC_MAX_PARTICLES))
            .coerceAtMost(PC_MAX_PARTICLES)
        posX = posX.copyOf(newCap)
        posY = posY.copyOf(newCap)
        velX = velX.copyOf(newCap)
        velY = velY.copyOf(newCap)
        types = types.copyOf(newCap)
        prevDensity = prevDensity.copyOf(newCap)
        nextDensity = nextDensity.copyOf(newCap)
        gridNext = gridNext.copyOf(newCap)
        synchronized(renderLock) {
            backSnapshot.ensureCapacity(newCap)
        }
        arrayCapacity = newCap
    }

    private fun shrinkCapacityIfIdle() {
        if (config.pcModeEnabled || arrayCapacity <= MAX_PARTICLES) return
        val target = MAX_PARTICLES
        posX = posX.copyOf(target)
        posY = posY.copyOf(target)
        velX = velX.copyOf(target)
        velY = velY.copyOf(target)
        types = types.copyOf(target)
        prevDensity = prevDensity.copyOf(target)
        nextDensity = nextDensity.copyOf(target)
        gridNext = gridNext.copyOf(target)
        synchronized(renderLock) {
            backSnapshot.shrinkTo(target)
        }
        arrayCapacity = target
    }

    @Synchronized
    fun updateConfig(newConfig: SimulationConfig, respawnIfCountChanged: Boolean = true) {
        val oldCount = particleCount
        val oldSpecies = config.speciesCount
        val maxParticles = maxAllowedParticles(newConfig)
        val clampedCount = newConfig.particleCount.coerceIn(10, maxParticles)
        val clampedSpecies = newConfig.speciesCount.coerceIn(1, MAX_SPECIES)
        config = newConfig.copy(
            particleCount = clampedCount,
            speciesCount = clampedSpecies,
            worldScale = newConfig.worldScale.coerceIn(0.5f, maxAllowedWorldScale(newConfig)),
        )

        if (clampedCount > arrayCapacity) {
            ensureCapacity(clampedCount)
        }

        if (clampedSpecies != oldSpecies) {
            if (clampedSpecies > oldSpecies) {
                for (i in 0 until clampedCount) {
                    types[i] = i % clampedSpecies
                }
            } else {
                for (i in 0 until clampedCount) {
                    types[i] = types[i] % clampedSpecies
                }
            }
        }

        if (clampedCount != oldCount) {
            if (clampedCount > oldCount && respawnIfCountChanged) {
                for (i in oldCount until clampedCount) {
                    spawnSingleParticle(i, newConfig.spawnPattern, clampedSpecies)
                }
            }
            particleCount = clampedCount
        }
        if (!config.pcModeEnabled && arrayCapacity > MAX_PARTICLES) {
            shrinkCapacityIfIdle()
        }
        publishSnapshot()
    }

    @Synchronized
    fun setMatrix(newMatrix: List<Float>, speciesCount: Int) {
        val s = speciesCount.coerceIn(1, MAX_SPECIES)
        for (i in 0 until s) {
            for (j in 0 until s) {
                val idx = i * s + j
                matrix[i * MAX_SPECIES + j] = if (idx < newMatrix.size) newMatrix[idx] else 0f
            }
        }
    }

    @Synchronized
    fun setMaxRadiusMatrix(newMatrix: List<Float>, speciesCount: Int) {
        val s = speciesCount.coerceIn(1, MAX_SPECIES)
        for (i in 0 until s) {
            for (j in 0 until s) {
                val idx = i * s + j
                val v = if (idx < newMatrix.size) newMatrix[idx] else config.rMax
                maxRadiusMatrix[i * MAX_SPECIES + j] = v.coerceIn(25f, 260f)
            }
        }
    }

    @Synchronized
    fun setMinRadiusMatrix(newMatrix: List<Float>, speciesCount: Int) {
        val s = speciesCount.coerceIn(1, MAX_SPECIES)
        for (i in 0 until s) {
            for (j in 0 until s) {
                val idx = i * s + j
                val v = if (idx < newMatrix.size) newMatrix[idx] else config.rMin
                minRadiusMatrix[i * MAX_SPECIES + j] = v.coerceIn(4f, 220f)
            }
        }
    }

    @Synchronized
    fun setWorldBounds(width: Float, height: Float, rescalePositions: Boolean = true) {
        val safeW = width.coerceAtLeast(200f)
        val safeH = height.coerceAtLeast(200f)
        if (abs(safeW - worldW) < 1f && abs(safeH - worldH) < 1f) return
        if (rescalePositions) {
            val scaleX = safeW / worldW
            val scaleY = safeH / worldH
            for (i in 0 until particleCount) {
                posX[i] = (posX[i] * scaleX).coerceIn(0f, safeW - 0.01f)
                posY[i] = (posY[i] * scaleY).coerceIn(0f, safeH - 0.01f)
            }
        } else {
            val offsetX = (safeW - worldW) * 0.5f
            val offsetY = (safeH - worldH) * 0.5f
            val wrap = config.boundaryMode == BoundaryMode.WRAP
            val margin = config.particleRadius.coerceAtLeast(2f)
            for (i in 0 until particleCount) {
                val nx = posX[i] + offsetX
                val ny = posY[i] + offsetY
                if (wrap) {
                    posX[i] = wrapCoord(nx, safeW)
                    posY[i] = wrapCoord(ny, safeH)
                } else {
                    posX[i] = nx.coerceIn(margin, (safeW - margin).coerceAtLeast(margin))
                    posY[i] = ny.coerceIn(margin, (safeH - margin).coerceAtLeast(margin))
                }
            }
        }
        worldW = safeW
        worldH = safeH
        publishSnapshot()
    }

    @Synchronized
    fun respawnParticles(pattern: SpawnPattern = config.spawnPattern) {
        val maxParticles = maxAllowedParticles()
        val n = config.particleCount.coerceIn(10, maxParticles)
        val s = config.speciesCount.coerceIn(1, MAX_SPECIES)
        ensureCapacity(n)
        particleCount = n
        Arrays.fill(prevDensity, 0, n, 0)
        Arrays.fill(nextDensity, 0, n, 0)
        for (i in 0 until n) {
            spawnSingleParticle(i, pattern, s)
        }
        publishSnapshot()
    }

    @Synchronized
    fun spawnParticlesAt(worldX: Float, worldY: Float, burstCount: Int): Int {
        val maxParticles = maxAllowedParticles()
        val current = particleCount
        if (current >= maxParticles) return current
        val toAdd = burstCount.coerceIn(1, maxParticles - current)
        ensureCapacity(current + toAdd)
        val sCount = config.speciesCount.coerceIn(1, MAX_SPECIES)
        val safeBrush = config.brushRadius.coerceIn(30f, 360f)
        val viewScale = effectiveBrushScale()
        val scatter = (safeBrush * 0.35f) * viewScale
        val selectedSpecies = config.spawnSpeciesIndex.takeIf { it in 0 until sCount }
        val wrap = config.boundaryMode == BoundaryMode.WRAP
        val margin = config.particleRadius.coerceAtLeast(2f)

        for (k in 0 until toAdd) {
            val idx = current + k
            val species = if (selectedSpecies != null) {
                selectedSpecies
            } else {
                val next = nextSpawnSpecies % sCount
                nextSpawnSpecies = (nextSpawnSpecies + 1) % sCount
                next
            }
            types[idx] = species

            val angle = random.nextFloat() * (2f * PI.toFloat())
            val r = sqrt(random.nextFloat()) * scatter
            val rawX = worldX + cos(angle) * r
            val rawY = worldY + sin(angle) * r

            if (wrap) {
                posX[idx] = wrapCoord(rawX, worldW)
                posY[idx] = wrapCoord(rawY, worldH)
            } else {
                posX[idx] = rawX.coerceIn(margin, (worldW - margin).coerceAtLeast(margin))
                posY[idx] = rawY.coerceIn(margin, (worldH - margin).coerceAtLeast(margin))
            }
            val speed = (30f + random.nextFloat() * 55f) * viewScale.coerceIn(0.4f, 3.0f)
            velX[idx] = cos(angle) * speed
            velY[idx] = sin(angle) * speed
            prevDensity[idx] = 0
            nextDensity[idx] = 0
        }

        particleCount = current + toAdd
        config = config.copy(particleCount = particleCount)
        publishSnapshot()
        return particleCount
    }

    private fun spawnSingleParticle(index: Int, pattern: SpawnPattern, speciesCount: Int) {
        val species = index % speciesCount
        types[index] = species
        val cx = worldW * 0.5f
        val cy = worldH * 0.5f
        val minDim = min(worldW, worldH)

        when (pattern) {
            SpawnPattern.UNIFORM -> {
                posX[index] = random.nextFloat() * worldW
                posY[index] = random.nextFloat() * worldH
                velX[index] = 0f
                velY[index] = 0f
            }
            SpawnPattern.RING -> {
                val angle = random.nextFloat() * (2f * PI.toFloat())
                val radius = minDim * (0.24f + random.nextFloat() * 0.14f)
                posX[index] = wrapCoord(cx + cos(angle) * radius, worldW)
                posY[index] = wrapCoord(cy + sin(angle) * radius, worldH)
                velX[index] = -sin(angle) * 20f
                velY[index] = cos(angle) * 20f
            }
            SpawnPattern.CLUSTERS -> {
                val clusterAngle = (species.toFloat() / speciesCount) * (2f * PI.toFloat())
                val clusterDist = minDim * 0.25f
                val clusterX = cx + cos(clusterAngle) * clusterDist
                val clusterY = cy + sin(clusterAngle) * clusterDist
                val r = sqrt(random.nextFloat()) * (minDim * 0.12f)
                val theta = random.nextFloat() * (2f * PI.toFloat())
                posX[index] = wrapCoord(clusterX + cos(theta) * r, worldW)
                posY[index] = wrapCoord(clusterY + sin(theta) * r, worldH)
                velX[index] = 0f
                velY[index] = 0f
            }
            SpawnPattern.BIG_BANG -> {
                val angle = random.nextFloat() * (2f * PI.toFloat())
                val r = sqrt(random.nextFloat()) * (minDim * 0.08f)
                posX[index] = wrapCoord(cx + cos(angle) * r, worldW)
                posY[index] = wrapCoord(cy + sin(angle) * r, worldH)
                val speed = 60f + random.nextFloat() * 140f
                velX[index] = cos(angle) * speed
                velY[index] = sin(angle) * speed
            }
            SpawnPattern.SPIRAL -> {
                val arm = species.toFloat() / speciesCount * (2f * PI.toFloat())
                val t = random.nextFloat()
                val angle = arm + t * 4.5f + (random.nextFloat() - 0.5f) * 0.35f
                val radius = t * minDim * 0.42f
                posX[index] = wrapCoord(cx + cos(angle) * radius, worldW)
                posY[index] = wrapCoord(cy + sin(angle) * radius, worldH)
                velX[index] = -sin(angle) * 35f
                velY[index] = cos(angle) * 35f
            }
        }
    }

    /**
     * Synchronous single-threaded physics step (great for tests and small particle counts).
     */
    @Synchronized
    fun step(dtSeconds: Float) {
        val rawDt = dtSeconds.coerceIn(0.001f, 0.033f) * config.timeScale
        val subSteps = if (rawDt > 0.022f) 2 else 1
        val subDt = rawDt / subSteps
        repeat(subSteps) {
            val grid = prepareGrid()
            computeForcesForRange(0, particleCount, subDt, grid)
            swapDensityBuffers()
            integrateParticles(subDt)
        }
        publishSnapshot()
    }

    /**
     * Multi-threaded physics step using Spatial Hash Grid for 60+ FPS with up to 2500 particles.
     */
    suspend fun stepParallel(dtSeconds: Float) {
        val cfg = synchronized(this) { config }
        val rawDt = dtSeconds.coerceIn(0.001f, 0.033f) * cfg.timeScale
        val subSteps = if (rawDt > 0.022f) 2 else 1
        val subDt = rawDt / subSteps

        repeat(subSteps) {
            val n: Int
            val grid: GridParams
            synchronized(this) {
                n = particleCount
                grid = prepareGrid()
            }

            if (n < PARALLEL_THRESHOLD) {
                computeForcesForRange(0, n, subDt, grid)
            } else {
                val chunks = workerCount
                val chunkSize = (n + chunks - 1) / chunks
                coroutineScope {
                    (0 until chunks).map { w ->
                        val start = w * chunkSize
                        val end = min(start + chunkSize, n)
                        async {
                            if (start < end) {
                                computeForcesForRange(start, end, subDt, grid)
                            }
                        }
                    }.awaitAll()
                }
            }

            synchronized(this) {
                swapDensityBuffers()
                integrateParticles(subDt)
            }
        }
        synchronized(this) {
            publishSnapshot()
        }
    }

    private data class GridParams(
        val cols: Int,
        val rows: Int,
        val invCellW: Float,
        val invCellH: Float,
        val baseRMax: Float,
        val rMax: Float,
        val beta: Float,
        val forceFactor: Float,
        val frictionFactor: Float,
        val wrap: Boolean,
        val w: Float,
        val h: Float,
        val speciesCount: Int,
        val activeTouch: Boolean,
        val tX: Float,
        val tY: Float,
        val tTool: TouchTool,
        val tRadius: Float,
        val tStrengthScale: Float,
        val subDt: Float,
        val crowdRepulsionEnabled: Boolean,
        val crowdThreshold: Int,
        val crowdStrength: Float,
        val crowdRadius: Float,
        val maxNeighbors: Int,
    )

    private fun swapDensityBuffers() {
        val tmp = prevDensity
        prevDensity = nextDensity
        nextDensity = tmp
    }

    private fun prepareGrid(): GridParams {
        val sCount = config.speciesCount.coerceIn(1, MAX_SPECIES)
        val baseRMax = config.rMax.coerceIn(25f, 300f)
        var maxPairR = baseRMax
        for (i in 0 until sCount) {
            val rowOff = i * MAX_SPECIES
            for (j in 0 until sCount) {
                val pairR = maxRadiusMatrix[rowOff + j]
                if (pairR > maxPairR) maxPairR = pairR
            }
        }
        val rMax = maxPairR.coerceIn(25f, 300f)
        val w = worldW
        val h = worldH
        val minCellSize = sqrt((w * h) / MAX_GRID_CELLS.toFloat()).coerceAtLeast(rMax)
        val cols = floor(w / minCellSize).toInt().coerceAtLeast(1)
        val rows = floor(h / minCellSize).toInt().coerceAtLeast(1)
        val totalCells = cols * rows
        if (gridHead.size < totalCells) {
            gridHead = IntArray((totalCells * 2).coerceAtMost(MAX_GRID_CELLS * 2))
        }
        Arrays.fill(gridHead, 0, totalCells, -1)

        val invCellW = cols.toFloat() / w
        val invCellH = rows.toFloat() / h
        val n = particleCount

        for (i in 0 until n) {
            val cx = (posX[i] * invCellW).toInt().coerceIn(0, cols - 1)
            val cy = (posY[i] * invCellH).toInt().coerceIn(0, rows - 1)
            val cellIdx = cy * cols + cx
            gridNext[i] = gridHead[cellIdx]
            gridHead[cellIdx] = i
        }

        val halfLife = config.frictionHalfLife.coerceAtLeast(0.002f)
        val rawDt = 0.016f
        val crowdRadius = (baseRMax * config.crowdRadiusFactor.coerceIn(0.25f, 1.0f)).coerceAtLeast(10f)
        return GridParams(
            cols = cols,
            rows = rows,
            invCellW = invCellW,
            invCellH = invCellH,
            baseRMax = baseRMax,
            rMax = rMax,
            beta = config.beta.coerceIn(0.02f, 0.90f),
            forceFactor = config.forceFactor,
            frictionFactor = halfLife,
            wrap = config.boundaryMode == BoundaryMode.WRAP,
            w = w,
            h = h,
            speciesCount = sCount,
            activeTouch = touchActive && touchTool != TouchTool.PAN_ZOOM && touchTool != TouchTool.SPAWN,
            tX = touchWorldX,
            tY = touchWorldY,
            tTool = touchTool,
            tRadius = effectiveTouchRadiusWorld(),
            tStrengthScale = effectiveBrushScale().coerceIn(0.15f, MAX_WORLD_SCALE_PC),
            subDt = rawDt,
            crowdRepulsionEnabled = config.crowdRepulsionEnabled,
            crowdThreshold = config.crowdThreshold.coerceIn(3, 80),
            crowdStrength = config.crowdStrength.coerceIn(0.1f, 6.0f),
            crowdRadius = crowdRadius,
            maxNeighbors = if (n > HIGH_COUNT_THRESHOLD) HIGH_COUNT_NEIGHBOR_CAP else Int.MAX_VALUE,
        )
    }

    private fun computeForcesForRange(
        startIdx: Int,
        endIdx: Int,
        subDt: Float,
        g: GridParams,
    ) {
        val accelScale = g.forceFactor * g.baseRMax
        val frictionFactor = 0.5f.pow(subDt / g.frictionFactor)

        val w = g.w
        val h = g.h
        val halfW = w * 0.5f
        val halfH = h * 0.5f
        val cols = g.cols
        val rows = g.rows
        val invCellW = g.invCellW
        val invCellH = g.invCellH
        val wrap = g.wrap
        val smallGrid = cols <= 2 || rows <= 2

        val touchOn = g.activeTouch
        val tX = g.tX
        val tY = g.tY
        val tR = g.tRadius
        val tRSq = tR * tR
        val tTool = g.tTool
        val tStrengthScale = g.tStrengthScale

        val crowdOn = g.crowdRepulsionEnabled
        val crowdRadius = g.crowdRadius
        val crowdRadiusSq = crowdRadius * crowdRadius
        val invCrowdRadius = 1f / crowdRadius
        val crowdThresh = g.crowdThreshold
        val invCrowdThresh = 1f / crowdThresh.toFloat()
        val crowdStrength = g.crowdStrength
        val maxNeighbors = g.maxNeighbors

        for (i in startIdx until endIdx) {
            val xi = posX[i]
            val yi = posY[i]
            val typeOffset = types[i] * MAX_SPECIES
            val densityI = prevDensity[i]
            var localCount = 0
            var checked = 0
            var totalFx = 0f
            var totalFy = 0f

            if (smallGrid) {
                outerSmall@ for (ny in 0 until rows) {
                    val rowOffset = ny * cols
                    for (nx in 0 until cols) {
                        var j = gridHead[rowOffset + nx]
                        while (j != -1) {
                            if (j != i) {
                                var dx = posX[j] - xi
                                var dy = posY[j] - yi
                                if (wrap) {
                                    if (dx > halfW) dx -= w else if (dx < -halfW) dx += w
                                    if (dy > halfH) dy -= h else if (dy < -halfH) dy += h
                                }
                                val distSq = dx * dx + dy * dy
                                val pairIdx = typeOffset + types[j]
                                val pairRMax = maxRadiusMatrix[pairIdx]
                                val pairRMaxSq = pairRMax * pairRMax
                                if (distSq < pairRMaxSq) {
                                    checked++
                                    if (distSq < crowdRadiusSq) {
                                        localCount++
                                    }
                                    if (distSq > 1e-4f) {
                                        val dist = sqrt(distSq)
                                        val pairRMin = minRadiusMatrix[pairIdx].coerceIn(4f, pairRMax * 0.90f)
                                        var f = if (dist < pairRMin) {
                                            dist / pairRMin - 1f
                                        } else {
                                            val attr = matrix[pairIdx]
                                            val span = (pairRMax - pairRMin).coerceAtLeast(1f)
                                            attr * (1f - abs(2f * dist - pairRMax - pairRMin) / span)
                                        }
                                        if (crowdOn && distSq < crowdRadiusSq) {
                                            val excessI = if (densityI > crowdThresh) densityI - crowdThresh else 0
                                            val dj = prevDensity[j]
                                            val excessJ = if (dj > crowdThresh) dj - crowdThresh else 0
                                            val avgExcess = (excessI + excessJ) * 0.5f
                                            if (avgExcess > 0f) {
                                                val falloff = 1f - dist * invCrowdRadius
                                                val pressure = (avgExcess * invCrowdThresh).coerceAtMost(4f) * crowdStrength * falloff
                                                f -= pressure
                                            }
                                        }
                                        val s = f / dist
                                        totalFx += dx * s
                                        totalFy += dy * s
                                    } else {
                                        totalFx += ((i and 3) - 1.5f) * 0.1f
                                        totalFy += (((i shr 2) and 3) - 1.5f) * 0.1f
                                    }
                                    if (checked >= maxNeighbors) break@outerSmall
                                }
                            }
                            j = gridNext[j]
                        }
                    }
                }
            } else {
                val cx = (xi * invCellW).toInt().coerceIn(0, cols - 1)
                val cy = (yi * invCellH).toInt().coerceIn(0, rows - 1)

                outerGrid@ for (dyCell in -1..1) {
                    var ny = cy + dyCell
                    if (wrap) {
                        if (ny < 0) ny += rows else if (ny >= rows) ny -= rows
                    } else if (ny < 0 || ny >= rows) {
                        continue
                    }
                    val rowOffset = ny * cols

                    for (dxCell in -1..1) {
                        var nx = cx + dxCell
                        if (wrap) {
                            if (nx < 0) nx += cols else if (nx >= cols) nx -= cols
                        } else if (nx < 0 || nx >= cols) {
                            continue
                        }

                        var j = gridHead[rowOffset + nx]
                        while (j != -1) {
                            if (j != i) {
                                var dx = posX[j] - xi
                                var dy = posY[j] - yi
                                if (wrap) {
                                    if (dx > halfW) dx -= w else if (dx < -halfW) dx += w
                                    if (dy > halfH) dy -= h else if (dy < -halfH) dy += h
                                }
                                val distSq = dx * dx + dy * dy
                                val pairIdx = typeOffset + types[j]
                                val pairRMax = maxRadiusMatrix[pairIdx]
                                val pairRMaxSq = pairRMax * pairRMax
                                if (distSq < pairRMaxSq) {
                                    checked++
                                    if (distSq < crowdRadiusSq) {
                                        localCount++
                                    }
                                    if (distSq > 1e-4f) {
                                        val dist = sqrt(distSq)
                                        val pairRMin = minRadiusMatrix[pairIdx].coerceIn(4f, pairRMax * 0.90f)
                                        var f = if (dist < pairRMin) {
                                            dist / pairRMin - 1f
                                        } else {
                                            val attr = matrix[pairIdx]
                                            val span = (pairRMax - pairRMin).coerceAtLeast(1f)
                                            attr * (1f - abs(2f * dist - pairRMax - pairRMin) / span)
                                        }
                                        if (crowdOn && distSq < crowdRadiusSq) {
                                            val excessI = if (densityI > crowdThresh) densityI - crowdThresh else 0
                                            val dj = prevDensity[j]
                                            val excessJ = if (dj > crowdThresh) dj - crowdThresh else 0
                                            val avgExcess = (excessI + excessJ) * 0.5f
                                            if (avgExcess > 0f) {
                                                val falloff = 1f - dist * invCrowdRadius
                                                val pressure = (avgExcess * invCrowdThresh).coerceAtMost(4f) * crowdStrength * falloff
                                                f -= pressure
                                            }
                                        }
                                        val s = f / dist
                                        totalFx += dx * s
                                        totalFy += dy * s
                                    } else {
                                        totalFx += ((i and 3) - 1.5f) * 0.1f
                                        totalFy += (((i shr 2) and 3) - 1.5f) * 0.1f
                                    }
                                    if (checked >= maxNeighbors) break@outerGrid
                                }
                            }
                            j = gridNext[j]
                        }
                    }
                }
            }

            nextDensity[i] = localCount

            var ax = totalFx * accelScale
            var ay = totalFy * accelScale

            // Interactive Touch Force Field
            if (touchOn) {
                var tdx = tX - xi
                var tdy = tY - yi
                if (wrap) {
                    if (tdx > halfW) tdx -= w else if (tdx < -halfW) tdx += w
                    if (tdy > halfH) tdy -= h else if (tdy < -halfH) tdy += h
                }
                val tdSq = tdx * tdx + tdy * tdy
                if (tdSq in 1f..tRSq) {
                    val td = sqrt(tdSq)
                    val falloff = 1f - (td / tR)
                    val strength = 2400f * tStrengthScale * falloff
                    val ux = tdx / td
                    val uy = tdy / td
                    when (tTool) {
                        TouchTool.ATTRACT -> {
                            ax += ux * strength
                            ay += uy * strength
                        }
                        TouchTool.REPEL -> {
                            ax -= ux * strength * 1.25f
                            ay -= uy * strength * 1.25f
                        }
                        TouchTool.VORTEX -> {
                            // Tangential swirl + slight inward pull
                            ax += (-uy * strength * 1.2f) + (ux * strength * 0.25f)
                            ay += (ux * strength * 1.2f) + (uy * strength * 0.25f)
                        }
                        TouchTool.PAN_ZOOM,
                        TouchTool.SPAWN -> Unit
                    }
                }
            }

            velX[i] = velX[i] * frictionFactor + ax * subDt
            velY[i] = velY[i] * frictionFactor + ay * subDt
        }
    }

    private fun integrateParticles(subDt: Float) {
        val n = particleCount
        val w = worldW
        val h = worldH
        val wrap = config.boundaryMode == BoundaryMode.WRAP
        val margin = config.particleRadius.coerceAtLeast(2f)

        for (i in 0 until n) {
            var x = posX[i] + velX[i] * subDt
            var y = posY[i] + velY[i] * subDt

            if (wrap) {
                if (x < 0f) x += w else if (x >= w) x -= w
                if (y < 0f) y += h else if (y >= h) y -= h
                // Guard against extreme velocity overshooting world bounds
                if (x < 0f || x >= w) x = wrapCoord(x, w)
                if (y < 0f || y >= h) y = wrapCoord(y, h)
            } else {
                if (x < margin) {
                    x = margin
                    if (velX[i] < 0f) velX[i] = -velX[i] * 0.75f
                } else if (x > w - margin) {
                    x = w - margin
                    if (velX[i] > 0f) velX[i] = -velX[i] * 0.75f
                }
                if (y < margin) {
                    y = margin
                    if (velY[i] < 0f) velY[i] = -velY[i] * 0.75f
                } else if (y > h - margin) {
                    y = h - margin
                    if (velY[i] > 0f) velY[i] = -velY[i] * 0.75f
                }
            }

            posX[i] = x
            posY[i] = y
        }
    }

    private fun publishSnapshot() {
        val n = particleCount
        val sCount = config.speciesCount.coerceIn(1, MAX_SPECIES)
        synchronized(renderLock) {
            backSnapshot.ensureCapacity(n)
            Arrays.fill(backSnapshot.speciesCounts, 0, MAX_SPECIES, 0)
            for (i in 0 until n) {
                val s = types[i]
                if (s in 0 until sCount) {
                    val idx = backSnapshot.speciesCounts[s]
                    val pts = backSnapshot.speciesPoints[s]
                    pts[idx * 2] = posX[i]
                    pts[idx * 2 + 1] = posY[i]
                    backSnapshot.speciesCounts[s] = idx + 1
                }
            }
            backSnapshot.worldWidth = worldW
            backSnapshot.worldHeight = worldH
            backSnapshot.speciesCount = sCount
            backSnapshot.totalParticles = n
        }
        snapshotVersion.incrementAndGet()
    }

    /**
     * Copies the latest particle coordinates into a caller-owned RenderSnapshot.
     */
    fun copyLatestSnapshot(dest: RenderSnapshot) {
        synchronized(renderLock) {
            val total = backSnapshot.totalParticles
            dest.ensureCapacity(total)
            val sCount = backSnapshot.speciesCount
            dest.speciesCount = sCount
            dest.worldWidth = backSnapshot.worldWidth
            dest.worldHeight = backSnapshot.worldHeight
            dest.totalParticles = total
            for (s in 0 until sCount) {
                val c = backSnapshot.speciesCounts[s]
                dest.speciesCounts[s] = c
                if (c > 0) {
                    System.arraycopy(backSnapshot.speciesPoints[s], 0, dest.speciesPoints[s], 0, c * 2)
                }
            }
        }
    }

    fun getParticlePosition(index: Int): Pair<Float, Float> = synchronized(this) {
        posX[index] to posY[index]
    }

    fun getWorldDimensions(): Pair<Float, Float> = synchronized(this) {
        worldW to worldH
    }

    fun exportStateForGpu(outPosVel: FloatArray, outTypes: IntArray, requestedCount: Int) = synchronized(this) {
        val count = requestedCount.coerceIn(0, particleCount).coerceAtMost(outTypes.size)
        for (i in 0 until count) {
            val o = i * 4
            outPosVel[o] = posX[i]
            outPosVel[o + 1] = posY[i]
            outPosVel[o + 2] = velX[i]
            outPosVel[o + 3] = velY[i]
            outTypes[i] = types[i]
        }
    }

    private fun wrapCoord(value: Float, maxVal: Float): Float {
        val mod = value % maxVal
        return if (mod < 0f) mod + maxVal else mod
    }
}
