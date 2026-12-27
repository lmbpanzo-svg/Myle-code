package com.example.particlelife.ui.components

import android.app.ActivityManager
import android.content.Context
import android.opengl.GLES31
import android.opengl.GLSurfaceView
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import com.example.particlelife.engine.ParticleEngine
import com.example.particlelife.model.BoundaryMode
import com.example.particlelife.model.SimulationConfig
import com.example.particlelife.model.TouchTool
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.IntBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Checks whether the device advertises OpenGL ES 3.1+ for hardware compute shaders.
 */
fun isGles31Supported(context: Context): Boolean {
    return try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val version = am?.deviceConfigurationInfo?.reqGlEsVersion ?: 0
        version >= 0x00030001
    } catch (_: Exception) {
        false
    }
}

private const val TAG = "GpuParticleView"
private const val MAX_GRID_CELLS = 262_144
private const val HIGH_COUNT_THRESHOLD = 12_000
private const val HIGH_COUNT_NEIGHBOR_CAP = 42

private const val GLSL_CLEAR = """#version 310 es
layout(local_size_x = 256) in;
layout(std430, binding = 0) buffer GridHead { int gridHead[]; };
uniform int uTotalCells;
void main() {
    uint i = gl_GlobalInvocationID.x;
    if (int(i) < uTotalCells) {
        gridHead[i] = -1;
    }
}
"""

private const val GLSL_BUILD = """#version 310 es
layout(local_size_x = 256) in;
layout(std430, binding = 0) readonly buffer Particles { vec4 particles[]; };
layout(std430, binding = 1) buffer GridHead { int gridHead[]; };
layout(std430, binding = 2) buffer GridNext { int gridNext[]; };
uniform int uCount;
uniform int uCols;
uniform int uRows;
uniform float uInvCellW;
uniform float uInvCellH;
void main() {
    uint i = gl_GlobalInvocationID.x;
    if (int(i) >= uCount) return;
    vec2 p = particles[i].xy;
    int cx = clamp(int(floor(p.x * uInvCellW)), 0, uCols - 1);
    int cy = clamp(int(floor(p.y * uInvCellH)), 0, uRows - 1);
    int cell = cy * uCols + cx;
    int prev = atomicExchange(gridHead[cell], int(i));
    gridNext[i] = prev;
}
"""

