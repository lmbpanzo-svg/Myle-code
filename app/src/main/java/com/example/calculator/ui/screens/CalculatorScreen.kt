package com.example.calculator.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calculator.model.CalculatorKey
import com.example.calculator.model.KeyType
import com.example.calculator.model.KeypadPage
import com.example.calculator.model.SymbolicSolveUiState
import com.example.calculator.ui.CalculatorUiState
import com.example.calculator.ui.KeypadDefinitions
import com.example.calculator.ui.components.SymbolicSolutionDialog
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalCalculatorPalette

@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    onKeyPressed: (CalculatorKey) -> Unit,
    onSwitchPage: () -> Unit,
    onSelectPage: (KeypadPage) -> Unit,
    onCycleAngleUnit: () -> Unit,
    onToggleFraction: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAllSymbols: () -> Unit,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
    onMemoryStore: () -> Unit,
    onSolveSymbolic: () -> Unit,
    onDismissSymbolic: () -> Unit,
    onUseAiExpression: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculatorPalette.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current

    fun performKey(key: CalculatorKey) {
        if (!key.enabled) return
        if (uiState.settings.hapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onKeyPressed(key)
    }

    val symbolicState = uiState.symbolicSolveState
    if (symbolicState is SymbolicSolveUiState.Success) {
        SymbolicSolutionDialog(
            result = symbolicState.result,
            onUseExpression = onUseAiExpression,
            onDismiss = onDismissSymbolic
        )
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactHeight = maxHeight < 520.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 12.dp, vertical = if (isCompactHeight) 2.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 6.dp)
        ) {
            // 1. Top Control Strip (Angle, Memory indicator, Scan Math CTA, History, Symbols, Settings)
            TopControlBar(
                angleLabel = uiState.settings.angleUnit.label,
                hasMemory = uiState.hasMemory,
                onCycleAngleUnit = onCycleAngleUnit,
                onOpenScan = onOpenScan,
                onOpenHistory = onOpenHistory,
                onOpenAllSymbols = onOpenAllSymbols,
                onOpenSettings = onOpenSettings,
            )

            // 2. Display Card
            DisplayPanel(
                uiState = uiState,
                onToggleFraction = onToggleFraction,
                onCopyResult = { textToCopy ->
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Cool Calculator Result", textToCopy))
                    Toast.makeText(context, "Copied $textToCopy", Toast.LENGTH_SHORT).show()
                },
                onSolveSymbolic = onSolveSymbolic,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (isCompactHeight) 0.38f else 0.30f, fill = true)
            )

            // 3. Programmer Base Readout (when on Page 5) or Memory Strip (Pages 1-4)
            if (uiState.currentPage == KeypadPage.PROGRAMMER) {
                BaseReadoutBar(uiState = uiState)
            } else {
                MemoryStrip(
                    hasMemory = uiState.hasMemory,
                    onMC = onMemoryClear,
                    onMR = onMemoryRecall,
                    onMPlus = onMemoryAdd,
                    onMMinus = onMemorySubtract,
                    onMS = onMemoryStore,
                )
            }

            // 4. Dedicated Page Switcher Bar (Pills + Prominent Next Page Button)
            PageSwitcherBar(
                currentPage = uiState.currentPage,
                onSelectPage = onSelectPage,
                onNextPage = {
                    if (uiState.settings.hapticEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onSwitchPage()
                }
            )

            // 5. Multi-Page Keypad Grid
            AnimatedContent(
                targetState = Triple(uiState.currentPage, uiState.isSecondFunction, uiState.baseMode),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (isCompactHeight) 0.62f else 0.70f, fill = true),
                label = "keypad_page_transition"
            ) { (page, isSecond, baseMode) ->
                val rows = KeypadDefinitions.getRowsForPage(page, isSecond, baseMode)
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    rows.forEach { rowKeys ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            rowKeys.forEach { key ->
                                CalculatorKeyButton(
                                    key = key,
                                    onClick = { performKey(key) },
                                    modifier = Modifier
                                        .weight(key.weight)
                                        .fillMaxHeight()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopControlBar(
    angleLabel: String,
    hasMemory: Boolean,
    onCycleAngleUnit: () -> Unit,
    onOpenScan: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAllSymbols: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val palette = LocalCalculatorPalette.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onCycleAngleUnit)
                    .testTag("angle_unit_button")
            ) {
                Text(
                    text = angleLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily
                    ),
                    color = palette.accentCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            if (hasMemory) {
                Surface(
                    shape = CircleShape,
                    color = palette.accentAmber.copy(alpha = 0.20f),
                ) {
                    Text(
                        text = "M",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accentAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Prominent Scan Picture Math Solver Button
            FilledTonalButton(
                onClick = onOpenScan,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("scan_math_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = stringResource(R.string.cd_scan_button),
                    modifier = Modifier.size(18.dp),
                    tint = palette.accentCyan
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_scan_problem),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            IconButton(
                onClick = onOpenAllSymbols,
                modifier = Modifier.testTag("all_symbols_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Functions,
                    contentDescription = "Browse all math symbols"
                )
            }

            IconButton(
                onClick = onOpenHistory,
                modifier = Modifier.testTag("history_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = stringResource(R.string.cd_history_button)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_settings_button)
                )
            }
        }
    }
}

@Composable
private fun DisplayPanel(
    uiState: CalculatorUiState,
    onToggleFraction: () -> Unit,
    onCopyResult: (String) -> Unit,
    onSolveSymbolic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculatorPalette.current
    val exprScroll = rememberScrollState()

    LaunchedEffect(uiState.expression) {
        exprScroll.scrollTo(exprScroll.maxValue)
    }

    val shownAnswer = when {
        uiState.finalResult.isNotEmpty() -> uiState.finalResult
        uiState.previewResult.isNotEmpty() -> uiState.previewResult
        else -> ""
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = palette.displayCardBg,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(palette.displayGlow, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            )
        ),
        tonalElevation = 2.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            val compactDisplay = maxHeight < 120.dp
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top badge row inside display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.currentPage.fullTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.canToggleFraction) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.accentCyan.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .clickable(onClick = onToggleFraction)
                                    .testTag("fraction_toggle_button")
                            ) {
                                Text(
                                    text = if (uiState.showFraction) "DEC" else "S⇔D",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accentCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (shownAnswer.isNotEmpty() && !uiState.isFinalError && !uiState.isSymbolicHint) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.cd_copy_result),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { onCopyResult(shownAnswer) }
                            )
                        }
                    }
                }

                // Expression Text
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(exprScroll),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    val exprFontSize = when {
                        compactDisplay -> 20.sp
                        uiState.expression.length > 26 -> 22.sp
                        uiState.expression.length > 16 -> 26.sp
                        else -> 32.sp
                    }
                    Text(
                        text = uiState.expression.ifEmpty { "0" },
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = exprFontSize,
                        fontWeight = FontWeight.Medium,
                        color = if (uiState.expression.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        textAlign = TextAlign.End,
                        modifier = Modifier.testTag("display_expression")
                    )
                }

            // Result / Symbolic AI Solve Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    uiState.symbolicSolveState is SymbolicSolveUiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Solving with AI...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.accentCyan
                        )
                    }
                    uiState.symbolicSolveState is SymbolicSolveUiState.Error -> {
                        Text(
                            text = uiState.symbolicSolveState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    uiState.isSymbolicHint -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.accentCyan.copy(alpha = 0.16f),
                            modifier = Modifier
                                .clickable(onClick = onSolveSymbolic)
                                .testTag("solve_symbolic_ai_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.accentCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Solve with AI",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accentCyan
                                )
                            }
                        }
                    }
                    else -> {
                        val isCommitted = uiState.finalResult.isNotEmpty()
                        val resultColor = when {
                            uiState.isFinalError -> MaterialTheme.colorScheme.error
                            isCommitted -> palette.accentCyan
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Text(
                            text = if (shownAnswer.isNotEmpty()) {
                                if (uiState.isFinalError) shownAnswer else "= $shownAnswer"
                            } else "",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = when {
                                compactDisplay && isCommitted -> 18.sp
                                compactDisplay -> 16.sp
                                isCommitted -> 24.sp
                                else -> 19.sp
                            },
                            fontWeight = if (isCommitted) FontWeight.Bold else FontWeight.Medium,
                            color = resultColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("display_result")
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun BaseReadoutBar(uiState: CalculatorUiState) {
    val readout = uiState.baseReadout
    val palette = LocalCalculatorPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "HEX ${readout.hex}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.baseMode.label == "HEX") palette.accentCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "DEC ${readout.dec}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.baseMode.label == "DEC") palette.accentCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "OCT ${readout.oct}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.baseMode.label == "OCT") palette.accentCyan else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "BIN ${readout.bin}",
                style = MaterialTheme.typography.labelSmall,
                color = if (uiState.baseMode.label == "BIN") palette.accentCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MemoryStrip(
    hasMemory: Boolean,
    onMC: () -> Unit,
    onMR: () -> Unit,
    onMPlus: () -> Unit,
    onMMinus: () -> Unit,
    onMS: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf(
            Triple("MC", hasMemory, onMC),
            Triple("MR", hasMemory, onMR),
            Triple("M+", true, onMPlus),
            Triple("M-", true, onMMinus),
            Triple("MS", true, onMS),
        ).forEach { (label, enabled, action) ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (enabled) 0.7f else 0.3f),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = enabled, onClick = action)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun PageSwitcherBar(
    currentPage: KeypadPage,
    onSelectPage: (KeypadPage) -> Unit,
    onNextPage: () -> Unit,
) {
    val palette = LocalCalculatorPalette.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeypadPage.entries.forEach { page ->
                val selected = page == currentPage
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.accentCyan else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectPage(page) }
                        .testTag("page_tab_${page.pageNumber}")
                ) {
                    Text(
                        text = "${page.pageNumber} ${page.shortTitle}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) palette.equalsKeyFg else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Dedicated Switch Page Button
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.accentAmber.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, palette.accentAmber.copy(alpha = 0.55f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onNextPage)
                .testTag("switch_page_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapHoriz,
                    contentDescription = stringResource(R.string.cd_switch_page),
                    tint = palette.accentAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${currentPage.pageNumber}/${KeypadPage.entries.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = palette.accentAmber
                )
            }
        }
    }
}

@Composable
private fun CalculatorKeyButton(
    key: CalculatorKey,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCalculatorPalette.current
    val (bg, fg) = when (key.type) {
        KeyType.DIGIT -> palette.digitKeyBg to palette.digitKeyFg
        KeyType.OPERATOR -> palette.operatorKeyBg to palette.operatorKeyFg
        KeyType.FUNCTION, KeyType.CONSTANT, KeyType.SYMBOL -> palette.functionKeyBg to palette.functionKeyFg
        KeyType.ACTION_CLEAR -> palette.clearKeyBg to palette.clearKeyFg
        KeyType.ACTION_BACKSPACE -> palette.clearKeyBg.copy(alpha = 0.7f) to palette.clearKeyFg
        KeyType.ACTION_EQUALS -> palette.equalsKeyBg to palette.equalsKeyFg
        KeyType.ACTION_TOGGLE -> {
            if (key.label.endsWith("*")) palette.accentAmber to palette.equalsKeyFg
            else palette.functionKeyBg to palette.accentAmber
        }
        KeyType.ACTION_BASE_MODE -> {
            if (!key.enabled) palette.accentCyan to palette.equalsKeyFg
            else palette.functionKeyBg to palette.functionKeyFg
        }
    }

    val effectiveAlpha = if (key.enabled || key.type == KeyType.ACTION_BASE_MODE) 1f else 0.30f

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg.copy(alpha = effectiveAlpha),
        tonalElevation = if (key.type == KeyType.DIGIT) 2.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = key.enabled, onClick = onClick)
            .let { m -> if (key.testTag != null) m.testTag(key.testTag) else m }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            if (key.type == KeyType.ACTION_BACKSPACE) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = fg,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                val fontSize = when {
                    key.label.length >= 5 -> 13.sp
                    key.label.length >= 3 -> 15.sp
                    else -> 20.sp
                }
                Text(
                    text = key.label.removeSuffix("*"),
                    fontFamily = if (key.type == KeyType.DIGIT || key.type == KeyType.OPERATOR) {
                        JetBrainsMonoFamily
                    } else {
                        MaterialTheme.typography.titleMedium.fontFamily
                    },
                    fontSize = fontSize,
                    fontWeight = if (key.type == KeyType.ACTION_EQUALS || key.type == KeyType.DIGIT) {
                        FontWeight.Bold
                    } else {
                        FontWeight.SemiBold
                    },
                    color = fg.copy(alpha = effectiveAlpha),
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
