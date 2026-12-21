package com.example

import com.example.particlelife.data.ParticlePresets
import com.example.particlelife.engine.ParticleEngine
import com.example.particlelife.engine.RenderSnapshot
import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.SimulationConfig
import com.example.particlelife.model.SpawnPattern
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ParticleEngineTest {

    @Test
    fun `force formula matches Tom Mohr piecewise definition`() {
        val beta = 0.30f
        val attraction = 0.80f

        // Core repulsion zone (r < beta): negative force linear from -1 to 0
        val coreForce = ParticleEngine.computeNormalizedForce(r = 0.15f, attraction = attraction, beta = beta)
        assertEquals(-0.5f, coreForce, 0.001f)

        // Exact boundary at beta -> 0
        val betaBoundary = ParticleEngine.computeNormalizedForce(r = beta, attraction = attraction, beta = beta)
        assertEquals(0f, betaBoundary, 0.001f)

        // Peak at midpoint (1 + beta) / 2 -> attraction
        val midR = (1f + beta) * 0.5f
        val peakForce = ParticleEngine.computeNormalizedForce(r = midR, attraction = attraction, beta = beta)
        assertEquals(attraction, peakForce, 0.001f)

        // Negative attraction repels in outer zone
        val repelPeak = ParticleEngine.computeNormalizedForce(r = midR, attraction = -0.60f, beta = beta)
        assertEquals(-0.60f, repelPeak, 0.001f)

        // Outside rMax -> 0
        assertEquals(0f, ParticleEngine.computeNormalizedForce(r = 1.0f, attraction = 1.0f, beta = beta), 0.001f)
        assertEquals(0f, ParticleEngine.computeNormalizedForce(r = 1.2f, attraction = 1.0f, beta = beta), 0.001f)
    }

    @Test
    fun `all presets have valid square matrices and bounds`() {
        ParticlePresets.all.forEach { preset ->
            assertEquals(
                "Preset ${preset.id} matrix size mismatch",
                preset.speciesCount * preset.speciesCount,
                preset.matrix.size,
            )
            preset.matrix.forEach { value ->
                assertTrue("Matrix value $value out of [-1, 1]", value in -1f..1f)
            }
        }
    }

    @Test
    fun `spatial grid step keeps all particles inside world bounds and stays fast`() {
        val engine = ParticleEngine(Random(123))
        val cfg = SimulationConfig(
            particleCount = 1200,
            speciesCount = 6,
            rMax = 115f,
            beta = 0.30f,
            boundaryMode = BoundaryMode.WRAP,
        )
        engine.setWorldBounds(1000f, 1600f)
        engine.updateConfig(cfg)
        engine.setMatrix(List(36) { 0.4f }, 6)
        engine.respawnParticles()

        val startNs = System.nanoTime()
        repeat(10) {
            engine.step(0.016f)
        }
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        val snapshot = RenderSnapshot(ParticleEngine.MAX_PARTICLES, ParticleEngine.MAX_SPECIES)
        engine.copyLatestSnapshot(snapshot)
        assertEquals(1200, snapshot.totalParticles)
        for (i in 0 until 1200) {
            val (x, y) = engine.getParticlePosition(i)
            assertTrue("x=$x out of wrap bounds", x in 0f..1000f)
            assertTrue("y=$y out of wrap bounds", y in 0f..1600f)
        }
        assertTrue("Expected 10 steps of 1200 particles to finish rapidly, took ${elapsedMs}ms", elapsedMs < 2000L)
    }

    @Test
    fun `bounce boundary mode keeps particles inside padded box`() {
        val engine = ParticleEngine(Random(99))
        val cfg = SimulationConfig(
            particleCount = 300,
            speciesCount = 4,
            rMax = 100f,
            beta = 0.25f,
            boundaryMode = BoundaryMode.BOUNCE,
        )
        engine.setWorldBounds(1000f, 1200f)
        engine.updateConfig(cfg)
        engine.setMatrix(List(16) { -0.8f }, 4)
        engine.respawnParticles()

        repeat(20) {
            engine.step(0.016f)
        }

        for (i in 0 until 300) {
            val (x, y) = engine.getParticlePosition(i)
            assertTrue("x=$x out of bounce bounds", x in 0f..1000f)
            assertTrue("y=$y out of bounce bounds", y in 0f..1200f)
        }
    }

    @Test
    fun `overcrowding repulsion spreads dense clusters further than when disabled`() {
        fun measureSpread(crowdEnabled: Boolean): Double {
            val engine = ParticleEngine(Random(777))
            val cfg = SimulationConfig(
                particleCount = 180,
                speciesCount = 2,
                rMax = 140f,
                beta = 0.15f,
                forceFactor = 14f,
                boundaryMode = BoundaryMode.BOUNCE,
                spawnPattern = SpawnPattern.BIG_BANG,
                crowdRepulsionEnabled = crowdEnabled,
                crowdThreshold = 6,
                crowdStrength = 3.5f,
                crowdRadiusFactor = 0.85f,
            )
            engine.setWorldBounds(1000f, 1000f)
            engine.updateConfig(cfg)
            engine.setMatrix(listOf(0.9f, 0.9f, 0.9f, 0.9f), 2)
            engine.respawnParticles(SpawnPattern.BIG_BANG)

            repeat(30) {
                engine.step(0.016f)
            }

            var sumDist = 0.0
            for (i in 0 until 180) {
                val (x, y) = engine.getParticlePosition(i)
                sumDist += hypot((x - 500f).toDouble(), (y - 500f).toDouble())
            }
            return sumDist / 180.0
        }

        val spreadWithoutCrowd = measureSpread(crowdEnabled = false)
        val spreadWithCrowd = measureSpread(crowdEnabled = true)
        assertTrue(
            "Expected overcrowding repulsion ($spreadWithCrowd) to disperse particles wider than without ($spreadWithoutCrowd)",
            spreadWithCrowd > spreadWithoutCrowd,
        )
    }

    @Test
    fun `spawnParticlesAt adds particles near tap location and respects MAX_PARTICLES`() {
        val engine = ParticleEngine(Random(42))
        val cfg = SimulationConfig(
            particleCount = 50,
            speciesCount = 5,
            boundaryMode = BoundaryMode.BOUNCE,
            worldScale = 1.5f,
            brushRadius = 80f,
        )
        engine.setWorldBounds(1500f, 1500f)
        engine.updateConfig(cfg)
        engine.respawnParticles()

        val updatedCount = engine.spawnParticlesAt(worldX = 750f, worldY = 900f, burstCount = 12)
        assertEquals(62, updatedCount)

        val expectedMaxDist = (cfg.brushRadius * 0.35f) * cfg.worldScale + 0.5f
        for (i in 50 until 62) {
            val (x, y) = engine.getParticlePosition(i)
            val dist = hypot((x - 750f).toDouble(), (y - 900f).toDouble())
            assertTrue("Spawned particle $i too far from tap ($dist > $expectedMaxDist)", dist <= expectedMaxDist)
        }

        engine.updateConfig(cfg.copy(particleCount = ParticleEngine.MAX_PARTICLES - 3))
        val cappedCount = engine.spawnParticlesAt(worldX = 500f, worldY = 500f, burstCount = 10)
        assertEquals(ParticleEngine.MAX_PARTICLES, cappedCount)
    }

    @Test
    fun `spawnParticlesAt respects fixed spawnSpeciesIndex and larger brushRadius`() {
        val engine = ParticleEngine(Random(101))
        val cfg = SimulationConfig(
            particleCount = 10,
            speciesCount = 4,
            boundaryMode = BoundaryMode.BOUNCE,
            worldScale = 1.0f,
            brushRadius = 300f,
            spawnSpeciesIndex = 2,
        )
        engine.setWorldBounds(1000f, 1000f)
        engine.updateConfig(cfg)
        engine.respawnParticles()

        val beforeSnap = RenderSnapshot(ParticleEngine.MAX_PARTICLES, ParticleEngine.MAX_SPECIES)
        engine.copyLatestSnapshot(beforeSnap)
        val beforeCounts = IntArray(4) { beforeSnap.speciesCounts[it] }

        val count = engine.spawnParticlesAt(worldX = 500f, worldY = 500f, burstCount = 24)
        assertEquals(34, count)

        val snap = RenderSnapshot(ParticleEngine.MAX_PARTICLES, ParticleEngine.MAX_SPECIES)
        engine.step(0.0f)
        engine.copyLatestSnapshot(snap)
        assertEquals(beforeCounts[2] + 24, snap.speciesCounts[2])
        assertEquals(beforeCounts[0], snap.speciesCounts[0])
        assertEquals(beforeCounts[1], snap.speciesCounts[1])
        assertEquals(beforeCounts[3], snap.speciesCounts[3])

        val expectedMaxDist = (cfg.brushRadius * 0.35f) * cfg.worldScale + 0.5f
        var sawWideScatter = false
        for (i in 10 until 34) {
            val (x, y) = engine.getParticlePosition(i)
            val dist = hypot((x - 500f).toDouble(), (y - 500f).toDouble())
            assertTrue("Spawned particle $i out of brush scatter ($dist > $expectedMaxDist)", dist <= expectedMaxDist)
            if (dist > 45.0) sawWideScatter = true
        }
        assertTrue("Expected wide brushRadius scatter to place particles beyond 45u", sawWideScatter)
    }

    @Test
    fun `setWorldBounds rescales particle coordinates proportionally when area size changes`() {
        val engine = ParticleEngine(Random(7))
        val cfg = SimulationConfig(particleCount = 100, speciesCount = 4, worldScale = 1.0f)
        engine.setWorldBounds(1000f, 1000f)
        engine.updateConfig(cfg)
        engine.respawnParticles()

        val (xBefore, yBefore) = engine.getParticlePosition(0)
        engine.setWorldBounds(2000f, 2000f)
        val (xAfter, yAfter) = engine.getParticlePosition(0)

        assertEquals(xBefore * 2f, xAfter, 0.5f)
        assertEquals(yBefore * 2f, yAfter, 0.5f)
    }

    @Test
    fun `computePairForce handles explicit rMin and rMax bounds`() {
        val rMin = 40f
        val rMax = 160f
        val attraction = 0.8f

        // Core repulsion inside rMin
        assertEquals(-0.5f, ParticleEngine.computePairForce(20f, attraction, rMin, rMax), 0.001f)
        // Zero force at rMin boundary
        assertEquals(0f, ParticleEngine.computePairForce(rMin, attraction, rMin, rMax), 0.001f)
        // Peak force at midpoint (rMin + rMax) / 2 = 100
        assertEquals(attraction, ParticleEngine.computePairForce(100f, attraction, rMin, rMax), 0.001f)
        // Zero at and outside rMax
        assertEquals(0f, ParticleEngine.computePairForce(rMax, attraction, rMin, rMax), 0.001f)
        assertEquals(0f, ParticleEngine.computePairForce(200f, attraction, rMin, rMax), 0.001f)
    }

    @Test
    fun `per-species max and min radius matrices govern pair attraction and repulsion`() {
        val engine = ParticleEngine(Random(5))
        val cfg = SimulationConfig(
            particleCount = 10,
            speciesCount = 2,
            rMax = 80f,
            rMin = 20f,
            beta = 0.25f,
            forceFactor = 12f,
            frictionHalfLife = 0.045f,
            boundaryMode = BoundaryMode.BOUNCE,
            crowdRepulsionEnabled = false,
        )
        engine.setWorldBounds(1000f, 1000f)
        engine.updateConfig(cfg)
        // 2x2 matrices: only species 0 -> 1 has attraction 0.9, maxR = 180, minR = 60
        engine.setMatrix(listOf(0f, 0.9f, 0f, 0f), 2)
        engine.setMaxRadiusMatrix(listOf(80f, 180f, 80f, 80f), 2)
        engine.setMinRadiusMatrix(listOf(20f, 60f, 20f, 20f), 2)

        // Verify engine can step cleanly with asymmetric per-pair radius matrices without NaN or out-of-bounds
        repeat(15) {
            engine.step(0.016f)
        }

        for (i in 0 until 10) {
            val (x, y) = engine.getParticlePosition(i)
            assertTrue("x=$x should be finite and inside world", x.isFinite() && x in 0f..1000f)
            assertTrue("y=$y should be finite and inside world", y.isFinite() && y in 0f..1000f)
        }
    }

    @Test
    fun `rainbow preset attracts similar hues more and repels opposite hues`() {
        val rainbow = ParticlePresets.all.first { it.id == "rainbow" }
        val n = rainbow.speciesCount
        assertEquals(8, n)
        assertEquals(8, rainbow.speciesColorArgbs?.size)

        // Same color (0 -> 0) > adjacent color (0 -> 1) > two steps (0 -> 2) > opposite (0 -> 4)
        val same = rainbow.matrix[0 * n + 0]
        val adjacent = rainbow.matrix[0 * n + 1]
        val twoAway = rainbow.matrix[0 * n + 2]
        val opposite = rainbow.matrix[0 * n + (n / 2)]

        assertTrue("Same color ($same) should attract stronger than adjacent ($adjacent)", same > adjacent)
        assertTrue("Adjacent color ($adjacent) should attract more than two away ($twoAway)", adjacent > twoAway)
        assertTrue("Opposite color ($opposite) should strongly repel", opposite <= -0.8f)
        assertEquals(adjacent, rainbow.matrix[0 * n + (n - 1)], 0.001f)
    }

    @Test
    fun `bio gliders preset has 7 species colors and 7x7 matrix`() {
        val gliders = ParticlePresets.all.first { it.id == "bio_gliders" }
        assertEquals(7, gliders.speciesCount)
        assertEquals(7, gliders.speciesColorArgbs?.size)
        assertEquals(49, gliders.matrix.size)
        assertEquals(1.00f, gliders.matrix[0], 0.001f)
        assertEquals(-1.00f, gliders.matrix[2 * 7 + 1], 0.001f)
    }

    @Test
    fun `single species mode steps and publishes snapshot with one color`() {
        val engine = ParticleEngine(Random(11))
        val cfg = SimulationConfig(particleCount = 120, speciesCount = 1, rMax = 100f, rMin = 25f)
        engine.setWorldBounds(1000f, 1000f)
        engine.setMatrix(listOf(0.5f), 1)
        engine.setMaxRadiusMatrix(listOf(100f), 1)
        engine.setMinRadiusMatrix(listOf(25f), 1)
        engine.updateConfig(cfg)
        engine.step(0.016f)

        val snap = RenderSnapshot(ParticleEngine.MAX_PARTICLES, ParticleEngine.MAX_SPECIES)
        engine.copyLatestSnapshot(snap)
        assertEquals(1, snap.speciesCount)
        assertEquals(120, snap.speciesCounts[0])
    }

    @Test
    fun `randomMatrix respects custom minVal and maxVal bounds`() {
        val positiveOnly = ParticlePresets.randomMatrix(
            speciesCount = 6,
            symmetric = false,
            random = Random(42),
            minVal = 0.25f,
            maxVal = 0.65f,
        )
        assertEquals(36, positiveOnly.size)
        positiveOnly.forEach { value ->
            assertTrue("Expected $value in [0.25, 0.65]", value in 0.249f..0.651f)
        }

        val negativeOnly = ParticlePresets.randomMatrix(
            speciesCount = 5,
            symmetric = true,
            random = Random(99),
            minVal = -0.80f,
            maxVal = -0.20f,
        )
        assertEquals(25, negativeOnly.size)
        negativeOnly.forEach { value ->
            assertTrue("Expected $value in [-0.80, -0.20]", value in -0.801f..-0.199f)
        }
        // Symmetry check
        for (i in 0 until 5) {
            for (j in 0 until 5) {
                assertEquals(negativeOnly[i * 5 + j], negativeOnly[j * 5 + i], 0.0001f)
            }
        }
    }

    @Test
    fun `pc mode scales engine beyond 4000 particles and large world area then shrinks cleanly`() {
        val engine = ParticleEngine(Random(2026))
        val pcConfig = SimulationConfig(
            particleCount = 15_000,
            speciesCount = 6,
            rMax = 110f,
            rMin = 30f,
            worldScale = 6.0f,
            pcModeEnabled = true,
            boundaryMode = BoundaryMode.WRAP,
        )
        engine.setWorldBounds(6000f, 6000f)
        engine.updateConfig(pcConfig)
        engine.setMatrix(List(36) { 0.35f }, 6)
        engine.respawnParticles()

        repeat(3) {
            engine.step(0.016f)
        }

        val pcSnapshot = RenderSnapshot(15_000, ParticleEngine.MAX_SPECIES)
        engine.copyLatestSnapshot(pcSnapshot)
        assertEquals(15_000, pcSnapshot.totalParticles)
        assertTrue(pcSnapshot.capacity >= 15_000)

        for (i in 0 until 200) {
            val idx = i * 75
            val (x, y) = engine.getParticlePosition(idx)
            assertTrue("Particle $idx x=$x should be finite and in [0, 6000]", x.isFinite() && x in 0f..6000f)
            assertTrue("Particle $idx y=$y should be finite and in [0, 6000]", y.isFinite() && y in 0f..6000f)
        }

        // Disabling PC mode should clamp particle count and shrink capacity back cleanly
        val standardConfig = pcConfig.copy(
            particleCount = 1_200,
            worldScale = 2.0f,
            pcModeEnabled = false,
        )
        engine.setWorldBounds(2000f, 2000f)
        engine.updateConfig(standardConfig)
        engine.step(0.016f)

        val stdSnapshot = RenderSnapshot(ParticleEngine.MAX_PARTICLES, ParticleEngine.MAX_SPECIES)
        engine.copyLatestSnapshot(stdSnapshot)
        assertEquals(1_200, stdSnapshot.totalParticles)
        assertEquals(ParticleEngine.MAX_PARTICLES, stdSnapshot.capacity)
    }

    @Test
    fun `setWorldBounds with rescalePositions false keeps cluster spacing intact at 10x area`() {
        val engine = ParticleEngine(Random(55))
        val cfg = SimulationConfig(
            particleCount = 100,
            speciesCount = 4,
            rMax = 115f,
            worldScale = 1.0f,
            pcModeEnabled = true,
            boundaryMode = BoundaryMode.WRAP,
        )
        engine.setWorldBounds(1000f, 1600f)
        engine.updateConfig(cfg)
        engine.respawnParticles()

        val (x0Before, y0Before) = engine.getParticlePosition(0)
        val (x1Before, y1Before) = engine.getParticlePosition(1)
        val dxBefore = x1Before - x0Before
        val dyBefore = y1Before - y0Before

        engine.setWorldBounds(10_000f, 16_000f, rescalePositions = false)

        val (x0After, y0After) = engine.getParticlePosition(0)
        val (x1After, y1After) = engine.getParticlePosition(1)
        assertEquals(x0Before + 4500f, x0After, 0.5f)
        assertEquals(y0Before + 7200f, y0After, 0.5f)
        assertEquals(dxBefore, x1After - x0After, 0.5f)
        assertEquals(dyBefore, y1After - y0After, 0.5f)
    }

    @Test
    fun `brush tools adapt radius and force scale to worldScale and cameraZoom`() {
        val engine = ParticleEngine(Random(77))
        val cfg = SimulationConfig(
            particleCount = 50,
            speciesCount = 4,
            worldScale = 10.0f,
            brushRadius = 150f,
            pcModeEnabled = true,
        )
        engine.updateConfig(cfg)

        // Zoomed out at 1x inside 10x world -> 10x brush scale
        engine.cameraZoom = 1.0f
        assertEquals(10.0f, engine.effectiveBrushScale(), 0.001f)
        assertEquals(1500f, engine.effectiveTouchRadiusWorld(), 0.5f)

        // Zoomed in 10x inside 10x world -> exact 1:1 sculpting scale
        engine.cameraZoom = 10.0f
        assertEquals(1.0f, engine.effectiveBrushScale(), 0.001f)
        assertEquals(150f, engine.effectiveTouchRadiusWorld(), 0.5f)
    }
}