private const val GLSL_STEP = """#version 310 es
layout(local_size_x = 64) in;
layout(std430, binding = 0) readonly buffer ParticlesIn { vec4 particlesIn[]; };
layout(std430, binding = 1) writeonly buffer ParticlesOut { vec4 particlesOut[]; };
layout(std430, binding = 2) readonly buffer Types { int types[]; };
layout(std430, binding = 3) readonly buffer DensityIn { int densityIn[]; };
layout(std430, binding = 4) writeonly buffer DensityOut { int densityOut[]; };
layout(std430, binding = 5) readonly buffer GridHead { int gridHead[]; };
layout(std430, binding = 6) readonly buffer GridNext { int gridNext[]; };
layout(std140, binding = 0) uniform Matrices {
    vec4 uForceMat[16];
    vec4 uMaxRMat[16];
    vec4 uMinRMat[16];
};
float pickComp(vec4 v, int c) {
    if (c == 0) return v.x;
    if (c == 1) return v.y;
    if (c == 2) return v.z;
    return v.w;
}
uniform int uCount;
uniform int uCols;
uniform int uRows;
uniform int uWrap;
uniform int uCrowdOn;
uniform int uCrowdThresh;
uniform int uMaxNeighbors;
uniform int uTouchTool;
uniform float uWorldW;
uniform float uWorldH;
uniform float uInvCellW;
uniform float uInvCellH;
uniform float uAccelScale;
uniform float uFriction;
uniform float uSubDt;
uniform float uParticleRadius;
uniform float uCrowdRadiusSq;
uniform float uInvCrowdRadius;
uniform float uInvCrowdThresh;
uniform float uCrowdStrength;
uniform float uTouchX;
uniform float uTouchY;
uniform float uTouchRadius;
uniform float uTouchStrength;
uniform float uShiftX;
uniform float uShiftY;

float wrapCoord(float v, float maxV) {
    float m = v - floor(v / maxV) * maxV;
    return (m >= maxV || m < 0.0) ? 0.0 : m;
}

void main() {
    uint idx = gl_GlobalInvocationID.x;
    if (int(idx) >= uCount) return;
    int i = int(idx);
    vec4 pv = particlesIn[i];
    float xi = pv.x;
    float yi = pv.y;
    float vxi = pv.z;
    float vyi = pv.w;
    int tOff = types[i] * 8;
    int dI = densityIn[i];
    float halfW = uWorldW * 0.5;
    float halfH = uWorldH * 0.5;
    int cx = clamp(int(floor(xi * uInvCellW)), 0, uCols - 1);
    int cy = clamp(int(floor(yi * uInvCellH)), 0, uRows - 1);

    int minY = (uWrap != 0) ? (cy - 1) : max(0, cy - 1);
    int maxY = (uWrap != 0) ? (cy + 1) : min(uRows - 1, cy + 1);
    int minX = (uWrap != 0) ? (cx - 1) : max(0, cx - 1);
    int maxX = (uWrap != 0) ? (cx + 1) : min(uCols - 1, cx + 1);

    float totalFx = 0.0;
    float totalFy = 0.0;
    int localCount = 0;
    int checked = 0;

    for (int dyCell = minY; dyCell <= maxY; dyCell++) {
        if (checked >= uMaxNeighbors) break;
        int ny = dyCell;
        if (uWrap != 0) {
            if (ny < 0) ny += uRows;
            else if (ny >= uRows) ny -= uRows;
        }
        int rowOff = ny * uCols;
        for (int dxCell = minX; dxCell <= maxX; dxCell++) {
            if (checked >= uMaxNeighbors) break;
            int nx = dxCell;
            if (uWrap != 0) {
                if (nx < 0) nx += uCols;
                else if (nx >= uCols) nx -= uCols;
            }
            int j = gridHead[rowOff + nx];
            while (j != -1 && checked < uMaxNeighbors) {
                if (j != i) {
                    vec2 pj = particlesIn[j].xy;
                    float dx = pj.x - xi;
                    float dy = pj.y - yi;
                    if (uWrap != 0) {
                        if (dx > halfW) dx -= uWorldW; else if (dx < -halfW) dx += uWorldW;
                        if (dy > halfH) dy -= uWorldH; else if (dy < -halfH) dy += uWorldH;
                    }
                    float dSq = dx * dx + dy * dy;
                    int pairIdx = tOff + types[j];
                    int mVec = pairIdx >> 2;
                    int mComp = pairIdx & 3;
                    float pairRMax = pickComp(uMaxRMat[mVec], mComp);
                    if (dSq < pairRMax * pairRMax) {
                        checked++;
                        if (dSq < uCrowdRadiusSq) localCount++;
                        if (dSq > 1e-4) {
                            float dist = sqrt(dSq);
                            float pairRMin = clamp(pickComp(uMinRMat[mVec], mComp), 4.0, pairRMax * 0.90);
                            float f;
                            if (dist < pairRMin) {
                                f = dist / pairRMin - 1.0;
                            } else {
                                float span = max(1.0, pairRMax - pairRMin);
                                f = pickComp(uForceMat[mVec], mComp) * (1.0 - abs(2.0 * dist - pairRMax - pairRMin) / span);
                            }
                            if (uCrowdOn != 0 && dSq < uCrowdRadiusSq) {
                                float exI = float(max(0, dI - uCrowdThresh));
                                float exJ = float(max(0, densityIn[j] - uCrowdThresh));
                                float avgEx = (exI + exJ) * 0.5;
                                if (avgEx > 0.0) {
                                    float falloff = 1.0 - dist * uInvCrowdRadius;
                                    f -= min(4.0, avgEx * uInvCrowdThresh) * uCrowdStrength * falloff;
                                }
                            }
                            float s = f / dist;
                            totalFx += dx * s;
                            totalFy += dy * s;
                        }
                    }
                }
                j = gridNext[j];
            }
        }
    }

    densityOut[i] = localCount;
    float ax = totalFx * uAccelScale;
    float ay = totalFy * uAccelScale;

    if (uTouchTool != 0) {
        float tdx = uTouchX - xi;
        float tdy = uTouchY - yi;
        if (uWrap != 0) {
            if (tdx > halfW) tdx -= uWorldW; else if (tdx < -halfW) tdx += uWorldW;
            if (tdy > halfH) tdy -= uWorldH; else if (tdy < -halfH) tdy += uWorldH;
        }
        float tdSq = tdx * tdx + tdy * tdy;
        if (tdSq >= 1.0 && tdSq <= uTouchRadius * uTouchRadius) {
            float td = sqrt(tdSq);
            float str = uTouchStrength * (1.0 - td / uTouchRadius);
            float ux = tdx / td;
            float uy = tdy / td;
            if (uTouchTool == 1) {
                ax += ux * str; ay += uy * str;
            } else if (uTouchTool == 2) {
                ax -= ux * str * 1.25; ay -= uy * str * 1.25;
            } else if (uTouchTool == 3) {
                ax += (-uy * str * 1.2) + (ux * str * 0.25);
                ay += (ux * str * 1.2) + (uy * str * 0.25);
            }
        }
    }

    float nvx = vxi * uFriction + ax * uSubDt;
    float nvy = vyi * uFriction + ay * uSubDt;
    float nx = xi + nvx * uSubDt + uShiftX;
    float ny = yi + nvy * uSubDt + uShiftY;
    float margin = max(2.0, uParticleRadius);
    if (uWrap != 0) {
        nx = wrapCoord(nx, uWorldW);
        ny = wrapCoord(ny, uWorldH);
    } else {
        if (nx < margin) { nx = margin; if (nvx < 0.0) nvx = -nvx * 0.75; }
        else if (nx > uWorldW - margin) { nx = uWorldW - margin; if (nvx > 0.0) nvx = -nvx * 0.75; }
        if (ny < margin) { ny = margin; if (nvy < 0.0) nvy = -nvy * 0.75; }
        else if (ny > uWorldH - margin) { ny = uWorldH - margin; if (nvy > 0.0) nvy = -nvy * 0.75; }
    }
    particlesOut[i] = vec4(nx, ny, nvx, nvy);
}
"""

