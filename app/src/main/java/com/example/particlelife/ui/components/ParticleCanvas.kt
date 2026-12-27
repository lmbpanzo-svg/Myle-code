package com.example.particlelife.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.particlelife.engine.ParticleEngine
import com.example.particlelife.engine.RenderSnapshot
import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.SimulationConfig
import com.example.particlelife.model.TouchTool
import com.example.ui.theme.LabAmber
import com.example.ui.theme.LabCoral
import com.example.ui.theme.LabCyan
import com.example.ui.theme.LabEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SpeciesPalette
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val GHOST_BANDS = 4
private val GHOST_BAND_ALPHAS = intArrayOf(195, 132, 76, 34)

private fun desaturateAndDimArgb(argb: Int, sat: Float, bri: Float): Int {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val lum = 0.299f * r + 0.587f * g + 0.114f * b
    val s = sat.coerceIn(0f, 1f)
    val br = bri.coerceIn(0.2f, 1f)
    val nr = ((lum + (r - lum) * s) * br * 255f).roundToInt().coerceIn(0, 255)
    val ng = ((lum + (g - lum) * s) * br * 255f).roundToInt().coerceIn(0, 255)
    val nb = ((lum + (b - lum) * s) * br * 255f).roundToInt().coerceIn(0, 255)
    return android.graphics.Color.argb(255, nr, ng, nb)
}

private class TrailBufferHolder {
    var bitmap: Bitmap? = null
    var canvas: android.graphics.Canvas? = null
    var widthPx: Int = 0
    var heightPx: Int = 0
    var lastZoom: Float = 1f
    var lastPanX: Float = 0f
    var lastPanY: Float = 0f
    var lastWorldScale: Float = 1f

    fun ensure(canvasW: Int, canvasH: Int): android.graphics.Canvas? {
        if (canvasW <= 0 || canvasH <= 0) return null
        // 0.5x resolution gives soft luminous bloom and 4x lower memory bandwidth
        val targetW = (canvasW / 2).coerceAtLeast(1)
        val targetH = (canvasH / 2).coerceAtLeast(1)
        if (bitmap == null || widthPx != targetW || heightPx != targetH) {
            bitmap?.recycle()
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            bitmap = bmp
            canvas = android.graphics.Canvas(bmp)
            widthPx = targetW
            heightPx = targetH
        }
        return canvas
    }

    fun clear() {
        canvas?.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
    }

    fun recycle() {
        bitmap?.recycle()
        bitmap = null
        canvas = null
        widthPx = 0
        heightPx = 0
    }
}

