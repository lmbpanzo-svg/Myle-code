package com.example.calculator.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.calculator.engine.MathEngine
import com.example.calculator.model.AngleUnit
import com.example.calculator.model.GraphFunctionItem
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCalculatorPalette
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

@Composable
fun GraphScreen(
    functions: List<GraphFunctionItem>,
    angleUnit: AngleUnit,
    onAddFunction: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onRemoveFunction: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val palette = LocalCalculatorPalette.current
    val lineColors = remember(palette) {
        listOf(
            palette.accentCyan,
            palette.accentAmber,
            palette.accentEmerald,
            palette.accentViolet
        )
    }

    var newExpr by remember { mutableStateOf("") }
    var centerX by remember { mutableFloatStateOf(0f) }
    var centerY by remember { mutableFloatStateOf(0f) }
    var unitsPerScreenWidth by remember { mutableFloatStateOf(12f) }
    var traceX by remember { mutableStateOf<Double?>(0.0) }

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val axisColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                    Column {
                        Text("Function Grapher", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Drag to pan · Tap buttons to zoom · Angle: ${angleUnit.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = { unitsPerScreenWidth = (unitsPerScreenWidth * 0.7f).coerceAtLeast(1f) }) {
                        Icon(Icons.Outlined.ZoomIn, contentDescription = "Zoom in")
                    }
                    IconButton(onClick = { unitsPerScreenWidth = (unitsPerScreenWidth * 1.4f).coerceAtMost(200f) }) {
                        Icon(Icons.Outlined.ZoomOut, contentDescription = "Zoom out")
                    }
                    IconButton(onClick = {
                        centerX = 0f
                        centerY = 0f
                        unitsPerScreenWidth = 12f
                        traceX = 0.0
                    }) {
                        Icon(Icons.Outlined.MyLocation, contentDescription = "Reset origin")
                    }
                }
            }

            // Interactive Canvas Plotter
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .testTag("graph_canvas_card")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(unitsPerScreenWidth) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val scale = unitsPerScreenWidth / size.width.toFloat()
                                    centerX -= dragAmount.x * scale
                                    centerY += dragAmount.y * scale
                                    traceX = centerX.toDouble()
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        if (w <= 0f || h <= 0f) return@Canvas

                        val scale = w / unitsPerScreenWidth // px per math unit
                        val xMin = centerX - (w / 2f) / scale
                        val xMax = centerX + (w / 2f) / scale
                        val yMin = centerY - (h / 2f) / scale
                        val yMax = centerY + (h / 2f) / scale

                        fun toScreenX(x: Float): Float = (x - xMin) * scale
                        fun toScreenY(y: Float): Float = h - (y - yMin) * scale

                        // Grid lines
                        val step = when {
                            unitsPerScreenWidth > 60f -> 10f
                            unitsPerScreenWidth > 24f -> 5f
                            unitsPerScreenWidth > 8f -> 1f
                            else -> 0.5f
                        }

                        var gx = floor(xMin / step) * step
                        while (gx <= xMax) {
                            val sx = toScreenX(gx)
                            drawLine(gridColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                            gx += step
                        }
                        var gy = floor(yMin / step) * step
                        while (gy <= yMax) {
                            val sy = toScreenY(gy)
                            drawLine(gridColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                            gy += step
                        }

                        // Axes
                        val originX = toScreenX(0f)
                        val originY = toScreenY(0f)
                        if (originX in 0f..w) {
                            drawLine(axisColor, Offset(originX, 0f), Offset(originX, h), strokeWidth = 2.5f)
                        }
                        if (originY in 0f..h) {
                            drawLine(axisColor, Offset(0f, originY), Offset(w, originY), strokeWidth = 2.5f)
                        }

                        // Plot each visible function
                        val samples = 240
                        functions.filter { it.visible }.forEach { fn ->
                            val color = lineColors[fn.colorIndex % lineColors.size]
                            val path = Path()
                            var started = false
                            var prevYScreen = 0f

                            for (i in 0..samples) {
                                val mathX = xMin + (i.toFloat() / samples) * (xMax - xMin)
                                val mathY = MathEngine.evaluateForGraph(fn.expression, mathX.toDouble(), angleUnit)
                                if (mathY == null || abs(mathY) > 1e5) {
                                    started = false
                                    continue
                                }
                                val sx = toScreenX(mathX)
                                val sy = toScreenY(mathY.toFloat())
                                if (!started || abs(sy - prevYScreen) > h * 1.2f) {
                                    path.moveTo(sx, sy)
                                    started = true
                                } else {
                                    path.lineTo(sx, sy)
                                }
                                prevYScreen = sy
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(width = 4f, cap = StrokeCap.Round)
                            )
                        }
                    }

                    // Trace readout pill
                    val tx = traceX ?: 0.0
                    val firstFn = functions.firstOrNull { it.visible }
                    val ty = firstFn?.let { MathEngine.evaluateForGraph(it.expression, tx, angleUnit) }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        val yStr = if (ty != null) MathEngine.formatReal(ty, 3, useThousands = false) else "—"
                        Text(
                            text = "x=${MathEngine.formatReal(tx, 2, useThousands = false)}  y=$yStr",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Add Function Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newExpr,
                    onValueChange = { newExpr = it },
                    label = { Text("f(x) = e.g. cos(x) + 0.5*x") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newExpr.isNotBlank()) {
                            onAddFunction(newExpr)
                            newExpr = ""
                        }
                    },
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add function")
                }
            }

            // Quick presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("cos(x)", "x^3 - 3*x", "sqrt(abs(x))", "ln(abs(x)+0.1)", "tan(x)").forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onAddFunction(preset) }
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Function list
            functions.forEach { item ->
                val color = lineColors[item.colorIndex % lineColors.size]
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "y = ${item.expression}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onToggleVisibility(item.id) }) {
                            Icon(
                                imageVector = if (item.visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                contentDescription = "Toggle function"
                            )
                        }
                        IconButton(onClick = { onRemoveFunction(item.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove function")
                        }
                    }
                }
            }
        }
    }
}