private const val GLSL_VERT = """#version 310 es
layout(location = 0) in vec2 aPos;
layout(location = 1) in int aType;
uniform vec3 uColors[8];
uniform float uCanvasW;
uniform float uCanvasH;
uniform float uBaseScale;
uniform float uCameraZoom;
uniform float uPanX;
uniform float uPanY;
uniform float uPointSizePx;
uniform float uWorldW;
uniform float uWorldH;
uniform vec2 uGhostOffset;
uniform float uGhostFadeRange;
uniform float uGhostSat;
uniform float uGhostBri;
uniform int uGhostOn;
out vec3 vColor;
out float vAlphaScale;
void main() {
    vec2 p = aPos + uGhostOffset;
    vec3 baseCol = uColors[aType & 7];
    if (uGhostOn != 0) {
        float outX = max(0.0, max(-p.x, p.x - uWorldW));
        float outY = max(0.0, max(-p.y, p.y - uWorldH));
        float dist = sqrt(outX * outX + outY * outY);
        if (dist >= uGhostFadeRange) {
            gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
            gl_PointSize = 0.0;
            vColor = vec3(0.0);
            vAlphaScale = 0.0;
            return;
        }
        float t = dist / uGhostFadeRange;
        float fade = (1.0 - t) * (1.0 - t);
        float lum = dot(baseCol, vec3(0.299, 0.587, 0.114));
        vColor = mix(vec3(lum), baseCol, uGhostSat) * uGhostBri;
        vAlphaScale = fade * 0.78;
    } else {
        vColor = baseCol;
        vAlphaScale = 1.0;
    }
    float cx = uCanvasW * 0.5;
    float cy = uCanvasH * 0.5;
    float sx = (p.x * uBaseScale - cx) * uCameraZoom + cx + uPanX;
    float sy = (p.y * uBaseScale - cy) * uCameraZoom + cy + uPanY;
    float ndcX = (sx / uCanvasW) * 2.0 - 1.0;
    float ndcY = 1.0 - (sy / uCanvasH) * 2.0;
    gl_Position = vec4(ndcX, ndcY, 0.0, 1.0);
    gl_PointSize = max(1.5, uPointSizePx);
}
"""

private const val GLSL_FRAG = """#version 310 es
precision mediump float;
in vec3 vColor;
in float vAlphaScale;
uniform int uGlowOn;
out vec4 fragColor;
void main() {
    vec2 c = gl_PointCoord * 2.0 - 1.0;
    float r = length(c);
    if (r > 1.0) discard;
    if (uGlowOn != 0) {
        // Point quad is 2.8x core diameter; keep solid core edge right at r = 1/2.8 (~0.357) to match CPU 1:1
        // GLSL ES 3.10 requires edge0 < edge1 in smoothstep()
        float core = 1.0 - smoothstep(0.33, 0.41, r);
        float halo = (1.0 - smoothstep(0.32, 1.0, r)) * 0.24;
        float a = clamp(core + halo, 0.0, 1.0) * vAlphaScale;
        fragColor = vec4(vColor * a, a);
    } else {
        // Crisp solid disk matching CPU drawPoints diameter 1:1
        float a = (1.0 - smoothstep(0.78, 1.0, r)) * vAlphaScale;
        fragColor = vec4(vColor * a, a);
    }
}
"""