@Composable
fun ParticleCanvas(
    engine: ParticleEngine,
    config: SimulationConfig,
    speciesColors: List<Color>,
    isPlaying: Boolean,
    activeTool: TouchTool,
    cameraZoom: Float,
    cameraPanX: Float,
    cameraPanY: Float,
    showBrushPreview: Boolean = false,
    transparentOverlay: Boolean = false,
    onWorldSizeChanged: (Float, Float) -> Unit,
    onTouchPointer: (active: Boolean, worldX: Float, worldY: Float) -> Unit,
    onSpawnAt: (worldX: Float, worldY: Float) -> Unit,
    onCameraChanged: (zoom: Float, panX: Float, panY: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiSnapshot = remember { RenderSnapshot(ParticleEngine.MAX_PARTICLES, ParticleEngine.MAX_SPECIES) }
    var drawTick by remember { mutableLongStateOf(0L) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var touchScreenPos by remember { mutableStateOf<Offset?>(null) }

    val latestConfig by rememberUpdatedState(config)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestTool by rememberUpdatedState(activeTool)
    val latestZoom by rememberUpdatedState(cameraZoom)
    val latestPanX by rememberUpdatedState(cameraPanX)
    val latestPanY by rememberUpdatedState(cameraPanY)

    // Pre-allocated native Paints for zero-allocation batch drawPoints
    val corePaints = remember {
        Array(ParticleEngine.MAX_SPECIES) { idx ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SpeciesPalette[idx % SpeciesPalette.size].toArgb()
                strokeCap = Paint.Cap.ROUND
                style = Paint.Style.STROKE
            }
        }
    }
    val glowPaints = remember {
        Array(ParticleEngine.MAX_SPECIES) { idx ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = SpeciesPalette[idx % SpeciesPalette.size].copy(alpha = 0.22f).toArgb()
                strokeCap = Paint.Cap.ROUND
                style = Paint.Style.STROKE
            }
        }
    }
    val ghostPaints = remember {
        Array(ParticleEngine.MAX_SPECIES) { idx ->
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = desaturateAndDimArgb(SpeciesPalette[idx % SpeciesPalette.size].toArgb(), 0.60f, 0.68f)
                strokeCap = Paint.Cap.ROUND
                style = Paint.Style.STROKE
            }
        }
    }
    val ghostBandPts = remember {
        Array(GHOST_BANDS) { FloatArray(ParticleEngine.MAX_PARTICLES * 2) }
    }
    val ghostBandCounts = remember { IntArray(GHOST_BANDS) }
    val fadePaint = remember {
        Paint().apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
        }
    }
    val bitmapPaint = remember {
        Paint(Paint.FILTER_BITMAP_FLAG)
    }
    val trailHolder = remember { TrailBufferHolder() }

    LaunchedEffect(speciesColors, config.wrapGhostSaturation, config.wrapGhostBrightness) {
        for (idx in 0 until ParticleEngine.MAX_SPECIES) {
            val c = speciesColors.getOrElse(idx) { SpeciesPalette[idx % SpeciesPalette.size] }
            corePaints[idx].color = c.toArgb()
            glowPaints[idx].color = c.copy(alpha = 0.22f).toArgb()
            ghostPaints[idx].color = desaturateAndDimArgb(
                c.toArgb(),
                config.wrapGhostSaturation,
                config.wrapGhostBrightness,
            )
        }
        drawTick = System.nanoTime()
    }

    DisposableEffect(Unit) {
        onDispose {
            trailHolder.recycle()
        }
    }

    // Drive Canvas draw invalidation cleanly on every display VSync without recomposing parent UI.
    // When GPU compute renders the scene (transparentOverlay == true), skip VSync polling so the UI thread stays idle.
    LaunchedEffect(transparentOverlay) {
        if (transparentOverlay) return@LaunchedEffect
        var lastSeenVersion = -1L
        while (true) {
            withFrameNanos { frameTime ->
                val ver = engine.snapshotVersion.get()
                if (ver != lastSeenVersion || latestIsPlaying) {
                    lastSeenVersion = ver
                    drawTick = frameTime
                }
            }
        }
    }

    fun screenToWorld(screenOffset: Offset): Offset {
        val w = canvasSize.width.toFloat().coerceAtLeast(1f)
        val h = canvasSize.height.toFloat().coerceAtLeast(1f)
        val maxScale = if (latestConfig.pcModeEnabled) {
            ParticleEngine.MAX_WORLD_SCALE_PC
        } else {
            ParticleEngine.MAX_WORLD_SCALE_STANDARD
        }
        val safeScale = latestConfig.worldScale.coerceIn(0.5f, maxScale)
        val worldW = if (w >= h) {
            1000f * safeScale * (w / h).coerceIn(1f, 3.2f)
        } else {
            1000f * safeScale
        }
        val baseScale = w / worldW
        val cx = w * 0.5f
        val cy = h * 0.5f
        val wx = ((screenOffset.x - cx - latestPanX) / latestZoom + cx) / baseScale
        val wy = ((screenOffset.y - cy - latestPanY) / latestZoom + cy) / baseScale
        return Offset(wx, wy)
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(if (transparentOverlay) Color.Transparent else ObsidianVoid)
            .onSizeChanged { size ->
                canvasSize = size
                if (size.width > 0 && size.height > 0) {
                    onWorldSizeChanged(size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    var wasMultiTouch = false

                    if (latestTool != TouchTool.PAN_ZOOM) {
                        touchScreenPos = firstDown.position
                        val wPos = screenToWorld(firstDown.position)
                        onTouchPointer(true, wPos.x, wPos.y)
                        if (latestTool == TouchTool.SPAWN) {
                            onSpawnAt(wPos.x, wPos.y)
                        }
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedChanges = event.changes.filter { it.pressed }
                        if (pressedChanges.isEmpty()) break

                        if (pressedChanges.size >= 2) {
                            if (!wasMultiTouch) {
                                wasMultiTouch = true
                                touchScreenPos = null
                                onTouchPointer(false, 0f, 0f)
                            }
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (zoomChange != 1f || panChange != Offset.Zero) {
                                val minZoom = if (latestConfig.pcModeEnabled) 0.15f else 0.5f
                                val maxZoom = if (latestConfig.pcModeEnabled) 16.0f else 6.0f
                                val nextZoom = (latestZoom * zoomChange).coerceIn(minZoom, maxZoom)
                                onCameraChanged(
                                    nextZoom,
                                    latestPanX + panChange.x,
                                    latestPanY + panChange.y,
                                )
                            }
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (!wasMultiTouch) {
                            val change: PointerInputChange = pressedChanges.first()
                            if (latestTool == TouchTool.PAN_ZOOM) {
                                val delta = change.position - change.previousPosition
                                if (delta != Offset.Zero) {
                                    onCameraChanged(
                                        latestZoom,
                                        latestPanX + delta.x,
                                        latestPanY + delta.y,
                                    )
                                }
                                change.consume()
                            } else {
                                touchScreenPos = change.position
                                val wPos = screenToWorld(change.position)
                                onTouchPointer(true, wPos.x, wPos.y)
                                change.consume()
                            }
                        }
                    }

                    touchScreenPos = null
                    onTouchPointer(false, 0f, 0f)
                }
            },
    ) {
        // Subscribe this DrawScope to drawTick so only Draw phase reruns
        @Suppress("UNUSED_VARIABLE")
        val tick = drawTick

        if (!transparentOverlay) {
            engine.copyLatestSnapshot(uiSnapshot)
        }

        val canvasW = size.width
        val canvasH = size.height
        if (canvasW <= 0f || canvasH <= 0f) return@Canvas

        val (worldW, worldH) = if (transparentOverlay) {
            engine.getWorldDimensions().let { (w, h) -> w.coerceAtLeast(1f) to h.coerceAtLeast(1f) }
        } else {
            uiSnapshot.worldWidth.coerceAtLeast(1f) to uiSnapshot.worldHeight.coerceAtLeast(1f)
        }
        val baseScale = canvasW / worldW
        val cx = canvasW * 0.5f
        val cy = canvasH * 0.5f

        val worldScaleFactor = latestConfig.worldScale.coerceIn(0.5f, ParticleEngine.MAX_WORLD_SCALE_PC)
        val refScale = baseScale * worldScaleFactor
        val minRadiusWorld = 0.9f / (baseScale * cameraZoom).coerceAtLeast(0.005f)
        val radiusWorld = (latestConfig.particleRadius / refScale.coerceAtLeast(0.01f))
            .coerceAtLeast(minRadiusWorld)
        val strokeCore = (radiusWorld * 2f).coerceAtLeast(1.2f)
        val strokeGlow = strokeCore * 2.8f

        val sCount = uiSnapshot.speciesCount
        for (s in 0 until sCount) {
            corePaints[s].strokeWidth = strokeCore
            glowPaints[s].strokeWidth = strokeGlow
            ghostPaints[s].strokeWidth = strokeCore
        }

        val highCountMode = uiSnapshot.totalParticles > 12_000

        val native = drawContext.canvas.nativeCanvas

        // Optional motion trails offscreen buffer (skipped in >12k high-count PC mode or GPU overlay mode)
        if (latestConfig.trailsEnabled && !highCountMode && !transparentOverlay) {
            val trailCanvas = trailHolder.ensure(canvasW.roundToInt(), canvasH.roundToInt())
            val bmp = trailHolder.bitmap
            if (trailCanvas != null && bmp != null) {
                val cameraMoved = trailHolder.lastZoom != cameraZoom ||
                    trailHolder.lastPanX != cameraPanX ||
                    trailHolder.lastPanY != cameraPanY ||
                    trailHolder.lastWorldScale != latestConfig.worldScale
                if (cameraMoved) {
                    trailHolder.clear()
                    trailHolder.lastZoom = cameraZoom
                    trailHolder.lastPanX = cameraPanX
                    trailHolder.lastPanY = cameraPanY
                    trailHolder.lastWorldScale = latestConfig.worldScale
                }

                // Fade previous trails cleanly down to transparent alpha (zero 8-bit ghosting)
                val persistence = latestConfig.trailPersistence.coerceIn(0.4f, 0.96f)
                val fadeAlpha = ((1f - persistence) * 255f).roundToInt().coerceIn(8, 180)
                fadePaint.color = android.graphics.Color.argb(fadeAlpha, 0, 0, 0)
                trailCanvas.drawRect(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(), fadePaint)

                // Draw faint glowing trail stamps at 0.5x scale
                trailCanvas.save()
                trailCanvas.scale(0.5f, 0.5f)
                trailCanvas.translate(cx + cameraPanX, cy + cameraPanY)
                trailCanvas.scale(cameraZoom, cameraZoom)
                trailCanvas.translate(-cx, -cy)
                trailCanvas.scale(baseScale, baseScale)

                for (s in 0 until sCount) {
                    val count = uiSnapshot.speciesCounts[s]
                    if (count > 0) {
                        corePaints[s].alpha = 180
                        trailCanvas.drawPoints(uiSnapshot.speciesPoints[s], 0, count * 2, corePaints[s])
                        corePaints[s].alpha = 255
                    }
                }
                trailCanvas.restore()

                // Blit trail buffer onto Compose canvas
                native.save()
                native.scale(canvasW / bmp.width.toFloat(), canvasH / bmp.height.toFloat())
                native.drawBitmap(bmp, 0f, 0f, bitmapPaint)
                native.restore()
            }
        } else {
            trailHolder.clear()
        }

        // Draw crisp world bounds & particles
        native.save()
        native.translate(cx + cameraPanX, cy + cameraPanY)
        native.scale(cameraZoom, cameraZoom)
        native.translate(-cx, -cy)
        native.scale(baseScale, baseScale)

        if (!transparentOverlay) {
            // Draw faded low-saturation wraparound edge ghosts only for edges visible outside the border
            if (latestConfig.boundaryMode == BoundaryMode.WRAP && latestConfig.wrapGhostsEnabled && !highCountMode) {
                val invZoom = 1f / cameraZoom.coerceAtLeast(0.01f)
                val invBase = 1f / baseScale.coerceAtLeast(0.0001f)
                val visMinX = ((-cx - cameraPanX) * invZoom + cx) * invBase
                val visMaxX = ((canvasW - cx - cameraPanX) * invZoom + cx) * invBase
                val visMinY = ((-cy - cameraPanY) * invZoom + cy) * invBase
                val visMaxY = ((canvasH - cy - cameraPanY) * invZoom + cy) * invBase
                val showL = visMinX < -1f
                val showR = visMaxX > worldW + 1f
                val showT = visMinY < -1f
                val showB = visMaxY > worldH + 1f
                if (showL || showR || showT || showB) {
                    val fadeFrac = latestConfig.wrapGhostFadeFraction.coerceIn(0.15f, 1.0f)
                    val fadeRange = max(120f, min(worldW, worldH) * fadeFrac)
                    val maxCap = ParticleEngine.MAX_PARTICLES * 2
                    for (s in 0 until sCount) {
                        val count = uiSnapshot.speciesCounts[s]
                        if (count <= 0) continue
                        ghostBandCounts.fill(0)
                        val pts = uiSnapshot.speciesPoints[s]
                        for (k in 0 until count) {
                            val px = pts[k * 2]
                            val py = pts[k * 2 + 1]
                            val nearL = showR && px < fadeRange
                            val nearR = showL && worldW - px < fadeRange
                            val nearT = showB && py < fadeRange
                            val nearB = showT && worldH - py < fadeRange
                            if (!nearL && !nearR && !nearT && !nearB) continue

                            for (tileY in -1..1) {
                                if (tileY == -1 && !nearB) continue
                                if (tileY == 1 && !nearT) continue
                                val gy = py + tileY * worldH
                                val outY = max(0f, max(-gy, gy - worldH))
                                for (tileX in -1..1) {
                                    if (tileX == 0 && tileY == 0) continue
                                    if (tileX == -1 && !nearR) continue
                                    if (tileX == 1 && !nearL) continue
                                    val gx = px + tileX * worldW
                                    val outX = max(0f, max(-gx, gx - worldW))
                                    val dist = sqrt(outX * outX + outY * outY)
                                    if (dist >= fadeRange) continue
                                    val band = ((dist / fadeRange) * GHOST_BANDS).toInt().coerceIn(0, GHOST_BANDS - 1)
                                    val idx = ghostBandCounts[band]
                                    if (idx + 2 <= maxCap) {
                                        val arr = ghostBandPts[band]
                                        arr[idx] = gx
                                        arr[idx + 1] = gy
                                        ghostBandCounts[band] = idx + 2
                                    }
                                }
                            }
                        }
                        val gPaint = ghostPaints[s]
                        for (b in 0 until GHOST_BANDS) {
                            val floatCount = ghostBandCounts[b]
                            if (floatCount > 0) {
                                gPaint.alpha = GHOST_BAND_ALPHAS[b]
                                native.drawPoints(ghostBandPts[b], 0, floatCount, gPaint)
                            }
                        }
                    }
                }
            }

            if (latestConfig.glowEnabled && !highCountMode) {
                for (s in 0 until sCount) {
                    val count = uiSnapshot.speciesCounts[s]
                    if (count > 0) {
                        native.drawPoints(uiSnapshot.speciesPoints[s], 0, count * 2, glowPaints[s])
                    }
                }
            }

            val prevStroke = corePaints[0].strokeWidth
            if (highCountMode) {
                val crispStroke = (radiusWorld * 1.6f).coerceIn(1.0f, 12.0f)
                for (s in 0 until sCount) {
                    corePaints[s].strokeWidth = crispStroke
                    val count = uiSnapshot.speciesCounts[s]
                    if (count > 0) {
                        native.drawPoints(uiSnapshot.speciesPoints[s], 0, count * 2, corePaints[s])
                    }
                }
                for (s in 0 until sCount) {
                    corePaints[s].strokeWidth = prevStroke
                }
            } else {
                for (s in 0 until sCount) {
                    val count = uiSnapshot.speciesCounts[s]
                    if (count > 0) {
                        native.drawPoints(uiSnapshot.speciesPoints[s], 0, count * 2, corePaints[s])
                    }
                }
            }
        }

        // Solid white simulation area border (drawn over both CPU and GPU particles)
        drawRect(
            color = Color.White,
            topLeft = Offset.Zero,
            size = Size(worldW, worldH),
            style = Stroke(width = 2f / baseScale),
        )

        native.restore()

        // Touch force field / spawn indicator ring (live during touch or brush editing preview)
        val previewPos = touchScreenPos ?: if (showBrushPreview && activeTool != TouchTool.PAN_ZOOM) {
            Offset(cx, cy)
        } else null
        previewPos?.let { pos ->
            val selectedSpawn = latestConfig.spawnSpeciesIndex
                .takeIf { it in 0 until latestConfig.speciesCount }
            val ringColor = when (activeTool) {
                TouchTool.ATTRACT -> LabCyan
                TouchTool.REPEL -> LabCoral
                TouchTool.VORTEX -> LabAmber
                TouchTool.SPAWN -> selectedSpawn?.let {
                    speciesColors.getOrElse(it) { SpeciesPalette[it % SpeciesPalette.size] }
                } ?: LabEmerald
                TouchTool.PAN_ZOOM -> Color.Transparent
            }
            if (ringColor != Color.Transparent) {
                val viewScale = (latestConfig.worldScale / cameraZoom.coerceAtLeast(0.15f)).coerceIn(0.15f, 32f)
                val baseBrush = latestConfig.brushRadius.coerceIn(30f, 360f)
                val worldRadius = if (activeTool == TouchTool.SPAWN) {
                    (baseBrush * 0.35f) * viewScale
                } else {
                    baseBrush * viewScale
                }
                val radiusPx = (worldRadius * baseScale * cameraZoom).coerceAtLeast(10.dp.toPx())
                drawCircle(
                    color = ringColor.copy(alpha = if (touchScreenPos != null) 0.12f else 0.08f),
                    radius = radiusPx,
                    center = pos,
                )
                drawCircle(
                    color = ringColor.copy(alpha = if (touchScreenPos != null) 0.78f else 0.60f),
                    radius = radiusPx,
                    center = pos,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }
    }
}