private class GpuParticleRenderer(
    private val engine: ParticleEngine,
    private val getConfig: () -> SimulationConfig,
    private val getColors: () -> List<Color>,
    private val getMatrix: () -> List<Float>,
    private val getMaxRadiusMatrix: () -> List<Float>,
    private val getMinRadiusMatrix: () -> List<Float>,
    private val getIsPlaying: () -> Boolean,
    private val getActiveTool: () -> TouchTool,
    private val getCameraZoom: () -> Float,
    private val getCameraPanX: () -> Float,
    private val getCameraPanY: () -> Float,
    private val getSyncVersion: () -> Long,
    private val onGpuStatus: (active: Boolean, fps: Int, note: String) -> Unit,
) : GLSurfaceView.Renderer {

    private var surfaceW = 1
    private var surfaceH = 1
    private var clearProg = 0
    private var buildProg = 0
    private var stepProg = 0
    private var renderProg = 0
    private var vao = 0

    private val particlesBuf = IntArray(2)
    private val densityBuf = IntArray(2)
    private var typesBuf = 0
    private var gridHeadBuf = 0
    private var gridNextBuf = 0
    private var matricesUbo = 0
    private var maxPointSizePx = 64f

    // Cached uniform locations (eliminates dozens of JNI lookups every frame)
    private var uClearTotalCells = -1
    private var uBuildCount = -1
    private var uBuildCols = -1
    private var uBuildRows = -1
    private var uBuildInvCellW = -1
    private var uBuildInvCellH = -1
    private var uStepCount = -1
    private var uStepCols = -1
    private var uStepRows = -1
    private var uStepWrap = -1
    private var uStepCrowdOn = -1
    private var uStepCrowdThresh = -1
    private var uStepMaxNeighbors = -1
    private var uStepTouchTool = -1
    private var uStepWorldW = -1
    private var uStepWorldH = -1
    private var uStepInvCellW = -1
    private var uStepInvCellH = -1
    private var uStepAccelScale = -1
    private var uStepFriction = -1
    private var uStepSubDt = -1
    private var uStepParticleRadius = -1
    private var uStepCrowdRadiusSq = -1
    private var uStepInvCrowdRadius = -1
    private var uStepInvCrowdThresh = -1
    private var uStepCrowdStrength = -1
    private var uStepTouchX = -1
    private var uStepTouchY = -1
    private var uStepTouchRadius = -1
    private var uStepTouchStrength = -1
    private var uStepShiftX = -1
    private var uStepShiftY = -1
    private var uRendColors = -1
    private var uRendCanvasW = -1
    private var uRendCanvasH = -1
    private var uRendBaseScale = -1
    private var uRendCameraZoom = -1
    private var uRendPanX = -1
    private var uRendPanY = -1
    private var uRendPointSizePx = -1
    private var uRendGlowOn = -1
    private var uRendWorldW = -1
    private var uRendWorldH = -1
    private var uRendGhostOffset = -1
    private var uRendGhostFadeRange = -1
    private var uRendGhostSat = -1
    private var uRendGhostBri = -1
    private var uRendGhostOn = -1

    private var pingPong = 0
    private var lastSyncVersion = -1L
    private var lastWorldW = 0f
    private var lastWorldH = 0f
    private var pendingShiftX = 0f
    private var pendingShiftY = 0f
    private var lastFrameNs = 0L
    private var fpsWindowStartNs = 0L
    private var frameCounter = 0
    private var initialized = false
    private var failed = false

    private val forceArr = FloatArray(64)
    private val maxRArr = FloatArray(64)
    private val minRArr = FloatArray(64)
    private val matricesPacked = FloatArray(192)
    private val matricesBuf: FloatBuffer = ByteBuffer.allocateDirect(192 * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val colorArr = FloatArray(24)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        try {
            clearProg = compileComputeProgram(GLSL_CLEAR)
            buildProg = compileComputeProgram(GLSL_BUILD)
            stepProg = compileComputeProgram(GLSL_STEP)
            renderProg = compileRenderProgram(GLSL_VERT, GLSL_FRAG)
            cacheUniformLocations()

            val range = FloatArray(2)
            GLES31.glGetFloatv(GLES31.GL_ALIASED_POINT_SIZE_RANGE, range, 0)
            maxPointSizePx = max(16f, range[1])

            val vaos = IntArray(1)
            GLES31.glGenVertexArrays(1, vaos, 0)
            vao = vaos[0]

            val bufs = IntArray(8)
            GLES31.glGenBuffers(8, bufs, 0)
            particlesBuf[0] = bufs[0]
            particlesBuf[1] = bufs[1]
            densityBuf[0] = bufs[2]
            densityBuf[1] = bufs[3]
            typesBuf = bufs[4]
            gridHeadBuf = bufs[5]
            gridNextBuf = bufs[6]
            matricesUbo = bufs[7]

            val maxP = ParticleEngine.PC_MAX_PARTICLES
            allocSsbo(particlesBuf[0], maxP * 16)
            allocSsbo(particlesBuf[1], maxP * 16)
            allocSsbo(densityBuf[0], maxP * 4)
            allocSsbo(densityBuf[1], maxP * 4)
            allocSsbo(typesBuf, maxP * 4)
            allocSsbo(gridHeadBuf, MAX_GRID_CELLS * 4)
            allocSsbo(gridNextBuf, maxP * 4)
            GLES31.glBindBuffer(GLES31.GL_UNIFORM_BUFFER, matricesUbo)
            GLES31.glBufferData(GLES31.GL_UNIFORM_BUFFER, 192 * 4, null, GLES31.GL_DYNAMIC_DRAW)

            GLES31.glEnable(GLES31.GL_BLEND)
            GLES31.glBlendFunc(GLES31.GL_ONE, GLES31.GL_ONE_MINUS_SRC_ALPHA)
            GLES31.glClearColor(6f / 255f, 10f / 255f, 20f / 255f, 1f)

            initialized = true
            failed = false
            lastSyncVersion = -1L
            lastFrameNs = System.nanoTime()
            fpsWindowStartNs = lastFrameNs
            frameCounter = 0
            onGpuStatus(true, 60, "GLES 3.1 Compute Active")
        } catch (e: Exception) {
            Log.e(TAG, "GLES 3.1 init failed, falling back to CPU", e)
            failed = true
            initialized = false
            onGpuStatus(false, 0, e.message ?: "GLES 3.1 init failed")
        }
    }

    private fun cacheUniformLocations() {
        uClearTotalCells = GLES31.glGetUniformLocation(clearProg, "uTotalCells")

        uBuildCount = GLES31.glGetUniformLocation(buildProg, "uCount")
        uBuildCols = GLES31.glGetUniformLocation(buildProg, "uCols")
        uBuildRows = GLES31.glGetUniformLocation(buildProg, "uRows")
        uBuildInvCellW = GLES31.glGetUniformLocation(buildProg, "uInvCellW")
        uBuildInvCellH = GLES31.glGetUniformLocation(buildProg, "uInvCellH")

        val matBlock = GLES31.glGetUniformBlockIndex(stepProg, "Matrices")
        if (matBlock != GLES31.GL_INVALID_INDEX) {
            GLES31.glUniformBlockBinding(stepProg, matBlock, 0)
        }
        uStepCount = GLES31.glGetUniformLocation(stepProg, "uCount")
        uStepCols = GLES31.glGetUniformLocation(stepProg, "uCols")
        uStepRows = GLES31.glGetUniformLocation(stepProg, "uRows")
        uStepWrap = GLES31.glGetUniformLocation(stepProg, "uWrap")
        uStepCrowdOn = GLES31.glGetUniformLocation(stepProg, "uCrowdOn")
        uStepCrowdThresh = GLES31.glGetUniformLocation(stepProg, "uCrowdThresh")
        uStepMaxNeighbors = GLES31.glGetUniformLocation(stepProg, "uMaxNeighbors")
        uStepTouchTool = GLES31.glGetUniformLocation(stepProg, "uTouchTool")
        uStepWorldW = GLES31.glGetUniformLocation(stepProg, "uWorldW")
        uStepWorldH = GLES31.glGetUniformLocation(stepProg, "uWorldH")
        uStepInvCellW = GLES31.glGetUniformLocation(stepProg, "uInvCellW")
        uStepInvCellH = GLES31.glGetUniformLocation(stepProg, "uInvCellH")
        uStepAccelScale = GLES31.glGetUniformLocation(stepProg, "uAccelScale")
        uStepFriction = GLES31.glGetUniformLocation(stepProg, "uFriction")
        uStepSubDt = GLES31.glGetUniformLocation(stepProg, "uSubDt")
        uStepParticleRadius = GLES31.glGetUniformLocation(stepProg, "uParticleRadius")
        uStepCrowdRadiusSq = GLES31.glGetUniformLocation(stepProg, "uCrowdRadiusSq")
        uStepInvCrowdRadius = GLES31.glGetUniformLocation(stepProg, "uInvCrowdRadius")
        uStepInvCrowdThresh = GLES31.glGetUniformLocation(stepProg, "uInvCrowdThresh")
        uStepCrowdStrength = GLES31.glGetUniformLocation(stepProg, "uCrowdStrength")
        uStepTouchX = GLES31.glGetUniformLocation(stepProg, "uTouchX")
        uStepTouchY = GLES31.glGetUniformLocation(stepProg, "uTouchY")
        uStepTouchRadius = GLES31.glGetUniformLocation(stepProg, "uTouchRadius")
        uStepTouchStrength = GLES31.glGetUniformLocation(stepProg, "uTouchStrength")
        uStepShiftX = GLES31.glGetUniformLocation(stepProg, "uShiftX")
        uStepShiftY = GLES31.glGetUniformLocation(stepProg, "uShiftY")

        uRendColors = GLES31.glGetUniformLocation(renderProg, "uColors")
        uRendCanvasW = GLES31.glGetUniformLocation(renderProg, "uCanvasW")
        uRendCanvasH = GLES31.glGetUniformLocation(renderProg, "uCanvasH")
        uRendBaseScale = GLES31.glGetUniformLocation(renderProg, "uBaseScale")
        uRendCameraZoom = GLES31.glGetUniformLocation(renderProg, "uCameraZoom")
        uRendPanX = GLES31.glGetUniformLocation(renderProg, "uPanX")
        uRendPanY = GLES31.glGetUniformLocation(renderProg, "uPanY")
        uRendPointSizePx = GLES31.glGetUniformLocation(renderProg, "uPointSizePx")
        uRendGlowOn = GLES31.glGetUniformLocation(renderProg, "uGlowOn")
        uRendWorldW = GLES31.glGetUniformLocation(renderProg, "uWorldW")
        uRendWorldH = GLES31.glGetUniformLocation(renderProg, "uWorldH")
        uRendGhostOffset = GLES31.glGetUniformLocation(renderProg, "uGhostOffset")
        uRendGhostFadeRange = GLES31.glGetUniformLocation(renderProg, "uGhostFadeRange")
        uRendGhostSat = GLES31.glGetUniformLocation(renderProg, "uGhostSat")
        uRendGhostBri = GLES31.glGetUniformLocation(renderProg, "uGhostBri")
        uRendGhostOn = GLES31.glGetUniformLocation(renderProg, "uGhostOn")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceW = max(1, width)
        surfaceH = max(1, height)
        GLES31.glViewport(0, 0, surfaceW, surfaceH)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!initialized || failed) return
        val cfg = getConfig()
        val n = cfg.particleCount.coerceIn(10, ParticleEngine.PC_MAX_PARTICLES)
        val sCount = cfg.speciesCount.coerceIn(1, ParticleEngine.MAX_SPECIES)

        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
        lastFrameNs = nowNs

        val (worldW, worldH) = engine.getWorldDimensions()
        val syncVer = getSyncVersion()
        if (syncVer != lastSyncVersion) {
            uploadFromEngine(n)
            lastSyncVersion = syncVer
            lastWorldW = worldW
            lastWorldH = worldH
            pendingShiftX = 0f
            pendingShiftY = 0f
        }

        if (lastWorldW > 0f && lastWorldH > 0f) {
            pendingShiftX += (worldW - lastWorldW) * 0.5f
            pendingShiftY += (worldH - lastWorldH) * 0.5f
        }
        lastWorldW = worldW
        lastWorldH = worldH

        packMatrices(sCount)
        val rMax = computeMaxRadius(sCount, cfg.rMax)
        val minCell = max(rMax, sqrt((worldW * worldH) / MAX_GRID_CELLS.toFloat()))
        val cols = max(1, floor(worldW / minCell).toInt())
        val rows = max(1, floor(worldH / minCell).toInt())
        val totalCells = min(MAX_GRID_CELLS, cols * rows)
        val invCellW = cols.toFloat() / worldW
        val invCellH = rows.toFloat() / worldH

        val playing = getIsPlaying()
        if (playing) {
            val rawDt = dt * cfg.timeScale
            val subSteps = if (rawDt > 0.028f && n <= HIGH_COUNT_THRESHOLD) 2 else 1
            val subDt = rawDt / subSteps
            val friction = 0.5f.pow(subDt / cfg.frictionHalfLife.coerceAtLeast(0.002f))
            val crowdRadius = max(10f, cfg.rMax * cfg.crowdRadiusFactor.coerceIn(0.25f, 1.0f))
            val viewScale = engine.effectiveBrushScale()
            val touchR = engine.effectiveTouchRadiusWorld()
            val tool = getActiveTool()
            val touchCode = if (engine.touchActive) {
                when (tool) {
                    TouchTool.ATTRACT -> 1
                    TouchTool.REPEL -> 2
                    TouchTool.VORTEX -> 3
                    TouchTool.PAN_ZOOM, TouchTool.SPAWN -> 0
                }
            } else 0
            val maxNb = when {
                n > HIGH_COUNT_THRESHOLD -> HIGH_COUNT_NEIGHBOR_CAP
                n > 4_000 -> 96
                else -> 256
            }
            val stepShiftX = pendingShiftX / subSteps
            val stepShiftY = pendingShiftY / subSteps
            pendingShiftX = 0f
            pendingShiftY = 0f

            // Upload packed matrices UBO once per frame
            System.arraycopy(forceArr, 0, matricesPacked, 0, 64)
            System.arraycopy(maxRArr, 0, matricesPacked, 64, 64)
            System.arraycopy(minRArr, 0, matricesPacked, 128, 64)
            matricesBuf.position(0)
            matricesBuf.put(matricesPacked)
            matricesBuf.position(0)
            GLES31.glBindBuffer(GLES31.GL_UNIFORM_BUFFER, matricesUbo)
            GLES31.glBufferSubData(GLES31.GL_UNIFORM_BUFFER, 0, 192 * 4, matricesBuf)

            repeat(subSteps) {
                // 1. Clear spatial grid heads
                GLES31.glUseProgram(clearProg)
                GLES31.glUniform1i(uClearTotalCells, totalCells)
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 0, gridHeadBuf)
                GLES31.glDispatchCompute(ceil(totalCells / 256.0).toInt(), 1, 1)
                GLES31.glMemoryBarrier(GLES31.GL_SHADER_STORAGE_BARRIER_BIT)

                // 2. Build atomic linked list
                GLES31.glUseProgram(buildProg)
                GLES31.glUniform1i(uBuildCount, n)
                GLES31.glUniform1i(uBuildCols, cols)
                GLES31.glUniform1i(uBuildRows, rows)
                GLES31.glUniform1f(uBuildInvCellW, invCellW)
                GLES31.glUniform1f(uBuildInvCellH, invCellH)
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 0, particlesBuf[pingPong])
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 1, gridHeadBuf)
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 2, gridNextBuf)
                GLES31.glDispatchCompute(ceil(n / 256.0).toInt(), 1, 1)
                GLES31.glMemoryBarrier(GLES31.GL_SHADER_STORAGE_BARRIER_BIT)

                // 3. Step forces & integrate
                val outIdx = pingPong xor 1
                GLES31.glUseProgram(stepProg)
                GLES31.glBindBufferBase(GLES31.GL_UNIFORM_BUFFER, 0, matricesUbo)
                GLES31.glUniform1i(uStepCount, n)
                GLES31.glUniform1i(uStepCols, cols)
                GLES31.glUniform1i(uStepRows, rows)
                GLES31.glUniform1i(uStepWrap, if (cfg.boundaryMode == BoundaryMode.WRAP) 1 else 0)
                GLES31.glUniform1i(uStepCrowdOn, if (cfg.crowdRepulsionEnabled) 1 else 0)
                GLES31.glUniform1i(uStepCrowdThresh, cfg.crowdThreshold)
                GLES31.glUniform1i(uStepMaxNeighbors, maxNb)
                GLES31.glUniform1i(uStepTouchTool, touchCode)
                GLES31.glUniform1f(uStepWorldW, worldW)
                GLES31.glUniform1f(uStepWorldH, worldH)
                GLES31.glUniform1f(uStepInvCellW, invCellW)
                GLES31.glUniform1f(uStepInvCellH, invCellH)
                GLES31.glUniform1f(uStepAccelScale, cfg.forceFactor * cfg.rMax)
                GLES31.glUniform1f(uStepFriction, friction)
                GLES31.glUniform1f(uStepSubDt, subDt)
                GLES31.glUniform1f(uStepParticleRadius, cfg.particleRadius)
                GLES31.glUniform1f(uStepCrowdRadiusSq, crowdRadius * crowdRadius)
                GLES31.glUniform1f(uStepInvCrowdRadius, 1f / crowdRadius)
                GLES31.glUniform1f(uStepInvCrowdThresh, 1f / cfg.crowdThreshold.coerceAtLeast(1))
                GLES31.glUniform1f(uStepCrowdStrength, cfg.crowdStrength)
                GLES31.glUniform1f(uStepTouchX, engine.touchWorldX)
                GLES31.glUniform1f(uStepTouchY, engine.touchWorldY)
                GLES31.glUniform1f(uStepTouchRadius, touchR)
                GLES31.glUniform1f(uStepTouchStrength, 2400f * viewScale.coerceIn(0.15f, ParticleEngine.MAX_WORLD_SCALE_PC))
                GLES31.glUniform1f(uStepShiftX, stepShiftX)
                GLES31.glUniform1f(uStepShiftY, stepShiftY)

                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 0, particlesBuf[pingPong])
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 1, particlesBuf[outIdx])
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 2, typesBuf)
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 3, densityBuf[pingPong])
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 4, densityBuf[outIdx])
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 5, gridHeadBuf)
                GLES31.glBindBufferBase(GLES31.GL_SHADER_STORAGE_BUFFER, 6, gridNextBuf)
                GLES31.glDispatchCompute(ceil(n / 64.0).toInt(), 1, 1)
                GLES31.glMemoryBarrier(GLES31.GL_SHADER_STORAGE_BARRIER_BIT or GLES31.GL_VERTEX_ATTRIB_ARRAY_BARRIER_BIT)

                pingPong = outIdx
            }
        }

        // 4. Render particles directly from GPU SSBO
        val colors = getColors()
        for (s in 0 until ParticleEngine.MAX_SPECIES) {
            val argb = colors.getOrNull(s)?.toArgb() ?: 0xFFFFFFFF.toInt()
            colorArr[s * 3] = ((argb shr 16) and 0xFF) / 255f
            colorArr[s * 3 + 1] = ((argb shr 8) and 0xFF) / 255f
            colorArr[s * 3 + 2] = (argb and 0xFF) / 255f
        }

        val cw = surfaceW.toFloat()
        val ch = surfaceH.toFloat()
        val baseScale = cw / worldW.coerceAtLeast(1f)
        val zoom = getCameraZoom()
        val refScale = baseScale * cfg.worldScale.coerceIn(0.5f, ParticleEngine.MAX_WORLD_SCALE_PC)
        val minRadiusWorld = 0.9f / (baseScale * zoom).coerceAtLeast(0.005f)
        val radiusWorld = (cfg.particleRadius / refScale.coerceAtLeast(0.01f)).coerceAtLeast(minRadiusWorld)
        val glowOn = cfg.glowEnabled && n <= 30_000
        val coreDiameterPx = radiusWorld * 2f * baseScale * zoom
        val pointSizePx = (if (glowOn) coreDiameterPx * 2.8f else coreDiameterPx)
            .coerceIn(if (glowOn) 3.0f else 2.0f, maxPointSizePx)

        GLES31.glClear(GLES31.GL_COLOR_BUFFER_BIT)
        GLES31.glUseProgram(renderProg)
        GLES31.glUniform3fv(uRendColors, 8, colorArr, 0)
        GLES31.glUniform1f(uRendCanvasW, cw)
        GLES31.glUniform1f(uRendCanvasH, ch)
        GLES31.glUniform1f(uRendBaseScale, baseScale)
        GLES31.glUniform1f(uRendCameraZoom, zoom)
        val panX = getCameraPanX()
        val panY = getCameraPanY()
        GLES31.glUniform1f(uRendPanX, panX)
        GLES31.glUniform1f(uRendPanY, panY)
        GLES31.glUniform1f(uRendPointSizePx, pointSizePx)
        GLES31.glUniform1f(uRendWorldW, worldW)
        GLES31.glUniform1f(uRendWorldH, worldH)
        val fadeRange = max(120f, min(worldW, worldH) * cfg.wrapGhostFadeFraction.coerceIn(0.15f, 1.0f))
        GLES31.glUniform1f(uRendGhostFadeRange, fadeRange)
        GLES31.glUniform1f(uRendGhostSat, cfg.wrapGhostSaturation.coerceIn(0f, 1f))
        GLES31.glUniform1f(uRendGhostBri, cfg.wrapGhostBrightness.coerceIn(0.2f, 1f))
        GLES31.glBindVertexArray(vao)
        GLES31.glBindBuffer(GLES31.GL_ARRAY_BUFFER, particlesBuf[pingPong])
        GLES31.glEnableVertexAttribArray(0)
        GLES31.glVertexAttribPointer(0, 2, GLES31.GL_FLOAT, false, 16, 0)
        GLES31.glBindBuffer(GLES31.GL_ARRAY_BUFFER, typesBuf)
        GLES31.glEnableVertexAttribArray(1)
        GLES31.glVertexAttribIPointer(1, 1, GLES31.GL_INT, 4, 0)

        // Draw faded low-saturation wrapped edge ghosts only for tiles visible outside the border
        if (cfg.boundaryMode == BoundaryMode.WRAP && cfg.wrapGhostsEnabled && n <= 40_000) {
            val invZoom = 1f / zoom.coerceAtLeast(0.01f)
            val invBase = 1f / baseScale.coerceAtLeast(0.0001f)
            val cx = cw * 0.5f
            val cy = ch * 0.5f
            val visMinX = ((-cx - panX) * invZoom + cx) * invBase
            val visMaxX = ((cw - cx - panX) * invZoom + cx) * invBase
            val visMinY = ((-cy - panY) * invZoom + cy) * invBase
            val visMaxY = ((ch - cy - panY) * invZoom + cy) * invBase
            val showL = visMinX < -1f
            val showR = visMaxX > worldW + 1f
            val showT = visMinY < -1f
            val showB = visMaxY > worldH + 1f
            if (showL || showR || showT || showB) {
                GLES31.glUniform1i(uRendGlowOn, 0)
                GLES31.glUniform1i(uRendGhostOn, 1)
                GLES31.glUniform1f(uRendPointSizePx, coreDiameterPx.coerceIn(2.0f, maxPointSizePx))
                for (ty in -1..1) {
                    if (ty == -1 && !showT) continue
                    if (ty == 1 && !showB) continue
                    for (tx in -1..1) {
                        if (tx == 0 && ty == 0) continue
                        if (tx == -1 && !showL) continue
                        if (tx == 1 && !showR) continue
                        GLES31.glUniform2f(uRendGhostOffset, tx * worldW, ty * worldH)
                        GLES31.glDrawArrays(GLES31.GL_POINTS, 0, n)
                    }
                }
                GLES31.glUniform1f(uRendPointSizePx, pointSizePx)
            }
        }

        GLES31.glUniform1i(uRendGlowOn, if (glowOn) 1 else 0)
        GLES31.glUniform1i(uRendGhostOn, 0)
        GLES31.glUniform2f(uRendGhostOffset, 0f, 0f)
        GLES31.glDrawArrays(GLES31.GL_POINTS, 0, n)

        if (playing) {
            frameCounter++
            val elapsedNs = nowNs - fpsWindowStartNs
            if (elapsedNs >= 500_000_000L) {
                val fps = ((frameCounter * 1_000_000_000L) / elapsedNs).toInt().coerceIn(1, 240)
                fpsWindowStartNs = nowNs
                frameCounter = 0
                onGpuStatus(true, fps, "GLES 3.1 Compute Active")
            }
        }
    }

    private fun uploadFromEngine(count: Int) {
        val pv = FloatArray(count * 4)
        val tp = IntArray(count)
        engine.exportStateForGpu(pv, tp, count)

        val pvBuf: FloatBuffer = ByteBuffer.allocateDirect(pv.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(pv); position(0) }
        val tpBuf: IntBuffer = ByteBuffer.allocateDirect(tp.size * 4)
            .order(ByteOrder.nativeOrder()).asIntBuffer().apply { put(tp); position(0) }

        pingPong = 0
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, particlesBuf[0])
        GLES31.glBufferSubData(GLES31.GL_SHADER_STORAGE_BUFFER, 0, pv.size * 4, pvBuf)
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, typesBuf)
        GLES31.glBufferSubData(GLES31.GL_SHADER_STORAGE_BUFFER, 0, tp.size * 4, tpBuf)

        val zeroBuf = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, densityBuf[0])
        GLES31.glBufferSubData(GLES31.GL_SHADER_STORAGE_BUFFER, 0, count * 4, zeroBuf)
        zeroBuf.position(0)
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, densityBuf[1])
        GLES31.glBufferSubData(GLES31.GL_SHADER_STORAGE_BUFFER, 0, count * 4, zeroBuf)
    }

    private fun packMatrices(sCount: Int) {
        val fMat = getMatrix()
        val maxM = getMaxRadiusMatrix()
        val minM = getMinRadiusMatrix()
        forceArr.fill(0f)
        maxRArr.fill(115f)
        minRArr.fill(30f)
        for (i in 0 until sCount) {
            for (j in 0 until sCount) {
                val src = i * sCount + j
                val dst = i * 8 + j
                if (src < fMat.size) forceArr[dst] = fMat[src]
                if (src < maxM.size) maxRArr[dst] = maxM[src].coerceIn(25f, 260f)
                if (src < minM.size) minRArr[dst] = minM[src].coerceIn(4f, 220f)
            }
        }
    }

    private fun computeMaxRadius(sCount: Int, baseRMax: Float): Float {
        var r = baseRMax.coerceIn(25f, 300f)
        for (i in 0 until sCount) {
            for (j in 0 until sCount) {
                val v = maxRArr[i * 8 + j]
                if (v > r) r = v
            }
        }
        return r.coerceIn(25f, 300f)
    }

    private fun allocSsbo(bufId: Int, bytes: Int) {
        GLES31.glBindBuffer(GLES31.GL_SHADER_STORAGE_BUFFER, bufId)
        GLES31.glBufferData(GLES31.GL_SHADER_STORAGE_BUFFER, bytes, null, GLES31.GL_DYNAMIC_DRAW)
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES31.glCreateShader(type)
        GLES31.glShaderSource(s, src)
        GLES31.glCompileShader(s)
        val ok = IntArray(1)
        GLES31.glGetShaderiv(s, GLES31.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) {
            val log = GLES31.glGetShaderInfoLog(s)
            GLES31.glDeleteShader(s)
            throw IllegalStateException("Shader compile error: $log")
        }
        return s
    }

    private fun compileComputeProgram(src: String): Int {
        val s = compileShader(GLES31.GL_COMPUTE_SHADER, src)
        val p = GLES31.glCreateProgram()
        GLES31.glAttachShader(p, s)
        GLES31.glLinkProgram(p)
        GLES31.glDeleteShader(s)
        val ok = IntArray(1)
        GLES31.glGetProgramiv(p, GLES31.GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) {
            val log = GLES31.glGetProgramInfoLog(p)
            GLES31.glDeleteProgram(p)
            throw IllegalStateException("Compute link error: $log")
        }
        return p
    }

    private fun compileRenderProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES31.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES31.GL_FRAGMENT_SHADER, fragSrc)
        val p = GLES31.glCreateProgram()
        GLES31.glAttachShader(p, vs)
        GLES31.glAttachShader(p, fs)
        GLES31.glLinkProgram(p)
        GLES31.glDeleteShader(vs)
        GLES31.glDeleteShader(fs)
        val ok = IntArray(1)
        GLES31.glGetProgramiv(p, GLES31.GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) {
            val log = GLES31.glGetProgramInfoLog(p)
            GLES31.glDeleteProgram(p)
            throw IllegalStateException("Render link error: $log")
        }
        return p
    }
}

/**
 * Hardware-accelerated OpenGL ES 3.1 compute + render surface used automatically in PC Mode.
 */
@Composable
fun GpuParticleSurface(
    engine: ParticleEngine,
    config: SimulationConfig,
    speciesColors: List<Color>,
    matrix: List<Float>,
    maxRadiusMatrix: List<Float>,
    minRadiusMatrix: List<Float>,
    isPlaying: Boolean,
    activeTool: TouchTool,
    cameraZoom: Float,
    cameraPanX: Float,
    cameraPanY: Float,
    syncVersion: Long,
    onGpuStatus: (active: Boolean, fps: Int, note: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cfgState by rememberUpdatedState(config)
    val colState by rememberUpdatedState(speciesColors)
    val matState by rememberUpdatedState(matrix)
    val maxRState by rememberUpdatedState(maxRadiusMatrix)
    val minRState by rememberUpdatedState(minRadiusMatrix)
    val playState by rememberUpdatedState(isPlaying)
    val toolState by rememberUpdatedState(activeTool)
    val zoomState by rememberUpdatedState(cameraZoom)
    val panXState by rememberUpdatedState(cameraPanX)
    val panYState by rememberUpdatedState(cameraPanY)
    val syncState by rememberUpdatedState(syncVersion)
    val statusState by rememberUpdatedState(onGpuStatus)

    val renderer = remember(engine) {
        GpuParticleRenderer(
            engine = engine,
            getConfig = { cfgState },
            getColors = { colState },
            getMatrix = { matState },
            getMaxRadiusMatrix = { maxRState },
            getMinRadiusMatrix = { minRState },
            getIsPlaying = { playState },
            getActiveTool = { toolState },
            getCameraZoom = { zoomState },
            getCameraPanX = { panXState },
            getCameraPanY = { panYState },
            getSyncVersion = { syncState },
            onGpuStatus = { active, fps, note -> statusState(active, fps, note) },
        )
    }

    AndroidView(
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(3)
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            }
        },
        modifier = modifier,
    )

    DisposableEffect(Unit) {
        onDispose {
            statusState(false, 0, "")
        }
    }
}
